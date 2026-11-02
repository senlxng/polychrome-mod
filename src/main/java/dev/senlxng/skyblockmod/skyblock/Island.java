package dev.senlxng.skyblockmod.skyblock;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * SkyBlock islands, matched from the tab list "Area:" line (or "Dungeon:" inside a dungeon).
 * Modules compare against these instead of strings. New islands show up as {@link #UNKNOWN}
 * with the raw name still available from {@link SkyblockContext#islandName()}.
 */
public enum Island {
	NONE("Not on SkyBlock"),
	UNKNOWN("Unknown"),
	PRIVATE_ISLAND("Private Island"),
	GARDEN("Garden"),
	HUB("Hub"),
	FARMING_ISLANDS("The Farming Islands"),
	PARK("The Park"),
	GOLD_MINE("Gold Mine"),
	DEEP_CAVERNS("Deep Caverns"),
	DWARVEN_MINES("Dwarven Mines"),
	CRYSTAL_HOLLOWS("Crystal Hollows"),
	MINESHAFT("Mineshaft"),
	SPIDERS_DEN("Spider's Den"),
	THE_END("The End"),
	CRIMSON_ISLE("Crimson Isle"),
	KUUDRA("Kuudra"),
	DUNGEON_HUB("Dungeon Hub"),
	DUNGEON("Catacombs"),
	RIFT("The Rift"),
	JERRYS_WORKSHOP("Jerry's Workshop"),
	BACKWATER_BAYOU("Backwater Bayou"),
	GALATEA("Galatea"),
	DARK_AUCTION("Dark Auction");

	public final String displayName;

	private static final Map<String, Island> BY_NAME = new HashMap<>();

	static {
		for (Island i : values()) {
			if (i != NONE && i != UNKNOWN) {
				BY_NAME.put(i.displayName.toLowerCase(Locale.ROOT), i);
			}
		}
		// Alternative spellings seen in the tab list
		BY_NAME.put("farming islands", FARMING_ISLANDS);
		BY_NAME.put("the garden", GARDEN);
		BY_NAME.put("crimson isles", CRIMSON_ISLE);
		BY_NAME.put("rift", RIFT);
	}

	Island(String displayName) {
		this.displayName = displayName;
	}

	/** Exact (case-insensitive) match, else {@link #UNKNOWN}. Empty input gives UNKNOWN too. */
	public static Island fromName(String name) {
		if (name == null || name.isEmpty()) {
			return UNKNOWN;
		}
		Island i = BY_NAME.get(name.toLowerCase(Locale.ROOT));
		return i == null ? UNKNOWN : i;
	}
}
