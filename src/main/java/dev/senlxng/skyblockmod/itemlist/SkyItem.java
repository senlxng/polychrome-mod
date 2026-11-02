package dev.senlxng.skyblockmod.itemlist;

import java.util.Locale;

/** One SkyBlock item from Hypixel's item list. Immutable; search keys are prepared once. */
public final class SkyItem {
	public final String id;
	public final String name;
	/** Rarity like "LEGENDARY", or "" if none. */
	public final String tier;
	/** Category like "SWORD", or "". */
	public final String category;
	public final String material;
	public final int durability;
	/** Base64 head texture, or null. */
	public final String skin;
	/** Leather colour as 0xRRGGBB, or -1. */
	public final int color;
	public final boolean glowing;
	/** Coins an NPC pays, or NaN. */
	public final double npcSell;
	/** Resource pack model like "hypixel_skyblock:item/uncategorized/hyperion", or null. */
	public final String itemModel;

	// Lowercase keys for searching, built once
	final String nameKey;
	final String idKey;
	final String tierKey;
	final String categoryKey;

	public SkyItem(String id, String name, String tier, String category, String material, int durability,
			String skin, int color, boolean glowing, double npcSell, String itemModel) {
		this.id = id;
		this.name = name;
		this.tier = tier == null ? "" : tier;
		this.category = category == null ? "" : category;
		this.material = material == null ? "" : material;
		this.durability = durability;
		this.skin = skin;
		this.color = color;
		this.glowing = glowing;
		this.npcSell = npcSell;
		this.itemModel = itemModel;
		this.nameKey = name.toLowerCase(Locale.ROOT);
		this.idKey = id.toLowerCase(Locale.ROOT);
		this.tierKey = key(this.tier);
		this.categoryKey = key(this.category);
	}

	/** "VERY_SPECIAL" -> "veryspecial", so "@very_special", "@veryspecial" and "@very" all match. */
	static String key(String s) {
		return s.toLowerCase(Locale.ROOT).replace("_", "").replace(" ", "");
	}

	/** "LEGENDARY SWORD" style line, like the last line of a SkyBlock tooltip. */
	public String rarityLine() {
		String c = category.replace('_', ' ');
		return (tier.replace('_', ' ') + " " + c).trim();
	}
}
