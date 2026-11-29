package com.example.itemtransplant.behavior;

import com.example.itemtransplant.ItemTransplantMod;
import com.example.itemtransplant.registry.ItemMappingData;
import com.example.itemtransplant.registry.MappingLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps injected client Items to their high-version BehaviorProfile.
 *
 * Why: M4 behavior prediction - the mixin side asks this registry what local
 * behavior to reproduce for a stack. Pure logic + mapping data; independent of
 * any Mixin target, so it survives CI target mismatches without rewrites.
 */
public final class BehaviorRegistry {
    /** injected item id -> profile */
    private static final Map<String, BehaviorProfile> PROFILES = new HashMap<>();
    /** fallback profiles by coarse family (id suffix) */
    private static final Map<String, BehaviorProfile> FAMILY = new HashMap<>();
    private static boolean initialized = false;

    private BehaviorRegistry() {
    }

    public static void initialize(String targetVersion) {
        if (initialized || targetVersion == null || targetVersion.trim().isEmpty()) {
            return;
        }
        initialized = true;
        ItemMappingData data = MappingLoader.load(targetVersion);
        if (data == null) {
            ItemTransplantMod.LOGGER.warn("[ItemTransplant] behavior registry: no mapping for {}", targetVersion);
            return;
        }
        for (ItemMappingData.Entry entry : data.items) {
            if (entry == null || entry.injectedId == null) {
                continue;
            }
            ItemMappingData.Properties p = entry.properties;
            BehaviorProfile.Builder b = BehaviorProfile.builder();
            if (p != null) {
                b.useDuration(p.useDuration)
                        .attackDamage(p.attackDamage)
                        .destroySpeed(p.destroySpeed);
            }
            String low = entry.injectedId.toLowerCase();
            b.eating(low.contains("apple") || low.contains("bread") || low.contains("beef")
                    || low.contains("stew") || low.contains("soup") || low.contains("berry"));
            b.swinging(low.endsWith("sword") || low.contains("mace") || low.contains("spear")
                    || low.endsWith("axe"));
            b.chargeable(low.contains("crossbow") || low.contains("charged"));
            PROFILES.put(entry.injectedId, b.build());
        }
        // Precompute family fallbacks.
        FAMILY.put("sword", BehaviorProfile.builder().attackDamage(5.0F).swinging(true).build());
        FAMILY.put("axe", BehaviorProfile.builder().attackDamage(5.0F).swinging(true).destroySpeed(2.0F).build());
        FAMILY.put("pickaxe", BehaviorProfile.builder().attackDamage(2.0F).destroySpeed(4.0F).build());
        FAMILY.put("food", BehaviorProfile.builder().useDuration(32).eating(true).build());
        ItemTransplantMod.LOGGER.info("[ItemTransplant] behavior profiles loaded: {}", PROFILES.size());
    }

    /** Resolve a profile for a stack; returns null when the item is not ours. */
    public static BehaviorProfile get(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        if (item == null) {
            return null;
        }
        String id = resolveId(item);
        if (id == null) {
            return null;
        }
        BehaviorProfile p = PROFILES.get(id);
        if (p != null) {
            return p;
        }
        // Family fallback by id suffix.
        String low = id.toLowerCase();
        for (Map.Entry<String, BehaviorProfile> e : FAMILY.entrySet()) {
            if (low.endsWith(e.getKey())) {
                return e.getValue();
            }
        }
        return BehaviorProfile.neutral();
    }

    /**
     * Resolve an injected item's ResourceLocation as a string. 1.16.5 has no
     * Item.getRegistryName(); Registry.ITEM.getKey(item) is the correct API.
     */
    private static String resolveId(Item item) {
        net.minecraft.resources.ResourceLocation rl = net.minecraft.core.Registry.ITEM.getKey(item);
        if (rl == null) {
            return null;
        }
        String s = rl.toString();
        return s.startsWith("itemtransplant:") ? s : null;
    }
}
