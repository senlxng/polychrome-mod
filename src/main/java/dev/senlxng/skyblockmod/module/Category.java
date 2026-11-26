package dev.senlxng.skyblockmod.module;

import dev.senlxng.skyblockmod.skyblock.Island;

import java.util.EnumSet;
import java.util.Set;

/**
 * Sidebar categories of the main menu, in display order. Each belongs to a group (a small
 * heading in the sidebar) and may list the islands where it's most useful: the menu marks
 * those with a dot and opens on them when you're there.
 */
public enum Category {
	GENERAL("General", "Basics", "Debug info, capture and chat filters"),
	HUD("HUD", "Basics", "On-screen boxes: skills, scoreboard, boss bar"),
	ITEMS("Items", "Basics", "Tooltips, prices, the item list and finder"),
	ECONOMY("Economy", "Basics", "Craft flips, snipes, net worth, minions, trades", Island.HUB, Island.PRIVATE_ISLAND),
	VISUALS("Visuals", "Basics", "Glowing mobs and End visuals"),
	QUESTS("Quests", "Basics", "Objectives and NPC markers", Island.HUB),
	UTILITIES("Utilities", "Basics", "Zoom, fullbright, hotkeys, waypoints, safeguards"),
	PARTY("Party", "Basics", "Party menu, party alerts and highlights", Island.HUB),
	GARDEN("Garden", "Activities", "Farming, pests, visitors, contests", Island.GARDEN),
	MINING("Mining", "Activities", "Commissions, powder, events, Crystal Hollows",
			Island.DWARVEN_MINES, Island.CRYSTAL_HOLLOWS, Island.MINESHAFT, Island.GOLD_MINE, Island.DEEP_CAVERNS),
	FISHING("Fishing", "Activities", "Sea creatures, trophy fish, bobber, hotspots",
			Island.BACKWATER_BAYOU, Island.CRIMSON_ISLE, Island.JERRYS_WORKSHOP),
	FORAGING("Foraging", "Activities", "Logs per hour and tree regrow timers", Island.PARK, Island.GALATEA),
	ENCHANTING("Enchanting", "Activities", "Experiment helpers and enchant values", Island.PRIVATE_ISLAND),
	SKILLS("Skills", "Activities", "Brewing, effects, pets, Carpentry, runes", Island.PRIVATE_ISLAND),
	EVENTS("Events", "Activities", "Rift, Kuudra, event calendar, mayor, Diana, egg hunt", Island.RIFT, Island.KUUDRA),
	COMBAT("Combat", "Combat", "DPS, drop log, bestiary", Island.SPIDERS_DEN, Island.THE_END, Island.CRIMSON_ISLE),
	SLAYER("Slayer", "Combat", "Slayer tracker and boss fight helper", Island.SPIDERS_DEN, Island.THE_END, Island.CRIMSON_ISLE),
	DUNGEONS("Dungeons", "Combat", "Map, splits, puzzles, chest profit", Island.DUNGEON, Island.DUNGEON_HUB),
	/** Planned features; filled from {@link dev.senlxng.skyblockmod.module.UpcomingFeatures}. */
	UPCOMING("Upcoming", "Combat", "Planned features");

	/** Cached because values() makes a new array on every call. */
	public static final Category[] VALUES = values();

	public final String displayName;
	/** Sidebar heading this category sits under. */
	public final String group;
	/** One line shown above the category's cards. */
	public final String blurb;
	private final Set<Island> islands;

	Category(String displayName, String group, String blurb, Island... islands) {
		this.displayName = displayName;
		this.group = group;
		this.blurb = blurb;
		this.islands = islands.length == 0 ? EnumSet.noneOf(Island.class) : EnumSet.of(islands[0], islands);
	}

	/** True if this category is especially useful on {@code island}. */
	public boolean usefulOn(Island island) {
		return island != null && islands.contains(island);
	}

	/** The category to open on this island (null if none fits). */
	public static Category forIsland(Island island) {
		for (Category c : VALUES) {
			if (c.usefulOn(island)) {
				return c;
			}
		}
		return null;
	}
}
