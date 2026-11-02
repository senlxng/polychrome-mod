package dev.senlxng.skyblockmod.visuals;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ColorMathTest {
	@Test
	void scale() {
		assertEquals(0xFFFF6EC7, ColorMath.scale(0xFFFF6EC7, 1));
		assertEquals(0xFF000000, ColorMath.scale(0xFFFF6EC7, 0));
		assertEquals(0xFF803764, ColorMath.scale(0xFFFF6EC7, 0.5f));
		assertEquals(0xFFFF6EC7, ColorMath.scale(0x00FF6EC7, 3)); // clamped, always opaque
	}
}
