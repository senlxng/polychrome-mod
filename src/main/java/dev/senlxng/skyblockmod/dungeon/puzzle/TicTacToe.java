package dev.senlxng.skyblockmod.dungeon.puzzle;

/**
 * Tic-Tac-Toe puzzle: the best move for you. Board = 9 chars, row by row from the top
 * ('X', 'O' or ' '). Plain minimax (a 3x3 board is tiny). Pure Java.
 */
public final class TicTacToe {
	private static final int[][] LINES = {
			{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};

	private TicTacToe() {
	}

	/** 'X' or 'O' if someone has three in a row, else ' '. */
	public static char winner(char[] b) {
		for (int[] l : LINES) {
			if (b[l[0]] != ' ' && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) {
				return b[l[0]];
			}
		}
		return ' ';
	}

	public static boolean full(char[] b) {
		for (char c : b) {
			if (c == ' ') {
				return false;
			}
		}
		return true;
	}

	/**
	 * Whose turn it is: the side with fewer marks. With equal marks we can't tell from the
	 * board, so {@code firstMover} decides.
	 */
	public static char toMove(char[] b, char firstMover) {
		int x = 0;
		int o = 0;
		for (char c : b) {
			if (c == 'X') {
				x++;
			} else if (c == 'O') {
				o++;
			}
		}
		if (x == o) {
			return firstMover;
		}
		return x < o ? 'X' : 'O';
	}

	/** Best cell (0..8) for {@code me}, or -1 if the game is over. Wins sooner beat wins later. */
	public static int bestMove(char[] board, char me) {
		if (winner(board) != ' ' || full(board)) {
			return -1;
		}
		char[] b = board.clone();
		int best = -1;
		int bestScore = Integer.MIN_VALUE;
		// Centre, corners, then edges: among equal moves the natural one is picked
		for (int i : new int[] {4, 0, 2, 6, 8, 1, 3, 5, 7}) {
			if (b[i] != ' ') {
				continue;
			}
			b[i] = me;
			int s = -score(b, other(me), 1);
			b[i] = ' ';
			if (s > bestScore) {
				bestScore = s;
				best = i;
			}
		}
		return best;
	}

	/** Score for the side to move ({@code turn}): +win, -loss, 0 draw. */
	private static int score(char[] b, char turn, int depth) {
		char w = winner(b);
		if (w != ' ') {
			return w == turn ? 10 - depth : depth - 10;
		}
		if (full(b)) {
			return 0;
		}
		int best = Integer.MIN_VALUE;
		for (int i = 0; i < 9; i++) {
			if (b[i] == ' ') {
				b[i] = turn;
				best = Math.max(best, -score(b, other(turn), depth + 1));
				b[i] = ' ';
			}
		}
		return best;
	}

	private static char other(char c) {
		return c == 'X' ? 'O' : 'X';
	}
}
