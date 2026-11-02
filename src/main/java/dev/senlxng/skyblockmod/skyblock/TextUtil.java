package dev.senlxng.skyblockmod.skyblock;

/**
 * Small text helpers for scoreboard / tab list / chat lines. Pure Java (no Minecraft),
 * so they can be unit-tested.
 */
public final class TextUtil {
	private TextUtil() {
	}

	/**
	 * Removes colour codes (§x), the emoji Hypixel hides in scoreboard lines to keep them
	 * unique, zero-width characters, and extra spaces. Returns "" for null.
	 */
	public static String clean(String s) {
		if (s == null || s.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder(s.length());
		boolean pendingSpace = false;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '§') {
				i++; // skip the code character too
				continue;
			}
			if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
				pendingSpace = sb.length() > 0;
				continue;
			}
			if (Character.isSurrogate(c) || isJunk(c)) {
				continue; // emoji (outside the basic plane) and known filler symbols
			}
			if (pendingSpace) {
				sb.append(' ');
				pendingSpace = false;
			}
			sb.append(c);
		}
		return sb.toString();
	}

	/**
	 * Like {@link #clean} but keeps the "§" colour codes, for showing a line in its colours:
	 * removes the hidden emoji, zero-width characters and doubled spaces.
	 */
	public static String cleanKeepColors(String s) {
		if (s == null || s.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder(s.length());
		boolean pendingSpace = false;
		boolean visible = false;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '§' && i + 1 < s.length()) {
				if (pendingSpace) {
					sb.append(' '); // keep "Purse: §6..." as it is, not "Purse:§6 ..."
					pendingSpace = false;
				}
				sb.append(c).append(s.charAt(++i));
				continue;
			}
			if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
				pendingSpace = visible;
				continue;
			}
			if (Character.isSurrogate(c) || isJunk(c)) {
				continue;
			}
			if (pendingSpace) {
				sb.append(' ');
				pendingSpace = false;
			}
			sb.append(c);
			visible = true;
		}
		return sb.toString();
	}

	private static boolean isJunk(char c) {
		int type = Character.getType(c);
		return type == Character.FORMAT // zero-width joiners etc.
				|| type == Character.CONTROL
				|| type == Character.PRIVATE_USE
				|| c == '⚽' // ⚽ - one of Hypixel's filler emoji that is in the basic plane
				|| c == '️'; // emoji variation selector
	}

	/**
	 * Reads a number like "1,234,567.5" starting at {@code from}. Commas are ignored,
	 * reading stops at the first other character. Returns NaN if there is no number.
	 */
	public static double parseNumber(String s, int from) {
		if (s == null) {
			return Double.NaN;
		}
		int i = from;
		int len = s.length();
		while (i < len && s.charAt(i) == ' ') {
			i++;
		}
		boolean negative = i < len && s.charAt(i) == '-';
		if (negative) {
			i++;
		}
		long whole = 0;
		double fraction = 0;
		double scale = 0.1;
		boolean digits = false;
		boolean afterDot = false;
		for (; i < len; i++) {
			char c = s.charAt(i);
			if (c >= '0' && c <= '9') {
				digits = true;
				if (afterDot) {
					fraction += (c - '0') * scale;
					scale /= 10;
				} else {
					if (whole > 100_000_000_000_000_000L) {
						return Double.NaN; // nonsense, not a SkyBlock number (and avoids overflow)
					}
					whole = whole * 10 + (c - '0');
				}
			} else if (c == ',' && !afterDot) {
				// thousands separator
			} else if (c == '.' && !afterDot) {
				afterDot = true;
			} else {
				break;
			}
		}
		if (!digits) {
			return Double.NaN;
		}
		double v = whole + fraction;
		return negative ? -v : v;
	}

	/**
	 * Reads a number that may end in k / M / B, like "300k" or "1.5M" (whole string, spaces
	 * around it allowed). Returns NaN if it isn't a number.
	 */
	public static double parseCompact(String s) {
		if (s == null) {
			return Double.NaN;
		}
		String t = s.trim();
		if (t.isEmpty()) {
			return Double.NaN;
		}
		double mult = 1;
		char last = t.charAt(t.length() - 1);
		switch (last) {
			case 'k', 'K' -> mult = 1_000;
			case 'm', 'M' -> mult = 1_000_000;
			case 'b', 'B' -> mult = 1_000_000_000;
			default -> {
			}
		}
		if (mult != 1) {
			t = t.substring(0, t.length() - 1);
		}
		for (int i = 0; i < t.length(); i++) {
			char c = t.charAt(i);
			if (!(c >= '0' && c <= '9') && c != ',' && c != '.' && !(c == '-' && i == 0)) {
				return Double.NaN; // something other than a plain number
			}
		}
		return parseNumber(t, 0) * mult;
	}

	/** "1h 05m", "6m 12s", "45s". */
	public static String formatDuration(double seconds) {
		if (Double.isNaN(seconds) || seconds < 0) {
			return "?";
		}
		long s = Math.round(seconds);
		if (s >= 100 * 3600) {
			return ">99h";
		}
		long h = s / 3600;
		long m = (s % 3600) / 60;
		long sec = s % 60;
		if (h > 0) {
			return h + "h " + (m < 10 ? "0" : "") + m + "m";
		}
		if (m > 0) {
			return m + "m " + (sec < 10 ? "0" : "") + sec + "s";
		}
		return sec + "s";
	}

	/** "1234567" -> "1.2M", "45300" -> "45.3k", "999" -> "999". */
	public static String formatCompact(double v) {
		if (Double.isNaN(v)) {
			return "?";
		}
		double a = Math.abs(v);
		if (a >= 1_000_000_000) {
			return oneDecimal(v / 1_000_000_000) + "B";
		}
		if (a >= 1_000_000) {
			return oneDecimal(v / 1_000_000) + "M";
		}
		if (a >= 10_000) {
			return oneDecimal(v / 1_000) + "k";
		}
		return formatNumber(Math.round(v));
	}

	private static String oneDecimal(double v) {
		long tenths = Math.round(v * 10);
		long whole = tenths / 10;
		long dec = Math.abs(tenths % 10);
		return dec == 0 ? Long.toString(whole) : whole + "." + dec;
	}

	/** "55" or roman "LV" -> 55. Returns -1 if it's neither. */
	public static int parseLevel(String s) {
		if (s == null || s.isEmpty()) {
			return -1;
		}
		if (Character.isDigit(s.charAt(0))) {
			double v = parseNumber(s, 0);
			return Double.isNaN(v) ? -1 : (int) v;
		}
		int total = 0;
		int prev = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			int v = switch (s.charAt(i)) {
				case 'I' -> 1;
				case 'V' -> 5;
				case 'X' -> 10;
				case 'L' -> 50;
				case 'C' -> 100;
				default -> -1;
			};
			if (v < 0) {
				return -1;
			}
			total += v < prev ? -v : v;
			prev = Math.max(prev, v);
		}
		return total;
	}

	/** Like {@link #parseNumber(String, int)} but reads right after {@code prefix}. */
	public static double numberAfter(String s, String prefix) {
		return parseNumber(s, prefix.length());
	}

	/** "1234567.5" -> "1,234,567.5". At most one decimal. */
	public static String formatNumber(double v) {
		if (Double.isNaN(v)) {
			return "?";
		}
		long tenths = Math.round(Math.abs(v) * 10);
		long whole = tenths / 10;
		int dec = (int) (tenths % 10);
		StringBuilder sb = new StringBuilder(24);
		if (v < 0 && tenths != 0) {
			sb.append('-');
		}
		String digits = Long.toString(whole);
		int first = digits.length() % 3;
		if (first == 0) {
			first = 3;
		}
		sb.append(digits, 0, first);
		for (int i = first; i < digits.length(); i += 3) {
			sb.append(',').append(digits, i, i + 3);
		}
		if (dec != 0) {
			sb.append('.').append(dec);
		}
		return sb.toString();
	}
}
