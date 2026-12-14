package com.cursedeyes.state;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.config.VisionMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Central runtime state for Cursed Eyes (active flag, current vision mode, smooth transition).
 */
public final class VisionStateManager {
	private static VisionMode currentMode = VisionMode.CLOSED_EYES;
	private static boolean runtimeEnabled = true;
	private static float modeBlend = 0.0f; // 0 = closed, 1 = open

	private VisionStateManager() {
	}

	public static void initFromConfig() {
		CursedEyesConfig cfg = ConfigManager.get();
		runtimeEnabled = cfg.modEnabled;
		currentMode = cfg.initialMode;
		modeBlend = currentMode == VisionMode.OPEN_EYES ? 1.0f : 0.0f;
	}

	public static boolean isEffectActive() {
		CursedEyesConfig cfg = ConfigManager.get();
		if (!cfg.modEnabled || !runtimeEnabled) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return false;
		}
		if (cfg.hideEffectsInMenus && mc.gui.screen() != null) {
			return false;
		}
		return true;
	}

	public static boolean isWorldEffectActive() {
		CursedEyesConfig cfg = ConfigManager.get();
		if (!cfg.modEnabled || !runtimeEnabled) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.player != null;
	}

	public static boolean isModEnabledRuntime() {
		return ConfigManager.get().modEnabled && runtimeEnabled;
	}

	public static VisionMode getCurrentMode() {
		return currentMode;
	}

	public static boolean isClosedEyes() {
		return isWorldEffectActive() && currentMode == VisionMode.CLOSED_EYES;
	}

	public static boolean isOpenEyes() {
		return isWorldEffectActive() && currentMode == VisionMode.OPEN_EYES;
	}

	public static void toggleMode() {
		CursedEyesConfig cfg = ConfigManager.get();
		if (!cfg.modEnabled || !runtimeEnabled) {
			cfg.modEnabled = true;
			runtimeEnabled = true;
			ConfigManager.save();
		}
		currentMode = currentMode.toggled();
		if (currentMode != VisionMode.CLOSED_EYES) {
			SoundSenseTracker.clear();
		}
		notifyModeChanged();
	}

	public static void toggleEmergencyDisable() {
		CursedEyesConfig cfg = ConfigManager.get();
		boolean next = !(cfg.modEnabled && runtimeEnabled);
		cfg.modEnabled = next;
		runtimeEnabled = next;
		ConfigManager.save();
		if (!next) {
			SoundSenseTracker.clear();
		}
		if (cfg.showActionBarMessages) {
			Component msg = next
				? Component.translatable("cursed-eyes.status.enabled", currentMode.displayName())
					.withStyle(ChatFormatting.GRAY)
				: Component.translatable("cursed-eyes.status.disabled")
					.withStyle(ChatFormatting.GREEN);
			sendActionBar(msg);
		}
	}

	public static void setMode(VisionMode mode) {
		currentMode = mode;
		if (mode != VisionMode.CLOSED_EYES) {
			SoundSenseTracker.clear();
		}
		notifyModeChanged();
	}

	public static void tick() {
		float target = currentMode == VisionMode.OPEN_EYES ? 1.0f : 0.0f;
		if (ConfigManager.get().reduceMotion) {
			modeBlend = target;
		} else {
			modeBlend += (target - modeBlend) * 0.25f;
			if (Math.abs(target - modeBlend) < 0.01f) {
				modeBlend = target;
			}
		}
		SoundSenseTracker.pruneExpired();
	}

	public static float getModeBlend() {
		return modeBlend;
	}

	private static void notifyModeChanged() {
		CursedEyesConfig cfg = ConfigManager.get();
		if (!cfg.showActionBarMessages) {
			return;
		}
		Component msg = currentMode == VisionMode.CLOSED_EYES
			? Component.translatable("cursed-eyes.actionbar.closed").withStyle(ChatFormatting.DARK_GRAY)
			: Component.translatable("cursed-eyes.actionbar.open").withStyle(ChatFormatting.DARK_RED);
		sendActionBar(msg);
	}

	private static void sendActionBar(Component message) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.sendOverlayMessage(message);
		}
	}
}
