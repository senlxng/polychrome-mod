package dev.senlxng.skyblockmod.dungeon;

import dev.senlxng.skyblockmod.dungeon.DungeonMap.Check;
import dev.senlxng.skyblockmod.dungeon.DungeonMap.Layout;
import dev.senlxng.skyblockmod.dungeon.DungeonMap.Link;
import dev.senlxng.skyblockmod.dungeon.DungeonMap.RoomType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DungeonMapTest {
	@Test
	void gridFromTheEntrance() {
		Layout l = DungeonMap.parse(DungeonMapSample.build());
		assertEquals(16, l.roomSize);
		assertEquals(20, l.cell);
		assertEquals(5, l.offX);
		assertEquals(5, l.offY);
		assertEquals(6, l.cols);
		assertEquals(6, l.rows);
		assertEquals(4, l.usedCols); // the sample only uses a 4×4 corner: drawn that size
		assertEquals(4, l.usedRows);
	}

	@Test
	void roomTypesAndChecks() {
		Layout l = DungeonMap.parse(DungeonMapSample.build());
		assertEquals(RoomType.ENTRANCE, l.type[l.index(0, 0)]);
		assertEquals(RoomType.PUZZLE, l.type[l.index(0, 1)]);
		assertEquals(RoomType.BLOOD, l.type[l.index(2, 1)]);
		assertEquals(RoomType.UNOPENED, l.type[l.index(3, 0)]);
		assertEquals(RoomType.NONE, l.type[l.index(5, 5)]);
		assertEquals(Check.CLEARED, l.check[l.index(1, 0)]);
		assertEquals(Check.ALL_SECRETS, l.check[l.index(0, 1)]);
		assertEquals(Check.FAILED, l.check[l.index(0, 2)]);
		assertEquals(Check.NONE, l.check[l.index(0, 0)]); // the entrance's own green isn't a check
		assertEquals(Check.NONE, l.check[l.index(2, 1)]); // nor the blood room's red
	}

	@Test
	void doorsAndBigRooms() {
		Layout l = DungeonMap.parse(DungeonMapSample.build());
		assertEquals(Link.DOOR, l.right[l.index(0, 0)]);
		assertEquals(Link.DOOR, l.down[l.index(0, 0)]);
		assertEquals(Link.SAME_ROOM, l.right[l.index(1, 0)]);
		assertEquals(Link.DOOR, l.down[l.index(2, 0)]);
		assertEquals(DungeonMap.C_WITHER, l.downDoor[l.index(2, 0)]);
		assertEquals(Link.NONE, l.right[l.index(0, 1)]);
		assertTrue(l.corner[l.index(0, 2)]);
		// 2×1 room = one group, 2×2 room = one group of 4
		assertEquals(l.group[l.index(1, 0)], l.group[l.index(2, 0)]);
		assertEquals(2, l.cellsInRoom(l.index(2, 0)));
		assertEquals(4, l.cellsInRoom(l.index(1, 3)));
		assertNotEquals(l.group[l.index(0, 0)], l.group[l.index(1, 0)]);
		assertEquals(Check.FAILED, l.roomCheck(l.index(1, 3))); // the check is in another cell of the room
		// Rooms: entrance, 2×1, puzzle, blood, 2×2, unopened = 6; cleared (white/green) = 2
		assertEquals(6, l.groups);
		assertEquals(2, l.clearedRooms());
	}

	@Test
	void notADungeonMap() {
		assertNull(DungeonMap.parse(new byte[128 * 128]));   // no entrance
		assertNull(DungeonMap.parse(new byte[10]));          // too small
		assertNull(DungeonMap.parse(null));
	}

	@Test
	void decorationsAndWorldPositions() {
		assertEquals(0f, DungeonMap.decorationToPixel((byte) -128));
		assertEquals(64f, DungeonMap.decorationToPixel((byte) 0));
		// The first room's corner (-200) is at the grid start; one room further is one cell further
		assertEquals(5, dev.senlxng.skyblockmod.module.impl.DungeonMapModule.worldToMap(-200, 5, 20), 0.001);
		assertEquals(25, dev.senlxng.skyblockmod.module.impl.DungeonMapModule.worldToMap(-168, 5, 20), 0.001);
	}

	@Test
	void checkmarkInABigRoomsGap() {
		byte[] c = DungeonMapSample.build();
		// Move the 2×1 room's white check from its first cell's middle into the gap between its cells
		for (int y = 11; y < 16; y++) {
			for (int x = 11; x < 16; x++) {
				c[y * 128 + x + 20] = (byte) DungeonMap.C_NORMAL;
			}
		}
		for (int y = 12; y < 15; y++) {
			for (int x = 42; x < 45; x++) {
				c[y * 128 + x] = (byte) DungeonMap.C_CHECK_WHITE;
			}
		}
		Layout l = DungeonMap.parse(c);
		assertEquals(Check.NONE, l.check[l.index(1, 0)]);
		assertEquals(Check.CLEARED, l.gapCheck[l.index(1, 0)]);
		assertEquals(1, l.gapWhere[l.index(1, 0)]);
		assertEquals(Check.CLEARED, l.roomCheck(l.index(2, 0)));
		assertEquals(2, l.clearedRooms()); // still counted
	}

	@Test
	void arrowDirections() {
		// Facing south (yaw 0, marker rot 0) the arrow points down the map; north points up
		assertEquals(180f, DungeonMap.markerAngle((byte) 0) % 360, 0.001);
		assertEquals(0f, DungeonMap.yawAngle(180f) % 360, 0.001);
		assertEquals(270f, DungeonMap.yawAngle(90f) % 360, 0.001); // yaw 90 = facing west = left
		assertEquals(DungeonMap.yawAngle(90f) % 360, DungeonMap.markerAngle((byte) 4) % 360, 0.001);
	}
}
