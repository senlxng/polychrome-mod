package dev.senlxng.skyblockmod.dungeon.puzzle;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PuzzleSolversTest {
	// ---- Quiz ----

	@Test
	void quizKnowsAnswers() {
		assertTrue(Quiz.isQuestion("                 What is the name of Rick's brother?"));
		assertFalse(Quiz.isQuestion("What is my favourite colour?"));
		assertEquals(1, Quiz.optionIndex("     ⓑ Pat"));
		assertEquals(-1, Quiz.optionIndex("Pat"));
		assertEquals("Pat", Quiz.optionText("     ⓑ Pat"));
		assertTrue(Quiz.isRight("What is the name of Rick's brother?", "Pat", 300));
		assertFalse(Quiz.isRight("What is the name of Rick's brother?", "Marco", 300));
		assertTrue(Quiz.isRight("Which of these is not a dragon in The End?", "Zoomer Dragon", 300));
		assertTrue(Quiz.isRight("What SkyBlock year is it?", "Year 412", 412));
		assertFalse(Quiz.isRight("What SkyBlock year is it?", "Year 411", 412));
		assertFalse(Quiz.isRight("Unknown question?", "Pat", 300));
	}

	// ---- Tic-Tac-Toe ----

	@Test
	void ticTacToeBlocksAndWins() {
		// O threatens the top row: X must block at 2
		assertEquals(2, TicTacToe.bestMove("OO X     ".toCharArray(), 'X'));
		// X can win at 8 (diagonal) rather than block
		assertEquals(8, TicTacToe.bestMove("X OOX    ".toCharArray(), 'X'));
		// Opening against a corner: take the centre
		assertEquals(4, TicTacToe.bestMove("O        ".toCharArray(), 'X'));
		assertEquals(-1, TicTacToe.bestMove("XXXOO    ".toCharArray(), 'O'));
		assertEquals('X', TicTacToe.winner("XXXOO    ".toCharArray()));
	}

	@Test
	void ticTacToeTurn() {
		assertEquals('X', TicTacToe.toMove("O        ".toCharArray(), 'O'));
		assertEquals('O', TicTacToe.toMove("X        ".toCharArray(), 'X'));
		assertEquals('X', TicTacToe.toMove("XO       ".toCharArray(), 'X'));
	}

	@Test
	void ticTacToeNeverLosesFromAnyStart() {
		// Play our move for X against every O reply; X must never lose
		assertFalse(oCanWin(new char[] {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '}, 'O'));
	}

	private static boolean oCanWin(char[] b, char turn) {
		char w = TicTacToe.winner(b);
		if (w != ' ' || TicTacToe.full(b)) {
			return w == 'O';
		}
		if (turn == 'X') {
			int m = TicTacToe.bestMove(b, 'X');
			b[m] = 'X';
			boolean r = oCanWin(b, 'O');
			b[m] = ' ';
			return r;
		}
		for (int i = 0; i < 9; i++) {
			if (b[i] == ' ') {
				b[i] = 'O';
				boolean r = oCanWin(b, 'X');
				b[i] = ' ';
				if (r) {
					return true;
				}
			}
		}
		return false;
	}

	// ---- Creeper Beams ----

	@Test
	void creeperBeamPairsGoThroughTheCreeper() {
		List<double[]> l = new ArrayList<>();
		l.add(new double[] {-7.5, 2.5, 0.5}); // 0 \ through (0.5,2.5,0.5)
		l.add(new double[] {8.5, 2.5, 0.5}); // 1 /
		l.add(new double[] {0.5, 6.5, -7.5}); // 2 \ diagonal through the centre
		l.add(new double[] {0.5, -1.5, 8.5}); // 3 /
		l.add(new double[] {8.5, 6.5, 8.5}); // 4: no partner
		var pairs = CreeperBeams.pairs(l, 0.5, 2.5, 0.5);
		assertEquals(2, pairs.size());
		Set<String> got = new HashSet<>();
		for (var p : pairs) {
			got.add(p.a() + "-" + p.b());
		}
		assertTrue(got.contains("0-1"));
		assertTrue(got.contains("2-3"));
	}

	@Test
	void creeperBeamIgnoresLanternsOnOneSide() {
		List<double[]> l = new ArrayList<>();
		l.add(new double[] {2.5, 2.5, 0.5});
		l.add(new double[] {5.5, 2.5, 0.5}); // both to the east: the creeper isn't between them
		assertTrue(CreeperBeams.pairs(l, 0.5, 2.5, 0.5).isEmpty());
	}

	// ---- Ice Fill ----

	@Test
	void iceFillCoversEveryCell() {
		String[] rows = {
				"#####",
				"#.#.#", // '#' = ice to walk, '.' = no ice
				"#####"};
		boolean[][] free = grid(rows);
		List<int[]> path = IceFill.solve(free, 1, 0);
		assertNotNull(path);
		assertValidPath(free, path, 1, 0);
	}

	@Test
	void iceFillSevenBySeven() {
		String[] rows = {
				"#######",
				"#######",
				"#######",
				"###.###", // hole in the very middle
				"#######",
				"#######",
				"#######"};
		boolean[][] free = grid(rows);
		List<int[]> path = IceFill.solve(free, 0, 0);
		assertNotNull(path);
		assertValidPath(free, path, 0, 0);
	}

	@Test
	void iceFillImpossibleGivesNull() {
		// A plus shape can't be covered starting from one arm's end
		String[] rows = {
				".#.",
				"###",
				".#."};
		assertNull(IceFill.solve(grid(rows), 1, 0));
	}

	private static boolean[][] grid(String[] rows) {
		boolean[][] g = new boolean[rows[0].length()][rows.length];
		for (int z = 0; z < rows.length; z++) {
			for (int x = 0; x < rows[z].length(); x++) {
				g[x][z] = rows[z].charAt(x) == '#';
			}
		}
		return g;
	}

	private static void assertValidPath(boolean[][] free, List<int[]> path, int sx, int sz) {
		int cells = 0;
		for (boolean[] col : free) {
			for (boolean b : col) {
				if (b) {
					cells++;
				}
			}
		}
		assertEquals(cells, path.size());
		assertEquals(sx, path.get(0)[0]);
		assertEquals(sz, path.get(0)[1]);
		Set<String> seen = new HashSet<>();
		for (int i = 0; i < path.size(); i++) {
			int[] p = path.get(i);
			assertTrue(free[p[0]][p[1]]);
			assertTrue(seen.add(p[0] + "," + p[1]));
			if (i > 0) {
				int[] q = path.get(i - 1);
				assertEquals(1, Math.abs(p[0] - q[0]) + Math.abs(p[1] - q[1]));
			}
		}
	}

	// ---- Teleport Maze ----

	@Test
	void teleportMazeFindsExitFromFacing() {
		TeleportMaze m = new TeleportMaze();
		m.addPad(0.5, 0.5);
		m.addPad(10.5, 0.5);
		m.addPad(0.5, 10.5);
		m.addPad(10.5, 10.5);
		m.addPad(0.5, 0.6); // same pad again: ignored
		assertEquals(4, m.padCount());
		assertEquals(-1, m.likelyExit());
		// Left pad 0, landed on pad 1 facing +Z (yaw 0): the exit is pad 3 straight ahead
		m.teleported(0.5, 0.5, 10.5, 0.5, 0f);
		assertTrue(m.used(0));
		assertTrue(m.used(1));
		assertEquals(3, m.likelyExit());
	}

	@Test
	void teleportMazeNoGuessWhenNothingAhead() {
		TeleportMaze m = new TeleportMaze();
		m.addPad(0.5, 0.5);
		m.addPad(10.5, 0.5);
		m.addPad(0.5, 10.5);
		// Facing -Z (yaw 180) from pad 1: nothing that way
		m.teleported(0.5, 0.5, 10.5, 0.5, 180f);
		assertEquals(-1, m.likelyExit());
	}
}
