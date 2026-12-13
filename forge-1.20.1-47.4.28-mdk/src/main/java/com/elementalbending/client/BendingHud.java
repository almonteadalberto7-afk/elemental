package com.elementalbending.client;

import com.elementalbending.common.Abilities;
import com.elementalbending.common.BendingAbility;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class BendingHud {
    public static final IGuiOverlay OVERLAY = (gui, g, partialTick, w, h) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        BendingAbility ab = Abilities.get(ClientBendingData.element, ClientBendingData.ability);
        if (ab == null) return;

        int x = 10, y = h - 44, col = 0xFF000000 | ab.element().color;
        g.fill(x - 4, y - 4, x + 116, y + 26, 0x88000000);
        g.fill(x - 4, y - 4, x - 1, y + 26, col);
        g.drawString(mc.font, ab.element().displayName(), x + 2, y, col);
        g.drawString(mc.font, ab.displayName(), x + 2, y + 10, 0xFFFFFF);

        long ready = ClientBendingData.readyAt[ClientBendingData.element][ClientBendingData.ability];
        long now = mc.level.getGameTime();
        if (ready > now) {
            float f = Math.min(1f, (ready - now) / (float) ab.cooldown());
            g.fill(x + 2, y + 21, x + 2 + (int) (108 * f), y + 24, 0xCCFFFFFF);
        } else {
            g.fill(x + 2, y + 21, x + 110, y + 24, col);
        }
    };

    private BendingHud() {}
}
