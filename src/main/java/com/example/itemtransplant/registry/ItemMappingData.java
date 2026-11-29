package com.example.itemtransplant.registry;

import java.util.List;
import java.util.Map;

/**
 * Data model for mappings/<version>.json.
 *
 * Why: A1 - ItemMappingSpec fields (high id, injected id, fallback, model,
 * texture, behavior). M1 implements identity + basic properties; model/texture
 * and full behavior land in M3/M4.
 */
public final class ItemMappingData {
    public String version;
    public List<Entry> items;

    public static final class Entry {
        /** High-version item id, e.g. "minecraft:poplar_sapling". */
        public String highId;
        /** Injected client id, e.g. "itemtransplant:poplar_sapling". */
        public String injectedId;
        /** Vanilla fallback if this item cannot be resolved. */
        public String fallback;
        /** Basic properties (M1 scope). */
        public Properties properties;
        /** Runtime resource paths (M3 scope, declared here for schema stability). */
        public Resources resources;
    }

    public static final class Properties {
        public int maxStackSize = 64;
        public int maxDamage = 0;
        /** Use cooldown in ticks. */
        public int useDuration = 0;
        public float destroySpeed = 1.0F;
        public float attackDamage = 1.0F;
    }

    public static final class Resources {
        public String model;
        public String texture;
    }

    /** Kept for forward compatibility with component backport (M5). */
    public Map<String, Object> components;
}
