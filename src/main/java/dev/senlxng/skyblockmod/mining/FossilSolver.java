package dev.senlxng.skyblockmod.mining;

/**
 * Helps dig up a fossil in the Glacite Mineshaft's 9×6 Fossil Excavator. Fossil pieces are
 * connected, so the best spots are untouched cells next to pieces already found (more
 * neighbouring pieces = better). Before any piece is found it suggests a spread-out search
 * pattern (every other cell, middle first), so each click rules out the most. Pure Java.
 * This is a best guess, not a full solver: the exact fossil shapes aren't built in.
 */
public final class FossilSolver {
	public static final int W = 9;
	public static final int H = 6;
	public static final int UNKNOWN = 0;
	public static final int EMPTY = 1;
	public static final int FOSSIL = 2;

	private FossilSolver() {
	}

	/**
	 * Scores for each cell (index = row * 9 + col); higher is a better next click, 0 = don't.
	 * {@code grid} uses UNKNOWN / EMPTY / FOSSIL.
	 */
	public static double[] scores(int[] grid) {
		double[] s = new double[W * H];
		boolean anyFossil = false;
		for (int v : grid) {
			anyFossil |= v == FOSSIL;
		}
		for (int r = 0; r < H; r++) {
			for (int c = 0; c < W; c++) {
				int i = r * W + c;
				if (grid[i] != UNKNOWN) {
					continue;
				}
				if (anyFossil) {
					int n = fossil(grid, r - 1, c) + fossil(grid, r + 1, c) + fossil(grid, r, c - 1) + fossil(grid, r, c + 1);
					int d = fossil(grid, r - 1, c - 1) + fossil(grid, r - 1, c + 1) + fossil(grid, r + 1, c - 1)
							+ fossil(grid, r + 1, c + 1);
					s[i] = n * 10 + d * 2;
				} else if ((r + c) % 2 == 0) {
					// checkerboard, middle cells first
					double dr = r - (H - 1) / 2.0;
					double dc = c - (W - 1) / 2.0;
					s[i] = 10 - Math.sqrt(dr * dr + dc * dc);
				}
			}
		}
		return s;
	}

	/** Index of the best cell, or -1. */
	public static int best(int[] grid) {
		double[] s = scores(grid);
		int best = -1;
		for (int i = 0; i < s.length; i++) {
			if (s[i] > 0 && (best < 0 || s[i] > s[best])) {
				best = i;
			}
		}
		return best;
	}

	private static int fossil(int[] g, int r, int c) {
		return r >= 0 && r < H && c >= 0 && c < W && g[r * W + c] == FOSSIL ? 1 : 0;
	}
}
