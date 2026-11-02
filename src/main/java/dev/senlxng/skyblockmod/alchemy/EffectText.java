package dev.senlxng.skyblockmod.alchemy;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads effect times (God Potion, Booster Cookie, potion effects) from text. Pure Java; pass
 * text without colour codes. Formats written from memory (unverified live):
 * <pre>
 * Tab list footer:   "Active Effects" / "You have 3 active effects. Use "/effects" to see them!"
 *                    "God Potion: 1d 2h 3m" / "Cookie Buff" / "3d 4h 12m" or "Not active! ..."
 * Tab widgets:       "Active Effects:" then " Speed V 12:34"; "Cookie Buff:" then " 3d 4h"
 * /effects menu:     item "Speed V", lore "Remaining: 12:34:56"
 * </pre>
 */
public final class EffectText {
	public static final String COOKIE = "Booster Cookie";
	public static final String GOD_POTION = "God Potion";

	private static final Pattern UNIT = Pattern.compile(
			"(\\d+)\\s*(d|h|m|s|days?|hours?|minutes?|mins?|seconds?|secs?)\\b", Pattern.CASE_INSENSITIVE);
	private static final Pattern UNITS_ONLY = Pattern.compile(
			"^(?:\\d+\\s*(?:d|h|m|s|days?|hours?|minutes?|mins?|seconds?|secs?)\\b[,\\s]*)+$", Pattern.CASE_INSENSITIVE);
	private static final Pattern CLOCK = Pattern.compile("^(\\d+):(\\d\\d)(?::(\\d\\d))?(?::(\\d\\d))?$");
	/** "Name: time" or "Name time" where time is at the end. */
	private static final Pattern NAMED = Pattern.compile(
			"^(.+?)[:\\s]\\s*((?:\\d+\\s*(?:d|h|m|s|days?|hours?|minutes?|mins?|seconds?|secs?)\\b[,\\s]*)+|\\d+(?::\\d\\d){1,3})$",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern REMAINING = Pattern.compile(
			"^(?:Remaining|Time Left|Duration|Expires in)[:\\s]+(.+)$", Pattern.CASE_INSENSITIVE);

	private EffectText() {
	}

	/** "1d 2h 3m 4s", "3 days, 4 hours", "12:34", "1:02:03" -> seconds; NaN if not a time. */
	public static double duration(String s) {
		if (s == null) {
			return Double.NaN;
		}
		String t = s.trim();
		Matcher c = CLOCK.matcher(t);
		if (c.matches()) {
			long a = Long.parseLong(c.group(1));
			long b = Long.parseLong(c.group(2));
			if (c.group(3) == null) {
				return a * 60 + b; // mm:ss
			}
			long d = Long.parseLong(c.group(3));
			if (c.group(4) == null) {
				return a * 3600 + b * 60 + d; // h:mm:ss
			}
			return a * 86_400 + b * 3600 + d * 60 + Long.parseLong(c.group(4)); // d:hh:mm:ss
		}
		if (!UNITS_ONLY.matcher(t).matches()) {
			return Double.NaN;
		}
		Matcher m = UNIT.matcher(t);
		double total = 0;
		while (m.find()) {
			long n = Long.parseLong(m.group(1));
			char u = Character.toLowerCase(m.group(2).charAt(0));
			total += switch (u) {
				case 'd' -> n * 86_400;
				case 'h' -> n * 3600;
				case 'm' -> n * 60;
				default -> n;
			};
		}
		return total;
	}

	/** One line "Name 12:34" / "Name: 1d 2h": puts name -> seconds into {@code out}. False if no time. */
	public static boolean line(String raw, Map<String, Double> out) {
		String s = raw.trim();
		Matcher m = NAMED.matcher(s);
		if (!m.matches()) {
			return false;
		}
		double sec = duration(m.group(2));
		String name = m.group(1).trim();
		if (Double.isNaN(sec) || name.isEmpty() || name.length() > 40) {
			return false;
		}
		out.put(normalise(name), sec);
		return true;
	}

	/**
	 * Footer or widget text, line by line: effect lines under "Active Effects", the cookie time
	 * under "Cookie Buff" ("Not active" = 0 s left).
	 */
	public static void read(List<String> lines, Map<String, Double> out) {
		String section = "";
		for (String raw : lines) {
			String l = raw.trim();
			if (l.isEmpty()) {
				continue;
			}
			String low = l.toLowerCase(Locale.ROOT);
			if (low.startsWith("active effects")) {
				section = "effects";
				continue;
			}
			if (low.startsWith("cookie buff")) {
				section = "cookie";
				// "Cookie Buff: 3d 4h" on one line
				int colon = l.indexOf(':');
				if (colon > 0) {
					double sec = duration(l.substring(colon + 1));
					if (!Double.isNaN(sec)) {
						out.put(COOKIE, sec);
					}
				}
				continue;
			}
			if (section.equals("cookie")) {
				if (low.startsWith("not active")) {
					out.put(COOKIE, 0.0);
					section = "";
				} else {
					double sec = duration(l);
					if (!Double.isNaN(sec)) {
						out.put(COOKIE, sec);
						section = "";
					}
				}
				continue;
			}
			if (section.equals("effects")) {
				line(l, out);
			}
		}
	}

	/** An /effects menu item: its name and the first "Remaining: ..." lore line. NaN if none. */
	public static double menuRemaining(List<String> lore) {
		for (String raw : lore) {
			Matcher m = REMAINING.matcher(raw.trim());
			if (m.matches()) {
				double sec = duration(m.group(1));
				if (!Double.isNaN(sec)) {
					return sec;
				}
			}
		}
		return Double.NaN;
	}

	/** Same name for the same effect from any source. */
	public static String normalise(String name) {
		String n = name.trim();
		if (n.endsWith(":")) {
			n = n.substring(0, n.length() - 1).trim();
		}
		String low = n.toLowerCase(Locale.ROOT);
		if (low.startsWith("god potion")) {
			return GOD_POTION;
		}
		if (low.startsWith("booster cookie") || low.startsWith("cookie buff")) {
			return COOKIE;
		}
		return n;
	}

	public static boolean important(String name) {
		return name.equals(COOKIE) || name.equals(GOD_POTION);
	}

	/** "3d 4h", "4h 12m", "12m 30s", "45s". */
	public static String format(double seconds) {
		if (Double.isNaN(seconds) || seconds < 0) {
			return "?";
		}
		long s = Math.round(seconds);
		long d = s / 86_400;
		long h = (s % 86_400) / 3600;
		long m = (s % 3600) / 60;
		long sec = s % 60;
		if (d > 0) {
			return d + "d " + h + "h";
		}
		if (h > 0) {
			return h + "h " + m + "m";
		}
		if (m > 0) {
			return m + "m " + sec + "s";
		}
		return sec + "s";
	}
}
