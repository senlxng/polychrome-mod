package dev.senlxng.skyblockmod.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import dev.senlxng.skyblockmod.utilities.GuiScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.WindowRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * GUI Scale (0.5.17): Minecraft builds the GUI projection and scissor boxes from the whole GUI
 * scale; with a half step on they use the real scale instead (one boolean check when off).
 * When the GUI is drawn into something other than the window (another mod's off-screen picture),
 * the scissor falls back to Minecraft's own.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
	@ModifyArg(method = "draw", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/Projection;setupOrtho(FFFFZ)V"), index = 2)
	private float polychrome$orthoWidth(float w) {
		return GuiScale.active() ? (float) (w * GuiScale.appliedInt / GuiScale.applied) : w;
	}

	@ModifyArg(method = "draw", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/Projection;setupOrtho(FFFFZ)V"), index = 3)
	private float polychrome$orthoHeight(float h) {
		return GuiScale.active() ? (float) (h * GuiScale.appliedInt / GuiScale.applied) : h;
	}

	@Inject(method = "enableScissor", at = @At("HEAD"), cancellable = true)
	private void polychrome$scissor(ScreenRectangle r, RenderPass pass, CallbackInfo ci) {
		if (!GuiScale.active()) {
			return;
		}
		WindowRenderState w = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState;
		double s = GuiScale.applied;
		int left = (int) Math.floor(r.left() * s);
		int top = (int) Math.floor(r.top() * s);
		int right = (int) Math.min(Math.ceil(r.right() * s), w.width);
		int bottom = (int) Math.min(Math.ceil(r.bottom() * s), w.height);
		try {
			pass.enableScissor(left, w.height - bottom, Math.max(0, right - left), Math.max(0, bottom - top));
			ci.cancel();
		} catch (IllegalArgumentException e) {
			// The GUI is being drawn into something smaller than the window (another mod's own
			// picture, e.g. Nebula's): our window-sized box doesn't fit, so let Minecraft clip it
			// the normal way instead of crashing (crash 2026-12-09).
			dev.senlxng.skyblockmod.QuietLog.warnOnce("gui-scale-scissor",
					"GUI Scale: another mod draws the GUI off-window; using normal clipping there", null);
		}
	}
}
