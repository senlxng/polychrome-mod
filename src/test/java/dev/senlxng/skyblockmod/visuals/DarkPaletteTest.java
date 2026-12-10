package dev.senlxng.skyblockmod.visuals;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.17: Dark Menus colour maths. */
class DarkPaletteTest {
	@Test
	void greysFollowThePanel() {
		int base = 0xFF2E2E2E;
		assertEquals(base, DarkPalette.recolor(0xFFC6C6C6, base), "the panel becomes the chosen colour");
		int edge = DarkPalette.recolor(0xFFFFFFFF, base) & 0xFF;
		int slot = DarkPalette.recolor(0xFF8B8B8B, base) & 0xFF;
		int shadow = DarkPalette.recolor(0xFF555555, base) & 0xFF;
		assertTrue(edge > 0x2E && slot < 0x2E && shadow < slot, "3D edges and slots keep their order");
		assertEquals(0xFF000000, DarkPalette.recolor(0xFF000000, base), "outline stays black");
		assertEquals(0x00C6C6C6, DarkPalette.recolor(0x00C6C6C6, base), "clear pixels untouched");
	}

	@Test
	void tintAndColours() {
		assertEquals(0xFF400020, DarkPalette.recolor(0xFFC6C6C6, 0xFF400020), "a tinted panel");
		assertEquals(0xFF7F0000, DarkPalette.recolor(0xFFFF0000, 0xFF2E2E2E), "colours are dimmed");
	}
}
