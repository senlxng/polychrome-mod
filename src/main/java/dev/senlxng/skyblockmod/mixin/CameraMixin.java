package dev.senlxng.skyblockmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.senlxng.skyblockmod.utilities.Zoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Zoom: narrows the field of view while the zoom key is held. Fabric has no FOV event. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float polychrome$zoom(float fov) {
		return Zoom.enabled ? Zoom.fov(fov) : fov;
	}
}
