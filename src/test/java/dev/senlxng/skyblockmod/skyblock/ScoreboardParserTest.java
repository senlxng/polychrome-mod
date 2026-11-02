package dev.senlxng.skyblockmod.skyblock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoreboardParserTest {
	@Test
	void hubWithHiddenEmojiAndSplitPurse() {
		ContextData d = Samples.scoreboard("scoreboard_hub.txt");
		assertTrue(d.onSkyblock);
		assertTrue(d.coop);
		assertFalse(d.guest);
		assertEquals("m45CD", d.serverFromScoreboard);
		assertEquals("Late Summer 24th", d.date);
		assertEquals("9:40pm", d.time);
		assertEquals("Village", d.zone);
		assertEquals(1_234_567, d.purse);
		assertEquals(1_234, d.bits);
		assertTrue(Double.isNaN(d.motes));
		assertEquals("Talk to the Banker", d.objective);
	}

	@Test
	void riftUsesMotesAndRiftZoneSymbol() {
		ContextData d = Samples.scoreboard("scoreboard_rift.txt");
		assertTrue(d.onSkyblock);
		assertFalse(d.coop);
		assertEquals("Wyld Woods", d.zone);
		assertEquals(4_567, d.motes);
		assertTrue(Double.isNaN(d.purse));
		assertEquals("11:10am", d.time);
		assertEquals("Early Winter 3rd", d.date);
	}

	@Test
	void dungeonZoneAndDecimalPurse() {
		ContextData d = Samples.scoreboard("scoreboard_dungeon.txt");
		assertEquals("The Catacombs (F7)", d.zone);
		assertEquals(987_654.3, d.purse, 1e-9);
		assertEquals("Spring 1st", d.date);
	}

	@Test
	void lobbyIsNotSkyblock() {
		ContextData d = Samples.scoreboard("scoreboard_lobby.txt");
		assertFalse(d.onSkyblock);
		assertEquals("", d.zone);
		assertTrue(Double.isNaN(d.purse));
	}

	@Test
	void garbageNeverThrows() {
		ContextData d = new ContextData();
		String[] junk = {null, "", "§", "Purse: ", "Purse: abc", "⏣", "07/31/26", "Objective", "​​", "Bits: -"};
		assertTrue(ScoreboardParser.parse("SKYBLOCK", junk, junk.length, d));
		assertTrue(Double.isNaN(d.purse));
		assertTrue(Double.isNaN(d.bits));
		assertEquals("", d.zone);
		assertFalse(ScoreboardParser.parse(null, junk, 0, d));
	}

	@Test
	void parsingAgainResetsOldValues() {
		ContextData d = Samples.scoreboard("scoreboard_hub.txt");
		ScoreboardParser.parse("SKYBLOCK", new String[0], 0, d);
		assertTrue(Double.isNaN(d.purse));
		assertEquals("", d.zone);
	}
}
