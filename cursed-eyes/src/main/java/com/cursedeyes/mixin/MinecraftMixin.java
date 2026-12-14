package com.cursedeyes.mixin;

import com.cursedeyes.config.ConfigManager;
import com.cursedeyes.config.CursedEyesConfig;
import com.cursedeyes.config.SilhouetteStyle;
import com.cursedeyes.state.EntityPerceptionHelper;
import com.cursedeyes.state.VisionStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void cursedEyes$shouldAppearGlowing(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (!VisionStateManager.isWorldEffectActive()) {
			return;
		}
		Minecraft self = (Minecraft) (Object) this;
		Entity viewer = self.getCameraEntity();
		if (viewer == null) {
			return;
		}

		CursedEyesConfig cfg = ConfigManager.get();
		if (VisionStateManager.isClosedEyes()) {
			if (cfg.silhouetteStyle == SilhouetteStyle.SILHOUETTE_BOX) {
				return;
			}
			if (EntityPerceptionHelper.isWithinClosedRange(entity, viewer, cfg.perceptionRange)
				&& EntityPerceptionHelper.resolveClosedEyesColor(entity).isPresent()
				&& EntityPerceptionHelper.canPerceive(entity, viewer, cfg.seeThroughBlocks)) {
				cir.setReturnValue(true);
			}
		} else {
			if (EntityPerceptionHelper.isWithinClosedRange(entity, viewer, 48.0)
				&& EntityPerceptionHelper.resolveOpenEyesOutline(entity).isPresent()) {
				cir.setReturnValue(true);
			}
		}
	}
}
