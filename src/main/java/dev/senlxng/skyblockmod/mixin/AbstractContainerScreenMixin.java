package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.ui.StorageOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Big storage view (0.5.21): the slots sit outside the old chest picture, so "clicked outside" (which drops
 * the held item) means outside the storage view's panels; the old "Ender Chest" / "Inventory" labels are
 * not drawn (each page has its own title).
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
	private void polychrome$outsideStorage(double x, double y, int left, int top, CallbackInfoReturnable<Boolean> cir) {
		StorageOverlay o = StorageOverlay.active;
		if (o != null && o.screen == (Object) this) {
			cir.setReturnValue(!o.insidePanels(x, y));
		}
	}

	@Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
	private void polychrome$noLabels(GuiGraphicsExtractor g, int mx, int my, CallbackInfo ci) {
		StorageOverlay o = StorageOverlay.active;
		if (o != null && o.screen == (Object) this) {
			ci.cancel();
		}
	}
}
