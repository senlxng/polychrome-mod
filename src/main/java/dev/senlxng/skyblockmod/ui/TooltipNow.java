package dev.senlxng.skyblockmod.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a tooltip right now, on a new layer, so it's on top of everything drawn so far. Panels
 * drawn in Fabric's "after render" event come after the screen has already drawn its queued
 * tooltip, so {@code setTooltipForNextFrame} from there ends up underneath them (or a frame
 * late). The item's lines come the normal way, so other features' lines (prices, Tooltip Scroll)
 * are included.
 */
public final class TooltipNow {
	private TooltipNow() {
	}

	public static void item(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y) {
		List<Component> lines = Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
		List<ClientTooltipComponent> parts = new ArrayList<>(lines.size() + 1);
		for (Component line : lines) {
			parts.add(ClientTooltipComponent.create(line.getVisualOrderText()));
		}
		stack.getTooltipImage().ifPresent(img -> parts.add(parts.isEmpty() ? 0 : 1, ClientTooltipComponent.create(img)));
		g.nextStratum();
		g.tooltip(font, parts, x, y, DefaultTooltipPositioner.INSTANCE, stack.get(DataComponents.TOOLTIP_STYLE), false);
	}

	public static void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y) {
		g.nextStratum();
		g.tooltip(font, List.of(ClientTooltipComponent.create(text.getVisualOrderText())), x, y,
				DefaultTooltipPositioner.INSTANCE, null, false);
	}
}
