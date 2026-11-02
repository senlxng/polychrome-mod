package dev.senlxng.skyblockmod.dungeon;

/** Catacombs level from total dungeon XP (levels 1-50, then 200M per level). Pure Java. */
public final class Catacombs {
	private static final long[] PER_LEVEL = {
			50, 75, 110, 160, 230, 330, 470, 670, 950, 1_340,
			1_890, 2_665, 3_760, 5_260, 7_380, 10_300, 14_400, 20_000, 27_600, 38_000,
			52_500, 71_500, 97_000, 132_000, 180_000, 243_000, 328_000, 445_000, 600_000, 800_000,
			1_065_000, 1_410_000, 1_900_000, 2_500_000, 3_300_000, 4_300_000, 5_600_000, 7_200_000, 9_200_000, 12_000_000,
			15_000_000, 19_000_000, 24_000_000, 30_000_000, 38_000_000, 48_000_000, 60_000_000, 75_000_000, 93_000_000,
			116_250_000};
	private static final long OVERFLOW = 200_000_000;

	private Catacombs() {
	}

	/** Level with a fraction (e.g. 42.37). */
	public static double level(double xp) {
		double left = xp;
		int lvl = 0;
		for (long need : PER_LEVEL) {
			if (left < need) {
				return lvl + left / need;
			}
			left -= need;
			lvl++;
		}
		return lvl + left / OVERFLOW;
	}
}
