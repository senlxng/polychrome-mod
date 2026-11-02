package dev.senlxng.skyblockmod.garden;

/**
 * The Garden's 5×5 grid of 96-block plots, centred on the barn at (0, 0). Plot numbers as
 * Hypixel shows them (north is up):
 *
 * <pre>
 * 21 13  9 14 22
 * 15  5  1  6 16
 * 10  2  ·  3 11
 * 17  7  4  8 18
 * 23 19 12 20 24
 * </pre>
 * Pure Java.
 */
public final class GardenPlots {
	public static final int SIZE = 96;
	private static final int[][] LAYOUT = {
			{21, 13, 9, 14, 22},
			{15, 5, 1, 6, 16},
			{10, 2, 0, 3, 11},
			{17, 7, 4, 8, 18},
			{23, 19, 12, 20, 24}};

	private GardenPlots() {
	}

	/** Plot number at a position, 0 for the barn, -1 outside the grid. */
	public static int plotAt(double x, double z) {
		int col = (int) Math.floor((x + SIZE * 2.5) / SIZE);
		int row = (int) Math.floor((z + SIZE * 2.5) / SIZE);
		if (col < 0 || col > 4 || row < 0 || row > 4) {
			return -1;
		}
		return LAYOUT[row][col];
	}

	/** Centre {x, z} of a plot (1-24), or null. */
	public static int[] center(int plot) {
		for (int row = 0; row < 5; row++) {
			for (int col = 0; col < 5; col++) {
				if (LAYOUT[row][col] == plot && plot > 0) {
					return new int[] {(col - 2) * SIZE, (row - 2) * SIZE};
				}
			}
		}
		return null;
	}
}
