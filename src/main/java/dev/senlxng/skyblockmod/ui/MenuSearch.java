package dev.senlxng.skyblockmod.ui;

import java.util.Locale;
import java.util.Map;

/**
 * Menu search, pure Java. A feature matches when every word you type is found somewhere in
 * it: its name, its category, extra keywords (nicknames and its /polychrome command), the
 * names of its settings, its description or a setting's description. Small typos in names
 * still match ("fishin", "dungon"). Higher scores sort first; the hit says why it matched,
 * so the menu can show "Setting: Warn before" and jump to that setting.
 */
public final class MenuSearch {
	/** What one feature looks like to the search. All text as shown (any case). */
	public record Doc(String id, String name, String description, String category, String[] settingNames,
			String[] settingDescriptions) {
	}

	/**
	 * Why it matched: {@code setting} is the index of the matching setting (-1 if none),
	 * {@code reason} a short line to show ("Setting: Warn before", "Command: /polychrome pets"),
	 * or null when the name or description already explain it.
	 */
	public record Hit(int score, int setting, String reason) {
	}

	/** Nicknames and commands per module id, so people find things by the words they use. */
	static final Map<String, String> KEYWORDS = Map.ofEntries(
			Map.entry("carpentry", "/polychrome carpentry craft crafting"),
			Map.entry("pet_score", "/polychrome pets taming magic find"),
			Map.entry("pet_tracker", "taming level eta"),
			Map.entry("effects", "cookie booster god potion buff expire"),
			Map.entry("brewing", "alchemy potion brew stand"),
			Map.entry("runes", "runecrafting fuse fusion"),
			Map.entry("drop_log", "/polychrome drops rare drop rng"),
			Map.entry("sea_creatures", "/polychrome fishing scc"),
			Map.entry("trophy_fish", "/polychrome trophy"),
			Map.entry("hotspots", "/polychrome hotspots /polychrome note"),
			Map.entry("crystal_hollows", "/polychrome ch ch waypoints"),
			Map.entry("waypoints", "/polychrome waypoint /polychrome share coords coordinates beam"),
			Map.entry("chat", "/polychrome filter spam hide messages"),
			Map.entry("mob_highlight", "/polychrome highlight esp glow outline"),
			Map.entry("item_finder", "/polychrome find search inventory storage"),
			Map.entry("party_finder", "/polychrome apikey api key pf"),
			Map.entry("slayer_tracker", "/polychrome slayer reset rng meter"),
			Map.entry("capture", "/polychrome capture /polychrome status bug report"),
			Map.entry("npc_highlight", "/polychrome npcs npc"),
			Map.entry("fullbright", "brightness gamma night vision dark"),
			Map.entry("zoom", "optifine zoom"),
			Map.entry("item_prices", "bin lowest bin bazaar ah auction price worth value coins"),
			Map.entry("dungeon_map", "catacombs map"),
			Map.entry("debug_overlay", "fps performance"),
			Map.entry("safeguards", "protect lock drop sell"),
			Map.entry("craft_flips", "/polychrome flips flip craft profit"),
			Map.entry("snipes", "/polychrome snipe ah auction bin snipe deal"),
			Map.entry("networth", "/polychrome networth net worth nw"),
			Map.entry("minions", "minion fuel upgrade compactor"),
			Map.entry("trade", "lowball trade scam"),
			Map.entry("rift", "motes timer"),
			Map.entry("kuudra", "supplies ballista elle crimson"),
			Map.entry("calendar", "/polychrome events /polychrome mayor dark auction jacob spooky zoo mayor minister perks"),
			Map.entry("diana", "griffin burrow ancestral spade mythological inquisitor"),
			Map.entry("egg_hunt", "hoppity chocolate egg"),
			Map.entry("tooltip_scroll", "tooltip long lore scroll wheel cut readable"),
			Map.entry("powder_mining", "treasure chest particles box lockpick worm scatha alert powder"),
			Map.entry("slayer_ring", "health ring circle boss hp 3d"),
			Map.entry("reduce_motion", "motion sickness accessibility animation slow swing bobbing shake calm"),
			Map.entry("cooldowns", "cooldown ability timer"),
			Map.entry("storage", "/polychrome storage backpack ender chest overview"),
			Map.entry("party", "/polychrome party /poly party party menu pl warp invite kick transfer promote disband"),
			Map.entry("etherwarp", "etherwarp ether transmission aotv aote teleport landing"),
			Map.entry("dwarven_carpets", "carpet carpets dwarven red glow mithril"),
			Map.entry("pickobulus", "pickobulus blast area explosion pickaxe ability throw preview"),
			Map.entry("party_alerts", "inquisitor inq diana minos champion gaia beacon rng drop share coords"),
			Map.entry("party_highlights", "outline glow esp through walls party members diana mobs unicolor tint"),
			Map.entry("session", "/polychrome session summary logout"),
			Map.entry("tab_list", "tab list tablist player list widgets"),
			Map.entry("command_hotkeys", "keybind wardrobe storage pets bazaar"));

	private MenuSearch() {
	}

	/** Lower-case words of a query ("Pet  XP" -> [pet, xp]); empty for a blank query. */
	public static String[] words(String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		return q.isEmpty() ? new String[0] : q.split("\\s+");
	}

	/** Scores {@code d} against the query words; null if some word isn't found anywhere. */
	public static Hit match(Doc d, String[] words) {
		if (words.length == 0) {
			return null;
		}
		String name = low(d.name());
		String desc = low(d.description());
		String cat = low(d.category());
		String keys = low(KEYWORDS.getOrDefault(d.id(), ""));
		int total = 0;
		int setting = -1;
		String reason = null;
		boolean nameOrDesc = false;
		for (String w : words) {
			int best = 0;
			int bestSetting = -1;
			String bestReason = null;
			if (startsWord(name, w)) {
				best = 100;
			} else if (name.contains(w)) {
				best = 70;
			} else if (closeToWord(name, w)) {
				best = 45; // small typo
			}
			if (best < 50 && keys.contains(w)) {
				best = 50;
				bestReason = command(KEYWORDS.get(d.id()), w);
			}
			if (best < 40 && startsWord(cat, w)) {
				best = 40;
			}
			for (int i = 0; i < d.settingNames().length && best < 35; i++) {
				if (low(d.settingNames()[i]).contains(w)) {
					best = 35;
					bestSetting = i;
					bestReason = "Setting: " + d.settingNames()[i];
				}
			}
			if (best < 25 && desc.contains(w)) {
				best = 25;
			}
			for (int i = 0; i < d.settingDescriptions().length && best < 15; i++) {
				if (low(d.settingDescriptions()[i]).contains(w)) {
					best = 15;
					bestSetting = i;
					bestReason = "Setting: " + d.settingNames()[i];
				}
			}
			if (best == 0) {
				return null; // every word has to be found
			}
			total += best;
			if (best >= 70 || best == 25) {
				nameOrDesc = true;
			}
			if (bestSetting >= 0 && setting < 0) {
				setting = bestSetting;
			}
			if (bestReason != null && reason == null) {
				reason = bestReason;
			}
		}
		// A name/description hit explains itself unless a setting or command also matched
		if (nameOrDesc && setting < 0 && reason != null && !reason.startsWith("Command")) {
			reason = null;
		}
		return new Hit(total, setting, reason);
	}

	private static String low(String s) {
		return s == null ? "" : s.toLowerCase(Locale.ROOT);
	}

	/** True if some word of {@code text} starts with {@code w}. */
	static boolean startsWord(String text, String w) {
		int i = text.indexOf(w);
		while (i >= 0) {
			if (i == 0 || !Character.isLetterOrDigit(text.charAt(i - 1))) {
				return true;
			}
			i = text.indexOf(w, i + 1);
		}
		return false;
	}

	/** A word of {@code text} within one typo (edit) of {@code w}; only for words of 4+ letters. */
	static boolean closeToWord(String text, String w) {
		if (w.length() < 4) {
			return false;
		}
		for (String t : text.split("[^a-z0-9]+")) {
			if (Math.abs(t.length() - w.length()) <= 1 && editDistanceAtMostOne(t, w)) {
				return true;
			}
			// typed the start of a long word with one typo ("dungon" -> "dungeons")
			if (t.length() > w.length() && editDistanceAtMostOne(t.substring(0, w.length() + 1), w)) {
				return true;
			}
		}
		return false;
	}

	static boolean editDistanceAtMostOne(String a, String b) {
		if (a.equals(b)) {
			return true;
		}
		int la = a.length();
		int lb = b.length();
		if (Math.abs(la - lb) > 1) {
			return false;
		}
		int i = 0;
		int j = 0;
		boolean edited = false;
		while (i < la && j < lb) {
			if (a.charAt(i) == b.charAt(j)) {
				i++;
				j++;
				continue;
			}
			if (edited) {
				return false;
			}
			edited = true;
			if (la > lb) {
				i++;
			} else if (lb > la) {
				j++;
			} else {
				i++;
				j++;
			}
		}
		return !edited || (i == la && j == lb);
	}

	/** "Command: /polychrome pets" if the matching keyword belongs to a command, else null. */
	private static String command(String keys, String w) {
		for (String part : keys.split("(?=/polychrome)")) {
			String p = part.trim();
			if (!p.startsWith("/polychrome")) {
				continue;
			}
			// The command is "/polychrome" plus its first word; later words are nicknames
			String[] t = p.toLowerCase(Locale.ROOT).split("\\s+");
			String cmd = t[0] + (t.length > 1 ? " " + t[1] : "");
			if (cmd.contains(w)) {
				return "Command: " + cmd;
			}
		}
		return null;
	}
}
