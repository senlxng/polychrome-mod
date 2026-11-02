package dev.senlxng.skyblockmod.dungeon;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecretsTest {
	/** A made-up world: a few blocks, everything else air (0). */
	private static final class FakeWorld implements RoomPrint.Blocks {
		final Map<Long, Integer> blocks = new HashMap<>();

		void set(int x, int y, int z, int id) {
			blocks.put(((long) x * 31 + y) * 1_000_003L + z, id);
		}

		@Override
		public int id(int x, int y, int z) {
			return blocks.getOrDefault(((long) x * 31 + y) * 1_000_003L + z, 0);
		}

		@Override
		public boolean loaded(int x, int z) {
			return true;
		}
	}

	/**
	 * A "room" in cell (cx, cz), turned {@code turn} quarter turns: a middle column, and four
	 * different blocks around it that move with the turn, like real room features.
	 */
	private static FakeWorld room(int cx, int cz, int turn) {
		FakeWorld w = new FakeWorld();
		int mx = RoomPrint.middle(cx);
		int mz = RoomPrint.middle(cz);
		w.set(mx, 60, mz, 1);
		w.set(mx, 61, mz, 2);
		// Four different features on the 4 turned spots of the first reference offset (7, 3),
		// plus a floor everywhere like a real room
		int[][] features = {{7, 3}, {-3, 7}, {-7, -3}, {3, -7}};
		for (int x = -15; x <= 15; x++) {
			for (int z = -15; z <= 15; z++) {
				w.set(mx + x, 55, mz + z, 5);
			}
		}
		for (int k = 0; k < features.length; k++) {
			int[] o = RoomPrint.rotate(features[k][0], features[k][1], turn);
			for (int y = 62; y < 64 + k; y++) {
				w.set(mx + o[0], y, mz + o[1], 10 + k);
			}
		}
		return w;
	}

	@Test
	void recognisesTurnedRooms() {
		RoomPrint.Print p = RoomPrint.learn(room(2, 3, 0), 2, 3);
		assertNotNull(p);
		for (int turn = 0; turn < 4; turn++) {
			assertEquals(turn, RoomPrint.rotation(room(2, 3, turn), 2, 3, p), "turn " + turn);
		}
		// Same room in another cell: the middle column is what's compared, position doesn't matter
		assertEquals(1, RoomPrint.rotation(room(4, 0, 1), 4, 0, p));
		// A different room isn't this one
		FakeWorld other = room(2, 3, 0);
		other.set(RoomPrint.middle(2), 70, RoomPrint.middle(3), 99);
		assertEquals(-1, RoomPrint.rotation(other, 2, 3, p));
	}

	@Test
	void plainOrUnloadedCellsArentLearned() {
		assertNull(RoomPrint.learn(new FakeWorld(), 0, 0)); // all air
		RoomPrint.Blocks unloaded = new RoomPrint.Blocks() {
			public int id(int x, int y, int z) {
				return y;
			}

			public boolean loaded(int x, int z) {
				return false;
			}
		};
		assertNull(RoomPrint.learn(unloaded, 0, 0));
		assertEquals(0, RoomPrint.cellOf(-200));
		assertEquals(0, RoomPrint.cellOf(-169));
		assertEquals(1, RoomPrint.cellOf(-168));
		assertEquals(-1, RoomPrint.cellOf(-201));
	}

	@Test
	void secretsFollowTheTurn() {
		SecretStore store = new SecretStore();
		FakeWorld run1 = room(1, 1, 0);
		SecretStore.Match m = store.findOrLearn(run1, 1, 1);
		assertEquals(0, m.rotation());
		int mx = RoomPrint.middle(1);
		int mz = RoomPrint.middle(1);
		assertTrue(store.addSecret(m, 1, 1, SecretStore.Kind.CHEST, mx + 5, 64, mz + 2));
		assertFalse(store.addSecret(m, 1, 1, SecretStore.Kind.CHEST, mx + 5, 64, mz + 3)); // same spot
		store.setTotal(m, 4);

		// Next run: the same room, a quarter turn, in another cell
		FakeWorld run2 = room(3, 0, 1);
		SecretStore.Match m2 = store.find(run2, 3, 0);
		assertNotNull(m2);
		assertEquals(1, m2.rotation());
		assertEquals(4, m2.cell().total);
		int[] w = SecretStore.worldPos(m2.cell().secrets.get(0), 3, 0, 1);
		int[] turned = RoomPrint.rotate(5, 2, 1);
		assertArrayEquals(new int[] {RoomPrint.middle(3) + turned[0], 64, RoomPrint.middle(0) + turned[1]}, w);

		// Saving keeps everything
		SecretStore back = new SecretStore();
		back.fromJson(store.toJson());
		assertEquals(1, back.size());
		assertEquals(1, back.find(run2, 3, 0).cell().secrets.size());
		back.fromJson(com.google.gson.JsonParser.parseString("[{\"center\":\"x\"}]"));
		assertEquals(0, back.size()); // broken entry skipped
	}

	@Test
	void runCountsAndChests() {
		DungeonRun run = DungeonRun.CURRENT;
		run.reset();
		assertArrayEquals(new int[] {3, 7}, DungeonRun.parseSecrets("1,234/1,234❤     3/7 Secrets     500/500✎ Mana"));
		assertNull(DungeonRun.parseSecrets("1,234/1,234❤     500/500✎ Mana"));
		assertEquals(0, run.setSecrets(5, 2, 7)); // first time we see the room
		assertEquals(1, run.setSecrets(5, 3, 7));
		assertEquals(0, run.setSecrets(5, 3, 7));
		assertEquals(3, run.found(5));
		run.collect(10, 64, 10);
		assertTrue(run.isCollected(10, 65, 10));
		assertFalse(run.isCollected(13, 64, 10));
		run.addLoot(5, 1000);
		run.addLoot(6, 500);
		assertEquals(1500, run.totalLoot(), 0.01);
		run.putChest(new DungeonRun.Chest("Gold Chest", 1_300_000, 100_000, 3), 0);
		run.putChest(new DungeonRun.Chest("Diamond Chest", 200_000, 250_000, 2), 0);
		assertEquals("Gold Chest", run.bestChest().name());
		run.reset();
		assertTrue(run.chests().isEmpty());

		DungeonMap.Layout l = DungeonMap.parse(DungeonMapSample.build());
		assertEquals(l.index(1, 0), DungeonRun.roomKey(l, 2, 0)); // 2×1 room: its first cell
		assertEquals(l.index(0, 2), DungeonRun.roomKey(l, 1, 3)); // 2×2 room
		assertEquals(-1, DungeonRun.roomKey(l, 9, 9));
	}

	@Test
	void rewardChests() {
		assertEquals("Gold Chest", RewardChest.chestName("§8Gold Chest"));
		assertEquals("Bedrock Chest", RewardChest.chestName("Bedrock Chest"));
		assertNull(RewardChest.chestName("Large Chest"));
		assertTrue(RewardChest.isOpenButton("§aOpen Reward Chest"));
		assertEquals(100_000, RewardChest.cost(List.of("§7Cost", "§6100,000 Coins", "§9Dungeon Chest Key", "", "§eClick to open!")), 0.01);
		assertEquals(0, RewardChest.cost(List.of("§7Cost", "§aFREE", "")), 0.01);
		assertEquals(0, RewardChest.cost(List.of("§eClick to open!")), 0.01);
		assertArrayEquals(new String[] {"ESSENCE_WITHER", "20"}, RewardChest.essence("§dWither Essence §8x20"));
		assertNull(RewardChest.essence("Recombobulator 3000"));
	}
}
