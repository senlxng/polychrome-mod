package dev.senlxng.skyblockmod.skyblock;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * SkyBlock skills and the XP needed for each level.
 *
 * <p>{@code xpToNext(level)} is the XP needed to go from {@code level} to {@code level + 1};
 * the action bar shows exactly this number after the slash, which lets us work out the level
 * even without the tab list.
 */
public enum Skill {
	FARMING("Farming", Tables.STANDARD),
	MINING("Mining", Tables.STANDARD),
	COMBAT("Combat", Tables.STANDARD),
	FORAGING("Foraging", Tables.STANDARD, 54),
	FISHING("Fishing", Tables.STANDARD, 50),
	ENCHANTING("Enchanting", Tables.STANDARD),
	ALCHEMY("Alchemy", Tables.STANDARD, 50),
	CARPENTRY("Carpentry", Tables.STANDARD, 50),
	TAMING("Taming", Tables.STANDARD),
	HUNTING("Hunting", Tables.STANDARD),
	RUNECRAFTING("Runecrafting", Tables.RUNECRAFTING),
	SOCIAL("Social", Tables.SOCIAL);

	public static final Skill[] VALUES = values();
	private static final Map<String, Skill> BY_NAME = new HashMap<>();

	static {
		for (Skill s : VALUES) {
			BY_NAME.put(s.displayName.toLowerCase(Locale.ROOT), s);
		}
	}

	public final String displayName;
	private final long[] table;
	/** Highest level you can reach in game (some skills stop before the end of the table). */
	public final int maxLevel;

	Skill(String displayName, long[] table) {
		this(displayName, table, table.length);
	}

	Skill(String displayName, long[] table, int maxLevel) {
		this.displayName = displayName;
		this.table = table;
		this.maxLevel = Math.min(maxLevel, table.length);
	}

	/**
	 * The next "round" level: the next multiple of 10 above {@code level} (10-19 -> 20),
	 * or the max level if that comes first. -1 when already maxed or unknown.
	 */
	public int nextMilestone(int level) {
		if (level < 0 || level >= maxLevel) {
			return -1;
		}
		return Math.min(maxLevel, (level / 10 + 1) * 10);
	}

	/**
	 * XP still needed to go from {@code level} (with {@code current} XP into it) to
	 * {@code target}. NaN if anything is unknown or the target is out of range.
	 */
	public double xpToReach(int level, double current, int target) {
		if (level < 0 || !(current >= 0) || target <= level || target > table.length) {
			return Double.NaN;
		}
		double sum = -current;
		for (int l = level; l < target; l++) {
			sum += table[l];
		}
		return Math.max(0, sum);
	}

	public static Skill fromName(String name) {
		return name == null ? null : BY_NAME.get(name.toLowerCase(Locale.ROOT));
	}

	/** Highest level in our table (real caps can be lower, e.g. Fishing 50). */
	public int tableMaxLevel() {
		return table.length;
	}

	/** XP from {@code level} to {@code level + 1}, or 0 if past the table. */
	public long xpToNext(int level) {
		return level >= 0 && level < table.length ? table[level] : 0;
	}

	/**
	 * Finds the level whose "XP to next" matches {@code needed}. The action bar may round it
	 * ("300k", "1.1M"), so a 5% tolerance is used. Returns -1 when nothing matches.
	 */
	public int levelFromNeeded(double needed) {
		if (!(needed > 0)) {
			return -1;
		}
		int best = -1;
		double bestErr = 0.05;
		for (int i = 0; i < table.length; i++) {
			double err = Math.abs(table[i] - needed) / table[i];
			if (err < bestErr) {
				bestErr = err;
				best = i;
			}
		}
		return best;
	}

	private static final class Tables {
		// XP from level i to i+1, index 0 = level 0 -> 1
		static final long[] STANDARD = {
				50, 125, 200, 300, 500, 750, 1_000, 1_500, 2_000, 3_500,
				5_000, 7_500, 10_000, 15_000, 20_000, 30_000, 50_000, 75_000, 100_000, 200_000,
				300_000, 400_000, 500_000, 600_000, 700_000, 800_000, 900_000, 1_000_000, 1_100_000, 1_200_000,
				1_300_000, 1_400_000, 1_500_000, 1_600_000, 1_700_000, 1_800_000, 1_900_000, 2_000_000, 2_100_000, 2_200_000,
				2_300_000, 2_400_000, 2_500_000, 2_600_000, 2_750_000, 2_900_000, 3_100_000, 3_400_000, 3_700_000, 4_000_000,
				4_300_000, 4_600_000, 4_900_000, 5_200_000, 5_500_000, 5_800_000, 6_100_000, 6_400_000, 6_700_000, 7_000_000,
		};
		static final long[] RUNECRAFTING = {
				50, 100, 125, 160, 200, 250, 315, 400, 500, 625,
				785, 1_000, 1_250, 1_600, 2_000, 2_465, 3_125, 4_000, 5_000, 6_200,
				7_800, 9_800, 12_200, 15_300, 19_050,
		};
		static final long[] SOCIAL = {
				50, 100, 150, 250, 500, 750, 1_000, 1_250, 1_500, 2_000,
				2_500, 3_000, 3_750, 4_500, 6_000, 8_000, 10_000, 12_500, 15_000, 20_000,
				25_000, 30_000, 35_000, 40_000, 50_000,
		};
	}
}
