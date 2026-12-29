package com.smoothclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("smoothclient.json");

    public int accent = 0;
    public int opacity = 144;
    public Map<String, Module> modules = new LinkedHashMap<>();

    static Config load() {
        Config c = null;
        try {
            if (Files.exists(FILE)) c = GSON.fromJson(Files.readString(FILE), Config.class);
        } catch (Exception e) {
            System.err.println("[Smooth Client] Could not read settings: " + e);
        }
        if (c == null) c = new Config();
        c.add("FPS", 0.01f, 0.02f);
        c.add("Ping", 0.01f, 0.08f);
        c.add("CPS", 0.01f, 0.14f);
        c.add("Keystrokes", 0.01f, 0.22f);
        c.add("Armor", 0.01f, 0.55f);
        c.add("Potions", 0.80f, 0.02f);
        c.add("Resources", 0.80f, 0.55f);
        c.add("Toggle Sprint", 0.01f, 0.92f);
        c.add("Crosshair", 0.5f, 0.5f);
        c.add("Attack Cooldown", 0.48f, 0.55f);
        c.add("Target HUD", 0.56f, 0.56f);
        c.add("Combo and Reach", 0.01f, 0.86f);
        c.add("Fall Distance", 0.46f, 0.62f);
        c.add("No Hurt Tilt", 0.90f, 0.95f);
        return c;
    }

    private void add(String name, float x, float y) {
        modules.putIfAbsent(name, new Module(name, x, y));
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("[Smooth Client] Could not save settings: " + e);
        }
    }
}
