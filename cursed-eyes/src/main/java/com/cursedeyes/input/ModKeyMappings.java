package com.cursedeyes.input;

import com.cursedeyes.CursedEyesMod;
import com.cursedeyes.state.VisionStateManager;
import com.cursedeyes.ui.CursedEyesConfigScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class ModKeyMappings {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(CursedEyesMod.MOD_ID, "main")
	);

	public static KeyMapping toggleModeKey;
	public static KeyMapping emergencyDisableKey;
	public static KeyMapping openConfigKey;

	private ModKeyMappings() {
	}

	public static void register() {
		toggleModeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.cursed-eyes.toggle_mode",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_K,
			CATEGORY
		));

		emergencyDisableKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.cursed-eyes.emergency_toggle",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_F8,
			CATEGORY
		));

		openConfigKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.cursed-eyes.open_config",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_RBRACKET,
			CATEGORY
		));

		ClientTickEvents.END_CLIENT_TICK.register(ModKeyMappings::onClientTick);
	}

	private static void onClientTick(Minecraft client) {
		while (toggleModeKey.consumeClick()) {
			VisionStateManager.toggleMode();
		}
		while (emergencyDisableKey.consumeClick()) {
			VisionStateManager.toggleEmergencyDisable();
		}
		while (openConfigKey.consumeClick()) {
			if (client.gui.screen() == null) {
				client.gui.setScreen(new CursedEyesConfigScreen(null));
			}
		}
		if (client.level != null) {
			VisionStateManager.tick();
		}
	}
}
