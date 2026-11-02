package dev.senlxng.skyblockmod.skyblock;

/**
 * Everything Polychrome knows about where the player is, filled by the parsers.
 * Plain fields, main thread only. Read it through {@link SkyblockContext}.
 */
public final class ContextData {
	// From the scoreboard (sidebar)
	public boolean onSkyblock;
	public boolean coop;
	public boolean guest;
	public String zone = "";       // "⏣ Village" -> "Village"
	public String serverFromScoreboard = "";
	public String date = "";       // "Late Summer 24th"
	public String time = "";       // "9:40pm"
	public static final int MAX_OBJECTIVE_LINES = 3;
	public String objective = "";  // first line under "Objective"
	/** All lines under "Objective" (long objectives wrap onto 2-3 lines). */
	public final String[] objectiveLines = new String[MAX_OBJECTIVE_LINES];
	public int objectiveCount;
	public String slayerBoss = "";     // "Revenant Horror I"
	public String slayerProgress = ""; // "(12/100) Combat XP" or "Slay the boss!"
	public double purse = Double.NaN;
	public double bits = Double.NaN;
	public double motes = Double.NaN;

	// From the tab list
	public String islandName = ""; // raw "Area:" text
	public Island island = Island.NONE;
	public boolean dungeon;
	public String serverFromTab = "";
	public String profile = "";
	public int sbLevel = -1;
	/** Dungeon stats from the tab list ("Secrets Found: 23", "Crypts: 3", "Completed Rooms: 12"), -1 = unknown. */
	public int dungeonSecrets = -1;
	public int dungeonCrypts = -1;
	public int dungeonRooms = -1;
	/** Per skill (index = Skill.ordinal()): level or -1, progress 0..100 or NaN, maxed. */
	public final int[] skillLevel = new int[Skill.VALUES.length];
	public final double[] skillPercent = new double[Skill.VALUES.length];
	public final boolean[] skillMaxed = new boolean[Skill.VALUES.length];

	public ContextData() {
		resetTab();
	}

	public void resetScoreboard() {
		onSkyblock = false;
		coop = false;
		guest = false;
		zone = "";
		serverFromScoreboard = "";
		date = "";
		time = "";
		objective = "";
		java.util.Arrays.fill(objectiveLines, null);
		objectiveCount = 0;
		slayerBoss = "";
		slayerProgress = "";
		purse = Double.NaN;
		bits = Double.NaN;
		motes = Double.NaN;
	}

	public void resetTab() {
		islandName = "";
		island = Island.NONE;
		dungeon = false;
		serverFromTab = "";
		profile = "";
		sbLevel = -1;
		dungeonSecrets = -1;
		dungeonCrypts = -1;
		dungeonRooms = -1;
		java.util.Arrays.fill(skillLevel, -1);
		java.util.Arrays.fill(skillPercent, Double.NaN);
		java.util.Arrays.fill(skillMaxed, false);
	}

	public void reset() {
		resetScoreboard();
		resetTab();
	}

	/** Tab list wins (it shows the full server id), scoreboard as fallback. */
	public String server() {
		return serverFromTab.isEmpty() ? serverFromScoreboard : serverFromTab;
	}
}
