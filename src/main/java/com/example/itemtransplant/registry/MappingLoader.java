package com.example.itemtransplant.registry;

import com.example.itemtransplant.ItemTransplantMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Loads mappings/<version>.json from the mod JAR.
 *
 * Why: A1 - mappings are generated from Misode/mcmeta item registries and
 * shipped inside the JAR, so no external resource pack is required
 * (project_constraints #5).
 */
public final class MappingLoader {
    private static final Gson GSON = new GsonBuilder().create();

    private MappingLoader() {
    }

    public static ItemMappingData load(String version) {
        String path = "/data/itemtransplant/mappings/" + version + ".json";
        InputStream in = MappingLoader.class.getResourceAsStream(path);
        if (in == null) {
            ItemTransplantMod.LOGGER.warn("[ItemTransplant] mapping not found: {}", path);
            return null;
        }
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            ItemMappingData data = GSON.fromJson(reader, ItemMappingData.class);
            if (data == null || data.items == null) {
                ItemTransplantMod.LOGGER.warn("[ItemTransplant] mapping is invalid: {}", path);
                return null;
            }
            return data;
        } catch (Exception e) {
            ItemTransplantMod.LOGGER.warn("[ItemTransplant] failed to parse mapping: " + path, e);
            return null;
        }
    }
}
