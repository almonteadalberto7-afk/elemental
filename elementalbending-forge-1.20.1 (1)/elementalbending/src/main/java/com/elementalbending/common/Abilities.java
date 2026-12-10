package com.elementalbending.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Definicion y logica (servidor) de las 20 habilidades: 5 por elemento. */
public final class Abilities {
    private static final Map<Element, List<BendingAbility>> MAP = new EnumMap<>(Element.class);

    static {
        //   elemento       id              cd   anim hit  animacion       logica
        reg(Element.AIR,   "air_blast",     40, 14, 6,  AnimType.PUSH,   Abilities::airBlast);
        reg(Element.AIR,   "air_leap",      60, 16, 6,  AnimType.LEAP,   Abilities::airLeap);
        reg(Element.AIR,   "air_tornado",  200, 40, 8,  AnimType.SPIN,   Abilities::airTornado);
        reg(Element.AIR,   "air_glide",    160, 24, 8,  AnimType.SPREAD, Abilities::airGlide);
        reg(Element.AIR,   "air_shield",   240, 24, 8,  AnimType.CIRCLE, Abilities::airShield);

        reg(Element.EARTH, "earth_wall",   120, 24, 10, AnimType.RAISE,  Abilities::earthWall);
        reg(Element.EARTH, "rock_throw",    50, 18, 9,  AnimType.THROW,  Abilities::rockThrow);
        reg(Element.EARTH, "quake",        140, 20, 9,  AnimType.STOMP,  Abilities::quake);
        reg(Element.EARTH, "earth_pillar", 160, 22, 8,  AnimType.SCOOP,  Abilities::earthPillar);
        reg(Element.EARTH, "earth_armor",  400, 24, 10, AnimType.FLEX,   Abilities::earthArmor);

        reg(Element.FIRE,  "fireball",      50, 14, 7,  AnimType.PUNCH,  Abilities::fireball);
        reg(Element.FIRE,  "flamethrower", 160, 34, 8,  AnimType.PUSH,   Abilities::flamethrower);
        reg(Element.FIRE,  "fire_kick",     70, 16, 8,  AnimType.KICK,   Abilities::fireKick);
        reg(Element.FIRE,  "fire_wall",    220, 22, 10, AnimType.SWEEP,  Abilities::fireWall);
        reg(Element.FIRE,  "fire_burst",   180, 18, 9,  AnimType.SPREAD, Abilities::fireBurst);

        reg(Element.WATER, "water_whip",    50, 16, 8,  AnimType.WHIP,   Abilities::waterWhip);
        reg(Element.WATER, "wave",         120, 20, 10, AnimType.SCOOP,  Abilities::wave);
        reg(Element.WATER, "geyser",       140, 20, 10, AnimType.RAISE,  Abilities::geyser);
        reg(Element.WATER, "healing",      300, 40, 20, AnimType.CIRCLE, Abilities::healing);
        reg(Element.WATER, "ice_spear",     60, 16, 9,  AnimType.THROW,  Abilities::iceSpear);
    }

    private Abilities() {}

    private static void reg(Element e, String id, int cd, int anim, int hit, AnimType t, BendingAbility.Caster c) {
        List<BendingAbility> list = MAP.computeIfAbsent(e, k -> new ArrayList<>());
        list.add(new BendingAbility(e, list.size(), id, cd, anim, hit, t, c));
    }

    public static List<BendingAbility> of(Element e) {
        return MAP.get(e);
    }

    public static BendingAbility get(int element, int index) {
        Element[] v = Element.values();
        if (element < 0 || element >= v.length) return null;
        List<BendingAbility> l = MAP.get(v[element]);
        if (l == null || index < 0 || index >= l.size()) return null;
        return l.get(index);
    }

    // ------------------------------------------------------------------ helpers

    private static List<LivingEntity> around(ServerLevel l, ServerPlayer p, Vec3 c, double r) {
        return l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(c) <= r * r);
    }

    private static void hurt(ServerPlayer p, LivingEntity e, float dmg) {
        e.hurt(p.damageSources().playerAttack(p), dmg);
    }

    private static void addMotion(Entity e, Vec3 v) {
        e.setDeltaMovement(e.getDeltaMovement().add(v));
        e.hurtMarked = true;
    }

    private static void setMotion(Entity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hurtMarked = true;
    }

    private static void fx(ServerLevel l, ParticleOptions o, Vec3 pos, int n, double spread, double speed) {
        l.sendParticles(o, pos.x, pos.y, pos.z, n, spread, spread, spread, speed);
    }

    private static void sound(ServerLevel l, Entity e, SoundEvent s, float vol, float pitch) {
        l.playSound(null, e.getX(), e.getY(), e.getZ(), s, SoundSource.PLAYERS, vol, pitch);
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0, v.z);
        return h.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : h.normalize();
    }

    /** Bloque del suelo bajo el jugador (piedra si no sirve) para particulas y muros. */
    private static BlockState groundState(ServerPlayer p, ServerLevel l) {
        BlockPos below = p.blockPosition().below();
        BlockState s = l.getBlockState(below);
        if (s.isAir() || s.hasBlockEntity() || !s.getFluidState().isEmpty()
                || s.getBlock() instanceof FallingBlock || !s.isSolidRender(l, below)) {
            return Blocks.STONE.defaultBlockState();
        }
        return s;
    }

    private static ParticleOptions blockParticle(BlockState s) {
        return new BlockParticleOption(ParticleTypes.BLOCK, s);
    }

    // ------------------------------------------------------------------ AIRE

    private static void airBlast(ServerPlayer p, ServerLevel l) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        for (LivingEntity e : around(l, p, eye.add(look.scale(4)), 5)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d > 0.1 && d < 9 && to.scale(1 / d).dot(look) > 0.6) {
                addMotion(e, look.scale(1.8).add(0, 0.35, 0));
                hurt(p, e, 2f);
            }
        }
        for (int i = 1; i <= 9; i++) {
            fx(l, ParticleTypes.CLOUD, eye.add(look.scale(i)).add(0, -0.3, 0), 5, 0.1 + i * 0.05, 0.02);
        }
        sound(l, p, SoundEvents.ENDER_DRAGON_FLAP, 0.8f, 1.6f);
    }

    private static void airLeap(ServerPlayer p, ServerLevel l) {
        Vec3 h = flat(p.getLookAngle()).scale(0.9);
        setMotion(p, new Vec3(h.x, 1.0, h.z));
        p.fallDistance = 0;
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false));
        fx(l, ParticleTypes.CLOUD, p.position().add(0, 0.2, 0), 25, 0.4, 0.05);
        sound(l, p, SoundEvents.ENDER_DRAGON_FLAP, 1f, 1.3f);
    }

    private static void airTornado(ServerPlayer p, ServerLevel l) {
        sound(l, p, SoundEvents.ELYTRA_FLYING, 1f, 0.8f);
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                if (!p.isAlive() || ++t > 60) return true;
                Vec3 c = p.position();
                for (int i = 0; i < 12; i++) {
                    double a = t * 0.6 + i * Math.PI / 6, h = (i % 6) * 0.5, r = 1.0 + h * 0.6;
                    fx(l, ParticleTypes.CLOUD, c.add(Math.cos(a) * r, h + 0.2, Math.sin(a) * r), 1, 0, 0);
                }
                for (LivingEntity e : around(l, p, c.add(0, 1, 0), 4)) {
                    Vec3 d = e.position().subtract(c);
                    Vec3 tang = new Vec3(-d.z, 0, d.x).normalize().scale(0.3);
                    setMotion(e, new Vec3(tang.x - d.x * 0.06, 0.3, tang.z - d.z * 0.06));
                    if (t % 10 == 0) hurt(p, e, 1.5f);
                }
                return false;
            }
        });
    }

    private static void airGlide(ServerPlayer p, ServerLevel l) {
        Vec3 look = p.getLookAngle();
        setMotion(p, new Vec3(look.x * 0.8, 0.6, look.z * 0.8));
        p.fallDistance = 0;
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 1, false, false));
        fx(l, ParticleTypes.CLOUD, p.position().add(0, 0.5, 0), 30, 0.6, 0.05);
        sound(l, p, SoundEvents.ELYTRA_FLYING, 1f, 1.2f);
    }

    private static void airShield(ServerPlayer p, ServerLevel l) {
        sound(l, p, SoundEvents.ENDER_DRAGON_FLAP, 1f, 0.7f);
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                if (!p.isAlive() || ++t > 80) return true;
                Vec3 c = p.position().add(0, 1, 0);
                for (int i = 0; i < 16; i++) {
                    double a = t * 0.4 + i * Math.PI / 8;
                    fx(l, ParticleTypes.CLOUD, c.add(Math.cos(a) * 2.4, Math.sin(a * 2) * 0.8, Math.sin(a) * 2.4), 1, 0, 0);
                }
                for (Entity e : l.getEntities(p, new AABB(c, c).inflate(3.5), x -> x != p)) {
                    if (e instanceof Projectile) {
                        e.discard();
                    } else if (e instanceof LivingEntity) {
                        Vec3 d = e.position().subtract(c).multiply(1, 0, 1).normalize().scale(0.6);
                        addMotion(e, d.add(0, 0.05, 0));
                    }
                }
                return false;
            }
        });
    }

    // ------------------------------------------------------------------ TIERRA

    private static void earthWall(ServerPlayer p, ServerLevel l) {
        Vec3 f = flat(p.getLookAngle());
        Vec3 perp = new Vec3(-f.z, 0, f.x);
        BlockState st = groundState(p, l);
        Set<BlockPos> cols = new LinkedHashSet<>();
        for (double w = -2.5; w <= 2.5; w += 0.5) {
            cols.add(BlockPos.containing(p.getX() + f.x * 3 + perp.x * w, p.getY(), p.getZ() + f.z * 3 + perp.z * w));
        }
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                if (t % 3 == 0 && t / 3 < 3) {
                    int h = t / 3;
                    for (BlockPos c : cols) {
                        BlockPos pos = c.above(h);
                        if (BendingTasks.placeTemp(l, pos, st, 200)) {
                            fx(l, blockParticle(st), Vec3.atCenterOf(pos), 8, 0.3, 0.05);
                        }
                    }
                    sound(l, p, SoundEvents.GRAVEL_BREAK, 1f, 0.6f);
                }
                return ++t > 9;
            }
        });
    }

    private static void rockThrow(ServerPlayer p, ServerLevel l) {
        Vec3 look = p.getLookAngle();
        BlockState st = groundState(p, l);
        sound(l, p, SoundEvents.STONE_BREAK, 1f, 0.7f);
        BendingTasks.shoot(l, p, p.getEyePosition().add(look.scale(1.2)), look.scale(1.4), 35,
                blockParticle(st), 0.8, (lv, owner, pos, target) -> {
                    if (target != null) {
                        hurt(owner, target, 8f);
                        addMotion(target, look.scale(1.0).add(0, 0.3, 0));
                    }
                    fx(lv, blockParticle(st), pos, 25, 0.4, 0.1);
                    lv.playSound(null, pos.x, pos.y, pos.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
                });
    }

    private static void quake(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position();
        BlockState st = groundState(p, l);
        Set<UUID> hit = new HashSet<>();
        sound(l, p, SoundEvents.GENERIC_EXPLODE, 0.6f, 0.5f);
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                t++;
                double r = t * 0.9;
                for (int i = 0; i < 36; i++) {
                    double a = i * Math.PI / 18;
                    fx(l, blockParticle(st), new Vec3(c.x + Math.cos(a) * r, c.y + 0.1, c.z + Math.sin(a) * r), 3, 0.15, 0.1);
                }
                for (LivingEntity e : around(l, p, c, r + 1.5)) {
                    double d = Math.hypot(e.getX() - c.x, e.getZ() - c.z);
                    if (Math.abs(d - r) < 1.4 && Math.abs(e.getY() - c.y) < 2.5 && hit.add(e.getUUID())) {
                        hurt(p, e, 6f);
                        addMotion(e, new Vec3(0, 0.7, 0));
                    }
                }
                return t >= 9;
            }
        });
    }

    private static void earthPillar(ServerPlayer p, ServerLevel l) {
        BlockPos base = p.blockPosition();
        BlockState st = groundState(p, l);
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                if (!p.isAlive()) return true;
                if (t % 2 == 0) {
                    int k = t / 2;
                    if (k >= 4) return true;
                    if (!BendingTasks.placeTemp(l, base.above(k), st, 300)) return true;
                    BlockPos h1 = base.above(k + 1), h2 = base.above(k + 2);
                    if (!l.getBlockState(h1).getCollisionShape(l, h1).isEmpty()
                            || !l.getBlockState(h2).getCollisionShape(l, h2).isEmpty()) return true;
                    p.teleportTo(p.getX(), base.getY() + k + 1, p.getZ());
                    p.fallDistance = 0;
                    fx(l, blockParticle(st), Vec3.atCenterOf(base.above(k)), 15, 0.5, 0.05);
                    sound(l, p, SoundEvents.STONE_PLACE, 1f, 0.7f);
                }
                t++;
                return false;
            }
        });
    }

    private static void earthArmor(ServerPlayer p, ServerLevel l) {
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1));
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 1));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 0));
        fx(l, blockParticle(groundState(p, l)), p.position().add(0, 1, 0), 60, 0.6, 0.1);
        sound(l, p, SoundEvents.STONE_PLACE, 1f, 0.5f);
    }

    // ------------------------------------------------------------------ FUEGO

    private static void fireball(ServerPlayer p, ServerLevel l) {
        Vec3 look = p.getLookAngle();
        sound(l, p, SoundEvents.FIRECHARGE_USE, 1f, 1f);
        BendingTasks.shoot(l, p, p.getEyePosition().add(look.scale(1.0)), look.scale(1.2), 40,
                ParticleTypes.FLAME, 0.7, (lv, owner, pos, target) -> {
                    fx(lv, ParticleTypes.EXPLOSION, pos, 1, 0, 0);
                    fx(lv, ParticleTypes.FLAME, pos, 40, 0.8, 0.1);
                    lv.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6f, 1.4f);
                    for (LivingEntity e : around(lv, owner, pos, 2.8)) {
                        hurt(owner, e, 7f);
                        e.setSecondsOnFire(5);
                        addMotion(e, e.position().subtract(pos).normalize().scale(0.6).add(0, 0.3, 0));
                    }
                });
    }

    private static void flamethrower(ServerPlayer p, ServerLevel l) {
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                if (!p.isAlive() || ++t > 24) return true;
                Vec3 eye = p.getEyePosition().add(0, -0.2, 0), look = p.getLookAngle();
                for (int i = 1; i <= 8; i++) {
                    Vec3 pt = eye.add(look.scale(i));
                    l.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 2, i * 0.06, i * 0.06, i * 0.06, 0.01);
                }
                if (t % 6 == 1) sound(l, p, SoundEvents.BLAZE_SHOOT, 0.7f, 0.8f);
                if (t % 4 == 0) {
                    for (LivingEntity e : around(l, p, eye.add(look.scale(4.5)), 5)) {
                        Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                        double d = to.length();
                        if (d > 0.1 && d < 9 && to.scale(1 / d).dot(look) > 0.8) {
                            hurt(p, e, 3f);
                            e.setSecondsOnFire(4);
                        }
                    }
                }
                return false;
            }
        });
    }

    private static void fireKick(ServerPlayer p, ServerLevel l) {
        Vec3 f = flat(p.getLookAngle());
        Vec3 c = p.position();
        for (LivingEntity e : around(l, p, c.add(0, 1, 0), 5)) {
            Vec3 to = new Vec3(e.getX() - c.x, 0, e.getZ() - c.z);
            if (to.lengthSqr() < 0.01 || to.normalize().dot(f) > 0.3) {
                hurt(p, e, 6f);
                e.setSecondsOnFire(3);
                addMotion(e, f.scale(1.2).add(0, 0.3, 0));
            }
        }
        for (double a = -1.2; a <= 1.2; a += 0.2) {
            fx(l, ParticleTypes.FLAME, c.add(0, 0.8, 0).add(f.yRot((float) a).scale(3.5)), 6, 0.15, 0.02);
            fx(l, ParticleTypes.FLAME, c.add(0, 0.8, 0).add(f.yRot((float) a).scale(2.5)), 3, 0.1, 0.02);
        }
        sound(l, p, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.8f);
        sound(l, p, SoundEvents.FIRECHARGE_USE, 0.8f, 1.2f);
    }

    private static void fireWall(ServerPlayer p, ServerLevel l) {
        Vec3 f = flat(p.getLookAngle());
        Vec3 perp = new Vec3(-f.z, 0, f.x);
        Vec3 base = p.position().add(f.scale(4));
        sound(l, p, SoundEvents.BLAZE_SHOOT, 1f, 0.6f);
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                if (++t > 100) return true;
                if (t % 2 == 0) {
                    for (double w = -3.5; w <= 3.5; w += 0.5) {
                        Vec3 q = base.add(perp.scale(w));
                        for (double h = 0; h < 2.6; h += 0.65) {
                            l.sendParticles(ParticleTypes.FLAME, q.x, q.y + h, q.z, 2, 0.1, 0.1, 0.1, 0.02);
                        }
                    }
                }
                if (t % 10 == 0) {
                    for (LivingEntity e : around(l, p, base.add(0, 1, 0), 4.5)) {
                        Vec3 d = e.position().subtract(base);
                        if (Math.abs(d.dot(perp)) <= 3.7 && Math.abs(d.dot(f)) <= 0.9 && d.y > -1 && d.y < 3) {
                            hurt(p, e, 2f);
                            e.setSecondsOnFire(4);
                        }
                    }
                }
                return false;
            }
        });
    }

    private static void fireBurst(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position();
        sound(l, p, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.2f);
        for (LivingEntity e : around(l, p, c.add(0, 1, 0), 6)) {
            hurt(p, e, 6f);
            e.setSecondsOnFire(4);
            addMotion(e, e.position().subtract(c).multiply(1, 0, 1).normalize().scale(1.5).add(0, 0.4, 0));
        }
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                t++;
                double r = t * 0.8;
                for (int i = 0; i < 28; i++) {
                    double a = i * Math.PI / 14;
                    fx(l, ParticleTypes.FLAME, c.add(Math.cos(a) * r, 1, Math.sin(a) * r), 2, 0.1, 0.03);
                }
                return t >= 8;
            }
        });
    }

    // ------------------------------------------------------------------ AGUA

    private static void waterWhip(ServerPlayer p, ServerLevel l) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        BlockHitResult br = l.clip(new ClipContext(eye, eye.add(look.scale(9)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double max = br.getType() == HitResult.Type.MISS ? 9 : br.getLocation().distanceTo(eye);

        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : around(l, p, eye.add(look.scale(max / 2)), max / 2 + 1)) {
            Optional<Vec3> hit = e.getBoundingBox().inflate(0.4).clip(eye, eye.add(look.scale(max)));
            if (hit.isPresent()) {
                double d = hit.get().distanceTo(eye);
                if (d < best) {
                    best = d;
                    target = e;
                }
            }
        }
        double len = target != null ? best : max;
        for (double d = 1; d <= len; d += 0.5) {
            Vec3 pt = eye.add(look.scale(d)).add(0, -0.3, 0);
            fx(l, ParticleTypes.SPLASH, pt, 6, 0.1, 0.1);
            fx(l, ParticleTypes.BUBBLE, pt, 2, 0.1, 0.02);
        }
        if (target != null) {
            hurt(p, target, 6f);
            addMotion(target, eye.subtract(target.position()).normalize().scale(0.9).add(0, 0.2, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
        sound(l, p, SoundEvents.PLAYER_SPLASH, 1f, 1.4f);
    }

    private static void wave(ServerPlayer p, ServerLevel l) {
        Vec3 f = flat(p.getLookAngle());
        Vec3 perp = new Vec3(-f.z, 0, f.x);
        Set<UUID> hit = new HashSet<>();
        sound(l, p, SoundEvents.PLAYER_SPLASH, 1f, 0.6f);
        BendingTasks.add(new BendingTasks.Task() {
            Vec3 front = p.position().add(f.scale(1.5));
            int t = 0;

            @Override
            public boolean tick() {
                front = front.add(f.scale(0.7));
                for (double w = -3.5; w <= 3.5; w += 0.5) {
                    for (double h = 0.2; h <= 1.2; h += 0.5) {
                        fx(l, ParticleTypes.SPLASH, front.add(perp.scale(w)).add(0, h, 0), 3, 0.15, 0.1);
                    }
                }
                for (LivingEntity e : around(l, p, front.add(0, 1, 0), 4.5)) {
                    Vec3 d = e.position().subtract(front);
                    if (Math.abs(d.dot(perp)) <= 3.8 && Math.abs(d.dot(f)) <= 1.6 && Math.abs(d.y) < 3) {
                        setMotion(e, new Vec3(f.x * 0.9, 0.35, f.z * 0.9));
                        e.clearFire();
                        if (hit.add(e.getUUID())) hurt(p, e, 3f);
                    }
                }
                return ++t >= 24;
            }
        });
    }

    private static void geyser(ServerPlayer p, ServerLevel l) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        BlockHitResult br = l.clip(new ClipContext(eye, eye.add(look.scale(12)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 target = br.getType() == HitResult.Type.MISS ? eye.add(look.scale(12)) : br.getLocation();
        BlockHitResult down = l.clip(new ClipContext(target.add(0, 2, 0), target.add(0, -10, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        final Vec3 c = down.getType() == HitResult.Type.MISS ? target : down.getLocation();
        sound(l, p, SoundEvents.GENERIC_SPLASH, 1.2f, 0.7f);
        BendingTasks.add(new BendingTasks.Task() {
            int t = 0;

            @Override
            public boolean tick() {
                t++;
                for (double h = 0; h <= 6; h += 0.5) fx(l, ParticleTypes.SPLASH, c.add(0, h, 0), 4, 0.4, 0.2);
                for (LivingEntity e : around(l, p, c.add(0, 2, 0), 3.2)) {
                    if (Math.hypot(e.getX() - c.x, e.getZ() - c.z) < 2.0) {
                        setMotion(e, new Vec3(e.getDeltaMovement().x * 0.5, 0.75, e.getDeltaMovement().z * 0.5));
                        if (t == 1) hurt(p, e, 4f);
                    }
                }
                return t >= 12;
            }
        });
    }

    private static void healing(ServerPlayer p, ServerLevel l) {
        Vec3 c = p.position();
        List<LivingEntity> targets = l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(5),
                e -> e.isAlive() && (e instanceof Player || (e instanceof TamableAnimal ta && ta.isTame())));
        for (LivingEntity e : targets) {
            e.heal(8f);
            e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            e.clearFire();
            fx(l, ParticleTypes.HEART, e.position().add(0, e.getBbHeight() + 0.3, 0), 5, 0.3, 0.02);
        }
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            fx(l, ParticleTypes.SPLASH, c.add(Math.cos(a) * 2, 0.5, Math.sin(a) * 2), 4, 0.2, 0.1);
        }
        sound(l, p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.2f);
    }

    private static void iceSpear(ServerPlayer p, ServerLevel l) {
        Vec3 look = p.getLookAngle();
        sound(l, p, SoundEvents.GLASS_BREAK, 0.6f, 1.8f);
        BendingTasks.shoot(l, p, p.getEyePosition().add(look.scale(1.0)), look.scale(1.8), 30,
                ParticleTypes.SNOWFLAKE, 0.7, (lv, owner, pos, target) -> {
                    if (target != null) {
                        hurt(owner, target, 7f);
                        target.setTicksFrozen(260);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                    }
                    fx(lv, ParticleTypes.SNOWFLAKE, pos, 30, 0.5, 0.1);
                    lv.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.2f);
                });
    }
}
