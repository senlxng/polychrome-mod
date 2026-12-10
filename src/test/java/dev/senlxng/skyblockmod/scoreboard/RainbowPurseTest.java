package dev.senlxng.skyblockmod.scoreboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RainbowPurseTest {
	@Test
	void splitsBigPurses() {
		RainbowPurse.Split s = RainbowPurse.split("Purse: §612,345,678 §e(+5)", 10_000_000);
		assertEquals("Purse: ", s.prefix());
		assertEquals("12,345,678", s.number());
		assertEquals(" (+5)", s.suffix());
		assertNull(RainbowPurse.split("Purse: §61,234", 10_000_000));
		assertNull(RainbowPurse.split("Bits: §b1,234", 0));
		assertEquals("50,000,000", RainbowPurse.split("Piggy: §650,000,000", 1).number());
	}

	@Test
	void waveMovesOverTime() {
		assertNotEquals(RainbowPurse.color(RainbowPurse.Colors.WAVE, 0, 8, 0),
				RainbowPurse.color(RainbowPurse.Colors.WAVE, 0, 8, 0.5));
		assertEquals(RainbowPurse.color(RainbowPurse.Colors.STILL, 3, 8, 0),
				RainbowPurse.color(RainbowPurse.Colors.STILL, 3, 8, 9));
	}

	@Test
	void everyBounceStaysSmall() {
		for (RainbowPurse.Bounce b : RainbowPurse.Bounce.values()) {
			for (int i = 0; i < 10; i++) {
				for (double t = 0; t < 5; t += 0.07) {
					float y = RainbowPurse.lift(b, i, 10, t);
					assertTrue(y >= 0 && y <= 2.51f, b + " " + y);
				}
			}
		}
		assertEquals(0f, RainbowPurse.lift(RainbowPurse.Bounce.OFF, 2, 10, 1.3));
	}
}
