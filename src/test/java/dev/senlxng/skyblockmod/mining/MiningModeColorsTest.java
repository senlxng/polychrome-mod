package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.16: Mining Mode's flat colour table. */
class MiningModeColorsTest {
	@Test
	void everythingOn() {
		Map<String, Integer> m = MiningModeColors.build(true, 0x123456, true);
		assertEquals(1 + 12 * 2, m.size(), "stone + glass and pane edge for 12 gems");
		assertEquals(0xFF123456, m.get("block/stone"), "made opaque");
		assertEquals(MiningModeColors.gemColor(OreKind.RUBY), m.get("block/red_stained_glass"));
		assertEquals(MiningModeColors.gemColor(OreKind.RUBY), m.get("block/red_stained_glass_pane_top"));
		assertEquals(0xFF000000 | OreKind.SAPPHIRE.color, m.get("block/light_blue_stained_glass"));
		assertEquals(0xFF1C1C1C, m.get("block/black_stained_glass"), "onyx is near-black, not map grey");
		for (int c : m.values()) {
			assertEquals(0xFF, c >>> 24, "every colour is opaque");
		}
	}

	@Test
	void partsAndKeys() {
		assertTrue(MiningModeColors.build(false, 0, false).isEmpty());
		assertEquals(Map.of("block/stone", 0xFF555555), MiningModeColors.build(true, 0xFF555555, false));
		assertEquals(24, MiningModeColors.build(false, 0, true).size());
		assertEquals(0, MiningModeColors.key(false, 0x555555, false), "nothing painted");
		assertNotEquals(MiningModeColors.key(true, 0x555555, true), MiningModeColors.key(true, 0x555556, true));
		assertNotEquals(MiningModeColors.key(true, 0x555555, false), MiningModeColors.key(false, 0x555555, true));
		assertEquals(MiningModeColors.key(false, 1, true), MiningModeColors.key(false, 2, true), "stone colour unused");
		assertEquals("light_blue", MiningModeColors.dye(OreKind.SAPPHIRE));
		assertNull(MiningModeColors.dye(OreKind.MITHRIL));
	}
}
