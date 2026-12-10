package dev.senlxng.skyblockmod.utilities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 0.5.17: half-step GUI scale maths. */
class GuiScaleTest {
	@Test
	void fitsTheWindow() {
		assertEquals(2.5, GuiScale.fit(2.5, 1920, 1080));
		assertEquals(4.5, GuiScale.fit(6, 1920, 1080), "1080 / 240 = 4.5 is the largest");
		assertEquals(1.0, GuiScale.fit(3, 300, 200), "never below 1");
		assertEquals(2.0, GuiScale.fit(2.25, 1920, 1080), "snapped down to a half step");
	}

	@Test
	void sizes() {
		assertEquals(768, GuiScale.scaledSize(1920, 2.5));
		assertEquals(432, GuiScale.scaledSize(1080, 2.5));
		assertEquals(641, GuiScale.scaledSize(1601, 2.5), "rounded up like vanilla");
		assertEquals(960, GuiScale.scaledSize(1920, 2));
	}
}
