package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.utilities.Zoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Zoom: while zoomed, the mouse wheel changes the zoom (instead of the hotbar slot) and
 * turning is slowed down so aiming stays steady. Does nothing when not zoomed.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Shadow
	private double accumulatedDX;
	@Shadow
	private double accumulatedDY;

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void polychrome$zoomScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
		if (Zoom.enabled && Zoom.scroll(yOffset)) {
			ci.cancel();
		}
	}

	@Inject(method = "turnPlayer", at = @At("HEAD"))
	private void polychrome$zoomSensitivity(double movementTime, CallbackInfo ci) {
		if (Zoom.enabled) {
			double scale = Zoom.mouseScale();
			if (scale != 1) {
				accumulatedDX *= scale;
				accumulatedDY *= scale;
			}
		}
	}
}
