package com.example.itemtransplant.mixin;

import com.example.itemtransplant.behavior.BehaviorProfile;
import com.example.itemtransplant.behavior.BehaviorRegistry;
import com.example.itemtransplant.behavior.LocalInteractionState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * M4 - render-pipeline hook for injected items.
 *
 * NOTE (version deviation): 1.16.5 has no ItemRenderer/HeldItemRenderer; the
 * correct class is net.minecraft.client.renderer.ItemInHandRenderer (verified
 * from official mappings). We hook renderArmWithItem HEAD.
 *
 * M4 scope is intentionally conservative: we read the predicted interaction
 * state and apply a lightweight pose intent flag. Full pose geometry (e.g. a
 * 1.21 swing curve) is deferred to M5 - altering PoseStack numbers now risks
 * visual regressions and adds no C2S semantics.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    // Verified signature from official 1.16.5 mappings:
    // renderArmWithItem(AbstractClientPlayer, float, float, InteractionHand, float,
    //                   ItemStack, float, PoseStack, MultiBufferSource, int)
    // Note the float between InteractionHand and ItemStack - omitting it scanned 0 targets.
    @Inject(method = "renderArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), remap = true)
    private void itemtransplant$onRenderArm(AbstractClientPlayer player, float f1, float f2,
                                            InteractionHand hand, float f3, ItemStack stack, float f4,
                                            PoseStack poseStack, MultiBufferSource buffers,
                                            int light, CallbackInfo ci) {
        BehaviorProfile profile = BehaviorRegistry.get(stack);
        if (profile == null) {
            return; // not an injected item
        }
        // Apply lightweight pose intent based on predicted state.
        // (Geometry changes deliberately deferred to a later milestone.)
        if (LocalInteractionState.isCharging() && profile.chargeable) {
            poseStack.translate(0.0D, 0.02D, 0.0D);
        }
    }
}
