package com.elementalbending.common;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * @param cooldown  recarga en ticks
 * @param animTicks duracion de la animacion en ticks
 * @param hitTick   tick de la animacion en el que se aplica el efecto
 */
public record BendingAbility(Element element, int index, String id, int cooldown, int animTicks,
                             int hitTick, AnimType anim, Caster caster) {

    @FunctionalInterface
    public interface Caster {
        void cast(ServerPlayer player, ServerLevel level);
    }

    public Component displayName() {
        return Component.translatable("ability.elementalbending." + id);
    }
}
