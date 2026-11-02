package dev.senlxng.skyblockmod.waypoint;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SharedCoordsTest {
	private final SharedCoords.Result r = new SharedCoords.Result();

	@Test
	void partyLineWithNote() {
		assertTrue(SharedCoords.parse("Party > [MVP+] Steve_12: x: -12, y: 70, z: 33 Inquisitor", true, r));
		assertEquals("Steve_12", r.sender);
		assertEquals(-12, r.x);
		assertEquals(70, r.y);
		assertEquals(33, r.z);
		assertEquals("Inquisitor", r.note);
		assertTrue(r.party);
	}

	@Test
	void noRankNoCommasDecimals() {
		assertTrue(SharedCoords.parse("Party > alex: x: 1.5 y: 64 z: -2.25", true, r));
		assertEquals("alex", r.sender);
		assertEquals(1.5, r.x);
		assertEquals(-2.25, r.z);
		assertEquals("", r.note);
	}

	@Test
	void partyOnlyIgnoresOtherChats() {
		String guild = "Guild > [VIP] Bob [Officer]: x: 1, y: 2, z: 3";
		assertFalse(SharedCoords.parse(guild, true, r));
		assertTrue(SharedCoords.parse(guild, false, r));
		assertFalse(r.party);
	}

	@Test
	void notCoordinates() {
		assertFalse(SharedCoords.parse("Party > [MVP+] Steve: anyone got a spare x?", true, r));
		assertFalse(SharedCoords.parse("Party > Steve: x: 99999999, y: 70, z: 1", true, r)); // outside the world
	}

	@Test
	void format() {
		assertEquals("x: 1, y: 70, z: -3", SharedCoords.format(1, 70, -3, ""));
		assertEquals("x: 1, y: 70, z: -3 Inquisitor", SharedCoords.format(1, 70, -3, " Inquisitor "));
		assertTrue(SharedCoords.parse("Party > Me: " + SharedCoords.format(5, 6, 7, "hi"), true, r));
		assertEquals("hi", r.note);
	}
}
