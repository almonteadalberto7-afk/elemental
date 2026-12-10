package com.elementalbending.client;

import com.elementalbending.ElementalBending;
import com.elementalbending.common.Abilities;
import com.elementalbending.common.AnimType;
import com.elementalbending.common.BendingAbility;
import com.elementalbending.network.Network;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ElementalBending.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        while (KeyBindings.CAST.consumeClick()) {
            if (mc.screen == null) tryCast(mc);
        }
        while (KeyBindings.WHEEL.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new WheelScreen());
        }
    }

    private static void tryCast(Minecraft mc) {
        int el = ClientBendingData.element, ab = ClientBendingData.ability;
        BendingAbility ability = Abilities.get(el, ab);
        if (ability == null) return;
        long now = mc.level.getGameTime();
        if (ClientBendingData.readyAt[el][ab] > now) return;
        ClientBendingData.readyAt[el][ab] = now + ability.cooldown();
        Network.CH.sendToServer(new Network.CastPacket(el, ab));
    }

    /** Giro completo del cuerpo para el Torbellino. */
    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre e) {
        ClientAnimations.Active a = ClientAnimations.get(e.getEntity());
        if (a != null && a.type == AnimType.SPIN) {
            float t = Mth.clamp(a.progress(e.getEntity()), 0, 1);
            e.getPoseStack().mulPose(Axis.YP.rotationDegrees(t * t * (3 - 2 * t) * 720f));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientAnimations.clear();
    }
}
