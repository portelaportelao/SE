package com.cursedeyes.mixin;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.state.VisionStateManager;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void cursedEyes$modifyFog(
		Camera camera,
		int renderDistance,
		DeltaTracker deltaTracker,
		float darkenWorldAmount,
		ClientLevel level,
		CallbackInfoReturnable<FogData> cir
	) {
		if (!VisionStateManager.isWorldEffectActive()) {
			return;
		}
		FogData data = cir.getReturnValue();
		if (data == null) {
			return;
		}

		CursedEyesConfig cfg = ConfigManager.get();
		if (VisionStateManager.isClosedEyes()) {
			float darkness = cfg.closedDarkness;
			if (darkness <= 0.04f) {
				return;
			}
			float endDist = Math.max(2.2f, (1.0f - darkness) * 28.0f + 2.4f);
			float startDist = Math.max(0.25f, endDist * 0.22f);
			data.environmentalStart = Math.min(data.environmentalStart, startDist);
			data.renderDistanceStart = Math.min(data.renderDistanceStart, startDist);
			data.environmentalEnd = Math.min(data.environmentalEnd, endDist);
			data.renderDistanceEnd = Math.min(data.renderDistanceEnd, endDist);
			data.skyEnd = Math.min(data.skyEnd, endDist);
			data.cloudEnd = Math.min(data.cloudEnd, endDist);
			if (data.color != null) {
				data.color = new Vector4f(
					lerp(data.color.x(), 0.01f, darkness),
					lerp(data.color.y(), 0.01f, darkness),
					lerp(data.color.z(), 0.015f, darkness),
					data.color.w()
				);
			}
		} else {
			float intensity = cfg.openFilterIntensity;
			if (intensity <= 0.02f) {
				return;
			}
			float r = ((cfg.openFilterColor >> 16) & 0xFF) / 255.0f;
			float g = ((cfg.openFilterColor >> 8) & 0xFF) / 255.0f;
			float b = (cfg.openFilterColor & 0xFF) / 255.0f;
			float fogBlend = Math.min(0.92f, 0.25f + intensity * 0.68f);
			if (data.color != null) {
				data.color = new Vector4f(
					lerp(data.color.x(), r * 0.72f, fogBlend),
					lerp(data.color.y(), g * 0.28f, fogBlend),
					lerp(data.color.z(), b * 0.25f, fogBlend),
					data.color.w()
				);
			}
			float hazeEnd = Math.max(24.0f, 128.0f - intensity * 84.0f);
			data.environmentalEnd = Math.min(data.environmentalEnd, hazeEnd);
			data.skyEnd = Math.min(data.skyEnd, hazeEnd);
		}
	}

	@Unique
	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}
}
