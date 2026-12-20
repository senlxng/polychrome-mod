package dev.senlxng.skyblockmod.dungeon.puzzle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Boulder: a 7x6 grid of boxes; a button on a box's side pushes it one cell away from that
 * side, into an empty cell. The goal is an open walk from the entrance (past the last row)
 * to the cell in front of the chest (middle column, row 0). Pure: unit-tested.
 *
 * <p>Other mods use a fixed table of known layouts; this searches instead (fewest pushes, a
 * breadth-first search over which cells hold a box), so a layout no table lists still works.
 * First it only uses buttons you can walk to; if that finds nothing, any button.
 */
public final class Boulder {
	public static final int COLS = 7;
	public static final int ROWS = 6;
	public static final int GOAL_COL = 3;
	/** Column and row steps: 0 = toward the chest (row - 1), 1 = away, 2 = column + 1, 3 = column - 1. */
	public static final int[] DC = {0, 0, 1, -1};
	public static final int[] DR = {-1, 1, 0, 0};
	private static final int MAX_STATES = 60_000;

	/** Push the box at (col, row) one cell in direction dir. */
	public record Push(int col, int row, int dir) {
	}

	private Boulder() {
	}

	private static int bit(int c, int r) {
		return r * COLS + c;
	}

	public static boolean filled(long state, int c, int r) {
		return (state >>> bit(c, r) & 1L) != 0;
	}

	public static long state(boolean[][] filled) {
		long s = 0;
		for (int c = 0; c < COLS; c++) {
			for (int r = 0; r < ROWS; r++) {
				if (filled[c][r]) {
					s |= 1L << bit(c, r);
				}
			}
		}
		return s;
	}

	/** Empty cells you can walk to from the entrance (the side past the last row). */
	static long reachable(long state) {
		long seen = 0;
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		for (int c = 0; c < COLS; c++) {
			if (!filled(state, c, ROWS - 1)) {
				seen |= 1L << bit(c, ROWS - 1);
				queue.add(bit(c, ROWS - 1));
			}
		}
		while (!queue.isEmpty()) {
			int b = queue.poll();
			int c = b % COLS;
			int r = b / COLS;
			for (int d = 0; d < 4; d++) {
				int nc = c + DC[d];
				int nr = r + DR[d];
				if (nc < 0 || nr < 0 || nc >= COLS || nr >= ROWS || filled(state, nc, nr)) {
					continue;
				}
				long m = 1L << bit(nc, nr);
				if ((seen & m) == 0) {
					seen |= m;
					queue.add(bit(nc, nr));
				}
			}
		}
		return seen;
	}

	public static boolean solved(long state) {
		return (reachable(state) >>> bit(GOAL_COL, 0) & 1L) != 0;
	}

	/** The pushes (fewest first found) that open the way, an empty list if it's open, or null. */
	public static List<Push> solve(boolean[][] filled) {
		long start = state(filled);
		List<Push> p = search(start, true);
		return p != null ? p : search(start, false);
	}

	private static List<Push> search(long start, boolean mustReach) {
		if (solved(start)) {
			return List.of();
		}
		Map<Long, long[]> parent = new HashMap<>(); // state -> {previous state, push packed}
		parent.put(start, null);
		ArrayDeque<Long> queue = new ArrayDeque<>();
		queue.add(start);
		while (!queue.isEmpty() && parent.size() < MAX_STATES) {
			long s = queue.poll();
			long reach = mustReach ? reachable(s) : 0;
			for (int c = 0; c < COLS; c++) {
				for (int r = 0; r < ROWS; r++) {
					if (!filled(s, c, r)) {
						continue;
					}
					for (int d = 0; d < 4; d++) {
						int tc = c + DC[d];
						int tr = r + DR[d];
						if (tc < 0 || tr < 0 || tc >= COLS || tr >= ROWS || filled(s, tc, tr)) {
							continue;
						}
						if (mustReach) {
							// You press the button on the side opposite the push: stand there
							int pc = c - DC[d];
							int pr = r - DR[d];
							boolean entrance = pr == ROWS && pc >= 0 && pc < COLS;
							boolean inside = pc >= 0 && pr >= 0 && pc < COLS && pr < ROWS
									&& (reach >>> bit(pc, pr) & 1L) != 0;
							if (!entrance && !inside) {
								continue;
							}
						}
						long next = s & ~(1L << bit(c, r)) | 1L << bit(tc, tr);
						if (parent.containsKey(next)) {
							continue;
						}
						parent.put(next, new long[] {s, (long) c << 16 | (long) r << 8 | d});
						if (solved(next)) {
							List<Push> out = new ArrayList<>();
							for (long at = next; parent.get(at) != null; at = parent.get(at)[0]) {
								long m = parent.get(at)[1];
								out.add(new Push((int) (m >>> 16), (int) (m >>> 8 & 0xFF), (int) (m & 0xFF)));
							}
							Collections.reverse(out);
							return out;
						}
						queue.add(next);
					}
				}
			}
		}
		return null;
	}
}
