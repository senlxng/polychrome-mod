package dev.senlxng.skyblockmod.dungeon.puzzle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ice Path (the silverfish puzzle): the silverfish slides in a straight line until the next
 * cell is a wall (or off the board), and it must end on the gate cell. A breadth-first search
 * over the cells where a slide can stop gives the fewest hits. Pure: unit-tested.
 *
 * <p>The board is {@code open[col][row]} (true = free). Room shape and gate cell come from
 * how the room is described publicly (17x17, gate in the row next to the chest); unverified.
 */
public final class IcePath {
	/** Column and row steps for the four slide directions. */
	public static final int[] DC = {1, -1, 0, 0};
	public static final int[] DR = {0, 0, 1, -1};

	private IcePath() {
	}

	/** Where a slide from (c, r) in direction d stops; the same cell if it can't move. */
	public static int[] slide(boolean[][] open, int c, int r, int d) {
		int w = open.length;
		int h = open[0].length;
		while (true) {
			int nc = c + DC[d];
			int nr = r + DR[d];
			if (nc < 0 || nr < 0 || nc >= w || nr >= h || !open[nc][nr]) {
				return new int[] {c, r};
			}
			c = nc;
			r = nr;
		}
	}

	/**
	 * The stops from the start to the goal (start first, goal last), or null if the goal
	 * can't be reached. A slide that only passes over the goal doesn't count: it must stop there.
	 */
	public static List<int[]> solve(boolean[][] open, int sc, int sr, int gc, int gr) {
		int w = open.length;
		int h = open[0].length;
		if (sc < 0 || sr < 0 || sc >= w || sr >= h) {
			return null;
		}
		int[] parent = new int[w * h];
		java.util.Arrays.fill(parent, -2);
		int start = sc * h + sr;
		parent[start] = -1;
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add(start);
		int goal = gc * h + gr;
		while (!queue.isEmpty()) {
			int cur = queue.poll();
			if (cur == goal) {
				List<int[]> path = new ArrayList<>();
				for (int at = cur; at >= 0; at = parent[at]) {
					path.add(new int[] {at / h, at % h});
				}
				Collections.reverse(path);
				return path;
			}
			for (int d = 0; d < 4; d++) {
				int[] stop = slide(open, cur / h, cur % h, d);
				int next = stop[0] * h + stop[1];
				if (parent[next] == -2) {
					parent[next] = cur;
					queue.add(next);
				}
			}
		}
		return null;
	}

	/** The direction index (0..3) of the slide from a to b, or -1 if they're not in a line. */
	public static int direction(int[] a, int[] b) {
		int dc = Integer.signum(b[0] - a[0]);
		int dr = Integer.signum(b[1] - a[1]);
		for (int d = 0; d < 4; d++) {
			if (DC[d] == dc && DR[d] == dr && (dc == 0 || dr == 0) && (dc != 0 || dr != 0)) {
				return d;
			}
		}
		return -1;
	}
}
