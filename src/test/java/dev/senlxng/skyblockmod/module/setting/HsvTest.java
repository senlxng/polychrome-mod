package dev.senlxng.skyblockmod.module.setting;

import dev.senlxng.skyblockmod.ui.Hsv;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HsvTest {
	@Test
	void roundTrip() {
		int[] colors = {0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFF6EC7, 0xFFE85CC8, 0xFF123456, 0xFFFFFFFF, 0xFF000000, 0xFF808080};
		float[] hsv = new float[3];
		for (int c : colors) {
			Hsv.fromRgb(c, hsv);
			assertEquals(c, Hsv.toRgb(hsv[0], hsv[1], hsv[2]), Integer.toHexString(c));
		}
	}

	@Test
	void knownValues() {
		float[] hsv = new float[3];
		Hsv.fromRgb(0xFF00FF00, hsv);
		assertEquals(1 / 3f, hsv[0], 1e-6);
		assertEquals(1, hsv[1], 1e-6);
		assertEquals(1, hsv[2], 1e-6);
		assertEquals(0xFFFF0000, Hsv.toRgb(0, 1, 1));
		assertEquals(0xFFFF0000, Hsv.toRgb(1, 1, 1)); // hue wraps around
		assertEquals(0xFF000000, Hsv.toRgb(0.5f, 1, 0));
	}

	@Test
	void hexParsing() {
		assertEquals(0xFFFF6EC7, ColorSetting.parse("#FF6EC7", 0));
		assertEquals(0x80FF6EC7, ColorSetting.parse("80FF6EC7", 0));
		assertEquals(7, ColorSetting.parse("#nope", 7));
	}
}
