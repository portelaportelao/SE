package com.cursedeyes.config;

import net.minecraft.network.chat.Component;

public enum VisionMode {
	CLOSED_EYES("cursed-eyes.mode.closed"),
	OPEN_EYES("cursed-eyes.mode.open");

	private final String translationKey;

	VisionMode(String translationKey) {
		this.translationKey = translationKey;
	}

	public Component displayName() {
		return Component.translatable(translationKey);
	}

	public VisionMode toggled() {
		return this == CLOSED_EYES ? OPEN_EYES : CLOSED_EYES;
	}
}
