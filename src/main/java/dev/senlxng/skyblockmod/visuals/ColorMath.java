package dev.senlxng.skyblockmod.visuals;

/** ARGB colour helpers for End Visuals. Pure Java. */
public final class ColorMath {
	private ColorMath() {
	}

	/**
	 * Scales a colour's red, green and blue by {@code strength} (0..1) and makes it opaque.
	 * For an additive glow this is its brightness: 0 adds nothing, 1 adds the full colour.
	 */
	public static int scale(int color, float strength) {
		float s = Math.max(0, Math.min(1, strength));
		int r = Math.round(((color >> 16) & 0xFF) * s);
		int g = Math.round(((color >> 8) & 0xFF) * s);
		int b = Math.round((color & 0xFF) * s);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}
}
