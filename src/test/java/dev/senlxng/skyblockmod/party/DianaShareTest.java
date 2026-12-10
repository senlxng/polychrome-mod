package dev.senlxng.skyblockmod.party;

import dev.senlxng.skyblockmod.party.DianaShare.Decision;
import dev.senlxng.skyblockmod.party.DianaShare.Find;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.11: when a rare Diana find is shared on its own. Nothing here can send anything. */
class DianaShareTest {
	private final DianaShare s = new DianaShare();

	private Decision mob(long now) {
		return s.decide(Find.MOB, true, true, true, true, true, now);
	}

	@Test
	void everyConditionMustHold() {
		assertEquals(Decision.OFF, s.decide(Find.MOB, false, true, true, true, true, 1000));
		assertEquals(Decision.NOT_PICKED, s.decide(Find.MOB, true, false, true, true, true, 1000));
		assertEquals(Decision.NOT_IN_HUB, s.decide(Find.MOB, true, true, false, true, true, 1000));
		assertEquals(Decision.EVENT_OFF, s.decide(Find.MOB, true, true, true, false, true, 1000));
		assertEquals(Decision.NOT_IN_PARTY, s.decide(Find.MOB, true, true, true, true, false, 1000));
		assertEquals(Decision.SEND, mob(1000));
	}

	@Test
	void oneMessagePerFindAndNotTooMany() {
		assertTrue(s.newFind("Sphinx", 1000));
		assertFalse(s.newFind("Sphinx", 1500)); // the same line again
		assertTrue(s.newFind("Manticore", 1600));
		assertTrue(s.newFind("Manticore", 1600 + DianaShare.SAME_FIND_MS));

		long now = 100_000;
		s.sent(Find.MOB, now);
		assertEquals(Decision.TOO_SOON, mob(now + DianaShare.GAP_MS - 1));
		// A drop right after its mob has its own gap
		assertEquals(Decision.SEND, s.decide(Find.DROP, true, true, true, true, true, now + 1));
		assertEquals(Decision.SEND, mob(now + DianaShare.GAP_MS));
		for (int i = 1; i < DianaShare.BURST; i++) {
			s.sent(Find.MOB, now + i * DianaShare.GAP_MS);
		}
		assertEquals(Decision.TOO_SOON, mob(now + DianaShare.WINDOW_MS - 1));
		assertEquals(Decision.SEND, mob(now + DianaShare.WINDOW_MS));
		s.sent(Find.MOB, now + DianaShare.WINDOW_MS);
		s.reset();
		assertEquals(Decision.SEND, mob(now + DianaShare.WINDOW_MS));
	}

	@Test
	void onlyMyOwnDigsCount() {
		assertEquals("Minos Inquisitor", PartyActivity.dugOut("Uh oh! You dug out a Minos Inquisitor!"));
		assertEquals("Sphinx", PartyActivity.dugOut("Good Grief! You dug out a Sphinx!"));
		assertEquals("Manticore", PartyActivity.dugOut("You dug out an Empyrean Manticore!"));
		assertEquals("King Minos", PartyActivity.dugOut("Danger! You dug out King Minos!"));
		for (String other : new String[] {
				"Party > [MVP+] Bob: Uh oh! You dug out a Minos Inquisitor!",
				"Guild > Bob: You dug out a Minos Inquisitor!",
				"[MVP+] Bob: You dug out a Sphinx!",
				"Bob: You dug out a Sphinx!",
				"From [VIP] Bob: You dug out a King Minos!",
				"Bob dug out a Minos Inquisitor!",
				"[Polychrome] Sphinx! Click here to send its spot to your party.",
				"Uh oh! You dug out a Minos Inquisitor! (copied)",
				"You dug out a inq!", "You dug out a champion!",
				"You dug out a Griffin Burrow! (1/4)", "Wow! You dug out 5,000 coins!", ""}) {
			assertNull(PartyActivity.dugOut(other), other);
		}
		assertNull(PartyActivity.dugOut(null));
	}

	@Test
	void onlyMyOwnRareDropsCount() {
		assertEquals("Chimera I", DianaShare.rareDrop("RARE DROP! Chimera I (+250% ✯ Magic Find)"));
		assertEquals("Daedalus Stick", DianaShare.rareDrop("RARE DROP! Daedalus Stick (+250% ✯ Magic Find)"));
		assertEquals("Braided Griffin Feather", DianaShare.rareDrop("RARE DROP! You dug out a Braided Griffin Feather!"));
		assertNull(DianaShare.rareDrop("RARE DROP! You dug out a Griffin Feather!")); // common
		assertNull(DianaShare.rareDrop("RARE DROP! Enchanted Book (+10% ✯ Magic Find)"));
		assertNull(DianaShare.rareDrop("Party > Bob: RARE DROP! Chimera I"));
		assertNull(DianaShare.rareDrop("Bob: RARE DROP! Chimera I"));
		assertNull(DianaShare.rareDrop(null));
		assertFalse(DianaShare.isRareDrop("Chimeras"));
	}

	@Test
	void partyMeansSomeoneElseToo() {
		Party p = new Party();
		assertFalse(DianaShare.inParty(null, "Me"));
		assertFalse(DianaShare.inParty(p, "Me"));
		PartyChat.apply(p, "Me invited Bob to the party! They have 60 seconds to accept.", "Me");
		assertFalse(DianaShare.inParty(p, "Me")); // nobody accepted yet
		PartyChat.apply(p, "Bob joined the party.", "Me");
		assertTrue(DianaShare.inParty(p, "me"));
		PartyChat.apply(p, "You left the party.", "Me");
		assertFalse(DianaShare.inParty(p, "Me"));
	}

	@Test
	void ourOwnReaderUnderstandsWhatWeSend() {
		PartyActivity.Result r = new PartyActivity.Result();
		for (String mob : new String[] {"Minos Inquisitor", "Sphinx", "Manticore", "King Minos"}) {
			String cmd = DianaShare.mobCommand(-12, 70, 33, mob);
			assertEquals("pc x: -12, y: 70, z: 33 " + mob, cmd);
			assertTrue(PartyActivity.parse("Party > [MVP+] Bob: " + cmd.substring(3), r));
			assertEquals(PartyActivity.Kind.DIANA_MOB, r.kind);
			assertEquals(mob, r.what);
			assertEquals(-12, r.x);
			assertEquals(33, r.z);
		}
		// The format SkyHanni sends
		assertTrue(PartyActivity.parse("Party > Amy: x: -144, y: 59, z: -119 | Sphinx", r));
		assertEquals("Sphinx", r.what);
		assertTrue(PartyActivity.parse("Party > Bob: " + DianaShare.dropCommand("Chimera I").substring(3), r));
		assertEquals(PartyActivity.Kind.DROP, r.kind);
	}

	/** Party Highlights can show these through walls (opt-in): chat-only mobs must not get in. */
	@Test
	void newMobsAreNotHighlighted() {
		assertNull(PartyActivity.dianaTag("[lv1250] sphinx 10m❤"));
		assertNull(PartyActivity.dianaTag("[lv1250] manticore 10m❤"));
		assertNull(PartyActivity.dianaTag("[lv338] king minos 100m❤"));
		assertEquals("Minos Inquisitor", PartyActivity.dianaTag("[lv750] minos inquisitor 40m❤"));
	}
}
