package com.cursedeyes.mixin;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.render.PostEffectController;
import com.cursedeyes.state.VisionStateManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Shadow
	@Final
	private GameRenderState gameRenderState;

	@Inject(method = "extract", at = @At("TAIL"))
	private void cursedEyes$appendPostEffects(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
		if (!this.gameRenderState.shouldRenderLevel || !VisionStateManager.isOpenEyes()) {
			return;
		}
		for (Identifier id : PostEffectController.getActivePostEffects()) {
			if (!this.gameRenderState.requestedPostEffects.contains(id)) {
				this.gameRenderState.requestedPostEffects.add(id);
			}
		}
	}

	@Inject(method = "bobView", at = @At("TAIL"))
	private void cursedEyes$applyTremor(CameraRenderState cameraRenderState, PoseStack poseStack, CallbackInfo ci) {
		if (!VisionStateManager.isOpenEyes()) {
			return;
		}
		CursedEyesConfig cfg = ConfigManager.get();
		if (!cfg.tremorEnabled || cfg.reduceMotion || cfg.tremorIntensity <= 0.005f) {
			return;
		}
		double t = System.currentTimeMillis() * 0.001;
		float amp = cfg.tremorIntensity * 0.55f;
		float roll = (float) (Math.sin(t * 9.5) * 0.6 + Math.sin(t * 17.3) * 0.4) * amp;
		float pitch = (float) (Math.cos(t * 11.1) * 0.5 + Math.sin(t * 21.7) * 0.3) * amp * 0.7f;
		poseStack.rotateDegrees(Axis.ZP, roll);
		poseStack.rotateDegrees(Axis.XP, pitch);
	}
}
