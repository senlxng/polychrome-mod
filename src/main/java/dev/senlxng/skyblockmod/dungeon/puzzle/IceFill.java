package dev.senlxng.skyblockmod.dungeon.puzzle;

import java.util.ArrayList;
import java.util.List;

/**
 * Ice Fill puzzle: walk over every ice block exactly once. Given the ice cells on one floor
 * and where you start, this finds a path that covers them all (a depth-first search that
 * tries the cell with the fewest ways on first, with a step limit). Pure Java.
 *
 * <p>Cells are on a small grid: {@code free[x][z]} is true for ice you still have to walk.
 */
public final class IceFill {
	private static final int[] DX = {1, -1, 0, 0};
	private static final int[] DZ = {0, 0, 1, -1};
	public static final int STEP_LIMIT = 200_000;

	private IceFill() {
	}

	/**
	 * A path from (sx, sz) through every free cell, as {x, z} pairs starting with the start
	 * cell; null if there is none (or it took too long). The start cell itself needn't be free.
	 */
	public static List<int[]> solve(boolean[][] free, int sx, int sz) {
		int w = free.length;
		int h = w == 0 ? 0 : free[0].length;
		boolean[][] left = new boolean[w][h];
		int remaining = 0;
		for (int x = 0; x < w; x++) {
			for (int z = 0; z < h; z++) {
				left[x][z] = free[x][z];
				if (free[x][z] && !(x == sx && z == sz)) {
					remaining++;
				}
			}
		}
		if (sx >= 0 && sx < w && sz >= 0 && sz < h) {
			left[sx][sz] = false;
		}
		List<int[]> path = new ArrayList<>();
		path.add(new int[] {sx, sz});
		int[] steps = {0};
		return dfs(left, sx, sz, remaining, path, steps) ? path : null;
	}

	private static boolean dfs(boolean[][] left, int x, int z, int remaining, List<int[]> path, int[] steps) {
		if (remaining == 0) {
			return true;
		}
		if (++steps[0] > STEP_LIMIT || hopeless(left, x, z)) {
			return false;
		}
		// Try neighbours with the fewest onward moves first (Warnsdorff)
		int[] order = new int[4];
		int[] ways = new int[4];
		int n = 0;
		for (int d = 0; d < 4; d++) {
			int nx = x + DX[d];
			int nz = z + DZ[d];
			if (open(left, nx, nz)) {
				int k = 0;
				for (int e = 0; e < 4; e++) {
					if (open(left, nx + DX[e], nz + DZ[e])) {
						k++;
					}
				}
				int at = n++;
				while (at > 0 && ways[at - 1] > k) {
					order[at] = order[at - 1];
					ways[at] = ways[at - 1];
					at--;
				}
				order[at] = d;
				ways[at] = k;
			}
		}
		for (int i = 0; i < n; i++) {
			int nx = x + DX[order[i]];
			int nz = z + DZ[order[i]];
			left[nx][nz] = false;
			path.add(new int[] {nx, nz});
			if (dfs(left, nx, nz, remaining - 1, path, steps)) {
				return true;
			}
			path.remove(path.size() - 1);
			left[nx][nz] = true;
			if (steps[0] > STEP_LIMIT) {
				return false;
			}
		}
		return false;
	}

	/**
	 * True if the cells left can't all be walked from (x, z): a cell with no way in, or more
	 * than one dead end (only the last cell of the path may be a dead end).
	 */
	private static boolean hopeless(boolean[][] left, int x, int z) {
		int deadEnds = 0;
		for (int cx = 0; cx < left.length; cx++) {
			for (int cz = 0; cz < left[0].length; cz++) {
				if (!left[cx][cz]) {
					continue;
				}
				int ways = Math.abs(cx - x) + Math.abs(cz - z) == 1 ? 1 : 0;
				for (int d = 0; d < 4; d++) {
					if (open(left, cx + DX[d], cz + DZ[d])) {
						ways++;
					}
				}
				if (ways == 0 || (ways == 1 && ++deadEnds > 1)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean open(boolean[][] g, int x, int z) {
		return x >= 0 && z >= 0 && x < g.length && z < g[0].length && g[x][z];
	}
}
