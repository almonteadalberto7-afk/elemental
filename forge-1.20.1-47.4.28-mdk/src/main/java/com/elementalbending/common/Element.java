package com.elementalbending.common;

import net.minecraft.network.chat.Component;

public enum Element {
    AIR("air", 0xE6EBF5),
    EARTH("earth", 0x5DA130),
    FIRE("fire", 0xE8501C),
    WATER("water", 0x2D8CE0);

    public final String id;
    public final int color;

    Element(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("element.elementalbending." + id);
    }
}
