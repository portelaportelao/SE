package com.cursedeyes.mixin;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.state.VisionStateManager;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void cursedEyes$modifySky(
		ClientLevel level,
		float partialTick,
		Camera camera,
		SkyRenderState state,
		CallbackInfo ci
	) {
		if (!VisionStateManager.isWorldEffectActive() || state == null) {
			return;
		}
		CursedEyesConfig cfg = ConfigManager.get();

		if (VisionStateManager.isClosedEyes()) {
			float keep = Math.max(0.02f, 1.0f - cfg.closedDarkness);
			if (state.skyColor != null) {
				state.skyColor = new Vector3f(
					state.skyColor.x() * keep,
					state.skyColor.y() * keep,
					state.skyColor.z() * keep
				);
			}
			state.starBrightness *= keep;
			state.sunriseAndSunsetColor = new Vector4f(0.0f, 0.0f, 0.0f, 0.0f);
		} else if (cfg.redSkyEnabled && cfg.redSkyIntensity > 0.01f) {
			float t = cfg.redSkyIntensity;
			if (state.skyColor != null) {
				state.skyColor = new Vector3f(
					lerp(state.skyColor.x(), 0.42f, t),
					lerp(state.skyColor.y(), 0.035f, t),
					lerp(state.skyColor.z(), 0.03f, t)
				);
			}
			float horizonAlpha = Math.min(0.95f, 0.38f + t * 0.52f);
			state.sunriseAndSunsetColor = new Vector4f(0.84f, 0.14f, 0.04f, horizonAlpha);
		}
	}

	@Unique
	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}
}
