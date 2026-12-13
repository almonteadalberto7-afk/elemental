package com.elementalbending.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    public static final String CATEGORY = "key.categories.elementalbending";

    /** Mantener pulsada para abrir la rueda (tecla de teclado, por defecto B). */
    public static final KeyMapping WHEEL = new KeyMapping("key.elementalbending.wheel",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);

    /** Usa la habilidad seleccionada (por defecto Z). */
    public static final KeyMapping CAST = new KeyMapping("key.elementalbending.cast",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);

    private KeyBindings() {}
}
