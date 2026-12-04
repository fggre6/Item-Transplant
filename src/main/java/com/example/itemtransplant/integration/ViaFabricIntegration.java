package com.example.itemtransplant.integration;

import com.example.itemtransplant.ItemTransplantMod;
import com.example.itemtransplant.registry.InjectedItemRegistry;
import com.viaversion.viaversion.api.Via;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.minecraft.item.DataItem;
import com.viaversion.viaversion.api.minecraft.item.Item;
import com.viaversion.viaversion.api.platform.providers.ViaProviders;
import com.viaversion.viaversion.protocols.v1_8to1_9.provider.HandItemProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Registry;
import net.minecraft.world.item.ItemStack;

/**
 * M6 - ViaFabric integration via its PUBLIC entrypoint (no GPL source copied).
 *
 * Registered as entrypoint "viafabric:via_api_initialized" in fabric.mod.json,
 * which ViaFabric calls after Via.init()/manager.init() and all providers are
 * installed (verified from ViaFabric.java:93).
 *
 * Why: ViaFabric's own HandItemProvider maps every non-sword item to id 0
 * (air), which the high-version server's anti-cheat sees as inconsistent with
 * the client visibly holding an item. We wrap that provider so that when the
 * player holds one of OUR injected items, we report a real 1.16.5 numeric id
 * (Registry.ITEM.getId) with correct count/damage, keeping C2S item semantics
 * consistent. All other items delegate to the original provider.
 *
 * Design: compile-time dependency on ViaVersion API only (not bundled).
 * Runtime is supplied by the official ViaFabric mod. If anything fails, we
 * log a WARN and leave the original provider untouched - never crash.
 */
public final class ViaFabricIntegration implements Runnable {
    @Override
    public void run() {
        try {
            ViaProviders providers = Via.getManager().getProviders();
            HandItemProvider original = providers.get(HandItemProvider.class);
            if (original == null) {
                ItemTransplantMod.LOGGER.warn("[ItemTransplant] ViaFabric HandItemProvider not found; skipping C2S integration");
                return;
            }
            providers.use(HandItemProvider.class, new TransplantHandItemProvider(original));
            ItemTransplantMod.LOGGER.info("[ItemTransplant] ViaFabric HandItemProvider wrapped for C2S item reporting");
        } catch (Throwable t) {
            // ViaVersion classes may be absent if ViaFabric isn't installed.
            ItemTransplantMod.LOGGER.warn("[ItemTransplant] ViaFabric integration unavailable, using vanilla behavior", t);
        }
    }

    /** Wraps the original provider, overriding only our injected items. */
    private static final class TransplantHandItemProvider extends HandItemProvider {
        private final HandItemProvider delegate;

        TransplantHandItemProvider(HandItemProvider delegate) {
            this.delegate = delegate;
        }

        @Override
        public Item getHandItem(UserConnection info) {
            Item handled = fromInjectedItem();
            return handled != null ? handled : delegate.getHandItem(info);
        }

        /** Build a ViaVersion DataItem for a locally-held injected item (client side). */
        private Item fromInjectedItem() {
            try {
                if (!InjectedItemRegistry.isInitialized()) {
                    return null;
                }
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) {
                    return null;
                }
                ItemStack held = player.getMainHandItem();
                if (held == null || held.isEmpty()) {
                    return null;
                }
                net.minecraft.world.item.Item nativeItem = held.getItem();
                if (!InjectedItemRegistry.isInjected(nativeItem)) {
                    return null; // not ours -> let ViaFabric handle it
                }
                String highId = InjectedItemRegistry.highIdFor(nativeItem);
                if (highId == null) {
                    return null;
                }
                // A real 1.16.5 numeric id so ViaVersion's item rewriter has a
                // valid base item to translate, instead of the id-0 (air) that
                // ViaFabric returns for non-sword items.
                int numericId = Registry.ITEM.getId(nativeItem);
                byte count = (byte) Math.max(1, Math.min(127, held.getCount()));
                short damage = (short) held.getDamageValue();
                ItemTransplantMod.LOGGER.debug("[ItemTransplant] reporting injected item {} as 1.16.5 id {} (high={})",
                        highId, numericId, highId);
                return new DataItem(numericId, count, damage, null);
            } catch (Throwable t) {
                ItemTransplantMod.LOGGER.warn("[ItemTransplant] failed to build injected hand item", t);
                return null; // safe fallback to delegate
            }
        }
    }
}
