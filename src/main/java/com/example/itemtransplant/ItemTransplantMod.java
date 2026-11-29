package com.example.itemtransplant;

import com.example.itemtransplant.behavior.BehaviorRegistry;
import com.example.itemtransplant.config.ModConfig;
import com.example.itemtransplant.resource.RuntimeResources;
import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Client-only entrypoint.
 *
 * Why: project_constraints #6 - the mod must be client-side only, so we use
 * ClientModInitializer (never ModInitializer) and never touch server classes.
 */
public final class ItemTransplantMod implements ClientModInitializer {
    public static final String MOD_ID = "itemtransplant";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        // Load the user-selected target version (e.g. "1.21.1" or "26.3") early.
        // Why: A1/A4 - the registry injection at the Items.<clinit> boundary needs
        // the target version before the item registry finishes populating.
        ModConfig.load();
        LOGGER.info("[ItemTransplant] client init complete; target server version = {}",
                ModConfig.get().targetVersion);

        // B4: register the BRRP pack before the resource manager loads, then
        // populate models/textures for the selected version.
        // Why: project_constraints #5 - runtime injection, no external pack.
        RuntimeResources.register();
        RuntimeResources.populate();

        // M4: load high-version behavior profiles for local interaction prediction.
        BehaviorRegistry.initialize(ModConfig.get().targetVersion);
    }
}
