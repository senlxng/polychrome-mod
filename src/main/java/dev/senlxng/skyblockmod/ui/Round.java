package dev.senlxng.skyblockmod.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Slightly rounded rectangles (the user asked for "rounded corners a bit", 0.5.7): the two rows
 * at the top and bottom are pulled in by 2 and 1 pixels. Made of plain fills, so it costs the
 * same as a square box. Used by the Forge Helper only; the rest of the mod stays square.
 */
public final class Round {
	private Round() {
	}

	public static void fill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int c) {
		if (x1 - x0 < 6 || y1 - y0 < 6) {
			g.fill(x0, y0, x1, y1, c);
			return;
		}
		g.fill(x0 + 2, y0, x1 - 2, y0 + 1, c);
		g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, c);
		g.fill(x0, y0 + 2, x1, y1 - 2, c);
		g.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, c);
		g.fill(x0 + 2, y1 - 1, x1 - 2, y1, c);
	}

	/** A 1-pixel rounded outline. */
	public static void outline(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int c) {
		g.fill(x0 + 2, y0, x1 - 2, y0 + 1, c);
		g.fill(x0 + 2, y1 - 1, x1 - 2, y1, c);
		g.fill(x0, y0 + 2, x0 + 1, y1 - 2, c);
		g.fill(x1 - 1, y0 + 2, x1, y1 - 2, c);
		g.fill(x0 + 1, y0 + 1, x0 + 2, y0 + 2, c);
		g.fill(x1 - 2, y0 + 1, x1 - 1, y0 + 2, c);
		g.fill(x0 + 1, y1 - 2, x0 + 2, y1 - 1, c);
		g.fill(x1 - 2, y1 - 2, x1 - 1, y1 - 1, c);
	}
}
