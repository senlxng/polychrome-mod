package dev.senlxng.skyblockmod.dungeon;

/**
 * Recognises a dungeon room cell by its blocks, and which way it's turned. Pure Java: the
 * world is given as a small interface, so tests can use a made-up one.
 *
 * <p>Hypixel's dungeon grid: room cells start at x/z = -200, one every 32 blocks, the middle
 * 15 blocks in. A room can appear turned in 4 ways around its middle, so:
 * <ul>
 *   <li>the <b>middle column</b> (all blocks from y 50 to 150 at the cell's centre) doesn't
 *       change when the room turns: its hash says which room it might be;</li>
 *   <li>a second <b>reference column</b> off-centre does move: checking it at the 4 turned
 *       positions tells the turn. We pick a reference whose 4 turned columns all differ, so
 *       the answer is never ambiguous.</li>
 * </ul>
 * Big rooms work cell by cell: turning a big room turns each of its cells around its own middle.
 */
public final class RoomPrint {
	public static final int ORIGIN = -200;
	public static final int CELL = 32;
	public static final int HALF = 15;
	public static final int Y_MIN = 50;
	public static final int Y_MAX = 150;
	/** Candidate reference offsets from the cell's middle (not on a diagonal or axis, so turns move them). */
	private static final int[][] REFS = {{7, 3}, {11, -5}, {4, 9}, {13, 6}, {9, -12}, {3, 13}, {6, -10}};

	/** The world, as far as we need it. */
	public interface Blocks {
		/** A number for the block at a position (same block = same number). */
		int id(int x, int y, int z);

		/** True if the blocks at this x/z are loaded. */
		boolean loaded(int x, int z);
	}

	/** What we remember to recognise a cell: middle column hash, reference offset and its hash (turn 0). */
	public record Print(long center, int ref, long refHash) {
	}

	private RoomPrint() {
	}

	public static int cellOf(double world) {
		return (int) Math.floor((world - ORIGIN) / CELL);
	}

	public static int middle(int cell) {
		return ORIGIN + cell * CELL + HALF;
	}

	/** Offset (dx, dz) from the middle, turned {@code r} quarter turns. */
	public static int[] rotate(int dx, int dz, int r) {
		return switch (r & 3) {
			case 1 -> new int[] {-dz, dx};
			case 2 -> new int[] {-dx, -dz};
			case 3 -> new int[] {dz, -dx};
			default -> new int[] {dx, dz};
		};
	}

	public static int[] unrotate(int dx, int dz, int r) {
		return rotate(dx, dz, 4 - (r & 3));
	}

	/**
	 * Hash of one column, or 0 if it isn't loaded or is all one block (air, solid stone:
	 * nothing to recognise it by).
	 */
	public static long column(Blocks b, int x, int z) {
		if (!b.loaded(x, z)) {
			return 0;
		}
		long h = 0xcbf29ce484222325L;
		int first = b.id(x, Y_MIN, z);
		boolean mixed = false;
		for (int y = Y_MIN; y < Y_MAX; y++) {
			int id = b.id(x, y, z);
			mixed |= id != first;
			h = (h ^ id) * 0x100000001b3L;
		}
		return mixed ? (h == 0 ? 1 : h) : 0;
	}

	/** The middle column hash of a cell (0 = not loaded / nothing to go by). */
	public static long centerHash(Blocks b, int cx, int cz) {
		return column(b, middle(cx), middle(cz));
	}

	/** A new print of the cell as it's turned now (turn 0), or null if it can't be recognised reliably. */
	public static Print learn(Blocks b, int cx, int cz) {
		long center = centerHash(b, cx, cz);
		if (center == 0) {
			return null;
		}
		int mx = middle(cx);
		int mz = middle(cz);
		for (int i = 0; i < REFS.length; i++) {
			long[] h = new long[4];
			boolean ok = true;
			for (int r = 0; r < 4 && ok; r++) {
				int[] o = rotate(REFS[i][0], REFS[i][1], r);
				h[r] = column(b, mx + o[0], mz + o[1]);
				ok = h[r] != 0;
				for (int k = 0; k < r && ok; k++) {
					ok = h[k] != h[r];
				}
			}
			if (ok) {
				return new Print(center, i, h[0]);
			}
		}
		return null;
	}

	/** How far this cell is turned compared with a print (0..3), or -1 if it isn't that room. */
	public static int rotation(Blocks b, int cx, int cz, Print p) {
		if (p.ref() < 0 || p.ref() >= REFS.length || centerHash(b, cx, cz) != p.center()) {
			return -1;
		}
		int mx = middle(cx);
		int mz = middle(cz);
		for (int r = 0; r < 4; r++) {
			int[] o = rotate(REFS[p.ref()][0], REFS[p.ref()][1], r);
			if (column(b, mx + o[0], mz + o[1]) == p.refHash()) {
				return r;
			}
		}
		return -1;
	}
}
