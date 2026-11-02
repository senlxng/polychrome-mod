package dev.senlxng.skyblockmod.price;

import java.util.Locale;

/**
 * The names an item has in each price list. The sources name some items differently:
 *
 * <table>
 *   <tr><th>Item</th><th>Bazaar (Hypixel)</th><th>Lowest BIN (hysky.de)</th><th>Average (Coflnet)</th></tr>
 *   <tr><td>normal</td><td>ENCHANTED_DIAMOND</td><td>HYPERION</td><td>HYPERION</td></tr>
 *   <tr><td>pet</td><td>-</td><td>LVL_100_LEGENDARY_ENDER_DRAGON</td><td>ENDER_DRAGON;4</td></tr>
 *   <tr><td>enchanted book</td><td>ENCHANTMENT_ULTIMATE_WISE_5</td><td>-</td><td>-</td></tr>
 *   <tr><td>rune</td><td>-</td><td>ZAP_RUNE_1</td><td>RUNE_ZAP_1</td></tr>
 * </table>
 *
 * A null key means "this source doesn't list it". Pure Java, so it is unit-tested.
 */
public record PriceKeys(String id, String bazaar, String lowestBin, String average, String note) {
	private static final String[] TIERS = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};

	/**
	 * @param id           SkyBlock item id from custom data ("HYPERION", "PET", ...)
	 * @param petType      pet type ("ENDER_DRAGON") or null
	 * @param petTier      pet rarity ("LEGENDARY") or null
	 * @param petLevel     pet level from the item name, or -1
	 * @param enchant      the single enchantment on an enchanted book, or null
	 * @param enchantLevel its level
	 * @param rune         rune type ("ZAP") or null
	 * @param runeLevel    its level
	 * @return keys, or null when there is no id
	 */
	public static PriceKeys build(String id, String petType, String petTier, int petLevel,
			String enchant, int enchantLevel, String rune, int runeLevel) {
		if (id == null || id.isEmpty()) {
			return null;
		}
		if (id.equals("PET") && petType != null && petTier != null) {
			String type = petType.toUpperCase(Locale.ROOT);
			String tier = petTier.toUpperCase(Locale.ROOT);
			// The lowest BIN list groups pets as level 1, 100 or 200
			int bucket = petLevel == 100 || petLevel == 200 ? petLevel : 1;
			int tierIndex = indexOf(tier);
			return new PriceKeys(id, null, "LVL_" + bucket + "_" + tier + "_" + type,
					tierIndex < 0 ? null : type + ";" + tierIndex,
					bucket == 1 && petLevel != 1 ? "Lvl 1" : null);
		}
		if (id.equals("ENCHANTED_BOOK") && enchant != null && enchantLevel > 0) {
			return new PriceKeys(id, "ENCHANTMENT_" + enchant.toUpperCase(Locale.ROOT) + "_" + enchantLevel,
					null, null, null);
		}
		if ((id.equals("RUNE") || id.equals("UNIQUE_RUNE")) && rune != null && runeLevel > 0) {
			String r = rune.toUpperCase(Locale.ROOT);
			return new PriceKeys(id, null, r + "_RUNE_" + runeLevel, "RUNE_" + r + "_" + runeLevel, null);
		}
		return new PriceKeys(id, id, id, id, null);
	}

	private static int indexOf(String tier) {
		for (int i = 0; i < TIERS.length; i++) {
			if (TIERS[i].equals(tier)) {
				return i;
			}
		}
		return -1;
	}
}
