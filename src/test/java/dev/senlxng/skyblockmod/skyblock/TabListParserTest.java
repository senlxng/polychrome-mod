package dev.senlxng.skyblockmod.skyblock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TabListParserTest {
	private static ContextData parse(String sample) {
		String[] lines = Samples.lines(sample);
		ContextData d = new ContextData();
		TabListParser.parse(lines, lines.length, d);
		return d;
	}

	@Test
	void hubWidgets() {
		ContextData d = parse("tab_hub.txt");
		assertEquals(Island.HUB, d.island);
		assertEquals("Hub", d.islandName);
		assertFalse(d.dungeon);
		assertEquals("mini45CD", d.serverFromTab);
		assertEquals("Apple", d.profile);
		assertEquals(234, d.sbLevel);
		assertEquals(55, d.skillLevel[Skill.FARMING.ordinal()]);
		assertEquals(45.2, d.skillPercent[Skill.FARMING.ordinal()], 1e-9);
		assertEquals(40, d.skillLevel[Skill.MINING.ordinal()]); // roman XL
		assertTrue(d.skillMaxed[Skill.MINING.ordinal()]);
		assertEquals(49, d.skillLevel[Skill.COMBAT.ordinal()]);
		assertEquals(-1, d.skillLevel[Skill.FISHING.ordinal()]);
	}

	@Test
	void dungeonLine() {
		ContextData d = parse("tab_dungeon.txt");
		assertEquals(Island.DUNGEON, d.island);
		assertTrue(d.dungeon);
		assertEquals("Catacombs", d.islandName);
	}

	@Test
	void unknownIslandKeepsRawName() {
		ContextData d = new ContextData();
		TabListParser.parse(new String[]{"Area: Brand New Island"}, 1, d);
		assertEquals(Island.UNKNOWN, d.island);
		assertEquals("Brand New Island", d.islandName);
	}

	@Test
	void tabServerWinsOverScoreboard() {
		ContextData d = Samples.scoreboard("scoreboard_hub.txt");
		assertEquals("m45CD", d.server());
		TabListParser.parse(Samples.lines("tab_hub.txt"), Samples.lines("tab_hub.txt").length, d);
		assertEquals("mini45CD", d.server());
	}

	@Test
	void garbageNeverThrows() {
		ContextData d = new ContextData();
		String[] junk = {null, "", "Area: ", "SB Level: [", "SB Level: no bracket", "Profile: ", "Server:"};
		TabListParser.parse(junk, junk.length, d);
		assertEquals(-1, d.sbLevel);
		assertEquals(Island.NONE, d.island); // SkyblockContext turns this into UNKNOWN when on SkyBlock
	}
}
