package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.utilities.Fullbright;
import dev.senlxng.skyblockmod.visuals.EndVisuals;
import dev.senlxng.skyblockmod.visuals.FocusMode;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After Minecraft fills in the lightmap values: End Visuals darkens them in the End, Focus
 * Mode darkens them anywhere, then Fullbright (if on) brightens them. Fullbright wins when both are on.
 */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapExtractorMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void polychrome$darkenEnd(LightmapRenderState state, float partialTick, CallbackInfo ci) {
		EndVisuals.darken(state);
		FocusMode.darken(state);
		Fullbright.apply(state);
	}
}
