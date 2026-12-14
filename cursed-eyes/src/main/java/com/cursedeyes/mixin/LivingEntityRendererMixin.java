package com.cursedeyes.mixin;

import com.cursedeyes.state.VisionStateManager;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
	@Inject(method = "getModelTint", at = @At("HEAD"), cancellable = true)
	private void cursedEyes$applyCursedTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
		if (!VisionStateManager.isOpenEyes() || state == null) {
			return;
		}
		Integer tint = state.getData(EntityRendererMixin.CURSED_TINT_KEY);
		if (tint != null) {
			cir.setReturnValue(tint);
		}
	}
}
