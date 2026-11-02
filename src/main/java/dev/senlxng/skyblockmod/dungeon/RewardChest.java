package dev.senlxng.skyblockmod.dungeon;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hypixel's dungeon reward chests (end of run, or later at Croesus): which menus they are,
 * what opening one costs, and essence stacks shown only by name. Pure Java; formats are from
 * known Hypixel text.
 */
public final class RewardChest {
	private static final String[] NAMES = {"Wood Chest", "Gold Chest", "Diamond Chest", "Emerald Chest",
			"Obsidian Chest", "Bedrock Chest"};
	/** "Wither Essence x20" / "Undead Essence x5". */
	private static final Pattern ESSENCE = Pattern.compile("^(\\w+) Essence x([\\d,]+)$");

	private RewardChest() {
	}

	/** The chest name if this menu title is a reward chest ("Gold Chest"), else null. */
	public static String chestName(String title) {
		String t = TextUtil.clean(title);
		for (String n : NAMES) {
			if (t.equals(n) || t.endsWith(" " + n)) {
				return n;
			}
		}
		return null;
	}

	/** True for the button item that opens the chest (its lore holds the cost). */
	public static boolean isOpenButton(String name) {
		return TextUtil.clean(name).equalsIgnoreCase("Open Reward Chest");
	}

	/**
	 * Coins it costs, read from the lines after "Cost" in the button's lore. "FREE" (or no
	 * coin line) = 0. A Dungeon Chest Key line is ignored here (its price isn't coins).
	 */
	public static double cost(List<String> lore) {
		boolean inCost = false;
		for (String raw : lore) {
			String line = TextUtil.clean(raw);
			if (line.equals("Cost")) {
				inCost = true;
				continue;
			}
			if (!inCost) {
				continue;
			}
			if (line.isEmpty()) {
				break;
			}
			if (line.toUpperCase(Locale.ROOT).startsWith("FREE")) {
				return 0;
			}
			if (line.endsWith("Coins")) {
				double v = TextUtil.parseNumber(line, 0);
				return Double.isNaN(v) ? 0 : v;
			}
		}
		return 0;
	}

	/** An essence stack by name: {bazaar id, count}, or null. "Wither Essence x20" -> {"ESSENCE_WITHER", "20"}. */
	public static String[] essence(String name) {
		Matcher m = ESSENCE.matcher(TextUtil.clean(name));
		if (!m.find()) {
			return null;
		}
		return new String[] {"ESSENCE_" + m.group(1).toUpperCase(Locale.ROOT), m.group(2).replace(",", "")};
	}
}
