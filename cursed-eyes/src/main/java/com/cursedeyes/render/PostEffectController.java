package com.cursedeyes.render;

import com.cursedeyes.CursedEyesMod;
import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.state.VisionStateManager;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Selects optional vanilla-compatible PostChain effects for Open Eyes mode.
 * Can be disabled completely in config for shader-pack compatibility or user comfort.
 */
public final class PostEffectController {
	private static final Identifier CURSED_VISION_ID = Identifier.fromNamespaceAndPath(CursedEyesMod.MOD_ID, "cursed_vision");
	private static final Identifier[] BLUR_IDS = {
		Identifier.fromNamespaceAndPath(CursedEyesMod.MOD_ID, "cursed_blur_1"),
		Identifier.fromNamespaceAndPath(CursedEyesMod.MOD_ID, "cursed_blur_2"),
		Identifier.fromNamespaceAndPath(CursedEyesMod.MOD_ID, "cursed_blur_3"),
		Identifier.fromNamespaceAndPath(CursedEyesMod.MOD_ID, "cursed_blur_4"),
		Identifier.fromNamespaceAndPath(CursedEyesMod.MOD_ID, "cursed_blur_5")
	};

	private PostEffectController() {
	}

	public static List<Identifier> getActivePostEffects() {
		CursedEyesConfig cfg = ConfigManager.get();
		if (cfg.disableShaders || !cfg.useShaderEffects || !VisionStateManager.isOpenEyes()) {
			return List.of();
		}

		List<Identifier> list = new ArrayList<>(2);
		if (cfg.openFilterIntensity > 0.08f) {
			list.add(CURSED_VISION_ID);
		}
		if (cfg.blurEnabled && cfg.blurStrength >= 1) {
			int idx = Math.max(0, Math.min(BLUR_IDS.length - 1, cfg.blurStrength - 1));
			list.add(BLUR_IDS[idx]);
		}
		return list;
	}
}
