package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.hud.TextBoxElement;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Draws an info box just left of an open menu. If the gap is too narrow the box is shrunk to
 * fit (down to 60%), so it never covers the menu's slots unless the screen is tiny.
 */
public final class SideBox {
	private SideBox() {
	}

	public static void draw(GuiGraphicsExtractor g, Font font, AbstractContainerScreen<?> cs, TextBoxElement box) {
		if (!box.hasContent()) {
			return;
		}
		int w = box.width(false);
		int room = ContainerAccess.leftPos(cs) - 6;
		float scale = w <= room ? 1f : Math.max(0.6f, room / (float) w);
		int x = Math.max(2, ContainerAccess.leftPos(cs) - Math.round(w * scale) - 4);
		int y = ContainerAccess.topPos(cs);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		if (scale < 1f) {
			g.pose().scale(scale, scale);
		}
		box.render(g, font, false);
		g.pose().popMatrix();
	}
}
