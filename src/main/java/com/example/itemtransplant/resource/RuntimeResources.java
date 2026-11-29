package com.example.itemtransplant.resource;

import com.example.itemtransplant.ItemTransplantMod;
import com.example.itemtransplant.config.ModConfig;
import com.example.itemtransplant.registry.ItemMappingData;
import com.example.itemtransplant.registry.MappingLoader;
import net.devtech.arrp.api.RRPCallback;
import net.devtech.arrp.api.RuntimeResourcePack;
import net.minecraft.resources.ResourceLocation;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;

/**
 * B4 - injects item models/textures at runtime via BRRP. No external resource
 * pack is required (project_constraints #5).
 *
 * Why BRRP: it registers a generated pack into the resource manager BEFORE
 * vanilla loads, which is exactly the required injection window. Textures are
 * generated in code (paper-coloured placeholder for M3) so no high-version
 * texture extraction is needed yet; real textures can replace these later.
 */
public final class RuntimeResources {
    public static final RuntimeResourcePack PACK = RuntimeResourcePack.create(ItemTransplantMod.MOD_ID + ":runtime");

    private static boolean registered = false;

    private RuntimeResources() {
    }

    /** Registers the pack callback. Safe to call multiple times. */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        RRPCallback.BEFORE_VANILLA.register(packs -> packs.add(PACK));
        ItemTransplantMod.LOGGER.info("[ItemTransplant] BRRP resource pack registered");
    }

    /** Writes models/textures for the selected version into the pack. */
    public static void populate() {
        String version = ModConfig.get().targetVersion;
        if (version == null || version.trim().isEmpty()) {
            ItemTransplantMod.LOGGER.error("[ItemTransplant] cannot populate resources: targetVersion is empty");
            return;
        }
        ItemMappingData data = MappingLoader.load(version);
        if (data == null) {
            ItemTransplantMod.LOGGER.error("[ItemTransplant] cannot populate resources: no mapping for {}", version);
            return;
        }

        int models = 0;
        for (ItemMappingData.Entry entry : data.items) {
            if (entry == null || entry.injectedId == null) {
                continue;
            }
            // injectedId is "itemtransplant:<path>". Extract <path>.
            String path = entry.injectedId.indexOf(':') >= 0
                    ? entry.injectedId.substring(entry.injectedId.indexOf(':') + 1)
                    : entry.injectedId;
            try {
                writeModel(path);
                writeTexture(path);
                models++;
            } catch (Exception e) {
                ItemTransplantMod.LOGGER.warn("[ItemTransplant] failed to write resources for " + path, e);
            }
        }
        ItemTransplantMod.LOGGER.info("[ItemTransplant] generated {} model/texture pairs for version {}",
                models, version);
    }

    /** Flat generated item model: parent=item/generated, layer0=own texture. */
    private static void writeModel(String path) {
        String json = "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\""
                + ItemTransplantMod.MOD_ID + ":item/" + path + "\"}}";
        ResourceLocation modelId = new ResourceLocation(
                ItemTransplantMod.MOD_ID, "models/item/" + path + ".json");
        PACK.addAsset(modelId, json.getBytes(StandardCharsets.UTF_8));
    }

    /** Paper-coloured 16x16 placeholder texture (M3), replaced in a later milestone. */
    private static void writeTexture(String path) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        // 1.16.5 paper-like off-white: RGB(216, 209, 182), fully opaque.
        int argb = 0xFFD8D1B6;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, y, argb);
            }
        }
        ResourceLocation texId = new ResourceLocation(
                ItemTransplantMod.MOD_ID, "textures/item/" + path + ".png");
        PACK.addTexture(texId, img);
    }
}
