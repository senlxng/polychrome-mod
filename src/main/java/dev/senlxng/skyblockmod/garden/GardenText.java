package dev.senlxng.skyblockmod.garden;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small text helpers for Garden readers. Pure Java. */
public final class GardenText {
	private static final Pattern DURATION = Pattern.compile("(?:(\\d+)h)?\\s*(?:(\\d+)m)?\\s*(?:(\\d+)s)?");

	private GardenText() {
	}

	/** "1h 2m 3s", "3m 4s", "12m", "45s" (spaces optional) -> seconds; NaN if there's no time. */
	public static double parseDuration(String s) {
		if (s == null) {
			return Double.NaN;
		}
		Matcher m = DURATION.matcher(s);
		while (m.find()) {
			if (m.group(1) == null && m.group(2) == null && m.group(3) == null) {
				continue;
			}
			long h = m.group(1) == null ? 0 : Long.parseLong(m.group(1));
			long min = m.group(2) == null ? 0 : Long.parseLong(m.group(2));
			long sec = m.group(3) == null ? 0 : Long.parseLong(m.group(3));
			return h * 3600 + min * 60 + sec;
		}
		return Double.NaN;
	}

	/** The number after "Key: " ("Fuel: 20k" -> 20000, "Farming Fortune: ☘1,234" -> 1234), NaN if none. */
	public static double valueAfterColon(String line) {
		int c = line.indexOf(':');
		if (c < 0) {
			return Double.NaN;
		}
		int i = c + 1;
		while (i < line.length() && !Character.isDigit(line.charAt(i)) && line.charAt(i) != '-') {
			i++;
		}
		if (i >= line.length()) {
			return Double.NaN;
		}
		return TextUtil.parseCompact(line.substring(i).trim().split(" ")[0]);
	}

	/** Roman or plain number ("XIV" -> 14, "12" -> 12), -1 if neither. */
	public static int level(String s) {
		return TextUtil.parseLevel(s);
	}
}
