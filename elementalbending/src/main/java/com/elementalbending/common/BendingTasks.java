package com.elementalbending.common;

import com.elementalbending.ElementalBending;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/** Mini planificador del servidor: efectos con duracion, proyectiles y bloques temporales. */
@Mod.EventBusSubscriber(modid = ElementalBending.MODID)
public final class BendingTasks {
    private static final Logger LOGGER = LogUtils.getLogger();

    public interface Task {
        /** @return true cuando la tarea ha terminado */
        boolean tick();

        default void cancel() {}
    }

    public interface Impact {
        void hit(ServerLevel level, ServerPlayer owner, Vec3 pos, @Nullable LivingEntity target);
    }

    private static final List<Task> ACTIVE = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    private BendingTasks() {}

    public static void add(Task t) {
        PENDING.add(t);
    }

    public static void later(int ticks, Runnable r) {
        if (ticks <= 0) {
            r.run();
            return;
        }
        add(new Task() {
            int left = ticks;

            @Override
            public boolean tick() {
                if (--left > 0) return false;
                r.run();
                return true;
            }
        });
    }

    /** Coloca un bloque que se restaura solo pasado "lifetime" ticks. */
    public static boolean placeTemp(ServerLevel level, BlockPos pos, BlockState state, int lifetime) {
        BlockState old = level.getBlockState(pos);
        if (!(old.isAir() || old.canBeReplaced()) || level.getBlockEntity(pos) != null) return false;
        level.setBlockAndUpdate(pos, state);
        add(new Task() {
            int left = lifetime;

            private void restore() {
                if (level.getBlockState(pos).is(state.getBlock())) level.setBlockAndUpdate(pos, old);
            }

            @Override
            public boolean tick() {
                if (--left > 0) return false;
                restore();
                return true;
            }

            @Override
            public void cancel() {
                restore();
            }
        });
        return true;
    }

    public static void shoot(ServerLevel level, ServerPlayer owner, Vec3 start, Vec3 vel, int life,
                             ParticleOptions trail, double radius, Impact impact) {
        add(new Shot(level, owner, start, vel, life, trail, radius, impact));
    }

    private static final class Shot implements Task {
        final ServerLevel level;
        final ServerPlayer owner;
        final Vec3 vel;
        final ParticleOptions trail;
        final double radius;
        final Impact impact;
        Vec3 pos;
        int life;

        Shot(ServerLevel level, ServerPlayer owner, Vec3 pos, Vec3 vel, int life,
             ParticleOptions trail, double radius, Impact impact) {
            this.level = level;
            this.owner = owner;
            this.pos = pos;
            this.vel = vel;
            this.life = life;
            this.trail = trail;
            this.radius = radius;
            this.impact = impact;
        }

        @Override
        public boolean tick() {
            for (int i = 0; i < 2; i++) { // 2 subpasos para no atravesar bloques finos
                pos = pos.add(vel.scale(0.5));
                BlockPos bp = BlockPos.containing(pos);
                if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) {
                    impact.hit(level, owner, pos.subtract(vel.scale(0.5)), null);
                    return true;
                }
                level.sendParticles(trail, pos.x, pos.y, pos.z, 3, 0.08, 0.08, 0.08, 0.01);
                AABB box = new AABB(pos, pos).inflate(radius);
                List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != owner && e.isAlive() && !e.isSpectator());
                if (!hit.isEmpty()) {
                    impact.hit(level, owner, pos, hit.get(0));
                    return true;
                }
            }
            if (--life <= 0) {
                impact.hit(level, owner, pos, null);
                return true;
            }
            return false;
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ACTIVE.addAll(PENDING);
        PENDING.clear();
        ACTIVE.removeIf(t -> {
            try {
                return t.tick();
            } catch (Exception ex) {
                LOGGER.error("Error en tarea de bending", ex);
                return true;
            }
        });
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent e) {
        ACTIVE.addAll(PENDING);
        PENDING.clear();
        ACTIVE.forEach(Task::cancel); // restaura los bloques temporales
        ACTIVE.clear();
    }
}
