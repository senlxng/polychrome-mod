package dev.senlxng.skyblockmod.runes;

import java.util.Locale;

/**
 * Rune helpers. Runes come in levels I-III; fusing two runes of the same kind and level at
 * the Runic Pedestal gives one of the next level. Pure Java.
 */
public final class RuneText {
	public static final int MAX_LEVEL = 3;

	private RuneText() {
	}

	/** "ZAP" -> "Zap", "MUSIC_NOTE" -> "Music Note". */
	public static String name(String type) {
		if (type == null || type.isEmpty()) {
			return "";
		}
		StringBuilder b = new StringBuilder();
		for (String part : type.split("_")) {
			if (part.isEmpty()) {
				continue;
			}
			if (b.length() > 0) {
				b.append(' ');
			}
			b.append(part.charAt(0)).append(part.substring(1).toLowerCase(Locale.ROOT));
		}
		return b.toString();
	}

	public static String roman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> String.valueOf(n);
		};
	}

	/**
	 * Coins made by fusing two runes of one level into the next instead of buying it:
	 * {@code next - 2 * each}. NaN if a price is missing.
	 */
	public static double fusionProfit(double each, double next) {
		if (Double.isNaN(each) || Double.isNaN(next)) {
			return Double.NaN;
		}
		return next - 2 * each;
	}

	/** How many level-1 runes make one rune of {@code level} (1, 2, 4). */
	public static int baseRunesFor(int level) {
		return level < 1 ? 0 : 1 << (level - 1);
	}
}
