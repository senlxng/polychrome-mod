package dev.senlxng.skyblockmod.scoreboard;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

/**
 * Rainbow Purse (0.1.2 / 0.5.27-alpha, animated in 0.5.28): above a threshold the purse amount on
 * the sidebar is drawn digit by digit, with colours and a bounce that change every frame. This class
 * is the pure maths (which line, colour and height of each digit at a time); the scoreboard box draws.
 */
public final class RainbowPurse {
	/** How the digits move. */
	public enum Bounce {
		OFF("Off"), WAVE("Wave"), HOP("All hop"), ONE_BY_ONE("One by one"), RIPPLE("Ripple from middle"),
		ZIGZAG("Zigzag"), JITTER("Jitter");

		public final String label;

		Bounce(String label) {
			this.label = label;
		}
	}

	/** How the digits are coloured. */
	public enum Colors {
		WAVE("Rainbow wave"), STILL("Still rainbow"), PULSE("Whole rainbow pulse"), GOLD("Gold");

		public final String label;

		Colors(String label) {
			this.label = label;
		}
	}

	/** The purse line split up: "Purse: " + "12,345,678" + " (+5)". */
	public record Split(String prefix, String number, String suffix) {
	}

	private RainbowPurse() {
	}

	/** The purse/piggy line split, or null if it isn't one or is below the threshold. */
	public static Split split(String line, double threshold) {
		String plain = TextUtil.clean(line);
		if (!plain.startsWith("Purse: ") && !plain.startsWith("Piggy: ")) {
			return null;
		}
		int start = 7;
		int end = start;
		while (end < plain.length() && (Character.isDigit(plain.charAt(end)) || plain.charAt(end) == ','
				|| plain.charAt(end) == '.')) {
			end++;
		}
		if (end == start) {
			return null;
		}
		double value;
		try {
			value = Double.parseDouble(plain.substring(start, end).replace(",", ""));
		} catch (NumberFormatException e) {
			return null;
		}
		if (value < threshold) {
			return null;
		}
		return new Split(plain.substring(0, start), plain.substring(start, end), plain.substring(end));
	}

	/** Colour (0xRRGGBB) of character i of n at time t (seconds; already times speed). */
	public static int color(Colors mode, int i, int n, double t) {
		double hue;
		switch (mode) {
			case GOLD:
				return 0xFFAA00;
			case STILL:
				hue = (double) i / Math.max(1, n);
				break;
			case PULSE:
				hue = t * 0.25;
				break;
			default: // WAVE: the rainbow slides along the number
				hue = (double) i / Math.max(6, n) - t * 0.5;
				break;
		}
		hue -= Math.floor(hue);
		return hsv(hue);
	}

	/** Upward offset in pixels (0..2.5, positive = up) of character i of n at time t. */
	public static float lift(Bounce mode, int i, int n, double t) {
		final double h = 2.5;
		switch (mode) {
			case WAVE:
				return (float) (h * 0.5 * (1 + Math.sin(t * 6 - i * 0.8)));
			case HOP:
				return (float) (h * Math.abs(Math.sin(t * 4)));
			case ONE_BY_ONE: {
				// One digit hops at a time, left to right, then a short rest
				double step = t * 8 % (n + 3);
				double d = step - i;
				return d >= 0 && d < 1 ? (float) (h * Math.sin(d * Math.PI)) : 0f;
			}
			case RIPPLE: {
				double mid = (n - 1) / 2.0;
				return (float) (h * Math.max(0, Math.sin(t * 6 - Math.abs(i - mid) * 1.1)));
			}
			case ZIGZAG:
				return (float) (h * 0.5 * (1 + Math.sin(t * 6) * (i % 2 == 0 ? 1 : -1)));
			case JITTER: {
				long frame = (long) Math.floor(t * 12);
				long x = frame * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L;
				x ^= x >>> 31;
				return (float) ((x & 3) * h / 3);
			}
			default:
				return 0f;
		}
	}

	private static int hsv(double h) {
		double hh = h * 6;
		int k = (int) hh % 6;
		double f = hh - Math.floor(hh);
		int up = (int) Math.round(255 * f);
		int down = 255 - up;
		int r;
		int g;
		int b;
		switch (k) {
			case 0: r = 255; g = up; b = 0; break;
			case 1: r = down; g = 255; b = 0; break;
			case 2: r = 0; g = 255; b = up; break;
			case 3: r = 0; g = down; b = 255; break;
			case 4: r = up; g = 0; b = 255; break;
			default: r = 255; g = 0; b = down; break;
		}
		// Slightly soft so it reads on the dark box
		r = 70 + r * 185 / 255;
		g = 70 + g * 185 / 255;
		b = 70 + b * 185 / 255;
		return r << 16 | g << 8 | b;
	}
}
