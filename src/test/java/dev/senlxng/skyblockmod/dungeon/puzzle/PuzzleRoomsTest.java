package dev.senlxng.skyblockmod.dungeon.puzzle;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.32: Ice Path, Boulder and Water Board. */
class PuzzleRoomsTest {
	/** Rows top (row 0) to bottom; '#' = wall. Returned as [col][row]. */
	private static boolean[][] grid(String... rows) {
		boolean[][] g = new boolean[rows[0].length()][rows.length];
		for (int r = 0; r < rows.length; r++) {
			for (int c = 0; c < rows[r].length(); c++) {
				g[c][r] = rows[r].charAt(c) != '#';
			}
		}
		return g;
	}

	// ---- Ice Path ----

	@Test
	void iceSlidesToTheWall() {
		boolean[][] g = grid(
				".....",
				"..#..",
				".....");
		assertArrayEquals(new int[] {4, 0}, IcePath.slide(g, 0, 0, 0));
		assertArrayEquals(new int[] {1, 1}, IcePath.slide(g, 0, 1, 0)); // stops before the wall
		assertArrayEquals(new int[] {0, 0}, IcePath.slide(g, 0, 0, 1)); // can't move
	}

	@Test
	void iceFindsFewestHits() {
		// Start bottom-left (0,4); goal (2,0) needs a wall to stop on
		boolean[][] g = grid(
				"..G#.",
				".....",
				".....",
				"...#.",
				".....");
		List<int[]> path = IcePath.solve(g, 0, 4, 2, 0);
		assertNotNull(path);
		assertArrayEquals(new int[] {0, 4}, path.get(0));
		assertArrayEquals(new int[] {2, 0}, path.get(path.size() - 1));
		// Every step is a real slide
		for (int i = 1; i < path.size(); i++) {
			int d = IcePath.direction(path.get(i - 1), path.get(i));
			assertTrue(d >= 0);
			assertArrayEquals(path.get(i), IcePath.slide(g, path.get(i - 1)[0], path.get(i - 1)[1], d));
		}
		// up to (0,0), right to (2,0) against the wall
		assertEquals(3, path.size());
	}

	@Test
	void iceGoalYouCantStopOnIsUnreachable() {
		boolean[][] g = grid(
				".....",
				".....",
				".....");
		assertNull(IcePath.solve(g, 0, 0, 2, 1)); // middle of an open floor: you always slide past
		assertEquals(1, IcePath.solve(g, 0, 0, 0, 0).size());
	}

	// ---- Boulder ----

	private static boolean[][] boxes(String... rows) {
		boolean[][] g = new boolean[Boulder.COLS][Boulder.ROWS];
		for (int r = 0; r < Boulder.ROWS; r++) {
			for (int c = 0; c < Boulder.COLS; c++) {
				g[c][r] = rows[r].charAt(c) == 'B';
			}
		}
		return g;
	}

	@Test
	void boulderAlreadyOpen() {
		List<Boulder.Push> p = Boulder.solve(boxes(
				"BBB.BBB",
				"BBB.BBB",
				"..B.B..",
				".......",
				".......",
				"......."));
		assertNotNull(p);
		assertTrue(p.isEmpty());
	}

	@Test
	void boulderPushesTheBlockingBoxAside() {
		boolean[][] g = boxes(
				"BB.B.BB",
				"BBBB.BB",
				"BBBB...",
				"BBBBBB.",
				"BBBBBB.",
				"BBBBBB.");
		List<Boulder.Push> p = Boulder.solve(g);
		assertNotNull(p);
		assertFalse(p.isEmpty());
		// Play the pushes: each is legal and the end is open
		long s = Boulder.state(g);
		for (Boulder.Push push : p) {
			assertTrue(Boulder.filled(s, push.col(), push.row()));
			int tc = push.col() + Boulder.DC[push.dir()];
			int tr = push.row() + Boulder.DR[push.dir()];
			assertFalse(Boulder.filled(s, tc, tr));
			s = s & ~(1L << (push.row() * Boulder.COLS + push.col())) | 1L << (tr * Boulder.COLS + tc);
		}
		assertTrue(Boulder.solved(s));
		// One push: (3,0) left into the free (2,0), pressed from (4,0)
		assertEquals(List.of(new Boulder.Push(3, 0, 3)), p);
	}

	@Test
	void boulderPressesAButtonYouCanWalkTo() {
		boolean[][] g = boxes(
				"...B...",
				"BB..BBB",
				".......",
				".......",
				".......",
				".......");
		// Walk to (2,0) through the gap and push (3,0) away from you into (4,0)
		assertEquals(List.of(new Boulder.Push(3, 0, 2)), Boulder.solve(g));
	}

	@Test
	void boulderFallsBackToAnyButton() {
		// A full wall in row 1: no button on your side helps, so any button counts
		boolean[][] g = boxes(
				"...B...",
				"BBBBBBB",
				".......",
				".......",
				".......",
				".......");
		List<Boulder.Push> p = Boulder.solve(g);
		assertNotNull(p);
		long s = Boulder.state(g);
		for (Boulder.Push push : p) {
			int tc = push.col() + Boulder.DC[push.dir()];
			int tr = push.row() + Boulder.DR[push.dir()];
			s = s & ~(1L << (push.row() * Boulder.COLS + push.col())) | 1L << (tr * Boulder.COLS + tc);
		}
		assertTrue(Boulder.solved(s));
	}

	@Test
	void boulderHopeless() {
		boolean[][] g = boxes(
				"BBBBBBB",
				"BBBBBBB",
				"BBBBBBB",
				"BBBBBBB",
				"BBBBBBB",
				"BBBBBBB");
		assertNull(Boulder.solve(g));
	}

	// ---- Water Board ----

	@Test
	void waterLayouts() {
		assertEquals(0, WaterBoard.layout(WaterBoard.GOLD | WaterBoard.CLAY));
		assertEquals(1, WaterBoard.layout(WaterBoard.EMERALD | WaterBoard.QUARTZ));
		assertEquals(2, WaterBoard.layout(WaterBoard.QUARTZ | WaterBoard.DIAMOND));
		assertEquals(3, WaterBoard.layout(WaterBoard.GOLD | WaterBoard.QUARTZ));
		assertEquals(-1, WaterBoard.layout(WaterBoard.COAL));
		// gold + clay wins over gold + quartz
		assertEquals(0, WaterBoard.layout(WaterBoard.GOLD | WaterBoard.CLAY | WaterBoard.QUARTZ));
	}

	@Test
	void waterLeversToFlip() {
		// Layout 2, purple: quartz + gold + diamond on. Gold and coal are on now.
		int flip = WaterBoard.toFlip(2, 0, WaterBoard.GOLD | WaterBoard.COAL);
		assertEquals(WaterBoard.QUARTZ | WaterBoard.DIAMOND | WaterBoard.COAL, flip);
		assertEquals(0, WaterBoard.toFlip(2, 3, 0)); // green in layout 2: all off
		assertEquals(2, WaterBoard.nextColor(new boolean[] {false, false, true, true, false}));
		assertEquals(-1, WaterBoard.nextColor(new boolean[5]));
	}
}
