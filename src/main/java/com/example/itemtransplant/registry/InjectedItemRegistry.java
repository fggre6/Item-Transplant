package com.example.itemtransplant.registry;

import com.example.itemtransplant.ItemTransplantMod;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers injected high-version items into BuiltInRegistries.ITEM equivalent
 * (net.minecraft.core.Registry.ITEM in 1.16.5) at the freeze-equivalent boundary.
 *
 * Why: project_constraints #3 - item registration must go into the main item
 * registry only. In 1.16.5 there is no BuiltInRegistries.freeze(); the closest
 * boundary is the tail of Items.<clinit>, where all vanilla items are present.
 */
public final class InjectedItemRegistry {
    /** high id -> registered Item (client object) */
    private static final Map<String, Item> BY_HIGH_ID = new HashMap<>();
    /** injected id -> registered Item */
    private static final Map<String, Item> BY_INJECTED_ID = new LinkedHashMap<>();
    /** raw network id (e.g. minecraft:poplar_sapling) -> injected id (itemtransplant:...) */
    private static final Map<String, String> ID_REDIRECT = new HashMap<>();
    /** injected id -> high-version id (reverse lookup for C2S reporting) */
    private static final Map<String, String> HIGH_ID_BY_INJECTED = new HashMap<>();
    private static boolean initialized = false;

    private InjectedItemRegistry() {
    }

    /** Called once from the Items.<clinit> tail Mixin. */
    public static void bootstrap(String targetVersion) {
        if (targetVersion == null || targetVersion.trim().isEmpty()) {
            ItemTransplantMod.LOGGER.error("[ItemTransplant] bootstrap called with empty targetVersion; aborting");
            return;
        }
        if (initialized) {
            return;
        }
        initialized = true;

        ItemMappingData data = MappingLoader.load(targetVersion);
        if (data == null) {
            ItemTransplantMod.LOGGER.error("[ItemTransplant] no mapping for '{}'; no items injected", targetVersion);
            return;
        }

        int ok = 0;
        for (ItemMappingData.Entry entry : data.items) {
            if (entry == null || entry.highId == null || entry.injectedId == null) {
                ItemTransplantMod.LOGGER.warn("[ItemTransplant] skipping malformed mapping entry");
                continue;
            }
            try {
                Item item = createItem(entry);
                ResourceLocation id = new ResourceLocation(entry.injectedId);
                Registry.register(Registry.ITEM, id, item);
                BY_HIGH_ID.put(entry.highId, item);
                BY_INJECTED_ID.put(entry.injectedId, item);
                ID_REDIRECT.put(entry.highId, entry.injectedId);
                HIGH_ID_BY_INJECTED.put(entry.injectedId, entry.highId);
                ok++;
            } catch (Exception e) {
                ItemTransplantMod.LOGGER.warn("[ItemTransplant] failed to inject " + entry.injectedId
                        + "; falling back to " + entry.fallback, e);
            }
        }
        ItemTransplantMod.LOGGER.info("[ItemTransplant] injected {}/{} items for version {}",
                ok, data.items.size(), targetVersion);
    }

    private static Item createItem(ItemMappingData.Entry entry) {
        Item.Properties props = new Item.Properties().tab(CreativeModeTab.TAB_MISC);
        ItemMappingData.Properties p = entry.properties;
        if (p != null) {
            if (p.maxStackSize > 0) {
                props.stacksTo(p.maxStackSize);
            }
            if (p.maxDamage > 0) {
                props.durability(p.maxDamage);
            }
            // Use cooldown / destroy speed / attack damage are recorded in the
            // mapping and consumed by behavior prediction in M4. M1 keeps the
            // client item identity + stack/durability only.
        }
        return new Item(props);
    }

    public static Item getByHighId(String highId) {
        return BY_HIGH_ID.get(highId);
    }

    public static Item getByInjectedId(String injectedId) {
        return BY_INJECTED_ID.get(injectedId);
    }

    /**
     * Resolve an item from a raw network id.
     *
     * Why: B3 - given a high-version id present in the NBT, redirect to our
     * injected item; if the raw id is already an injected id, resolve directly.
     * Returns null when unmapped (caller falls back).
     */
    public static Item resolveNetworkItem(String rawId) {
        if (rawId == null) {
            return null;
        }
        // Direct hit on an injected id (e.g. itemtransplant:poplar_sapling).
        Item direct = BY_INJECTED_ID.get(rawId);
        if (direct != null) {
            return direct;
        }
        // High-version vanilla id (e.g. minecraft:poplar_sapling).
        String injectedId = ID_REDIRECT.get(rawId);
        if (injectedId != null) {
            return BY_INJECTED_ID.get(injectedId);
        }
        return null;
    }

    /** True if the given client Item is one of our injected items. */
    public static boolean isInjected(Item item) {
        if (item == null) {
            return false;
        }
        ResourceLocation id = Registry.ITEM.getKey(item);
        return id != null && BY_INJECTED_ID.containsKey(id.toString());
    }

    /** High-version id (e.g. minecraft:poplar_sapling) for an injected item, or null. */
    public static String highIdFor(Item item) {
        if (item == null) {
            return null;
        }
        ResourceLocation id = Registry.ITEM.getKey(item);
        return id == null ? null : HIGH_ID_BY_INJECTED.get(id.toString());
    }

    public static boolean isInitialized() {
        return initialized;
    }
}
