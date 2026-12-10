package dev.senlxng.skyblockmod.mining;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Glacite Mineshaft types, pure Java. Inside a shaft Hypixel's sidebar shows a short code such as
 * {@code JADE_1}, {@code TOPA_2} or {@code RUBY_C} (a crystal shaft); every shaft of one type has
 * the same layout, so a route made in one works in all of them.
 */
public final class Mineshafts {
	/** Any crystal shaft ("RUBY_C", "ONYX_C", ...). */
	public static final String CRYSTAL = "CRYSTAL";

	private static final Map<String, String> GEMS = Map.ofEntries(
			Map.entry("TOPA", "Topaz"), Map.entry("SAPP", "Sapphire"), Map.entry("AMET", "Amethyst"),
			Map.entry("AMBE", "Amber"), Map.entry("JADE", "Jade"), Map.entry("RUBY", "Ruby"),
			Map.entry("ONYX", "Onyx"), Map.entry("AQUA", "Aquamarine"), Map.entry("CITR", "Citrine"),
			Map.entry("PERI", "Peridot"), Map.entry("JASP", "Jasper"), Map.entry("OPAL", "Opal"),
			Map.entry("TITA", "Titanium"), Map.entry("UMBE", "Umber"), Map.entry("TUNG", "Tungsten"),
			Map.entry("FAIR", "Vanguard"));
	private static final Pattern CODE = Pattern.compile("(?<![A-Za-z0-9])([A-Z]{4})_([0-9C])(?![A-Za-z0-9])");

	private Mineshafts() {
	}

	/** The shaft code in a colour-free sidebar line, or null. */
	public static String code(String line) {
		if (line == null || line.length() < 6) {
			return null;
		}
		Matcher m = CODE.matcher(line);
		while (m.find()) {
			if (GEMS.containsKey(m.group(1))) {
				return m.group(1) + "_" + m.group(2);
			}
		}
		return null;
	}

	/** "Jade 1", "Ruby Crystal", "Umber"; the code itself if unknown. */
	public static String displayName(String code) {
		if (code == null || code.isEmpty()) {
			return "";
		}
		if (CRYSTAL.equals(code)) {
			return "Crystal (any)";
		}
		int u = code.indexOf('_');
		String gem = u > 0 ? GEMS.get(code.substring(0, u)) : null;
		if (gem == null) {
			return code;
		}
		String n = code.substring(u + 1);
		if (n.equals("C")) {
			return gem + " Crystal";
		}
		boolean single = gem.equals("Jasper") || gem.equals("Opal") || gem.equals("Titanium") || gem.equals("Umber")
				|| gem.equals("Tungsten") || gem.equals("Vanguard");
		return single ? gem : gem + " " + n;
	}

	/** Does a route made for {@code routeArea} belong in the shaft {@code here}? */
	public static boolean fits(String routeArea, String here) {
		if (routeArea == null || routeArea.isEmpty()) {
			return true;
		}
		if (here == null) {
			return false;
		}
		return routeArea.equals(here) || (CRYSTAL.equals(routeArea) && here.endsWith("_C"));
	}

	/** How well a route fits: 2 = made for this exact shaft, 1 = a crystal route in a crystal shaft, 0 = no. */
	public static int fitScore(String routeArea, String here) {
		if (here == null || routeArea == null || routeArea.isEmpty()) {
			return 0;
		}
		return routeArea.equals(here) ? 2 : fits(routeArea, here) ? 1 : 0;
	}
}
