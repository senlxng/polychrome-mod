package dev.senlxng.skyblockmod.dungeon;

import java.util.Arrays;

/**
 * Draws a small dungeon map the way Hypixel does (rooms, big rooms, doors, checkmarks), for
 * the unit tests and the in-game smoke test. Room size 16, grid starting at pixel 5.
 *
 * <pre>
 *  (0,0) Entrance ─door─ (1,0)+(2,0) one 2×1 room, white check
 *     │door
 *  (0,1) Puzzle, green check      (2,1) Blood, reached by a wither door from (2,0)
 *  (0,2)+(1,2)+(0,3)+(1,3) one 2×2 room, red check (failed)   (3,0) not opened yet
 * </pre>
 */
public final class DungeonMapSample {
	public static final int ROOM = 16;
	public static final int OFF = 5;
	private static final int CELL = ROOM + 4;

	private DungeonMapSample() {
	}

	public static byte[] build() {
		byte[] c = new byte[DungeonMap.SIZE * DungeonMap.SIZE];
		Arrays.fill(c, (byte) 0);
		room(c, 0, 0, DungeonMap.C_ENTRANCE);
		room(c, 1, 0, DungeonMap.C_NORMAL);
		room(c, 2, 0, DungeonMap.C_NORMAL);
		joinRight(c, 1, 0, DungeonMap.C_NORMAL);
		check(c, 1, 0, DungeonMap.C_CHECK_WHITE);
		doorRight(c, 0, 0, DungeonMap.C_NORMAL);
		room(c, 0, 1, DungeonMap.C_PUZZLE);
		check(c, 0, 1, DungeonMap.C_ENTRANCE); // green check = all secrets
		doorDown(c, 0, 0, DungeonMap.C_NORMAL);
		room(c, 2, 1, DungeonMap.C_BLOOD);
		doorDown(c, 2, 0, DungeonMap.C_WITHER);
		for (int y = 2; y <= 3; y++) {
			for (int x = 0; x <= 1; x++) {
				room(c, x, y, DungeonMap.C_NORMAL);
			}
		}
		joinRight(c, 0, 2, DungeonMap.C_NORMAL);
		joinRight(c, 0, 3, DungeonMap.C_NORMAL);
		joinDown(c, 0, 2, DungeonMap.C_NORMAL);
		joinDown(c, 1, 2, DungeonMap.C_NORMAL);
		fill(c, OFF + ROOM, OFF + 2 * CELL + ROOM, 4, 4, DungeonMap.C_NORMAL); // middle of the 2×2
		check(c, 0, 2, DungeonMap.C_BLOOD); // red check = failed
		doorDown(c, 0, 1, DungeonMap.C_NORMAL);
		room(c, 3, 0, DungeonMap.C_UNOPENED);
		doorRight(c, 2, 0, DungeonMap.C_UNOPENED);
		return c;
	}

	private static void room(byte[] c, int cx, int cy, int color) {
		fill(c, OFF + cx * CELL, OFF + cy * CELL, ROOM, ROOM, color);
	}

	private static void joinRight(byte[] c, int cx, int cy, int color) {
		fill(c, OFF + cx * CELL + ROOM, OFF + cy * CELL, 4, ROOM, color);
	}

	private static void joinDown(byte[] c, int cx, int cy, int color) {
		fill(c, OFF + cx * CELL, OFF + cy * CELL + ROOM, ROOM, 4, color);
	}

	private static void doorRight(byte[] c, int cx, int cy, int color) {
		fill(c, OFF + cx * CELL + ROOM, OFF + cy * CELL + ROOM / 2 - 2, 4, 4, color);
	}

	private static void doorDown(byte[] c, int cx, int cy, int color) {
		fill(c, OFF + cx * CELL + ROOM / 2 - 2, OFF + cy * CELL + ROOM, 4, 4, color);
	}

	/** A small checkmark blob in the middle of a cell. */
	private static void check(byte[] c, int cx, int cy, int color) {
		fill(c, OFF + cx * CELL + ROOM / 2 - 2, OFF + cy * CELL + ROOM / 2 - 2, 5, 5, color);
	}

	private static void fill(byte[] c, int x0, int y0, int w, int h, int color) {
		for (int y = y0; y < y0 + h; y++) {
			for (int x = x0; x < x0 + w; x++) {
				c[y * DungeonMap.SIZE + x] = (byte) color;
			}
		}
	}
}
