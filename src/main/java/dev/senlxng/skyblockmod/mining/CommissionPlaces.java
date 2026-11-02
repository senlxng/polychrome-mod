package dev.senlxng.skyblockmod.mining;

import java.util.Map;

/**
 * Which zone a commission sends you to: "Lava Springs Mithril" -> "Lava Springs",
 * "Goblin Slayer" -> "Goblin Burrows". Null when it can be done anywhere. Pure Java.
 */
public final class CommissionPlaces {
	private static final Map<String, String> SPECIAL = Map.of(
			"goblin slayer", "Goblin Burrows",
			"ice walker slayer", "Great Ice Wall",
			"treasure hoarder puncher", "Upper Mines",
			"goblin raid", "Goblin Burrows",
			"glacite walker slayer", "Glacite Tunnels");

	private CommissionPlaces() {
	}

	public static String zoneFor(String commission) {
		String c = commission.trim();
		String special = SPECIAL.get(c.toLowerCase(java.util.Locale.ROOT));
		if (special != null) {
			return special;
		}
		for (String suffix : new String[] {" Mithril", " Titanium", " Gemstone", " Glacite"}) {
			if (c.endsWith(suffix) && c.length() > suffix.length()) {
				return c.substring(0, c.length() - suffix.length()).trim(); // "Lava Springs Mithril"
			}
		}
		return null;
	}
}
