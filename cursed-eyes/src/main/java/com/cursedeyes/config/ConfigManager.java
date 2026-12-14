package com.cursedeyes.config;

import com.cursedeyes.CursedEyesMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance()
		.getConfigDir()
		.resolve("cursed-eyes.json");

	private static CursedEyesConfig config = new CursedEyesConfig();

	private ConfigManager() {
	}

	public static CursedEyesConfig get() {
		return config;
	}

	public static void set(CursedEyesConfig updated) {
		updated.sanitize();
		config = updated;
		save();
	}

	public static void load() {
		if (!Files.exists(CONFIG_PATH)) {
			config = new CursedEyesConfig();
			config.sanitize();
			save();
			return;
		}
		try {
			String raw = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
			CursedEyesConfig loaded = GSON.fromJson(raw, CursedEyesConfig.class);
			if (loaded == null) {
				loaded = new CursedEyesConfig();
			}
			loaded.sanitize();
			config = loaded;
		} catch (Exception e) {
			CursedEyesMod.LOGGER.warn("Failed to load config from {}, using defaults", CONFIG_PATH, e);
			config = new CursedEyesConfig();
			config.sanitize();
		}
	}

	public static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			config.sanitize();
			Files.writeString(CONFIG_PATH, GSON.toJson(config), StandardCharsets.UTF_8);
		} catch (IOException e) {
			CursedEyesMod.LOGGER.error("Failed to save config to {}", CONFIG_PATH, e);
		}
	}

	public static Path getConfigPath() {
		return CONFIG_PATH;
	}
}
