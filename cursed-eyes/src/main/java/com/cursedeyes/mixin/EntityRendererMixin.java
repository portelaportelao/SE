package com.cursedeyes.mixin;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.config.SilhouetteStyle;
import com.cursedeyes.state.EntityPerceptionHelper;
import com.cursedeyes.state.VisionStateManager;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.OptionalInt;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
	@Unique
	public static final RenderStateDataKey<Integer> CURSED_TINT_KEY =
		RenderStateDataKey.create(() -> "cursed-eyes:entity_tint");

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void cursedEyes$extractEntityState(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
		state.setData(CURSED_TINT_KEY, null);
		if (!VisionStateManager.isWorldEffectActive()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		Entity viewer = mc.getCameraEntity();
		if (viewer == null) {
			return;
		}

		CursedEyesConfig cfg = ConfigManager.get();
		if (VisionStateManager.isClosedEyes()) {
			if (cfg.silhouetteStyle == SilhouetteStyle.SILHOUETTE_BOX) {
				return;
			}
			if (EntityPerceptionHelper.isWithinClosedRange(entity, viewer, cfg.perceptionRange)
				&& EntityPerceptionHelper.canPerceive(entity, viewer, cfg.seeThroughBlocks)) {
				OptionalInt colorOpt = EntityPerceptionHelper.resolveClosedEyesColor(entity);
				if (colorOpt.isPresent()) {
					int alpha = Math.max(24, Math.min(255, Math.round(cfg.silhouetteOpacity * 255.0f)));
					state.outlineColor = (alpha << 24) | (colorOpt.getAsInt() & 0xFFFFFF);
				}
			}
		} else {
			if (EntityPerceptionHelper.isWithinClosedRange(entity, viewer, 48.0)) {
				OptionalInt outlineOpt = EntityPerceptionHelper.resolveOpenEyesOutline(entity);
				if (outlineOpt.isPresent()) {
					state.outlineColor = 0xFF000000 | (outlineOpt.getAsInt() & 0xFFFFFF);
				}
			}
			int tint = EntityPerceptionHelper.resolveOpenEyesTint(entity);
			if (tint != -1) {
				state.setData(CURSED_TINT_KEY, tint);
			}
		}
	}
}
