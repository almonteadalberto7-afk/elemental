package com.elementalbending.common;

import com.elementalbending.ElementalBending;
import com.elementalbending.network.Network;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ElementalBending.MODID)
public final class BendingManager {
    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();

    private BendingManager() {}

    public static void cast(ServerPlayer p, int elementIdx, int abilityIdx) {
        if (p.isSpectator() || !p.isAlive()) return;
        BendingAbility ab = Abilities.get(elementIdx, abilityIdx);
        if (ab == null) return;

        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Map<String, Long> cds = COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        if (cds.getOrDefault(ab.id(), 0L) > now) {
            p.displayClientMessage(Component.translatable("message.elementalbending.cooldown"), true);
            return;
        }
        cds.put(ab.id(), now + ab.cooldown());
        p.causeFoodExhaustion(0.8f);

        // animacion para el propio jugador y para quien lo vea
        Network.CH.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new Network.AnimPacket(p.getUUID(), elementIdx, abilityIdx));

        BendingTasks.later(ab.hitTick(), () -> {
            if (p.isAlive()) ab.caster().cast(p, p.serverLevel());
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        COOLDOWNS.remove(e.getEntity().getUUID());
    }
}
