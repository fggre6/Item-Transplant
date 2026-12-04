package com.example.itemtransplant.mixin;

import com.example.itemtransplant.ItemTransplantMod;
import com.example.itemtransplant.registry.InjectedItemRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * B3 - rewrites high-version item ids at the deserialization boundary.
 *
 * WHY THIS POINT (user decision #1):
 * - Whatever external protocol bridge is in use must first deliver a packet in
 *   1.16.5-readable shape; we do NOT touch Netty ByteBuf (hand-rolling bytes in
 *   1.16.5's serializer is error-prone / misalignment).
 * - In 1.16.5, FriendlyByteBuf.readItem() builds an ItemStack from a CompoundTag
 *   via ItemStack.of(tag) -> new ItemStack(tag), whose constructor resolves the
 *   item with DefaultedRegistry.get(new ResourceLocation(tag.getString("id"))).
 * - @Redirect on that DefaultedRegistry.get call replaces the resolved Item
 *   with our injected one, before the object is handed to game logic.
 *
 * NOTE: no client-side translator is required for THIS mod to decode injected
 * item ids - the redirect works on the already-deserialized NBT. A bridge is
 * only needed to negotiate the connection to a newer-version server itself.
 *
 * Why @Redirect (not @Overwrite): preserves compatibility with other mods.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackNbtMixin {
    @Redirect(
            method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At(
                    value = "INVOKE",
                    // Verified from 1.16.5 bytecode: Registry.ITEM is a DefaultedRegistry,
                    // and the INVOKEVIRTUAL owner is net.minecraft.core.DefaultedRegistry,
                    // NOT the Registry interface. Using the interface owner scanned 0 targets.
                    target = "Lnet/minecraft/core/DefaultedRegistry;get(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/Object;"
            ),
            remap = true
    )
    private Object itemtransplant$resolveItem(net.minecraft.core.DefaultedRegistry<Object> registry, ResourceLocation id) {
        // Try our injected-item table first.
        Item injected = InjectedItemRegistry.resolveNetworkItem(String.valueOf(id));
        if (injected != null) {
            ItemTransplantMod.LOGGER.debug("[ItemTransplant] remapped network id {}", id);
            return injected;
        }
        // Not ours: fall back to the vanilla lookup (safe path).
        Object original = registry.get(id);
        if (original == null) {
            ItemTransplantMod.LOGGER.warn("[ItemTransplant] unmapped item id {} (NoSuchItem fallback)", id);
        }
        return original;
    }
}
