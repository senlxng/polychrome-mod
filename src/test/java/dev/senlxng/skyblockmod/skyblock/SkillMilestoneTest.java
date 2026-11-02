package dev.senlxng.skyblockmod.skyblock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillMilestoneTest {
	@Test
	void nextMultipleOfTen() {
		assertEquals(20, Skill.FARMING.nextMilestone(10));
		assertEquals(20, Skill.FARMING.nextMilestone(19));
		assertEquals(40, Skill.MINING.nextMilestone(37));
		assertEquals(10, Skill.COMBAT.nextMilestone(0));
		assertEquals(60, Skill.FARMING.nextMilestone(55));
		assertEquals(-1, Skill.FARMING.nextMilestone(60)); // maxed
		assertEquals(54, Skill.FORAGING.nextMilestone(50)); // Foraging stops at 54
		assertEquals(50, Skill.FISHING.nextMilestone(45));
		assertEquals(-1, Skill.FISHING.nextMilestone(50));
		assertEquals(-1, Skill.FARMING.nextMilestone(-1)); // unknown level
	}

	@Test
	void xpToReach() {
		// 18 -> 19 needs 100k, 19 -> 20 needs 200k; 40k already into level 18
		assertEquals(260_000, Skill.FARMING.xpToReach(18, 40_000, 20), 0.001);
		assertEquals(50, Skill.FARMING.xpToReach(0, 0, 1), 0.001);
		assertTrue(Double.isNaN(Skill.FARMING.xpToReach(20, 0, 20)));
		assertTrue(Double.isNaN(Skill.FARMING.xpToReach(-1, 0, 20)));
		assertTrue(Double.isNaN(Skill.FARMING.xpToReach(18, Double.NaN, 20)));
	}
}
