package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.ui.StorageOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Big storage view (0.5.21): instead of the chest picture, draw every storage page (after the usual
 * blur / dim, before the real slots so the open page's items sit on top).
 */
@Mixin(ContainerScreen.class)
public abstract class ContainerScreenMixin {
	@Inject(method = "extractBackground", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"),
			cancellable = true)
	private void polychrome$storageView(GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
		StorageOverlay o = StorageOverlay.active;
		if (o != null && o.screen == (Object) this) {
			o.drawBackground(g, mx, my);
			ci.cancel();
		}
	}
}
