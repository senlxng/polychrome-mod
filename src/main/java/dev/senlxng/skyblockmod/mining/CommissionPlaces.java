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
			"glacite walker slayer", "Glacite Tunnels");

	/**
	 * Built-in spots for the Dwarven Mines areas (the Emissary in each one, from the Hypixel
	 * SkyBlock wiki, rounded), so a commission gets a marker before you've ever walked there.
	 * Areas without one here use the spot learned while walking (ZoneMap).
	 */
	private static final Map<String, double[]> DWARVEN = Map.of(
			"lava springs", new double[] {58, 198, -8},
			"cliffside veins", new double[] {42, 134, 22},
			"royal mines", new double[] {171, 150, 31},
			"rampart's quarry", new double[] {-73, 153, -11},
			"upper mines", new double[] {-132, 174, -50},
			"dwarven village", new double[] {-37, 200, -131});

	private CommissionPlaces() {
	}

	/** Built-in {x, y, z} of a Dwarven Mines area, or null. The array is shared: don't change it. */
	public static double[] dwarvenSpot(String zone) {
		return zone == null ? null : DWARVEN.get(zone.toLowerCase(java.util.Locale.ROOT));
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
