package com.example.itemtransplant.mixin;

import com.example.itemtransplant.ItemTransplantMod;
import com.example.itemtransplant.registry.InjectedItemRegistry;
import net.minecraft.server.Bootstrap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.itemtransplant.config.ModConfig;

/**
 * Injects high-version items at the registry freeze-equivalent boundary.
 *
 * WHY THIS TARGET (important deviation from the brief):
 * - The brief names BuiltInRegistries.freeze() / SimpleRegistry.frozen, which
 *   are 1.17+ classes. Verified against Mojang's official 1.16.5 mappings:
 *   neither BuiltInRegistries nor freeze()/frozen exists in 1.16.5. The 1.16.5
 *   item registry is net.minecraft.core.Registry.ITEM (a DefaultedRegistry),
 *   and MappedRegistry has no frozen field or freeze() method.
 * - The reliable post-registration boundary in 1.16.5 is
 *   net.minecraft.server.Bootstrap.bootStrap() TAIL, which runs once after
 *   all built-in registries (including Items) are populated.
 *
 * Why TAIL: project_constraints #2 - injection must happen at or before the
 * freeze boundary; @Inject (not @Overwrite) preserves compatibility with
 * other mods, per the A3 correction.
 */
@Mixin(Bootstrap.class)
public abstract class RegistryBootstrapMixin {
    @Inject(method = "bootStrap", at = @At("TAIL"), remap = true)
    private static void onBootstrapTail(CallbackInfo ci) {
        // Defensive guard (user requirement #3): guarantee the config is loaded,
        // and abort injection cleanly with an ERROR log if it is still invalid.
        // Why: an uncaught exception here would crash the client during bootstrap.
        try {
            if (ModConfig.get() == null || ModConfig.get().targetVersion == null
                    || ModConfig.get().targetVersion.trim().isEmpty()) {
                ItemTransplantMod.LOGGER.error(
                        "[ItemTransplant] targetVersion is not loaded at bootstrap; aborting injection (no items added).");
                return;
            }
            String version = ModConfig.get().targetVersion.trim();
            ItemTransplantMod.LOGGER.info("[ItemTransplant] bootstrap injection starting for version {}", version);
            InjectedItemRegistry.bootstrap(version);
        } catch (Throwable t) {
            // Last-resort guard: never let injection crash the game.
            ItemTransplantMod.LOGGER.error("[ItemTransplant] unexpected error during bootstrap injection; "
                    + "aborting safely", t);
        }
    }
}
