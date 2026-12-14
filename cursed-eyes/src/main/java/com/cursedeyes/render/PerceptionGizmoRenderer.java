package com.cursedeyes.render;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.config.SilhouetteStyle;
import com.cursedeyes.state.EntityPerceptionHelper;
import com.cursedeyes.state.VisionStateManager;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.OptionalInt;

/**
 * Renders 3D closed-eyes entity silhouettes and optional short-range tactile block perception via Gizmos.
 */
public final class PerceptionGizmoRenderer {
	private static final int MAX_SENSED_BLOCKS = 220;

	private PerceptionGizmoRenderer() {
	}

	public static void register() {
		LevelRenderEvents.BEFORE_GIZMOS.register(PerceptionGizmoRenderer::onBeforeGizmos);
	}

	private static void onBeforeGizmos(LevelRenderContext context) {
		if (!VisionStateManager.isClosedEyes()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		Entity viewer = mc.getCameraEntity();
		if (level == null || viewer == null) {
			return;
		}

		CursedEyesConfig cfg = ConfigManager.get();
		float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);

		if (cfg.silhouetteStyle != SilhouetteStyle.OUTLINE) {
			renderEntitySilhouettes(level, viewer, cfg, partialTick);
		}

		if (cfg.blockSenseEnabled && cfg.blockSenseRange >= 1.5) {
			renderTactileBlockSense(level, viewer, cfg);
		}
	}

	private static void renderEntitySilhouettes(ClientLevel level, Entity viewer, CursedEyesConfig cfg, float partialTick) {
		double range = cfg.perceptionRange;
		AABB searchBox = viewer.getBoundingBox().inflate(range);
		var entities = level.getEntities(viewer, searchBox, e ->
			EntityPerceptionHelper.isWithinClosedRange(e, viewer, range)
		);

		int fillAlpha = clampAlpha(cfg.silhouetteOpacity * (cfg.silhouetteStyle == SilhouetteStyle.BOTH ? 0.28f : 0.42f));
		int strokeAlpha = clampAlpha(cfg.silhouetteOpacity * (cfg.silhouetteStyle == SilhouetteStyle.BOTH ? 0.65f : 0.92f));

		for (Entity entity : entities) {
			OptionalInt colorOpt = EntityPerceptionHelper.resolveClosedEyesColor(entity);
			if (colorOpt.isEmpty()) {
				continue;
			}
			if (!EntityPerceptionHelper.canPerceive(entity, viewer, cfg.seeThroughBlocks)) {
				continue;
			}

			int rgb = colorOpt.getAsInt() & 0xFFFFFF;
			double dx = Mth.lerp(partialTick, entity.xOld, entity.getX()) - entity.getX();
			double dy = Mth.lerp(partialTick, entity.yOld, entity.getY()) - entity.getY();
			double dz = Mth.lerp(partialTick, entity.zOld, entity.getZ()) - entity.getZ();
			AABB box = entity.getBoundingBox().move(dx, dy, dz).inflate(0.03);

			// Distance fade near perception limit for a natural short-range sense feel
			double dist = Math.sqrt(entity.distanceToSqr(viewer));
			float fade = (float) Mth.clamp(1.0 - Math.max(0.0, (dist - range * 0.65) / (range * 0.35)), 0.15, 1.0);
			int fCol = (Math.max(8, Math.round(fillAlpha * fade)) << 24) | rgb;
			int sCol = (Math.max(16, Math.round(strokeAlpha * fade)) << 24) | rgb;

			GizmoProperties props = Gizmos.cuboid(box, GizmoStyle.strokeAndFill(sCol, 1.6f, fCol));
			if (cfg.seeThroughBlocks) {
				props.setAlwaysOnTop();
			}
		}
	}

	private static void renderTactileBlockSense(ClientLevel level, Entity viewer, CursedEyesConfig cfg) {
		Vec3 eye = viewer.getEyePosition(1.0f);
		double range = cfg.blockSenseRange;
		double rangeSq = range * range;
		int r = (int) Math.ceil(range);

		int baseX = Mth.floor(eye.x);
		int baseY = Mth.floor(eye.y);
		int baseZ = Mth.floor(eye.z);

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
		int rendered = 0;

		for (int dy = -r; dy <= r && rendered < MAX_SENSED_BLOCKS; dy++) {
			for (int dx = -r; dx <= r && rendered < MAX_SENSED_BLOCKS; dx++) {
				for (int dz = -r; dz <= r && rendered < MAX_SENSED_BLOCKS; dz++) {
					double distSq = (dx * dx) + (dy * dy) + (dz * dz);
					if (distSq > rangeSq) {
						continue;
					}

					pos.set(baseX + dx, baseY + dy, baseZ + dz);
					BlockState state = level.getBlockState(pos);
					if (state.isAir() || state.getCollisionShape(level, pos).isEmpty()) {
						continue;
					}

					if (!isExposedBlock(level, pos, neighbor)) {
						continue;
					}

					float distFactor = 1.0f - (float) (Math.sqrt(distSq) / range);
					int alpha = clampAlpha(cfg.blockSenseOpacity * (0.25f + 0.75f * distFactor));
					if (alpha < 6) {
						continue;
					}

					int strokeColor = (alpha << 24) | 0x8FA3B8;
					Gizmos.cuboid(pos.immutable(), GizmoStyle.stroke(strokeColor, 1.0f));
					rendered++;
				}
			}
		}
	}

	private static boolean isExposedBlock(ClientLevel level, BlockPos pos, BlockPos.MutableBlockPos neighbor) {
		for (Direction dir : Direction.values()) {
			neighbor.setWithOffset(pos, dir);
			BlockState adj = level.getBlockState(neighbor);
			if (adj.isAir() || !adj.canOcclude()) {
				return true;
			}
		}
		return false;
	}

	private static int clampAlpha(float alpha) {
		return Math.max(0, Math.min(255, Math.round(alpha * 255.0f)));
	}
}
