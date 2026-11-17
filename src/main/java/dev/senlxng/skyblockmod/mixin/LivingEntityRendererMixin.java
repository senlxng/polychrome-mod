package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.highlight.MobGlow;
import dev.senlxng.skyblockmod.visuals.EndVisuals;
import dev.senlxng.skyblockmod.visuals.FocusMode;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * End Visuals + Mob Highlights: marks which mobs get a glow colour (and, in the End, raises
 * their light level). Only the mob's own render data changes, so it is drawn normally (depth-tested): nothing shows
 * through walls.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"))
	private void polychrome$markMob(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
		if (EndVisuals.active) {
			EndVisuals.markMob(entity, state);
		} else {
			state.setData(EndVisuals.TINTED, Boolean.FALSE);
		}
		if (FocusMode.active) {
			FocusMode.mark(entity, state);
		}
		MobGlow.mark(entity, state);
	}
}
