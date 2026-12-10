package dev.senlxng.skyblockmod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.senlxng.skyblockmod.utilities.NoFire;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No Fire Overlay (0.5.21): skip the flames drawn over the screen while burning. One boolean check. */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
	@Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
	private static void polychrome$noFire(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
		if (NoFire.on) {
			NoFire.skipped++;
			ci.cancel();
		}
	}
}
