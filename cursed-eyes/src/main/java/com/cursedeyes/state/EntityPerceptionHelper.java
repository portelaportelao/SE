package com.cursedeyes.state;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.config.PlayerColorEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.OptionalInt;
import java.util.UUID;

/**
 * Classifies entities, resolves player color overrides, and evaluates perception range & LOS.
 */
public final class EntityPerceptionHelper {
	private EntityPerceptionHelper() {
	}

	public static boolean isWithinClosedRange(Entity entity, Entity viewer, double range) {
		if (entity == null || viewer == null || !entity.isAlive()) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		if (entity == viewer && mc.options.getCameraType().isFirstPerson()) {
			return false;
		}
		return entity.distanceToSqr(viewer) <= range * range;
	}

	public static OptionalInt resolveClosedEyesColor(Entity entity) {
		CursedEyesConfig cfg = ConfigManager.get();
		if (entity instanceof Player player) {
			if (!cfg.showPlayers) {
				return OptionalInt.empty();
			}
			OptionalInt individual = findPlayerOverride(player, false);
			return individual.isPresent() ? individual : OptionalInt.of(cfg.playerColor);
		}

		if (entity instanceof NeutralMob) {
			return cfg.showNeutral ? OptionalInt.of(cfg.neutralColor) : OptionalInt.empty();
		}

		if (entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER) {
			return cfg.showHostile ? OptionalInt.of(cfg.hostileColor) : OptionalInt.empty();
		}

		if (entity instanceof LivingEntity) {
			return cfg.showPassive ? OptionalInt.of(cfg.passiveColor) : OptionalInt.empty();
		}

		return cfg.showOtherEntities ? OptionalInt.of(cfg.otherEntityColor) : OptionalInt.empty();
	}

	public static OptionalInt findPlayerOverride(Player player, boolean requireOpenEyesFlag) {
		CursedEyesConfig cfg = ConfigManager.get();
		if (cfg.playerOverrides == null || cfg.playerOverrides.isEmpty()) {
			return OptionalInt.empty();
		}
		UUID uuid = player.getUUID();
		String uuidStr = uuid != null ? uuid.toString() : "";
		String name = player.getGameProfile() != null && player.getGameProfile().name() != null
			? player.getGameProfile().name()
			: player.getScoreboardName();

		// Priority 1: Exact UUID match
		for (PlayerColorEntry entry : cfg.playerOverrides) {
			if (entry == null || !entry.enabled) continue;
			if (requireOpenEyesFlag && !entry.applyInOpenEyes) continue;
			if (!entry.uuid.isEmpty() && entry.uuid.equalsIgnoreCase(uuidStr)) {
				return OptionalInt.of(entry.colorRgb);
			}
		}

		// Priority 2: Case-insensitive name fallback
		for (PlayerColorEntry entry : cfg.playerOverrides) {
			if (entry == null || !entry.enabled) continue;
			if (requireOpenEyesFlag && !entry.applyInOpenEyes) continue;
			if (!entry.name.isEmpty() && entry.name.equalsIgnoreCase(name)) {
				return OptionalInt.of(entry.colorRgb);
			}
		}

		return OptionalInt.empty();
	}

	public static boolean canPerceive(Entity entity, Entity viewer, boolean seeThroughBlocks) {
		if (seeThroughBlocks) {
			return true;
		}
		return hasLineOfSight(entity, viewer);
	}

	public static boolean hasLineOfSight(Entity target, Entity viewer) {
		Level level = viewer.level();
		if (level == null) {
			return false;
		}
		Vec3 from = viewer.getEyePosition(1.0f);
		double minY = target.getY();
		double height = Math.max(0.2, target.getBbHeight());
		Vec3 center = new Vec3(target.getX(), minY + height * 0.5, target.getZ());
		if (isClear(level, viewer, from, center)) {
			return true;
		}
		Vec3 top = new Vec3(target.getX(), minY + height * 0.85, target.getZ());
		if (isClear(level, viewer, from, top)) {
			return true;
		}
		Vec3 low = new Vec3(target.getX(), minY + height * 0.2, target.getZ());
		return isClear(level, viewer, from, low);
	}

	private static boolean isClear(Level level, Entity viewer, Vec3 from, Vec3 to) {
		HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer));
		return hit.getType() == HitResult.Type.MISS;
	}

	public static int resolveOpenEyesTint(Entity entity) {
		CursedEyesConfig cfg = ConfigManager.get();
		if (entity instanceof Player player) {
			OptionalInt special = findPlayerOverride(player, true);
			if (special.isPresent()) {
				// Blend white toward the special player's roleplay color so they stand out in the nightmare
				return blendRgb(0xFFFFFF, special.getAsInt(), 0.78f);
			}
		}
		if (!cfg.cursedEntitiesEnabled) {
			return -1;
		}
		return blendRgb(0xFFFFFF, cfg.cursedEntityTintColor, cfg.cursedEntityTintStrength);
	}

	public static OptionalInt resolveOpenEyesOutline(Entity entity) {
		CursedEyesConfig cfg = ConfigManager.get();
		if (entity instanceof Player player) {
			OptionalInt special = findPlayerOverride(player, true);
			if (special.isPresent()) {
				return special;
			}
		}
		if (!cfg.cursedEntitiesEnabled || !cfg.cursedEntityOutlineEnabled) {
			return OptionalInt.empty();
		}
		return OptionalInt.of(cfg.cursedEntityOutlineColor);
	}

	public static int blendRgb(int baseRgb, int targetRgb, float factor) {
		float t = Math.max(0.0f, Math.min(1.0f, factor));
		int r1 = (baseRgb >> 16) & 0xFF;
		int g1 = (baseRgb >> 8) & 0xFF;
		int b1 = baseRgb & 0xFF;
		int r2 = (targetRgb >> 16) & 0xFF;
		int g2 = (targetRgb >> 8) & 0xFF;
		int b2 = targetRgb & 0xFF;
		int r = Math.round(r1 + (r2 - r1) * t);
		int g = Math.round(g1 + (g2 - g1) * t);
		int b = Math.round(b1 + (b2 - b1) * t);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
