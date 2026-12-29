package com.smoothclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Right Shift menu and HUD editor in one screen. */
public class MenuScreen extends Screen {
    private static final int PANEL = 130, ROW = 14;
    private Module dragging;
    private double offsetX, offsetY;
    private final long opened = System.currentTimeMillis();

    public MenuScreen() {
        super(Component.literal("Smooth Client by Claude"));
    }

    private int px() { return (width - PANEL) / 2; }
    private int py() { return (height - (SmoothClient.config.modules.size() + 3) * ROW) / 2; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        for (Module m : SmoothClient.config.modules.values()) {
            if (m.enabled) Hud.drawModule(g, m, true);
        }
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
        int slide = (int) ((1 - t) * (1 - t) * 20);
        int x = px(), y = py() + slide;
        int rows = SmoothClient.config.modules.size() + 3;
        Hud.box(g, x - 4, y - 4, PANEL + 8, rows * ROW + 8, 0xE0101014);
        g.centeredText(font, "Smooth Client by Claude", x + PANEL / 2, y + 5, Hud.accent());
        int i = 1;
        for (Module m : SmoothClient.config.modules.values()) {
            row(g, m.name, x, y + i++ * ROW, m.enabled, mouseX, mouseY);
        }
        row(g, "Change color", x, y + i++ * ROW, true, mouseX, mouseY);
        row(g, "Box opacity: " + SmoothClient.config.opacity * 100 / 255 + "%", x, y + i * ROW, true, mouseX, mouseY);
    }

    private void row(GuiGraphicsExtractor g, String label, int x, int y, boolean on, int mx, int my) {
        if (mx >= x && mx < x + PANEL && my >= y && my < y + ROW) Hud.box(g, x, y, PANEL, ROW, 0x30FFFFFF);
        g.text(font, label, x + 6, y + 3, on ? 0xFFFFFFFF : 0xFF777777, false);
        if (on) g.fill(x + PANEL - 10, y + 5, x + PANEL - 6, y + 9, Hud.accent());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        double mx = e.x(), my = e.y();
        var c = SmoothClient.config;
        boolean rightClick = e.button() == InputConstants.MOUSE_BUTTON_RIGHT;

        if (mx >= px() && mx < px() + PANEL && my >= py()) {
            int index = (int) (my - py()) / ROW - 1;
            int i = 0;
            for (Module m : c.modules.values()) {
                if (i++ == index) {
                    m.enabled = !m.enabled;
                    return true;
                }
            }
            if (index == c.modules.size()) { c.accent = (c.accent + 1) % Hud.ACCENTS.length; return true; }
            if (index == c.modules.size() + 1) { c.opacity = (c.opacity + 48) % 240; return true; }
        }

        Module hit = moduleAt(mx, my);
        if (hit == null) return super.mouseClicked(e, doubled);
        if (rightClick) {
            hit.background = !hit.background;
        } else {
            dragging = hit;
            offsetX = mx - hit.x * width;
            offsetY = my - hit.y * height;
        }
        return true;
    }

    private Module moduleAt(double mx, double my) {
        for (Module m : SmoothClient.config.modules.values()) {
            if (!m.enabled) continue;
            int bx = (int) (m.x * width), by = (int) (m.y * height);
            // Generous grab area that works for every module size
            if (mx >= bx && mx <= bx + 64 * m.scale && my >= by && my <= by + 24 * m.scale) return m;
        }
        return null;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(e, dx, dy);
        dragging.x = snap((float) ((e.x() - offsetX) / width));
        dragging.y = snap((float) ((e.y() - offsetY) / height));
        return true;
    }

    private static float snap(float v) {
        v = Math.max(0f, Math.min(0.95f, v));
        return Math.abs(v - 0.5f) < 0.015f ? 0.5f : v;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        Module m = moduleAt(mx, my);
        if (m == null) return false;
        m.scale = Math.max(0.5f, Math.min(2.5f, m.scale + (float) sy * 0.1f));
        return true;
    }

    @Override
    public void removed() {
        SmoothClient.config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
