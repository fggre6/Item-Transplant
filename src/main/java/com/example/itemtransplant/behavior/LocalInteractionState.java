package com.example.itemtransplant.behavior;

import com.example.itemtransplant.ItemTransplantMod;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Client-side only state produced by ItemBehaviorMixin and consumed by the
 * render mixin. Pure logic (no Mixin annotations) so it is independent of
 * compilation verification of Mixin targets.
 *
 * Why: modified constraint #6 - reproduce high-version interaction state
 * (swing/charge/eat) on the client while leaving C2S packet generation to the
 * vanilla path, keeping anti-cheat risk low.
 */
public final class LocalInteractionState {
    private static boolean swinging;
    private static boolean charging;
    private static boolean eating;
    private static int cooldownTicks;
    private static long lastUseNanos;

    private LocalInteractionState() {
    }

    public static void onUse(BehaviorProfile profile, InteractionHand hand) {
        swinging = profile.swinging;
        charging = profile.chargeable;
        eating = profile.eating;
        cooldownTicks = profile.useDuration;
        lastUseNanos = System.nanoTime();
        ItemTransplantMod.LOGGER.debug("[ItemTransplant] local use prediction: swing={} charge={} eat={} cd={}",
                swinging, charging, eating, cooldownTicks);
    }

    public static void onInventoryTick(BehaviorProfile profile, ItemStack stack, boolean selected) {
        if (cooldownTicks > 0 && selected) {
            cooldownTicks--;
        }
    }

    public static boolean isSwinging() { return swinging; }
    public static boolean isCharging() { return charging; }
    public static boolean isEating() { return eating; }
    public static int getCooldownTicks() { return cooldownTicks; }
    public static long getLastUseNanos() { return lastUseNanos; }
}
