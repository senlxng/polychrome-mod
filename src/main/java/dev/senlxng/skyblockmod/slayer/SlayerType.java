package dev.senlxng.skyblockmod.slayer;

/**
 * The slayer bosses, with slayer XP and spawn cost per tier (I..V). Written from general
 * SkyBlock knowledge: XP is the base amount (perks like Aatrox's +25% aren't counted),
 * Riftstalker costs motes, not coins, so its coin cost is 0.
 */
public enum SlayerType {
	ZOMBIE("Revenant Horror", new int[] {5, 25, 100, 500, 1500}, new int[] {2_000, 7_500, 20_000, 50_000, 100_000}),
	SPIDER("Tarantula Broodfather", new int[] {5, 25, 100, 500, 1500}, new int[] {2_000, 7_500, 20_000, 50_000, 100_000}),
	WOLF("Sven Packmaster", new int[] {5, 25, 100, 500}, new int[] {2_000, 7_500, 20_000, 50_000}),
	ENDERMAN("Voidgloom Seraph", new int[] {5, 25, 100, 500}, new int[] {2_000, 7_500, 20_000, 50_000}),
	BLAZE("Inferno Demonlord", new int[] {5, 25, 100, 500}, new int[] {10_000, 25_000, 60_000, 150_000}),
	VAMPIRE("Riftstalker Bloodfiend", new int[] {10, 25, 60, 120, 150}, new int[] {0, 0, 0, 0, 0});

	public final String bossName;
	private final int[] xp;
	private final int[] cost;

	SlayerType(String bossName, int[] xp, int[] cost) {
		this.bossName = bossName;
		this.xp = xp;
		this.cost = cost;
	}

	public static final SlayerType[] VALUES = values();

	/** Slayer XP for a tier (1-based), 0 if unknown. */
	public int xp(int tier) {
		return tier >= 1 && tier <= xp.length ? xp[tier - 1] : 0;
	}

	/** Coins to start a quest of this tier (1-based), 0 if unknown. */
	public int cost(int tier) {
		return tier >= 1 && tier <= cost.length ? cost[tier - 1] : 0;
	}

	/** A quest as the scoreboard shows it. */
	public record Quest(SlayerType type, int tier) {
	}

	/**
	 * "Revenant Horror IV" -> (ZOMBIE, 4). "Atoned Horror" is the Revenant tier V. Returns
	 * null if no boss name matches.
	 */
	public static Quest parse(String scoreboardLine) {
		if (scoreboardLine == null) {
			return null;
		}
		String s = scoreboardLine.strip();
		if (s.startsWith("Atoned Horror")) {
			return new Quest(ZOMBIE, 5);
		}
		for (SlayerType t : VALUES) {
			if (s.startsWith(t.bossName)) {
				return new Quest(t, roman(s.substring(t.bossName.length()).strip()));
			}
		}
		return null;
	}

	private static int roman(String s) {
		return switch (s) {
			case "I" -> 1;
			case "II" -> 2;
			case "III" -> 3;
			case "IV" -> 4;
			case "V" -> 5;
			default -> 0;
		};
	}
}
