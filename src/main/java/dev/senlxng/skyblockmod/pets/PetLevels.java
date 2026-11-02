package dev.senlxng.skyblockmod.pets;

import java.util.Locale;

/**
 * Pet XP needed per level. One table for all pets; a pet's rarity picks where in the table
 * it starts (Common at 0, Legendary at 20), so Legendary pets need more XP per level.
 * Checked against the known totals: Common 1 -> 100 = 5,624,785 XP, Legendary = 25,353,230.
 * Golden Dragon goes to 200 (levels past 100 take 1,886,700 each; approximate). Pure Java.
 */
public final class PetLevels {
	private static final long[] TABLE = {
			100, 110, 120, 130, 145, 160, 175, 190, 210, 230,
			250, 275, 300, 330, 360, 400, 440, 490, 540, 600,
			660, 730, 800, 880, 960, 1050, 1150, 1260, 1380, 1510,
			1650, 1800, 1960, 2130, 2310, 2500, 2700, 2920, 3160, 3420,
			3700, 4000, 4350, 4750, 5200, 5700, 6300, 7000, 7800, 8700,
			9700, 10800, 12000, 13300, 14700, 16200, 17800, 19500, 21300, 23200,
			25200, 27400, 29800, 32400, 35200, 38200, 41400, 44800, 48400, 52200,
			56200, 60400, 64800, 69400, 74200, 79200, 84700, 90700, 97200, 104200,
			111700, 119700, 128200, 137200, 146700, 156700, 167700, 179700, 192700, 206700,
			221700, 237700, 254700, 272700, 291700, 311700, 333700, 357700, 383700, 411700,
			441700, 476700, 516700, 561700, 611700, 666700, 726700, 791700, 861700, 936700,
			1016700, 1101700, 1191700, 1286700, 1386700, 1496700, 1616700, 1746700, 1886700};
	private static final long PAST_100 = 1_886_700;

	public static final String[] RARITIES = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};
	private static final int[] OFFSETS = {0, 6, 11, 16, 20, 20};

	private PetLevels() {
	}

	/** Index into RARITIES ("LEGENDARY" -> 4), -1 if unknown. */
	public static int rarityIndex(String rarity) {
		if (rarity == null) {
			return -1;
		}
		String r = rarity.trim().toUpperCase(Locale.ROOT);
		for (int i = 0; i < RARITIES.length; i++) {
			if (RARITIES[i].equals(r)) {
				return i;
			}
		}
		return -1;
	}

	public static int maxLevel(String petName) {
		if (petName == null) {
			return 100;
		}
		String n = petName.toUpperCase(Locale.ROOT).replace(' ', '_');
		return n.contains("GOLDEN_DRAGON") ? 200 : 100;
	}

	/** XP to go from {@code level} to {@code level + 1}; NaN if out of range. */
	public static double toNext(int level, int rarity, int maxLevel) {
		if (rarity < 0 || level < 1 || level >= maxLevel) {
			return Double.NaN;
		}
		if (level >= 100) {
			return PAST_100;
		}
		int i = OFFSETS[rarity] + level - 1;
		return i < TABLE.length ? TABLE[i] : Double.NaN;
	}

	/** XP still needed from {@code level} (with {@code into} XP into it) to {@code target}. */
	public static double toReach(int level, double into, int rarity, int target, int maxLevel) {
		if (rarity < 0 || level < 1 || target <= level || target > maxLevel || !(into >= 0)) {
			return Double.NaN;
		}
		double sum = -into;
		for (int l = level; l < target; l++) {
			sum += toNext(l, rarity, maxLevel);
		}
		return Math.max(0, sum);
	}

	/**
	 * Works out the rarity from what one level needs (the tab list shows "x/68,800 XP"): each
	 * rarity needs a different amount for the same level. -1 if nothing matches. Mythic and
	 * Legendary level the same, so this says Legendary.
	 */
	public static int rarityFromNeeded(int level, double needed) {
		if (level < 1 || level >= 100 || Double.isNaN(needed)) {
			return -1;
		}
		for (int r = 0; r < 5; r++) {
			int i = OFFSETS[r] + level - 1;
			if (i < TABLE.length && Math.abs(TABLE[i] - needed) < 1) {
				return r;
			}
		}
		return -1;
	}

	/** Level reached with {@code totalXp}: [level, xp into it, xp for the next level (NaN at max)]. */
	public static double[] fromTotal(double totalXp, int rarity, int maxLevel) {
		int level = 1;
		double left = Math.max(0, totalXp);
		while (level < maxLevel) {
			double need = toNext(level, rarity, maxLevel);
			if (Double.isNaN(need) || left < need) {
				return new double[] {level, left, need};
			}
			left -= need;
			level++;
		}
		return new double[] {maxLevel, left, Double.NaN};
	}
}
