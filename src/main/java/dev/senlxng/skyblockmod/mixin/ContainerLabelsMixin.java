package dev.senlxng.skyblockmod.mixin;

import dev.senlxng.skyblockmod.visuals.DarkMenus;
import dev.senlxng.skyblockmod.visuals.DarkPalette;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Dark Menus (0.5.17): menu titles ("Ender Chest", "Inventory") in a light colour on dark menus. */
@Mixin({AbstractContainerScreen.class, InventoryScreen.class})
public abstract class ContainerLabelsMixin {
	@ModifyArg(method = "extractLabels", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
			index = 4)
	private int polychrome$lightLabel(int color) {
		return DarkMenus.on && color == DarkPalette.VANILLA_LABEL ? DarkPalette.LABEL : color;
	}
}
