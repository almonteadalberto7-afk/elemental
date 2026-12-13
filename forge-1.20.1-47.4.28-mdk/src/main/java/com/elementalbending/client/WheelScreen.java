package com.elementalbending.client;

import com.elementalbending.common.Abilities;
import com.elementalbending.common.BendingAbility;
import com.elementalbending.common.Element;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Rueda doble: anillo interior = 4 elementos, anillo exterior = 5 habilidades del elemento apuntado.
 * Mantén la tecla, apunta al elemento, luego a la habilidad y suelta (o haz clic).
 */
public class WheelScreen extends Screen {
    private static final double INNER_MIN = 28, INNER_MAX = 78, OUTER_MIN = 88, OUTER_MAX = 142;
    private static final double TAU = Math.PI * 2;

    private int previewElement = ClientBendingData.element;
    private int hoverAbility = -1;

    public WheelScreen() {
        super(Component.translatable("gui.elementalbending.wheel"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        long win = minecraft.getWindow().getWindow();
        if (!InputConstants.isKeyDown(win, KeyBindings.WHEEL.getKey().getValue())) {
            confirm();
            onClose();
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        updateHover(mx, my);
        confirm();
        onClose();
        return true;
    }

    private void confirm() {
        if (previewElement != ClientBendingData.element) {
            ClientBendingData.element = previewElement;
            ClientBendingData.ability = 0;
        }
        if (hoverAbility >= 0) ClientBendingData.ability = hoverAbility;
    }

    private static int sector(double dx, double dy, int n) {
        double ang = Math.atan2(dx, -dy);
        if (ang < 0) ang += TAU;
        double step = TAU / n;
        return (int) ((ang + step / 2) / step) % n;
    }

    private void updateHover(double mx, double my) {
        double dx = mx - width / 2.0, dy = my - height / 2.0;
        double r = Math.sqrt(dx * dx + dy * dy);
        if (r < INNER_MIN) {
            hoverAbility = -1;
        } else if (r <= INNER_MAX + 4) {
            int e = sector(dx, dy, 4);
            if (e != previewElement) previewElement = e;
            hoverAbility = -1;
        } else if (r >= OUTER_MIN - 4) {
            hoverAbility = sector(dx, dy, 5);
        }
    }

    private static void ring(GuiGraphics g, double cx, double cy, double r0, double r1,
                             double a0, double a1, int argb) {
        Matrix4f m = g.pose().last().pose();
        float al = (argb >>> 24 & 255) / 255f, rr = (argb >> 16 & 255) / 255f,
                gg = (argb >> 8 & 255) / 255f, bb = (argb & 255) / 255f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int seg = Math.max(2, (int) ((a1 - a0) / 0.08));
        for (int i = 0; i <= seg; i++) {
            double a = a0 + (a1 - a0) * i / seg;
            float s = (float) Math.sin(a), c = (float) Math.cos(a);
            b.vertex(m, (float) (cx + s * r1), (float) (cy - c * r1), 0).color(rr, gg, bb, al).endVertex();
            b.vertex(m, (float) (cx + s * r0), (float) (cy - c * r0), 0).color(rr, gg, bb, al).endVertex();
        }
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        updateHover(mx, my);
        double cx = width / 2.0, cy = height / 2.0;
        g.fill(0, 0, width, height, 0x55000000);

        Element[] els = Element.values();
        double stepE = TAU / 4, gap = 0.03;
        for (int i = 0; i < 4; i++) {
            double a = i * stepE;
            int alpha = i == previewElement ? 0xE0 : 0x80;
            ring(g, cx, cy, INNER_MIN, INNER_MAX, a - stepE / 2 + gap, a + stepE / 2 - gap, (alpha << 24) | els[i].color);
            double lr = (INNER_MIN + INNER_MAX) / 2;
            g.drawCenteredString(font, els[i].displayName(),
                    (int) (cx + Math.sin(a) * lr), (int) (cy - Math.cos(a) * lr) - 4, 0xFFFFFF);
        }

        Element cur = els[previewElement];
        List<BendingAbility> list = Abilities.of(cur);
        int selected = hoverAbility >= 0 ? hoverAbility
                : (previewElement == ClientBendingData.element ? ClientBendingData.ability : -1);
        double stepA = TAU / 5;
        for (int j = 0; j < list.size(); j++) {
            double a = j * stepA;
            int alpha = j == selected ? 0xE6 : 0x77;
            ring(g, cx, cy, OUTER_MIN, OUTER_MAX, a - stepA / 2 + gap, a + stepA / 2 - gap, (alpha << 24) | cur.color);
            double lr = (OUTER_MIN + OUTER_MAX) / 2;
            g.drawCenteredString(font, list.get(j).displayName(),
                    (int) (cx + Math.sin(a) * lr), (int) (cy - Math.cos(a) * lr) - 4, 0xFFFFFF);
        }

        ring(g, cx, cy, 0, INNER_MIN - 4, 0, TAU, 0xAA000000);
        Component centre = selected >= 0 ? list.get(selected).displayName() : cur.displayName();
        g.drawCenteredString(font, centre, (int) cx, (int) cy - 4, 0xFF000000 | cur.color);
        g.drawCenteredString(font, Component.translatable("gui.elementalbending.wheel.hint"),
                width / 2, height - 30, 0xAAAAAA);
    }
}
