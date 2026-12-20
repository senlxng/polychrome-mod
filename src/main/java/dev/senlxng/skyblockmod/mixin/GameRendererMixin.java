package dev.senlxng.skyblockmod.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import dev.senlxng.skyblockmod.visuals.Glossy;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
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

	@Inject(method = "render3dHud", at = @At(value = "INVOKE",
			target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;clearDepthTexture(Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V",
			ordinal = 0))
	private void polychrome$glossy(CameraRenderState camera, PlayerRenderState player, OptionsRenderState options, boolean flag,
			CallbackInfo ci) {
		Glossy.process(minecraft, resourcePool);
	}
}
