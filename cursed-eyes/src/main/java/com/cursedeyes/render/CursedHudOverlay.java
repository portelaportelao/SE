package com.cursedeyes.render;

import com.cursedeyes.CursedEyesMod;
import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.config.VisionMode;
import com.cursedeyes.state.SoundSenseTracker;
import com.cursedeyes.state.VisionStateManager;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Renders discreet atmospheric overlays, vignettes, open-eyes embers, and closed-eyes sound indicators
 * strictly before the hotbar so menus, HUD, chat, and inventory remain unobstructed.
 */
public final class CursedHudOverlay {
	private static final int EMBER_COUNT = 26;
	private static final float[] EMBER_X = new float[EMBER_COUNT];
	private static final float[] EMBER_SPEED = new float[EMBER_COUNT];
	private static final float[] EMBER_PHASE = new float[EMBER_COUNT];
	private static final int[] EMBER_SIZE = new int[EMBER_COUNT];

	static {
		for (int i = 0; i < EMBER_COUNT; i++) {
			EMBER_X[i] = ((i * 73 + 19) % 100) / 100.0f;
			EMBER_SPEED[i] = 0.08f + ((i * 37) % 10) * 0.014f;
			EMBER_PHASE[i] = ((i * 53) % 100) / 100.0f;
			EMBER_SIZE[i] = (i % 4 == 0) ? 2 : 1;
		}
	}

	private CursedHudOverlay() {
	}

	public static void register() {
		HudElementRegistry.attachElementBefore(
			VanillaHudElements.HOTBAR,
			Identifier.fromNamespaceAndPath(CursedEyesMod.MOD_ID, "vision_overlay"),
			CursedHudOverlay::render
		);
	}

	private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		if (!VisionStateManager.isEffectActive()) {
			return;
		}
		int w = graphics.guiWidth();
		int h = graphics.guiHeight();
		if (w <= 0 || h <= 0) {
			return;
		}

		CursedEyesConfig cfg = ConfigManager.get();
		if (VisionStateManager.getCurrentMode() == VisionMode.CLOSED_EYES) {
			renderClosedEyesHud(graphics, w, h, cfg);
		} else {
			renderOpenEyesHud(graphics, w, h, cfg);
		}
	}

	private static void renderClosedEyesHud(GuiGraphicsExtractor graphics, int w, int h, CursedEyesConfig cfg) {
		// Subtle central darkening veil that keeps entity outlines/silhouettes crisp while reinforcing blindness
		int centerAlpha = Math.round(cfg.closedDarkness * 92.0f);
		if (centerAlpha > 0) {
			graphics.fill(0, 0, w, h, (centerAlpha << 24) | 0x030306);
		}

		// Heavy eyelid-like outer vignette framing the edges
		if (cfg.closedVignetteStrength > 0.01f) {
			int edgeAlpha = Math.min(242, Math.round(cfg.closedVignetteStrength * 235.0f));
			drawEdgeVignette(graphics, w, h, 0x020205, edgeAlpha, 0.34f);
		}

		if (cfg.soundIndicatorsEnabled) {
			renderSoundDirectionIndicators(graphics, w, h);
		}
	}

	private static void renderOpenEyesHud(GuiGraphicsExtractor graphics, int w, int h, CursedEyesConfig cfg) {
		int rgb = cfg.openFilterColor & 0xFFFFFF;
		double nowSec = System.currentTimeMillis() * 0.001;
		float pulse = cfg.reduceMotion ? 0.0f : (float) Math.sin(nowSec * 1.4) * 0.04f;

		if (cfg.openFilterIntensity > 0.01f) {
			float eff = Mth.clamp(cfg.openFilterIntensity + pulse * cfg.openFilterIntensity, 0.0f, 0.85f);
			int tintAlpha = Math.round(eff * 110.0f);
			if (tintAlpha > 0) {
				graphics.fill(0, 0, w, h, (tintAlpha << 24) | rgb);
			}
		}

		if (cfg.openVignetteIntensity > 0.01f) {
			int edgeAlpha = Math.min(220, Math.round(cfg.openVignetteIntensity * 200.0f));
			int darkRed = darkenRgb(rgb, 0.32f);
			drawEdgeVignette(graphics, w, h, darkRed, edgeAlpha, 0.28f);
		}

		if (cfg.embersEnabled && cfg.embersIntensity > 0.01f) {
			renderEmbers(graphics, w, h, cfg, nowSec);
		}
	}

	private static void renderEmbers(GuiGraphicsExtractor graphics, int w, int h, CursedEyesConfig cfg, double nowSec) {
		int count = Math.max(4, Math.round(EMBER_COUNT * cfg.embersIntensity));
		for (int i = 0; i < count; i++) {
			float progress = cfg.reduceMotion
				? EMBER_PHASE[i]
				: (float) ((nowSec * EMBER_SPEED[i] + EMBER_PHASE[i]) % 1.0);

			// Keep embers mostly toward left/right/bottom margins so center vision remains playable
			float baseX = EMBER_X[i];
			if (baseX > 0.28f && baseX < 0.72f) {
				baseX = (i % 2 == 0) ? baseX * 0.35f : 1.0f - (1.0f - baseX) * 0.35f;
			}
			float sway = cfg.reduceMotion ? 0.0f : (float) Math.sin(nowSec * 1.8 + i * 1.7) * 0.015f;
			int px = Mth.clamp((int) ((baseX + sway) * w), 1, w - 3);
			int py = Mth.clamp((int) ((1.0f - progress) * h), 1, h - 3);

			float lifeAlpha = (float) Math.sin(progress * Math.PI) * cfg.embersIntensity;
			int alpha = Math.max(25, Math.min(210, Math.round(lifeAlpha * 200.0f)));
			int color = (i % 3 == 0) ? ((alpha << 24) | 0xFFB347) : ((alpha << 24) | 0xFF4D1A);
			int size = EMBER_SIZE[i];
			graphics.fill(px, py, px + size, py + size, color);
		}
	}

	private static void renderSoundDirectionIndicators(GuiGraphicsExtractor graphics, int w, int h) {
		List<SoundSenseTracker.SoundPing> pings = SoundSenseTracker.snapshot();
		if (pings.isEmpty()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}

		int cx = w / 2;
		int cy = h / 2;
		float radius = Math.min(w, h) * 0.14f;
		float playerYawRad = (float) Math.toRadians(mc.player.getYRot());
		long now = System.currentTimeMillis();
		long lifetime = SoundSenseTracker.lifetimeMs();

		for (SoundSenseTracker.SoundPing ping : pings) {
			double dx = ping.x() - mc.player.getX();
			double dz = ping.z() - mc.player.getZ();
			// World angle relative to player's facing direction (0 = straight ahead / up on screen)
			double worldAngle = Math.atan2(-dx, dz);
			double relAngle = worldAngle - playerYawRad;

			float life = 1.0f - (float) (now - ping.createdAtMs()) / (float) lifetime;
			if (life <= 0.0f) {
				continue;
			}
			int alpha = Math.max(16, Math.min(220, Math.round(life * ping.strength() * 210.0f)));
			int argb = (alpha << 24) | (ping.colorRgb() & 0xFFFFFF);

			float ix = (float) Math.sin(relAngle);
			float iy = (float) -Math.cos(relAngle);
			int px = Math.round(cx + ix * radius);
			int py = Math.round(cy + iy * radius);

			// Small discreet chevron/dot cluster
			graphics.fill(px - 2, py - 2, px + 2, py + 2, argb);
			int px2 = Math.round(cx + ix * (radius + 4.0f));
			int py2 = Math.round(cy + iy * (radius + 4.0f));
			graphics.fill(px2 - 1, py2 - 1, px2 + 1, py2 + 1, argb);
		}
	}

	private static void drawEdgeVignette(GuiGraphicsExtractor graphics, int w, int h, int rgb, int edgeAlpha, float bandRatio) {
		int vBand = Math.max(16, Math.round(h * bandRatio));
		int hBand = Math.max(16, Math.round(w * bandRatio));
		int solid = (edgeAlpha << 24) | (rgb & 0xFFFFFF);
		int clear = rgb & 0xFFFFFF;

		// Top and bottom smooth vertical gradients
		graphics.fillGradient(0, 0, w, vBand, solid, clear);
		graphics.fillGradient(0, h - vBand, w, h, clear, solid);

		// Left and right stepped strips for smooth horizontal edge framing
		int steps = 6;
		int stepW = Math.max(2, hBand / steps);
		for (int i = 0; i < steps; i++) {
			float t = 1.0f - (i / (float) steps);
			int a = Math.round(edgeAlpha * 0.55f * t * t);
			if (a <= 0) continue;
			int col = (a << 24) | (rgb & 0xFFFFFF);
			int lx = i * stepW;
			int rx = w - (i + 1) * stepW;
			graphics.fill(lx, 0, lx + stepW, h, col);
			graphics.fill(rx, 0, rx + stepW, h, col);
		}
	}

	private static int darkenRgb(int rgb, float factor) {
		int r = Math.round(((rgb >> 16) & 0xFF) * factor);
		int g = Math.round(((rgb >> 8) & 0xFF) * factor);
		int b = Math.round((rgb & 0xFF) * factor);
		return (r << 16) | (g << 8) | b;
	}
}
