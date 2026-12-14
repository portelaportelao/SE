package com.cursedeyes.config;

import net.minecraft.network.chat.Component;

public enum SilhouetteStyle {
	OUTLINE("cursed-eyes.style.outline"),
	SILHOUETTE_BOX("cursed-eyes.style.box"),
	BOTH("cursed-eyes.style.both");

	private final String translationKey;

	SilhouetteStyle(String translationKey) {
		this.translationKey = translationKey;
	}

	public Component displayName() {
		return Component.translatable(translationKey);
	}
}
