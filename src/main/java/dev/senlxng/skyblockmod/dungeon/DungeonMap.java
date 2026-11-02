package dev.senlxng.skyblockmod.dungeon;

/**
 * Reads Hypixel's dungeon map (the 128×128 map item in the last hotbar slot) into a grid of
 * rooms: type, checkmark, doors, and which cells belong to the same big room. Pure Java.
 *
 * <p>Hypixel draws each room as a square of one colour with 4-pixel gaps between rooms. Big
 * rooms (2×1, L, 2×2) fill the gap; doors are a short piece in the middle of the gap. The
 * room size is 16 pixels on big floors and 18 on small ones; we measure it from the green
 * entrance room. Colour values are the raw map bytes community mods have used for years.
 */
public final class DungeonMap {
	public static final int SIZE = 128;
	public static final int MAX_CELLS = 6;

	// Raw map colour bytes
	public static final int C_ENTRANCE = 30;
	public static final int C_BLOOD = 18;
	public static final int C_NORMAL = 63;
	public static final int C_PUZZLE = 66;
	public static final int C_FAIRY = 82;
	public static final int C_TRAP = 62;
	public static final int C_MINIBOSS = 74;
	public static final int C_UNOPENED = 85;
	public static final int C_WITHER = 119;
	public static final int C_CHECK_WHITE = 34;

	public enum RoomType {
		NONE("Nothing"), ENTRANCE("Entrance"), BLOOD("Blood room"), NORMAL("Room"), PUZZLE("Puzzle"),
		FAIRY("Fairy room"), TRAP("Trap room"), MINIBOSS("Miniboss room"), UNOPENED("Not opened yet"), OTHER("Room");

		public final String label;

		RoomType(String label) {
			this.label = label;
		}

		static RoomType of(int color) {
			return switch (color) {
				case 0 -> NONE;
				case C_ENTRANCE -> ENTRANCE;
				case C_BLOOD -> BLOOD;
				case C_NORMAL -> NORMAL;
				case C_PUZZLE -> PUZZLE;
				case C_FAIRY -> FAIRY;
				case C_TRAP -> TRAP;
				case C_MINIBOSS -> MINIBOSS;
				case C_UNOPENED -> UNOPENED;
				default -> OTHER;
			};
		}
	}

	public enum Check {
		NONE(""), CLEARED("Cleared"), ALL_SECRETS("All secrets found"), FAILED("Failed"), UNKNOWN("Unexplored");

		public final String label;

		Check(String label) {
			this.label = label;
		}
	}

	/** What fills the gap between a cell and its neighbour. */
	public enum Link { NONE, DOOR, SAME_ROOM }

	/** A read map. Arrays are indexed by {@code y * cols + x}. */
	public static final class Layout {
		public final int roomSize;
		public final int cell;
		public final int offX;
		public final int offY;
		public final int cols;
		public final int rows;
		public final RoomType[] type;
		public final Check[] check;
		public final Link[] right;
		public final Link[] down;
		/** Door colour (raw byte) for DOOR links, 0 otherwise. */
		public final int[] rightDoor;
		public final int[] downDoor;
		/** The 4×4 gap square below-right is filled (middle of a 2×2 room). */
		public final boolean[] corner;
		/** A checkmark Hypixel drew in a big room's gap next to this cell, and where. */
		public final Check[] gapCheck;
		public final byte[] gapWhere; // 0 none, 1 right gap, 2 gap below, 3 corner
		/** Same number = same room (big rooms span several cells). -1 for empty cells. */
		public final int[] group;
		public final int groups;
		/** Columns / rows that have rooms (the drawn size; small floors use fewer). */
		public final int usedCols;
		public final int usedRows;

		Layout(int roomSize, int offX, int offY, int cols, int rows) {
			this.roomSize = roomSize;
			this.cell = roomSize + 4;
			this.offX = offX;
			this.offY = offY;
			this.cols = cols;
			this.rows = rows;
			int n = cols * rows;
			type = new RoomType[n];
			check = new Check[n];
			right = new Link[n];
			down = new Link[n];
			rightDoor = new int[n];
			downDoor = new int[n];
			corner = new boolean[n];
			gapCheck = new Check[n];
			gapWhere = new byte[n];
			group = new int[n];
			groups = 0;
			usedCols = cols;
			usedRows = rows;
		}

		private Layout(Layout l, int groups, int usedCols, int usedRows) {
			roomSize = l.roomSize;
			cell = l.cell;
			offX = l.offX;
			offY = l.offY;
			cols = l.cols;
			rows = l.rows;
			type = l.type;
			check = l.check;
			right = l.right;
			down = l.down;
			rightDoor = l.rightDoor;
			downDoor = l.downDoor;
			corner = l.corner;
			gapCheck = l.gapCheck;
			gapWhere = l.gapWhere;
			group = l.group;
			this.groups = groups;
			this.usedCols = usedCols;
			this.usedRows = usedRows;
		}

		public int index(int x, int y) {
			return y * cols + x;
		}

		/** Map pixel of a cell's top-left corner. */
		public int pixelX(int cx) {
			return offX + cx * cell;
		}

		public int pixelY(int cy) {
			return offY + cy * cell;
		}

		/** Cells in the same room as {@code i}. */
		public int cellsInRoom(int i) {
			int g = group[i];
			if (g < 0) {
				return 0;
			}
			int n = 0;
			for (int v : group) {
				if (v == g) {
					n++;
				}
			}
			return n;
		}

		/** The room's checkmark (drawn in one of its cells, or in a gap of a big room). */
		public Check roomCheck(int i) {
			int g = group[i];
			if (g < 0) {
				return Check.NONE;
			}
			for (int j = 0; j < group.length; j++) {
				if (group[j] == g && check[j] != Check.NONE) {
					return check[j];
				}
				if (group[j] == g && gapCheck[j] != Check.NONE) {
					return gapCheck[j];
				}
			}
			return Check.NONE;
		}

		/** Rooms (not cells) with a white or green checkmark, and all rooms on the map. */
		public int clearedRooms() {
			int n = 0;
			boolean[] seen = new boolean[groups];
			for (int i = 0; i < group.length; i++) {
				int g = group[i];
				Check c = g >= 0 && !seen[g] ? roomCheck(i) : Check.NONE;
				if (c == Check.CLEARED || c == Check.ALL_SECRETS) {
					seen[g] = true;
					n++;
				}
			}
			return n;
		}
	}

	private DungeonMap() {
	}

	private static int px(byte[] c, int x, int y) {
		return x < 0 || y < 0 || x >= SIZE || y >= SIZE ? 0 : c[y * SIZE + x] & 0xFF;
	}

	/** Reads the map, or returns null if there's no entrance room to measure from (not a dungeon map). */
	public static Layout parse(byte[] colors) {
		if (colors == null || colors.length < SIZE * SIZE) {
			return null;
		}
		// 1. The entrance room: the first row with a long green run gives size and position
		int ex = -1;
		int ey = -1;
		int size = 0;
		for (int y = 0; y < SIZE && ex < 0; y++) {
			int run = 0;
			for (int x = 0; x <= SIZE; x++) {
				if (x < SIZE && px(colors, x, y) == C_ENTRANCE) {
					run++;
				} else {
					if (run >= 14 && run <= 20) {
						ex = x - run;
						ey = y;
						size = run;
						break;
					}
					run = 0;
				}
			}
		}
		if (ex < 0) {
			return null;
		}
		int cell = size + 4;
		int offX = ex % cell;
		int offY = ey % cell;
		int cols = Math.min(MAX_CELLS, (SIZE - offX + 4) / cell);
		int rows = Math.min(MAX_CELLS, (SIZE - offY + 4) / cell);
		Layout l = new Layout(size, offX, offY, cols, rows);

		// 2. Each cell: type, checkmark, links to the right and below
		int mid = size / 2;
		for (int cy = 0; cy < rows; cy++) {
			for (int cx = 0; cx < cols; cx++) {
				int i = l.index(cx, cy);
				int x0 = l.pixelX(cx);
				int y0 = l.pixelY(cy);
				int color = px(colors, x0 + 2, y0 + 2);
				RoomType t = RoomType.of(color);
				l.type[i] = t;
				l.check[i] = Check.NONE;
				l.right[i] = Link.NONE;
				l.down[i] = Link.NONE;
				if (t == RoomType.NONE) {
					continue;
				}
				l.check[i] = checkOf(px(colors, x0 + mid, y0 + mid), color);
				l.gapCheck[i] = Check.NONE;
				if (cx + 1 < cols) {
					int near = px(colors, x0 + size + 1, y0 + 2);    // near the top: only filled for big rooms
					int door = px(colors, x0 + size + 1, y0 + mid);  // the middle: doors
					if (near == color) {
						l.right[i] = Link.SAME_ROOM;
					} else if (door != 0) {
						l.right[i] = Link.DOOR;
						l.rightDoor[i] = door;
					}
				}
				if (cy + 1 < rows) {
					int near = px(colors, x0 + 2, y0 + size + 1);
					int door = px(colors, x0 + mid, y0 + size + 1);
					if (near == color) {
						l.down[i] = Link.SAME_ROOM;
					} else if (door != 0) {
						l.down[i] = Link.DOOR;
						l.downDoor[i] = door;
					}
				}
				l.corner[i] = px(colors, x0 + size + 1, y0 + size + 1) == color;
				// Big rooms: Hypixel may put the checkmark in the middle of the room, i.e. in a gap
				if (l.right[i] == Link.SAME_ROOM) {
					gap(l, i, checkOf(px(colors, x0 + size + 2, y0 + mid), color), 1);
				}
				if (l.down[i] == Link.SAME_ROOM) {
					gap(l, i, checkOf(px(colors, x0 + mid, y0 + size + 2), color), 2);
				}
				if (l.corner[i]) {
					gap(l, i, checkOf(px(colors, x0 + size + 2, y0 + size + 2), color), 3);
				}
			}
		}

		// 3. Group cells joined by SAME_ROOM links (union-find)
		int n = cols * rows;
		int[] parent = new int[n];
		for (int i = 0; i < n; i++) {
			parent[i] = i;
		}
		for (int cy = 0; cy < rows; cy++) {
			for (int cx = 0; cx < cols; cx++) {
				int i = l.index(cx, cy);
				if (l.right[i] == Link.SAME_ROOM) {
					union(parent, i, l.index(cx + 1, cy));
				}
				if (l.down[i] == Link.SAME_ROOM) {
					union(parent, i, l.index(cx, cy + 1));
				}
			}
		}
		int usedCols = 1;
		int usedRows = 1;
		int[] ids = new int[n];
		java.util.Arrays.fill(ids, -1);
		int groups = 0;
		for (int i = 0; i < n; i++) {
			if (l.type[i] == RoomType.NONE) {
				l.group[i] = -1;
				continue;
			}
			usedCols = Math.max(usedCols, i % cols + 1);
			usedRows = Math.max(usedRows, i / cols + 1);
			int root = find(parent, i);
			if (ids[root] < 0) {
				ids[root] = groups++;
			}
			l.group[i] = ids[root];
		}
		return new Layout(l, groups, usedCols, usedRows);
	}

	/** A checkmark colour at a spot inside a room of {@code roomColor}, or NONE. */
	private static Check checkOf(int pixel, int roomColor) {
		if (pixel == roomColor) {
			return Check.NONE;
		}
		return switch (pixel) {
			case C_CHECK_WHITE -> Check.CLEARED;
			case C_ENTRANCE -> Check.ALL_SECRETS;
			case C_BLOOD -> Check.FAILED;
			case C_WITHER -> Check.UNKNOWN;
			default -> Check.NONE;
		};
	}

	private static void gap(Layout l, int i, Check c, int where) {
		if (c != Check.NONE && l.gapCheck[i] == Check.NONE) {
			l.gapCheck[i] = c;
			l.gapWhere[i] = (byte) where;
		}
	}

	private static int find(int[] p, int i) {
		while (p[i] != i) {
			p[i] = p[p[i]];
			i = p[i];
		}
		return i;
	}

	private static void union(int[] p, int a, int b) {
		p[find(p, a)] = find(p, b);
	}

	/** Hypixel's dungeon grid: room corners start at x/z = -200, one room every 32 blocks. */
	public static double worldToMap(double world, int off, int cell) {
		return off + (world + 200) * cell / 32.0;
	}

	/**
	 * Arrow angle (degrees, 0 = pointing up/north on screen) for a map marker's rotation.
	 * Minecraft stores rotation = yaw / 22.5, and yaw 0 faces south (down on the map).
	 */
	public static float markerAngle(byte rot) {
		return rot * 22.5f + 180f;
	}

	/** Arrow angle for a player yaw (0 = facing south). */
	public static float yawAngle(float yaw) {
		return yaw + 180f;
	}

	/** Map decoration coordinate (-128..127) -> map pixel (0..127). */
	public static float decorationToPixel(byte v) {
		return (v + 128) / 2f;
	}
}
