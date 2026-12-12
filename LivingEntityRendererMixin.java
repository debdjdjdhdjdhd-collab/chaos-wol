package com.chaos.wolf.mixin;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.WolfEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    // Angry/attacking wolf = insaan jaise seedha khada + thrashing (hilta hua)
    @Inject(method = "setupTransforms", at = @At("TAIL"))
    private void chaoswolf$standUp(LivingEntityRenderState state, MatrixStack matrices, float bodyYaw, float baseHeight, CallbackInfo ci) {
        if (state instanceof WolfEntityRenderState wolf && wolf.angerTime && !wolf.baby) {
            float sway = (float) Math.sin(state.age * 1.1f) * 14f;
            // pivot = wolf ke peeche (hind legs), wahan se body upar uthti hai
            matrices.translate(0.0, 0.15, 0.35);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(78f + sway));
            matrices.translate(0.0, -0.15, -0.35);
        }
    }
}
