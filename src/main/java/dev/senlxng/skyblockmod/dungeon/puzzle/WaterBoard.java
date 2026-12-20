package dev.senlxng.skyblockmod.dungeon.puzzle;

/**
 * Water Board: six levers open and close gates of six block types in the water maze. Each
 * room is one of four layouts (told apart by two block types near the water spout), and for
 * each layout and door colour one set of levers sends the water into that colour's hole.
 * You do one colour at a time: set the levers, then let the water run.
 *
 * <p>The layout signs and lever sets are facts about the puzzle published by other dungeon
 * mods' solvers (see CREDITS.md); no code is copied. Unverified by us. Pure: unit-tested.
 */
public final class WaterBoard {
	/** Lever order (also their place in the room: 0-2 on one side, 3-5 on the other). */
	public static final String[] LEVERS = {"Quartz", "Gold", "Coal", "Diamond", "Emerald", "Clay"};
	public static final int QUARTZ = 1;
	public static final int GOLD = 2;
	public static final int COAL = 4;
	public static final int DIAMOND = 8;
	public static final int EMERALD = 16;
	public static final int CLAY = 32;
	/** Door colours, in their order next to the chest. */
	public static final String[] COLORS = {"Purple", "Orange", "Blue", "Green", "Red"};

	/** [layout][colour] = levers that must be ON. */
	private static final int[][] SOLUTIONS = {
			{QUARTZ | GOLD | DIAMOND | CLAY, GOLD | COAL | EMERALD, QUARTZ | GOLD | EMERALD | CLAY, EMERALD, 0},
			{COAL, QUARTZ | GOLD | EMERALD | CLAY, QUARTZ | DIAMOND | EMERALD, QUARTZ | EMERALD, QUARTZ | COAL | EMERALD},
			{QUARTZ | GOLD | DIAMOND, EMERALD, QUARTZ | DIAMOND, 0, GOLD | EMERALD},
			{QUARTZ | GOLD | EMERALD | CLAY, GOLD | COAL, QUARTZ | GOLD | COAL | EMERALD | CLAY, GOLD | EMERALD,
					GOLD | DIAMOND | EMERALD | CLAY},
	};

	private WaterBoard() {
	}

	/**
	 * The layout from which block types sit next to the spout (bits: GOLD, CLAY, EMERALD,
	 * QUARTZ, DIAMOND as found), or -1 if it doesn't match any.
	 */
	public static int layout(int found) {
		if ((found & (GOLD | CLAY)) == (GOLD | CLAY)) {
			return 0;
		}
		if ((found & (EMERALD | QUARTZ)) == (EMERALD | QUARTZ)) {
			return 1;
		}
		if ((found & (QUARTZ | DIAMOND)) == (QUARTZ | DIAMOND)) {
			return 2;
		}
		if ((found & (GOLD | QUARTZ)) == (GOLD | QUARTZ)) {
			return 3;
		}
		return -1;
	}

	/** Levers that must be on for this layout and colour index. */
	public static int wanted(int layout, int color) {
		return SOLUTIONS[layout][color];
	}

	/** Levers to flip (bits) so the board is set for that colour. */
	public static int toFlip(int layout, int color, int leversOn) {
		return (wanted(layout, color) ^ leversOn) & 63;
	}

	/** The first colour still to do (doors[i] = that door still needs water), or -1. */
	public static int nextColor(boolean[] doors) {
		for (int i = 0; i < doors.length; i++) {
			if (doors[i]) {
				return i;
			}
		}
		return -1;
	}
}
