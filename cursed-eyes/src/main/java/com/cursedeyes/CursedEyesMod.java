package com.cursedeyes;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.VisionMode;
import com.cursedeyes.input.ModKeyMappings;
import com.cursedeyes.render.CursedHudOverlay;
import com.cursedeyes.render.PerceptionGizmoRenderer;
import com.cursedeyes.state.VisionStateManager;
import com.cursedeyes.ui.CursedEyesConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CursedEyesMod implements ClientModInitializer {
	public static final String MOD_ID = "cursed-eyes";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		ConfigManager.load();
		VisionStateManager.initFromConfig();
		ModKeyMappings.register();
		PerceptionGizmoRenderer.register();
		CursedHudOverlay.register();
		registerClientCommands();
		LOGGER.info("Cursed Eyes client mod initialized (Minecraft 26.3).");
	}

	private void registerClientCommands() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(ClientCommands.literal("cursedeyes")
				.executes(ctx -> {
					Minecraft mc = Minecraft.getInstance();
					mc.execute(() -> mc.gui.setScreen(new CursedEyesConfigScreen(null)));
					return 1;
				})
				.then(ClientCommands.literal("toggle").executes(ctx -> {
					VisionStateManager.toggleMode();
					return 1;
				}))
				.then(ClientCommands.literal("closed").executes(ctx -> {
					VisionStateManager.setMode(VisionMode.CLOSED_EYES);
					return 1;
				}))
				.then(ClientCommands.literal("open").executes(ctx -> {
					VisionStateManager.setMode(VisionMode.OPEN_EYES);
					return 1;
				}))
				.then(ClientCommands.literal("power").executes(ctx -> {
					VisionStateManager.toggleEmergencyDisable();
					return 1;
				}))
			)
		);
	}
}
