package dev.senlxng.skyblockmod.skyblock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XpRateTest {
	private static final long IDLE = 60_000;

	@Test
	void notEnoughDataIsNaN() {
		XpRate rate = new XpRate();
		assertTrue(Double.isNaN(rate.perHour(300_000)));
		rate.add(0, 10, IDLE);
		rate.add(1000, 10, IDLE);
		assertTrue(Double.isNaN(rate.perHour(300_000))); // under 5 s of data
	}

	@Test
	void steadyRate() {
		XpRate rate = new XpRate();
		for (int i = 0; i <= 30; i++) {
			rate.add(i * 1000L, 50, IDLE); // 50 XP/s
		}
		assertEquals(180_000, rate.perHour(300_000), 1e-6);
	}

	@Test
	void idleBreakPausesInsteadOfDragging() {
		XpRate rate = new XpRate();
		long t = 0;
		for (int i = 0; i <= 30; i++) {
			rate.add(t, 50, IDLE);
			t += 1000;
		}
		assertFalse(rate.idle(t, IDLE));
		t += 10 * 60_000; // ten-minute break
		assertTrue(rate.idle(t, IDLE));
		for (int i = 0; i < 30; i++) {
			rate.add(t, 50, IDLE);
			t += 1000;
		}
		assertEquals(180_000, rate.perHour(300_000), 1e-6); // the break doesn't count
	}

	@Test
	void windowDropsOldGains() {
		XpRate rate = new XpRate();
		long t = 0;
		for (int i = 0; i <= 120; i++) { // 2 min slow
			rate.add(t, 10, IDLE);
			t += 1000;
		}
		for (int i = 0; i < 120; i++) { // 2 min fast
			rate.add(t, 100, IDLE);
			t += 1000;
		}
		assertEquals(360_000, rate.perHour(60_000), 1e-6); // last minute only: 100 XP/s
	}

	@Test
	void reset() {
		XpRate rate = new XpRate();
		rate.add(0, 10, IDLE);
		rate.add(10_000, 10, IDLE);
		rate.reset();
		assertTrue(Double.isNaN(rate.perHour(300_000)));
		assertEquals(0, rate.sessionXp());
	}
}
