package dev.senlxng.skyblockmod.foraging;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Foraging text helpers. Pure Java; text without colour codes. */
public final class ForagingText {
	private static final Pattern COOLDOWN = Pattern.compile("Cooldown: ([\\d.]+)s");
	private static final Pattern FORTUNE = Pattern.compile("^Foraging Fortune: \\+?([\\d,.]+)");

	private ForagingText() {
	}

	/** True for a log item name ("Oak Log", "Enchanted Birch Log" is not raw: still counts, "Fig Log", "Mangrove Wood"). */
	public static boolean isLogItem(String name) {
		String n = name.toLowerCase(Locale.ROOT);
		return (n.endsWith(" log") || n.endsWith(" wood") || n.endsWith(" stem")) && !n.startsWith("enchanted");
	}

	/** Ability cooldown in seconds from an item's lore ("Cooldown: 2s"), NaN if none. */
	public static double cooldown(List<String> lore) {
		for (String l : lore) {
			Matcher m = COOLDOWN.matcher(l);
			if (m.find()) {
				return Double.parseDouble(m.group(1));
			}
		}
		return Double.NaN;
	}

	/** Foraging Fortune an item gives, 0 if none. */
	public static double fortune(List<String> lore) {
		for (String l : lore) {
			Matcher m = FORTUNE.matcher(l.trim());
			if (m.find()) {
				return Double.parseDouble(m.group(1).replace(",", ""));
			}
		}
		return 0;
	}
}
