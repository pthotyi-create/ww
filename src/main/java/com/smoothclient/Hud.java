package com.smoothclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public class Hud {
    static final int[] ACCENTS = {0xFF8AB4FF, 0xFFB78CFF, 0xFF6EE7B7, 0xFFFF8FA3, 0xFFFFD166, 0xFFFFFFFF};
    private static final ArrayDeque<Long> left = new ArrayDeque<>();
    private static final ArrayDeque<Long> right = new ArrayDeque<>();
    private static boolean leftWas, rightWas;

    static int accent() {
        return ACCENTS[Math.floorMod(SmoothClient.config.accent, ACCENTS.length)];
    }

    /** Rounded-looking box: a rectangle with the corner pixels cut. */
    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private static void countClicks() {
        var o = Minecraft.getInstance().options;
        long now = System.currentTimeMillis();
        boolean l = o.keyAttack.isDown(), r = o.keyUse.isDown();
        if (l && !leftWas) left.add(now);
        if (r && !rightWas) right.add(now);
        leftWas = l;
        rightWas = r;
        while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
        while (!right.isEmpty() && now - right.peek() > 1000) right.poll();
    }

    static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        countClicks();
        if (mc.gui.screen() instanceof MenuScreen) return;
        for (Module m : SmoothClient.config.modules.values()) {
            if (m.enabled) drawModule(g, m, false);
        }
    }

    /** Draws one module and returns its on-screen bounds as {x, y, width, height}. */
    static int[] drawModule(GuiGraphicsExtractor g, Module m, boolean editing) {
        int x = (int) (m.x * g.guiWidth());
        int y = (int) (m.y * g.guiHeight());
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(m.scale, m.scale);
        int[] size = content(g, m, editing);
        g.pose().popMatrix();
        return new int[]{x, y, (int) (size[0] * m.scale), (int) (size[1] * m.scale)};
    }

    private static int[] content(GuiGraphicsExtractor g, Module m, boolean editing) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        switch (m.name) {
            case "FPS":
                return lines(g, m, List.of(mc.getFps() + " FPS"));
            case "Ping": {
                var info = mc.getConnection() == null || p == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
                return lines(g, m, List.of("Ping: " + (info == null ? 0 : info.getLatency()) + "ms"));
            }
            case "CPS":
                return lines(g, m, List.of(left.size() + " | " + right.size() + " CPS"));
            case "Toggle Sprint":
                return lines(g, m, List.of("[Sprinting: Toggled]"));
            case "Keystrokes": {
                var o = mc.options;
                key(g, m, "W", 22, 0, 20, o.keyUp.isDown());
                key(g, m, "A", 0, 22, 20, o.keyLeft.isDown());
                key(g, m, "S", 22, 22, 20, o.keyDown.isDown());
                key(g, m, "D", 44, 22, 20, o.keyRight.isDown());
                key(g, m, "LMB", 0, 44, 31, o.keyAttack.isDown());
                key(g, m, "RMB", 33, 44, 31, o.keyUse.isDown());
                key(g, m, "SPACE", 0, 66, 64, o.keyJump.isDown());
                return new int[]{64, 86};
            }
            case "Armor": {
                if (p == null) break;
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                        EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
                int row = 0;
                for (EquipmentSlot slot : slots) {
                    ItemStack s = p.getItemBySlot(slot);
                    if (s.isEmpty()) continue;
                    g.item(s, 0, row * 18);
                    if (s.isDamageableItem()) {
                        int leftOver = s.getMaxDamage() - s.getDamageValue();
                        int color = leftOver * 4 < s.getMaxDamage() ? 0xFFFF5555 : accent();
                        g.text(mc.font, String.valueOf(leftOver), 20, row * 18 + 5, color, true);
                    }
                    row++;
                }
                if (row == 0 && editing) return lines(g, m, List.of("Armor"));
                return new int[]{48, row * 18};
            }
            case "Potions": {
                List<String> out = new ArrayList<>();
                if (p != null) {
                    for (MobEffectInstance e : p.getActiveEffects()) {
                        int sec = e.getDuration() / 20;
                        String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                        out.add(e.getEffect().value().getDisplayName().getString()
                                + " " + (e.getAmplifier() + 1) + "  " + time);
                    }
                }
                if (out.isEmpty() && editing) out.add("Potions");
                return lines(g, m, out);
            }
            case "Resources": {
                if (p == null) break;
                Item[] items = {Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.OBSIDIAN, Items.RESPAWN_ANCHOR,
                        Items.GLOWSTONE, Items.WIND_CHARGE, Items.GOLDEN_APPLE, Items.EXPERIENCE_BOTTLE};
                int row = 0;
                var inv = p.getInventory();
                for (Item item : items) {
                    int count = 0;
                    for (int i = 0; i < inv.getContainerSize(); i++) {
                        ItemStack s = inv.getItem(i);
                        if (s.is(item)) count += s.getCount();
                    }
                    if (count == 0) continue;
                    g.item(new ItemStack(item), 0, row * 18);
                    g.text(mc.font, "x" + count, 20, row * 18 + 5, accent(), true);
                    row++;
                }
                if (row == 0 && editing) return lines(g, m, List.of("Resources"));
                return new int[]{48, row * 18};
            }
        }
        switch (m.name) {
            case "Crosshair": {
                // drawn around the module position, so 0.5/0.5 is screen center
                g.fill(-5, 0, -2, 1, accent());
                g.fill(3, 0, 6, 1, accent());
                g.fill(0, -5, 1, -2, accent());
                g.fill(0, 3, 1, 6, accent());
                return new int[]{6, 6};
            }
            case "Attack Cooldown": {
                float charge = p == null ? 1f : p.getAttackStrengthScale(0f);
                if (charge >= 1f && !editing) break;
                g.fill(0, 0, 32, 3, 0x90000000);
                g.fill(0, 0, (int) (32 * charge), 3, accent());
                return new int[]{32, 3};
            }
            case "Target HUD": {
                if (!Combat.recent()) return editing ? lines(g, m, List.of("Target HUD")) : new int[]{0, 0};
                var t = Combat.target;
                float health = Math.max(0f, t.getHealth());
                if (m.background) box(g, 0, 0, 110, 28, SmoothClient.config.opacity << 24);
                g.text(mc.font, t.getName().getString(), 5, 4, 0xFFFFFFFF, true);
                g.text(mc.font, String.format("%.1f HP", health), 5, 15, accent(), true);
                g.fill(50, 18, 105, 21, 0x90000000);
                g.fill(50, 18, 50 + (int) (55 * Math.min(1f, health / t.getMaxHealth())), 21, accent());
                return new int[]{110, 28};
            }
            case "Combo and Reach": {
                if (!Combat.recent()) return editing ? lines(g, m, List.of("Combo and Reach")) : new int[]{0, 0};
                return lines(g, m, List.of(Combat.combo + " hits  " + String.format("%.2f blocks", Combat.reach)));
            }
            case "Fall Distance": {
                double fall = p == null ? 0 : p.fallDistance;
                if (fall < 1.5 && !editing) break;
                return lines(g, m, List.of(String.format("Fall: %.1f", fall)));
            }
        }
        return new int[]{0, 0};
    }

    private static int[] lines(GuiGraphicsExtractor g, Module m, List<String> text) {
        if (text.isEmpty()) return new int[]{0, 0};
        var font = Minecraft.getInstance().font;
        int w = 0;
        for (String s : text) w = Math.max(w, font.width(s));
        w += 10;
        int h = text.size() * 11 + 6;
        if (m.background) box(g, 0, 0, w, h, SmoothClient.config.opacity << 24);
        for (int i = 0; i < text.size(); i++) g.text(font, text.get(i), 5, 4 + i * 11, accent(), true);
        return new int[]{w, h};
    }

    private static void key(GuiGraphicsExtractor g, Module m, String label, int x, int y, int w, boolean down) {
        var font = Minecraft.getInstance().font;
        if (down) box(g, x, y, w, 20, accent());
        else if (m.background) box(g, x, y, w, 20, SmoothClient.config.opacity << 24);
        g.text(font, label, x + (w - font.width(label)) / 2, y + 6, down ? 0xFF000000 : 0xFFFFFFFF, false);
    }
}
