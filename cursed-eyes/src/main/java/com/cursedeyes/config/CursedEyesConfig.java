package com.cursedeyes.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent configuration for Cursed Eyes.
 */
public class CursedEyesConfig {
	// General
	public boolean modEnabled = true;
	public VisionMode initialMode = VisionMode.CLOSED_EYES;
	public boolean showActionBarMessages = true;
	public boolean useShaderEffects = true;

	// Mode 1: Closed Eyes
	public float closedDarkness = 0.88f;
	public float closedVignetteStrength = 0.82f;
	public double perceptionRange = 14.0;
	public float silhouetteOpacity = 0.85f;
	public SilhouetteStyle silhouetteStyle = SilhouetteStyle.BOTH;
	public boolean seeThroughBlocks = false;
	public boolean blockSenseEnabled = true;
	public double blockSenseRange = 3.5;
	public float blockSenseOpacity = 0.28f;
	public boolean soundIndicatorsEnabled = true;
	public double soundIndicatorRange = 18.0;

	// Mode 2: Open Eyes (Cursed Vision)
	public int openFilterColor = 0xB81414;
	public float openFilterIntensity = 0.42f;
	public float openVignetteIntensity = 0.72f;
	public boolean redSkyEnabled = true;
	public float redSkyIntensity = 0.85f;
	public boolean blurEnabled = true;
	public int blurStrength = 2;
	public boolean tremorEnabled = true;
	public float tremorIntensity = 0.28f;
	public boolean embersEnabled = true;
	public float embersIntensity = 0.55f;
	public boolean cursedEntitiesEnabled = true;
	public int cursedEntityTintColor = 0x6A1B1B;
	public float cursedEntityTintStrength = 0.65f;
	public boolean cursedEntityOutlineEnabled = true;
	public int cursedEntityOutlineColor = 0x8F0B0B;

	// Entity Category Colors & Toggles
	public boolean showPlayers = true;
	public int playerColor = 0x7DD3FC;
	public boolean showPassive = true;
	public int passiveColor = 0x6EE7B7;
	public boolean showNeutral = true;
	public int neutralColor = 0xFBBF24;
	public boolean showHostile = true;
	public int hostileColor = 0xF87171;
	public boolean showOtherEntities = false;
	public int otherEntityColor = 0xC084FC;

	// Individual Player Color Overrides
	public List<PlayerColorEntry> playerOverrides = new ArrayList<>();

	// Accessibility & Comfort
	public boolean reduceMotion = false;
	public boolean hideEffectsInMenus = true;
	public boolean disableShaders = false;

	public CursedEyesConfig copy() {
		CursedEyesConfig clone = new CursedEyesConfig();
		clone.modEnabled = modEnabled;
		clone.initialMode = initialMode;
		clone.showActionBarMessages = showActionBarMessages;
		clone.useShaderEffects = useShaderEffects;

		clone.closedDarkness = closedDarkness;
		clone.closedVignetteStrength = closedVignetteStrength;
		clone.perceptionRange = perceptionRange;
		clone.silhouetteOpacity = silhouetteOpacity;
		clone.silhouetteStyle = silhouetteStyle;
		clone.seeThroughBlocks = seeThroughBlocks;
		clone.blockSenseEnabled = blockSenseEnabled;
		clone.blockSenseRange = blockSenseRange;
		clone.blockSenseOpacity = blockSenseOpacity;
		clone.soundIndicatorsEnabled = soundIndicatorsEnabled;
		clone.soundIndicatorRange = soundIndicatorRange;

		clone.openFilterColor = openFilterColor;
		clone.openFilterIntensity = openFilterIntensity;
		clone.openVignetteIntensity = openVignetteIntensity;
		clone.redSkyEnabled = redSkyEnabled;
		clone.redSkyIntensity = redSkyIntensity;
		clone.blurEnabled = blurEnabled;
		clone.blurStrength = blurStrength;
		clone.tremorEnabled = tremorEnabled;
		clone.tremorIntensity = tremorIntensity;
		clone.embersEnabled = embersEnabled;
		clone.embersIntensity = embersIntensity;
		clone.cursedEntitiesEnabled = cursedEntitiesEnabled;
		clone.cursedEntityTintColor = cursedEntityTintColor;
		clone.cursedEntityTintStrength = cursedEntityTintStrength;
		clone.cursedEntityOutlineEnabled = cursedEntityOutlineEnabled;
		clone.cursedEntityOutlineColor = cursedEntityOutlineColor;

		clone.showPlayers = showPlayers;
		clone.playerColor = playerColor;
		clone.showPassive = showPassive;
		clone.passiveColor = passiveColor;
		clone.showNeutral = showNeutral;
		clone.neutralColor = neutralColor;
		clone.showHostile = showHostile;
		clone.hostileColor = hostileColor;
		clone.showOtherEntities = showOtherEntities;
		clone.otherEntityColor = otherEntityColor;

		clone.playerOverrides = new ArrayList<>();
		for (PlayerColorEntry entry : playerOverrides) {
			if (entry != null) {
				clone.playerOverrides.add(entry.copy());
			}
		}

		clone.reduceMotion = reduceMotion;
		clone.hideEffectsInMenus = hideEffectsInMenus;
		clone.disableShaders = disableShaders;
		return clone;
	}

	public void sanitize() {
		if (initialMode == null) initialMode = VisionMode.CLOSED_EYES;
		if (silhouetteStyle == null) silhouetteStyle = SilhouetteStyle.BOTH;
		if (playerOverrides == null) playerOverrides = new ArrayList<>();

		closedDarkness = clamp(closedDarkness, 0.0f, 1.0f);
		closedVignetteStrength = clamp(closedVignetteStrength, 0.0f, 1.0f);
		perceptionRange = clamp(perceptionRange, 3.0, 32.0);
		silhouetteOpacity = clamp(silhouetteOpacity, 0.1f, 1.0f);
		blockSenseRange = clamp(blockSenseRange, 1.5, 6.0);
		blockSenseOpacity = clamp(blockSenseOpacity, 0.05f, 0.85f);
		soundIndicatorRange = clamp(soundIndicatorRange, 4.0, 32.0);

		openFilterColor &= 0xFFFFFF;
		openFilterIntensity = clamp(openFilterIntensity, 0.0f, 1.0f);
		openVignetteIntensity = clamp(openVignetteIntensity, 0.0f, 1.0f);
		redSkyIntensity = clamp(redSkyIntensity, 0.0f, 1.0f);
		blurStrength = Math.max(1, Math.min(5, blurStrength));
		tremorIntensity = clamp(tremorIntensity, 0.0f, 1.0f);
		embersIntensity = clamp(embersIntensity, 0.0f, 1.0f);
		cursedEntityTintColor &= 0xFFFFFF;
		cursedEntityTintStrength = clamp(cursedEntityTintStrength, 0.0f, 1.0f);
		cursedEntityOutlineColor &= 0xFFFFFF;

		playerColor &= 0xFFFFFF;
		passiveColor &= 0xFFFFFF;
		neutralColor &= 0xFFFFFF;
		hostileColor &= 0xFFFFFF;
		otherEntityColor &= 0xFFFFFF;

		for (PlayerColorEntry entry : playerOverrides) {
			if (entry != null) {
				entry.uuid = entry.uuid == null ? "" : entry.uuid.trim();
				entry.name = entry.name == null ? "" : entry.name.trim();
				entry.colorRgb &= 0xFFFFFF;
			}
		}
	}

	private static float clamp(float val, float min, float max) {
		return Math.max(min, Math.min(max, val));
	}

	private static double clamp(double val, double min, double max) {
		return Math.max(min, Math.min(max, val));
	}
}
