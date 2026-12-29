package com.smoothclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class SmoothClient implements ClientModInitializer {
    public static Config config;
    private boolean wasSprinting;
    private Integer normalFov;
    private Double normalTilt;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        Combat.register();
        KeyMapping zoom = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.smoothclient.zoom", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_C, KeyMapping.Category.MISC));

        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.smoothclient.menu", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_RSHIFT, KeyMapping.Category.MISC));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("smoothclient", "hud"),
                (g, delta) -> Hud.draw(g));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) mc.gui.setScreen(new MenuScreen());

            boolean sprint = config.modules.get("Toggle Sprint").enabled && mc.player != null;
            if (sprint) mc.options.keySprint.setDown(true);
            else if (wasSprinting) mc.options.keySprint.setDown(false);
            wasSprinting = sprint;

            // Zoom: lowest field of view the game allows while C is held
            if (zoom.isDown() && normalFov == null) {
                normalFov = mc.options.fov().get();
                mc.options.fov().set(30);
            } else if (!zoom.isDown() && normalFov != null) {
                mc.options.fov().set(normalFov);
                normalFov = null;
            }

            // Uses the game's own damage tilt setting, and restores it when turned off
            boolean noTilt = config.modules.get("No Hurt Tilt").enabled;
            if (noTilt && normalTilt == null) {
                normalTilt = mc.options.damageTiltStrength().get();
                mc.options.damageTiltStrength().set(0.0);
            } else if (!noTilt && normalTilt != null) {
                mc.options.damageTiltStrength().set(normalTilt);
                normalTilt = null;
            }
        });
    }
}
