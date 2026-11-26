package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiningRouteTest {
	@Test
	void markUnmarkAndNext() {
		MiningRoute r = new MiningRoute();
		assertTrue(r.toggle(10, 100, 10));
		assertTrue(r.toggle(20, 105, 10));
		assertTrue(r.toggle(30, 110, 15));
		assertEquals(3, r.size());
		assertFalse(r.toggle(20, 105, 10)); // marking it again removes it
		assertEquals(2, r.size());
		assertEquals(30, r.x(1));
		// Standing on top of point 0 (feet one block above it)
		assertEquals(0, r.nearest(10.5, 101, 10.5, 3));
		assertEquals(1, r.next(0));
		assertEquals(0, r.next(1)); // loops
		assertEquals(-1, r.nearest(50, 100, 50, 3));
		assertTrue(r.removeLast());
		assertEquals(1, r.size());
	}

	@Test
	void savesAndLoads() {
		MiningRoute r = new MiningRoute();
		r.name = "Onyx loop";
		r.island = "Dwarven Mines";
		r.add(-1, 64, 2);
		r.add(5, 70, -9);
		MiningRoute back = MiningRoute.fromJson(r.toJson());
		assertEquals("Onyx loop", back.name);
		assertEquals("Dwarven Mines", back.island);
		assertEquals(2, back.size());
		assertEquals(-9, back.z(1));
		assertEquals(0, MiningRoute.fromJson(null).size());
	}

	@Test
	void sharesWithOtherMods() {
		MiningRoute r = new MiningRoute();
		r.add(1, 2, 3);
		r.add(-4, 5, -6);
		MiningRoute back = MiningRoute.importText(r.export());
		assertEquals(2, back.size());
		assertEquals(-4, back.x(1));
		// ColeWeight-style list out of order: sorted by the "name" numbers, decimals floored
		MiningRoute cole = MiningRoute.importText("[{\"x\":10,\"y\":20,\"z\":30,\"r\":0,\"g\":1,\"b\":0,\"options\":{\"name\":\"2\"}},"
				+ "{\"x\":-1.5,\"y\":64,\"z\":7,\"options\":{\"name\":1}}]");
		assertEquals(2, cole.size());
		assertEquals(-2, cole.x(0));
		assertEquals(10, cole.x(1));
		// Plain lines
		MiningRoute lines = MiningRoute.importText("1 64 2\n-3, 65, 4\nnot a point\n5;66;-7");
		assertEquals(3, lines.size());
		assertEquals(-7, lines.z(2));
		assertNull(MiningRoute.importText("hello"));
		assertNull(MiningRoute.importText("[broken"));
		assertNull(MiningRoute.importText(""));
	}
}
