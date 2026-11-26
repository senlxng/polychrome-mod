package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.ui.TooltipWindow;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Long item tooltips (big Hypixel lores) no longer run off the screen: only as many lines as
 * fit are shown, with "▲ 4 more" / "▼ 12 more" markers, and the mouse wheel scrolls through
 * the rest while you hover the item. In the item list, hold Shift while scrolling (the wheel
 * scrolls the list there). Shift + wheel works too (on macOS it arrives as a sideways scroll),
 * so the Shift-only lines (Raw Craft Cost parts, stack prices) can be scrolled while held. Registered last, so it sees every line other features added.
 */
public final class TooltipScrollModule extends Module implements TooltipListener, ScreenListener {
	public TooltipScrollModule() {
		super("tooltip_scroll", "Tooltip Scroll",
				"Long item tooltips fit on screen; scroll with the mouse wheel to read the rest", Category.ITEMS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		TooltipWindow.reset();
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		Minecraft mc = Minecraft.getInstance();
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?>)) {
			return;
		}
		TooltipWindow.apply(lines, mc.getWindow().getGuiScaledHeight(), System.currentTimeMillis());
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (screen instanceof AbstractContainerScreen<?>) {
			// macOS turns Shift + wheel into a sideways scroll (sy = 0, sx moves): count either
			ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, sx, sy) ->
					!(isEnabled() && TooltipWindow.scroll(sy != 0 ? sy : sx, System.currentTimeMillis())));
		}
	}
}
