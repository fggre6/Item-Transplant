package com.example.itemtransplant.mixin;

import com.example.itemtransplant.behavior.BehaviorProfile;
import com.example.itemtransplant.behavior.BehaviorRegistry;
import com.example.itemtransplant.behavior.LocalInteractionState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * M4 - local behavior prediction for injected items.
 *
 * Why @Inject HEAD (cancellable) and NOT @Overwrite: user A3 correction -
 * @Overwrite breaks other mods. We do NOT call ci.cancel() in M4: the vanilla
 * method still runs and still generates the native C2S packets, which keeps
 * semantics aligned with the server and minimises anti-cheat risk. We only
 * record high-version interaction intent into LocalInteractionState, which the
 * render mixin consumes.
 */
@Mixin(Item.class)
public abstract class ItemBehaviorMixin {
    @Inject(method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
            at = @At("HEAD"), cancellable = true, remap = true)
    private void itemtransplant$onUse(Level level, Player player, InteractionHand hand,
                                      CallbackInfoReturnable<?> cir) {
        ItemStack stack = player.getItemInHand(hand);
        BehaviorProfile profile = BehaviorRegistry.get(stack);
        if (profile == null) {
            return; // not an injected item
        }
        LocalInteractionState.onUse(profile, hand);
        // Note: intentionally no cir.cancel() in M4 - vanilla still produces C2S.
    }

    @Inject(method = "inventoryTick(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;IZ)V",
            at = @At("HEAD"), cancellable = true, remap = true)
    private void itemtransplant$onInventoryTick(ItemStack stack, Level level, Entity entity,
                                                int slot, boolean selected, CallbackInfo ci) {
        BehaviorProfile profile = BehaviorRegistry.get(stack);
        if (profile == null) {
            return;
        }
        LocalInteractionState.onInventoryTick(profile, stack, selected);
    }
}
