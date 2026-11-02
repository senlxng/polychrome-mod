package dev.senlxng.skyblockmod.skyblock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionBarParserTest {
	private final String[] lines = Samples.lines("actionbar.txt");
	private final ActionBarParser.Result r = new ActionBarParser.Result();

	@Test
	void currentAndCompactNeeded() {
		assertTrue(ActionBarParser.parse(lines[0], r));
		assertEquals(Skill.FARMING, r.skill);
		assertEquals(12.5, r.gain);
		assertEquals(1_234_567, r.current);
		assertEquals(2_000_000, r.needed);
		assertFalse(r.totalOnly);

		assertTrue(ActionBarParser.parse(lines[1], r));
		assertEquals(Skill.MINING, r.skill);
		assertEquals(300_000, r.needed);
	}

	@Test
	void percentMode() {
		assertTrue(ActionBarParser.parse(lines[2], r));
		assertEquals(Skill.FORAGING, r.skill);
		assertEquals(45.2, r.percent, 1e-9);
		assertTrue(Double.isNaN(r.current));
	}

	@Test
	void maxedSkillShowsTotal() {
		assertTrue(ActionBarParser.parse(lines[3], r));
		assertEquals(Skill.COMBAT, r.skill);
		assertTrue(r.totalOnly);
		assertEquals(55_172_503, r.current);
		assertEquals(1_234, r.gain);

		assertTrue(ActionBarParser.parse(lines[4], r));
		assertTrue(r.totalOnly);
		assertEquals(55_172_518, r.current);
	}

	@Test
	void noGainIsIgnored() {
		assertFalse(ActionBarParser.parse(lines[5], r));
		assertFalse(ActionBarParser.parse(null, r));
		assertFalse(ActionBarParser.parse("+5 Cooking (1/2)", r)); // not a skill
		assertFalse(ActionBarParser.parse("+abc Farming (1/2)", r));
	}

	@Test
	void otherTables() {
		assertTrue(ActionBarParser.parse(lines[6], r));
		assertEquals(Skill.RUNECRAFTING, r.skill);
		assertEquals(1, Skill.RUNECRAFTING.levelFromNeeded(r.needed));
	}
}
