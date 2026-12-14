package com.cursedeyes.mixin;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.config.VisionMode;
import com.cursedeyes.state.VisionStateManager;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
public class LightmapMixin {
	@Unique
	private static boolean cursedEyes$wasActive = false;
	@Unique
	private static VisionMode cursedEyes$lastMode = null;
	@Unique
	private static float cursedEyes$lastStrength = -1.0f;

	@Inject(method = "render", at = @At("HEAD"))
	private void cursedEyes$modifyLightmap(LightmapRenderState state, CallbackInfo ci) {
		boolean active = VisionStateManager.isWorldEffectActive();
		VisionMode mode = VisionStateManager.getCurrentMode();
		CursedEyesConfig cfg = ConfigManager.get();
		float strength = mode == VisionMode.CLOSED_EYES ? cfg.closedDarkness : cfg.openFilterIntensity;

		if (active != cursedEyes$wasActive || mode != cursedEyes$lastMode || Math.abs(strength - cursedEyes$lastStrength) > 0.01f) {
			state.needsUpdate = true;
			cursedEyes$wasActive = active;
			cursedEyes$lastMode = mode;
			cursedEyes$lastStrength = strength;
		}

		if (!active || !state.needsUpdate) {
			return;
		}

		if (mode == VisionMode.CLOSED_EYES) {
			float keep = Math.max(0.03f, 1.0f - cfg.closedDarkness * 0.94f);
			state.ambientColor = new Vector3f(
				state.ambientColor.x() * keep,
				state.ambientColor.y() * keep,
				state.ambientColor.z() * keep
			);
			state.skyLightColor = new Vector3f(
				state.skyLightColor.x() * keep,
				state.skyLightColor.y() * keep,
				state.skyLightColor.z() * keep
			);
			state.blockLightTint = new Vector3f(
				state.blockLightTint.x() * keep,
				state.blockLightTint.y() * keep,
				state.blockLightTint.z() * keep
			);
			state.skyFactor *= keep;
			state.blockFactor *= Math.max(0.08f, keep);
			state.brightness *= keep;
			state.darknessEffectScale = Math.max(state.darknessEffectScale, cfg.closedDarkness * 0.55f);
		} else {
			float tint = cfg.openFilterIntensity * 0.45f;
			if (tint > 0.01f) {
				float r = ((cfg.openFilterColor >> 16) & 0xFF) / 255.0f;
				float g = ((cfg.openFilterColor >> 8) & 0xFF) / 255.0f;
				float b = (cfg.openFilterColor & 0xFF) / 255.0f;
				state.ambientColor = new Vector3f(
					lerp(state.ambientColor.x(), Math.max(0.15f, r * 0.5f), tint),
					lerp(state.ambientColor.y(), g * 0.25f, tint),
					lerp(state.ambientColor.z(), b * 0.25f, tint)
				);
				state.skyLightColor = new Vector3f(
					lerp(state.skyLightColor.x(), Math.max(0.35f, r), tint),
					lerp(state.skyLightColor.y(), g * 0.45f, tint),
					lerp(state.skyLightColor.z(), b * 0.45f, tint)
				);
			}
		}
	}

	@Unique
	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}
}
