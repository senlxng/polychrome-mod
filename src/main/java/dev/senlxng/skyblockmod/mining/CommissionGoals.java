package dev.senlxng.skyblockmod.mining;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How many of something each commission needs ("Lava Springs Mithril" = 250), so progress can
 * show as "112/250" instead of "45%". The tab list only gives percent, so goals are learned from
 * the Commissions menu (an item whose name or lore names the commission and whose lore has an
 * "x/y" count); until then the counts from the wiki's Commissions page are used. Commissions
 * without a count (Raffle, Goblin Raid) stay as percent. Pure Java.
 */
public final class CommissionGoals {
	private static final Pattern COUNT = Pattern.compile("(\\d[\\d,]*)\\s*/\\s*(\\d[\\d,]*)");

	private final Map<String, Integer> goals = new HashMap<>();
	private boolean dirty;

	private static String key(String name) {
		return name.trim().toLowerCase(Locale.ROOT);
	}

	/** Goal for a commission (Dwarven Mines numbers), or 0 if unknown. */
	public int goal(String name) {
		return goal(name, false);
	}

	/**
	 * Goal for a commission, or 0 if unknown: learned from the menu first, else the wiki's
	 * number. {@code hollows}: in the Crystal Hollows, where "Goblin Slayer" is 13, not 100.
	 */
	public int goal(String name, boolean hollows) {
		Integer g = goals.get(key(name));
		if (g != null) {
			return g;
		}
		return builtIn(name, hollows);
	}

	/** The counts listed on the wiki's Commissions page (2026-11). */
	static int builtIn(String name, boolean hollows) {
		switch (name) {
			case "Mithril Miner": return 350;
			case "Titanium Miner": return 15;
			case "Goblin Slayer": return hollows ? 13 : 100;
			case "Glacite Walker Slayer": return 50;
			case "Treasure Hoarder Puncher": return 10;
			case "Star Sentry Puncher": return 10;
			case "Goblin Raid Slayer": return 20;
			case "Elusive Goblin Slayer": return 1;
			case "Lucky Raffle": return 20;
			case "2x Mithril Powder Collector": return 500;
			case "Mines Slayer": return 50;
			case "Automaton Slayer": return 13;
			case "Sludge Slayer": return 25;
			case "Team Treasurite Member Slayer": return 13;
			case "Yog Slayer": return 13;
			case "Chest Looter": return 3;
			case "Thyst Slayer": return 5;
			case "Hard Stone Miner": return 1000;
			case "Boss Corleone Slayer": return 1;
			case "Maniac Slayer": return 10;
			case "Corpse Looter": return 2;
			default: break;
		}
		if (name.endsWith(" Gemstone Collector")) {
			return 1000;
		}
		if (name.endsWith(" Collector") && !name.contains("Powder")) {
			return 1500; // Glacite Tunnels "[Material] Collector"
		}
		if (CommissionPlaces.zoneFor(name) != null) {
			if (name.endsWith(" Titanium")) {
				return 10;
			}
			if (name.endsWith(" Mithril")) {
				return 250;
			}
		}
		return 0;
	}

	/**
	 * Reads one menu item: if its name or a lore line is one of {@code names} and a lore line has
	 * "x/y", remembers y for that commission. Returns true if something was learned.
	 */
	public boolean learn(String itemName, List<String> lore, List<String> names) {
		String which = null;
		for (String n : names) {
			if (itemName.contains(n)) {
				which = n;
			}
			for (String l : lore) {
				if (l.trim().equals(n) || l.trim().startsWith(n + " ")) {
					which = n;
				}
			}
		}
		if (which == null) {
			return false;
		}
		for (String l : lore) {
			Matcher m = COUNT.matcher(l);
			if (m.find()) {
				int g = Integer.parseInt(m.group(2).replace(",", ""));
				if (g > 0 && g < 1_000_000 && !Integer.valueOf(g).equals(goals.get(key(which)))) {
					goals.put(key(which), g);
					dirty = true;
					return true;
				}
				return false;
			}
		}
		return false;
	}

	/** "112/250" when the goal is known, else "45%". */
	public String progress(String name, double percent, boolean count) {
		return progress(name, percent, count, false);
	}

	public String progress(String name, double percent, boolean count, boolean hollows) {
		int g = count ? goal(name, hollows) : 0;
		if (g > 0) {
			long done = Math.min(g, (long) Math.floor(percent / 100.0 * g + 1e-6));
			return done + "/" + g;
		}
		return (percent == Math.floor(percent) ? String.valueOf((long) percent) : String.valueOf(percent)) + "%";
	}

	public boolean takeDirty() {
		boolean d = dirty;
		dirty = false;
		return d;
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		goals.forEach(o::addProperty);
		return o;
	}

	public void fromJson(JsonObject o) {
		goals.clear();
		if (o != null) {
			for (String k : o.keySet()) {
				try {
					goals.put(k, o.get(k).getAsInt());
				} catch (RuntimeException ignored) {
					// bad entry: skip
				}
			}
		}
	}
}
