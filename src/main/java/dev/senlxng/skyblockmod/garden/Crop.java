package dev.senlxng.skyblockmod.garden;

import java.util.Locale;

/** The ten Garden crops: names, item ids, NPC sell price, tools and Turbo enchant. Pure Java. */
public enum Crop {
	WHEAT("Wheat", "WHEAT", 6, "THEORETICAL_HOE_WHEAT", "turbo_wheat"),
	CARROT("Carrot", "CARROT_ITEM", 3, "THEORETICAL_HOE_CARROT", "turbo_carrot"),
	POTATO("Potato", "POTATO_ITEM", 3, "THEORETICAL_HOE_POTATO", "turbo_potato"),
	PUMPKIN("Pumpkin", "PUMPKIN", 10, "PUMPKIN_DICER", "turbo_pumpkin"),
	MELON("Melon", "MELON", 2, "MELON_DICER", "turbo_melon"),
	MUSHROOM("Mushroom", "RED_MUSHROOM", 10, "FUNGI_CUTTER", "turbo_mushrooms"),
	COCOA("Cocoa Beans", "INK_SACK:3", 3, "COCO_CHOPPER", "turbo_coco"),
	CACTUS("Cactus", "CACTUS", 3, "CACTUS_KNIFE", "turbo_cactus"),
	SUGAR_CANE("Sugar Cane", "SUGAR_CANE", 4, "THEORETICAL_HOE_CANE", "turbo_cane"),
	NETHER_WART("Nether Wart", "NETHER_STALK", 4, "THEORETICAL_HOE_WARTS", "turbo_warts");

	public static final Crop[] VALUES = values();

	public final String displayName;
	/** Item id of one crop (bazaar product). */
	public final String itemId;
	/** Coins an NPC pays for one. */
	public final double npcPrice;
	/** Start of the id of this crop's own farming tool(s). */
	public final String toolPrefix;
	public final String turboEnchant;
	private final String lower;

	Crop(String displayName, String itemId, double npcPrice, String toolPrefix, String turboEnchant) {
		this.displayName = displayName;
		this.itemId = itemId;
		this.npcPrice = npcPrice;
		this.toolPrefix = toolPrefix;
		this.turboEnchant = turboEnchant;
		this.lower = displayName.toLowerCase(Locale.ROOT);
	}

	/** The crop whose name appears in {@code text} ("○ Cocoa Beans 12m" -> COCOA), or null. */
	public static Crop find(String text) {
		if (text == null) {
			return null;
		}
		String t = text.toLowerCase(Locale.ROOT);
		Crop best = null;
		int bestLen = 0;
		for (Crop c : VALUES) {
			int len = c.lower.length();
			if (len > bestLen && t.contains(c.lower)) {
				best = c;
				bestLen = len;
			}
		}
		if (best == null) {
			if (t.contains("cocoa")) {
				return COCOA;
			}
			if (t.contains("wart")) {
				return NETHER_WART;
			}
			if (t.contains("cane")) {
				return SUGAR_CANE;
			}
		}
		return best;
	}

	/** The crop a SkyBlock tool is made for, from its id, or null. */
	public static Crop ofTool(String itemId) {
		if (itemId == null) {
			return null;
		}
		for (Crop c : VALUES) {
			if (itemId.startsWith(c.toolPrefix)) {
				return c;
			}
		}
		return null;
	}
}
