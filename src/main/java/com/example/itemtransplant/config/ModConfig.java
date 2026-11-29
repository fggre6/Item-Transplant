package com.example.itemtransplant.config;

import com.example.itemtransplant.ItemTransplantMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Reads config/itemtransplant.json from the game directory.
 *
 * Why: the user decides the target server version before launching (or via an
 * in-game panel that rewrites this same file then restarts). The registry
 * injection point reads get().targetVersion at the freeze-equivalent boundary.
 */
public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = Paths.get("config", "itemtransplant.json");
    private static Config current = new Config();

    private ModConfig() {
    }

    public static Config get() {
        return current;
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            writeDefault();
            return;
        }
        try {
            String json = new String(Files.readAllBytes(CONFIG_PATH), StandardCharsets.UTF_8);
            Config parsed = GSON.fromJson(json, Config.class);
            if (parsed == null || parsed.targetVersion == null || parsed.targetVersion.trim().isEmpty()) {
                throw new IllegalArgumentException("targetVersion is missing");
            }
            current = parsed;
            ItemTransplantMod.LOGGER.info("[ItemTransplant] loaded config: targetVersion={}", current.targetVersion);
        } catch (Exception e) {
            ItemTransplantMod.LOGGER.warn("[ItemTransplant] failed to read config, using default", e);
            current = new Config();
        }
    }

    /** Rewrites the config file (used by the future in-game panel). */
    public static void save(String targetVersion) {
        Config cfg = new Config();
        cfg.targetVersion = targetVersion;
        current = cfg;
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.write(CONFIG_PATH, GSON.toJson(cfg).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            ItemTransplantMod.LOGGER.warn("[ItemTransplant] failed to save config", e);
        }
    }

    private static void writeDefault() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.write(CONFIG_PATH, GSON.toJson(new Config()).getBytes(StandardCharsets.UTF_8));
            ItemTransplantMod.LOGGER.info("[ItemTransplant] wrote default config to {}", CONFIG_PATH);
        } catch (IOException e) {
            ItemTransplantMod.LOGGER.warn("[ItemTransplant] failed to write default config", e);
        }
    }

    public static final class Config {
        /** Target server version. Supported values: "1.21.1", "26.3". */
        public String targetVersion = "26.3";
    }
}
