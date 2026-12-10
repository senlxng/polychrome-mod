package dev.senlxng.skyblockmod.visuals;

/**
 * Dark Menus' colour maths (0.5.17): turns a vanilla menu picture dark. Vanilla menus are greys
 * (panel C6C6C6, light edge FFFFFF, shadow 555555, slot 8B8B8B, outline 000000); each grey keeps
 * its place relative to the panel grey, so the panel becomes {@code base} and the 3D edges and
 * slots stay visible. Coloured pixels are just dimmed. Pure Java.
 */
public final class DarkPalette {
	/** Vanilla's panel grey. */
	static final int PANEL = 0xC6;
	/** Text colour of menu titles in dark mode (vanilla's is 0xFF404040). */
	public static final int LABEL = 0xFFE0E0E0;
	public static final int VANILLA_LABEL = 0xFF404040;

	private DarkPalette() {
	}

	/** One ARGB pixel of a menu picture, darkened against {@code base} (the new panel colour). */
	public static int recolor(int argb, int base) {
		int a = argb >>> 24;
		if (a == 0) {
			return argb;
		}
		int r = (argb >> 16) & 0xFF;
		int g = (argb >> 8) & 0xFF;
		int b = argb & 0xFF;
		int max = Math.max(r, Math.max(g, b));
		int min = Math.min(r, Math.min(g, b));
		if (max - min <= 12) {
			int v = (r + g + b) / 3;
			return (a << 24) | (scale((base >> 16) & 0xFF, v) << 16) | (scale((base >> 8) & 0xFF, v) << 8) | scale(base & 0xFF, v);
		}
		return (a << 24) | ((r / 2) << 16) | ((g / 2) << 8) | (b / 2);
	}

	private static int scale(int baseChannel, int v) {
		return Math.min(255, baseChannel * v / PANEL);
	}
}
