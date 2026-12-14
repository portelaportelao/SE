package com.cursedeyes.state;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Tracks recent nearby spatial sounds for optional directional indicators in Closed Eyes mode.
 */
public final class SoundSenseTracker {
	public record SoundPing(double x, double y, double z, long createdAtMs, int colorRgb, float strength) {
	}

	private static final long PING_LIFETIME_MS = 1600L;
	private static final int MAX_PINGS = 14;
	private static final List<SoundPing> PINGS = new ArrayList<>();

	private SoundSenseTracker() {
	}

	public static synchronized void record(SoundInstance sound) {
		CursedEyesConfig cfg = ConfigManager.get();
		if (!cfg.soundIndicatorsEnabled || !VisionStateManager.isClosedEyes()) {
			return;
		}
		if (sound == null || sound.isRelative() || sound.getAttenuation() == SoundInstance.Attenuation.NONE) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		SoundSource source = sound.getSource();
		if (source == SoundSource.MUSIC || source == SoundSource.UI || source == SoundSource.MASTER) {
			return;
		}

		double dx = sound.getX() - mc.player.getX();
		double dy = sound.getY() - mc.player.getY();
		double dz = sound.getZ() - mc.player.getZ();
		double distSq = dx * dx + dy * dy + dz * dz;
		double maxRange = cfg.soundIndicatorRange;
		if (distSq < 1.2 || distSq > maxRange * maxRange) {
			return;
		}

		int color = switch (source) {
			case HOSTILE -> cfg.hostileColor;
			case PLAYERS -> cfg.playerColor;
			case NEUTRAL -> cfg.neutralColor;
			case BLOCKS -> 0xCBD5E1;
			default -> 0x94A3B8;
		};

		float distFactor = 1.0f - (float) (Math.sqrt(distSq) / maxRange);
		float strength = Math.max(0.2f, Math.min(1.0f, sound.getVolume() * (0.4f + 0.6f * distFactor)));

		if (PINGS.size() >= MAX_PINGS) {
			PINGS.removeFirst();
		}
		PINGS.add(new SoundPing(sound.getX(), sound.getY(), sound.getZ(), System.currentTimeMillis(), color, strength));
	}

	public static synchronized void pruneExpired() {
		long now = System.currentTimeMillis();
		Iterator<SoundPing> it = PINGS.iterator();
		while (it.hasNext()) {
			if (now - it.next().createdAtMs() > PING_LIFETIME_MS) {
				it.remove();
			}
		}
	}

	public static synchronized List<SoundPing> snapshot() {
		pruneExpired();
		return List.copyOf(PINGS);
	}

	public static synchronized void clear() {
		PINGS.clear();
	}

	public static long lifetimeMs() {
		return PING_LIFETIME_MS;
	}
}
