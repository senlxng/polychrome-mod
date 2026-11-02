package dev.senlxng.skyblockmod.ui;

/** All GUI colours (ARGB) and colour helpers. See docs/STYLE.md. */
public final class Theme {
	public static final int BACKDROP = 0x99000000;
	public static final int PANEL = 0xC0101010;
	public static final int CARD = 0xA0000000;
	public static final int CARD_HOVER = 0xB0202020;
	public static final int BORDER = 0xFF555555;
	public static final int BORDER_FOCUS = 0xFFFFFFFF;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int TEXT_DIM = 0xFFA0A0A0;
	public static final int TEXT_DISABLED = 0xFF6A6A6A;
	public static final int ACCENT = 0xFFE85CC8;
	public static final int SEPARATOR = 0x40FFFFFF;

	public static final int TOGGLE_OFF_TRACK = 0xFF000000;
	public static final int TOGGLE_OFF_KNOB = 0xFF8A8A8A;
	public static final int TOGGLE_ON_KNOB = 0xFFFFFFFF;
	public static final int BAR_TRACK = 0x60000000;

	private Theme() {
	}

	/** Multiplies a colour's alpha by f (0..1). Used for fade-in. */
	public static int fade(int argb, float f) {
		int a = (int) ((argb >>> 24) * clamp01(f));
		return (a << 24) | (argb & 0x00FFFFFF);
	}

	/** Blends two colours channel by channel, t = 0 gives a, t = 1 gives b. */
	public static int lerp(int a, int b, float t) {
		t = clamp01(t);
		int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		return ((int) (aa + (ba - aa) * t) << 24)
				| ((int) (ar + (br - ar) * t) << 16)
				| ((int) (ag + (bg - ag) * t) << 8)
				| (int) (ab + (bb - ab) * t);
	}

	/** Text below ~4/255 alpha is drawn fully opaque by the font renderer, so keep a floor. */
	public static int textFade(int argb, float f) {
		int c = fade(argb, f);
		return (c >>> 24) < 8 ? 0 : c;
	}

	private static float clamp01(float f) {
		return f < 0 ? 0 : (f > 1 ? 1 : f);
	}
}
