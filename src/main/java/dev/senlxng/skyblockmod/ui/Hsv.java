package dev.senlxng.skyblockmod.ui;

/** Hue / saturation / brightness colour maths for the colour picker. Pure Java. */
public final class Hsv {
	private Hsv() {
	}

	/** RGB (alpha ignored) to {h, s, v}, each 0..1, written into {@code out}. */
	public static void fromRgb(int rgb, float[] out) {
		float r = ((rgb >> 16) & 0xFF) / 255f;
		float g = ((rgb >> 8) & 0xFF) / 255f;
		float b = (rgb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float d = max - min;
		float h;
		if (d == 0) {
			h = 0;
		} else if (max == r) {
			h = ((g - b) / d) % 6;
		} else if (max == g) {
			h = (b - r) / d + 2;
		} else {
			h = (r - g) / d + 4;
		}
		h /= 6;
		if (h < 0) {
			h += 1;
		}
		out[0] = h;
		out[1] = max == 0 ? 0 : d / max;
		out[2] = max;
	}

	/** {h, s, v} (0..1) to an opaque ARGB colour. */
	public static int toRgb(float h, float s, float v) {
		h = (h % 1f + 1f) % 1f * 6f;
		s = clamp(s);
		v = clamp(v);
		int i = (int) Math.floor(h);
		float f = h - i;
		float p = v * (1 - s);
		float q = v * (1 - s * f);
		float t = v * (1 - s * (1 - f));
		float r;
		float g;
		float b;
		switch (i % 6) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return 0xFF000000 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
	}

	private static float clamp(float f) {
		return f < 0 ? 0 : (f > 1 ? 1 : f);
	}
}
