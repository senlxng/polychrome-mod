package dev.senlxng.skyblockmod.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.senlxng.skyblockmod.utilities.GuiScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GUI Scale (0.5.17): lets the GUI size follow a half-step scale like 2.5. */
@Mixin(Window.class)
public abstract class WindowMixin {
	@Shadow
	private int framebufferWidth;
	@Shadow
	private int framebufferHeight;
	@Shadow
	private int guiScaledWidth;
	@Shadow
	private int guiScaledHeight;

	/** The whole scale (items, pictures) becomes the half step rounded up, so they stay sharp. */
	@ModifyVariable(method = "setGuiScale", at = @At("HEAD"), argsOnly = true)
	private int polychrome$wholeScale(int scale) {
		double wanted = GuiScale.wanted;
		if (wanted <= 0) {
			GuiScale.applied = 0;
			return scale;
		}
		double s = GuiScale.fit(wanted, framebufferWidth, framebufferHeight);
		GuiScale.applied = s;
		GuiScale.appliedInt = (int) Math.ceil(s);
		return GuiScale.appliedInt;
	}

	@Inject(method = "setGuiScale", at = @At("TAIL"))
	private void polychrome$halfStepSize(int scale, CallbackInfo ci) {
		if (GuiScale.active()) {
			guiScaledWidth = GuiScale.scaledSize(framebufferWidth, GuiScale.applied);
			guiScaledHeight = GuiScale.scaledSize(framebufferHeight, GuiScale.applied);
		}
	}
}
