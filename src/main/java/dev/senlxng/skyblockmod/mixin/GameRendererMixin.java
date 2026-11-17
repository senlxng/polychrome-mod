package dev.senlxng.skyblockmod.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import dev.senlxng.skyblockmod.visuals.Glossy;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Glossy Look: runs our screen effect after the world is drawn but before the depth buffer is
 * cleared for the hand (the effect needs that depth). Fabric has no event at this point.
 * When the Glossy Look is off this is one null check per frame.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Final
	private CrossFrameResourcePool resourcePool;

	@Inject(method = "renderLevel", at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V",
			ordinal = 0))
	private void polychrome$glossy(DeltaTracker deltaTracker, CallbackInfo ci) {
		Glossy.process(minecraft, resourcePool);
	}
}
