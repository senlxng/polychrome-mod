package dev.senlxng.skyblockmod.party;

import dev.senlxng.skyblockmod.waypoint.SharedCoords;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.1: party alerts (Diana mobs with coordinates, drops) and the extra coordinate formats. */
class PartyActivityTest {
	private final PartyActivity.Result r = new PartyActivity.Result();

	@Test
	void dianaMobSharesInTheCommonFormats() {
		// Patcher / SkyHanni style with a "| note"
		assertTrue(PartyActivity.parse("Party > [MVP+] Bob: x: -12, y: 70, z: 33 | Minos Inquisitor", r));
		assertEquals(PartyActivity.Kind.DIANA_MOB, r.kind);
		assertEquals("Bob", r.sender);
		assertEquals("Minos Inquisitor", r.what);
		assertEquals(-12, r.x);
		assertEquals(70, r.y);
		assertEquals(33, r.z);
		// Skytils style without commas, short name
		assertTrue(PartyActivity.parse("Party > Amy: x: 5 y: 64 z: -100 inq", r));
		assertEquals("Minos Inquisitor", r.what);
		// Mob first, plain numbers
		assertTrue(PartyActivity.parse("Party > [VIP] Cat: Minos Champion at 100 72 -40", r));
		assertEquals("Minos Champion", r.what);
		assertEquals(-40, r.z);
		// Brackets, other mobs
		assertTrue(PartyActivity.parse("Party > Dan: Gaia Construct (1, 80, 2)", r));
		assertEquals("Gaia Construct", r.what);
		assertTrue(PartyActivity.parse("Party > Eve: x:1 y:70 z:2 siamese lynx", r));
		assertEquals("Siamese Lynxes", r.what);
		assertTrue(PartyActivity.parse("Party > Fox: x: 1, y: 70, z: 2 Minotaur!", r));
		assertEquals("Minotaur", r.what);
	}

	@Test
	void talkingAboutMobsWithoutCoordsIsNotAnAlert() {
		assertFalse(PartyActivity.parse("Party > Bob: any inquisitors yet?", r));
		assertFalse(PartyActivity.parse("Party > Bob: x: 1, y: 70, z: 2", r)); // just coords: Waypoints handles it
		assertTrue(r.hasCoords);
		assertFalse(PartyActivity.parse("Party > Bob: inquire at 1 70 2", r)); // "inq" must be a whole word
		assertFalse(PartyActivity.parse("Guild > Bob: x: 1, y: 70, z: 2 Minos Inquisitor", r)); // party only
	}

	@Test
	void drops() {
		assertTrue(PartyActivity.parse("Party > Bob: RARE DROP! Chimera I (+250% ✯ Magic Find)", r));
		assertEquals(PartyActivity.Kind.DROP, r.kind);
		assertTrue(r.what.startsWith("RARE DROP! Chimera"));
		assertTrue(PartyActivity.parse("Party > [MVP++] Amy: CRAZY RARE DROP! (Scythe Blade)", r));
		assertTrue(PartyActivity.parse("Party > Cat: just got a daedalus stick!!", r));
		assertTrue(PartyActivity.parse("Party > Dan: PRAY TO RNGESUS", r));
		assertFalse(PartyActivity.parse("Party > Dan: my rng meter is at 40%", r));
		assertFalse(PartyActivity.parse("Party > Dan: gg", r));
	}

	@Test
	void digLinesAndNameTags() {
		assertEquals("Minos Inquisitor", PartyActivity.dugOut("Uh oh! You dug out a Minos Inquisitor!"));
		assertEquals("Siamese Lynxes", PartyActivity.dugOut("Oi! You dug out Siamese Lynxes!"));
		assertEquals("Gaia Construct", PartyActivity.dugOut("Yikes! You dug out a Gaia Construct!"));
		assertNull(PartyActivity.dugOut("You dug out a Griffin Burrow!"));
		assertNull(PartyActivity.dugOut("Party > Bob: You dug out a Minos Inquisitor!".substring(0, 5)));
		assertEquals("Minos Inquisitor", PartyActivity.dianaTag("[lv750] ✿ minos inquisitor 40m/40m❤"));
		assertEquals("Minotaur", PartyActivity.dianaTag("[lv210] minotaur 75k❤"));
		assertNull(PartyActivity.dianaTag("[lv5] zombie 100❤"));
		assertNull(PartyActivity.dianaTag("champion of the arena")); // short forms only count in chat
	}

	@Test
	void sharedCoordsExtraFormats() {
		SharedCoords.Result c = new SharedCoords.Result();
		assertTrue(SharedCoords.parse("Party > Bob: -12 70 33", true, c));
		assertEquals(-12, c.x);
		assertTrue(SharedCoords.parse("Party > Bob: x: 1, y: 2, z: 3 | Minos Inquisitor", true, c));
		assertEquals("Minos Inquisitor", c.note);
		// Plain numbers only in party chat, and y must be a real height
		assertFalse(SharedCoords.parse("Guild > Bob: 12 70 33", false, c));
		assertFalse(SharedCoords.parse("Party > Bob: 1000 2000 3000", true, c));
		assertFalse(SharedCoords.parse("Party > Bob: 1.5 2.5 3.5", true, c));
	}
}
