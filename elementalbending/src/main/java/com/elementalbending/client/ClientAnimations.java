package com.elementalbending.client;

import com.elementalbending.common.Abilities;
import com.elementalbending.common.AnimType;
import com.elementalbending.common.BendingAbility;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Animaciones activas por jugador (solo cliente). */
public final class ClientAnimations {
    public static final class Active {
        public final AnimType type;
        final int duration;
        final int start;

        Active(AnimType type, int duration, int start) {
            this.type = type;
            this.duration = Math.max(1, duration);
            this.start = start;
        }

        /** 0..1 (puede pasar de 1 cuando termina). */
        public float progress(Player p) {
            return (p.tickCount + Minecraft.getInstance().getFrameTime() - start) / duration;
        }
    }

    private static final Map<UUID, Active> MAP = new HashMap<>();

    private ClientAnimations() {}

    public static void start(UUID id, int element, int ability) {
        BendingAbility ab = Abilities.get(element, ability);
        if (ab == null || Minecraft.getInstance().level == null) return;
        Player p = Minecraft.getInstance().level.getPlayerByUUID(id);
        if (p == null) return;
        MAP.put(id, new Active(ab.anim(), ab.animTicks(), p.tickCount));
    }

    /** @return la animacion en curso del jugador o null. */
    public static Active get(Player p) {
        Active a = MAP.get(p.getUUID());
        if (a == null) return null;
        if (a.progress(p) >= 1f) {
            MAP.remove(p.getUUID());
            return null;
        }
        return a;
    }

    public static void clear() {
        MAP.clear();
    }
}
