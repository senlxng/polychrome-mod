package dev.senlxng.skyblockmod.skyblock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillTrackerTest {
	private final SkillTracker tracker = new SkillTracker();
	private final ActionBarParser.Result r = new ActionBarParser.Result();

	private double feed(String text, long now) {
		assertTrue(ActionBarParser.parse(text, r), text);
		return tracker.onActionBar(r, now);
	}

	@Test
	void levelComesFromNeededXp() {
		feed("+12.5 Farming (1,234,567/2M)", 0);
		SkillTracker.State s = tracker.active();
		assertEquals(Skill.FARMING, s.skill);
		assertEquals(37, s.level); // 2,000,000 is the XP for level 37 -> 38
		assertEquals(1_234_567 / 2_000_000.0, s.fraction(), 1e-9);
	}

	@Test
	void repeatedMessageCountsOnce() {
		assertEquals(10, feed("+10 Mining (1,000/300k)", 0));
		assertEquals(0, feed("+10 Mining (1,000/300k)", 1000));
		assertEquals(0, feed("+10 Mining (1,000/300k)", 2000));
		assertEquals(30, feed("+10 Mining (1,030/300k)", 3000)); // three gains between messages
	}

	@Test
	void levelUpAddsTheRest() {
		feed("+10 Mining (299,990/300k)", 0);
		assertEquals(20, feed("+20 Mining (10/400k)", 1000));
		assertEquals(21, tracker.active().level);
	}

	@Test
	void percentModeUsesLevelFromTab() {
		tracker.onTab(Skill.FORAGING, 20, 10, false); // level 20 -> 21 needs 300,000
		feed("+8 Foraging (10%)", 0);
		assertEquals(3_000, feed("+8 Foraging (11%)", 1000), 1e-6);
	}

	@Test
	void maxedTotalMode() {
		feed("+1,234 Combat (55,172,503)", 0);
		assertEquals(15, feed("+15 Combat (55,172,518)", 1000));
		assertTrue(tracker.active().maxed);
		assertEquals(1, tracker.active().fraction());
	}

	@Test
	void misreadSpikeFallsBackToShownGain() {
		feed("+10 Mining (1,000/300k)", 0);
		assertEquals(10, feed("+10 Mining (250,000/300k)", 1000));
	}

	@Test
	void rateOverTime() {
		long t = 0;
		feed("+100 Farming (0/2M)", t);
		double cur = 0;
		for (int i = 0; i < 60; i++) { // 100 XP every second for a minute
			t += 1000;
			cur += 100;
			feed("+100 Farming (" + (long) cur + "/2M)", t);
		}
		assertEquals(360_000, tracker.active().rate.perHour(300_000), 1);
	}
}
