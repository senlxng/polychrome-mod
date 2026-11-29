package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HotmTreeTest {
	@Test
	void spentAndToMax() {
		HotmTree t = new HotmTree();
		// Mining Speed 3/50: levels 1->2 cost 2^3 = 8, 2->3 cost 3^3 = 27; next (3->4) = 64
		assertTrue(t.read("Mining Speed", List.of("Level 3/50", "", "Grants +60 Mining Speed.", "", "Cost", "64 Mithril Powder", "",
				"Click to upgrade!")));
		long[] p = t.perk("Mining Speed");
		assertEquals(35, p[0]);
		long toMax = 0;
		for (int l = 3; l < 50; l++) {
			toMax += (long) Math.pow(l + 1, 3);
		}
		assertEquals(toMax, p[1]);
		assertEquals(HotmTree.Powder.MITHRIL.ordinal(), p[2]);
		HotmTree.Totals tot = t.totals();
		assertEquals(35, tot.spent[0]);
		assertEquals(toMax, tot.toMax[0]);
		assertEquals(0, tot.unknown);
		assertFalse(tot.exactSpent);
	}

	@Test
	void wrongFormulaIsNotGuessed() {
		HotmTree t = new HotmTree();
		t.read("Mining Speed", List.of("Level 3/50", "Cost", "999,999 Mithril Powder"));
		assertNull(t.perk("Mining Speed"));
		assertEquals(1, t.totals().unknown);
		// Unknown perk name: counted as unknown, not guessed
		t.read("Brand New Perk", List.of("Level 1/20", "Cost", "100 Glacite Powder"));
		assertEquals(2, t.totals().unknown);
		// Not a perk
		assertFalse(t.read("Go Back", List.of("To Heart of the Mountain")));
	}

	@Test
	void resetItemIsExact() {
		HotmTree t = new HotmTree();
		t.read("Daily Powder", List.of("Level 2/100", "Cost", "236 Mithril Powder"));
		assertEquals(218, t.perk("Daily Powder")[0]); // 200 + 18 * 1
		t.read("Reset Heart of the Mountain", List.of("Resets your perks.", "", "You will get back:",
				"- 1,234,567 ᠅ Mithril Powder", "- 89,000 ᠅ Gemstone Powder", "- 500 ᠅ Glacite Powder"));
		HotmTree.Totals tot = t.totals();
		assertTrue(tot.exactSpent);
		assertEquals(1_234_567, tot.spent[0]);
		assertEquals(89_000, tot.spent[1]);
		assertEquals(500, tot.spent[2]);
	}

	@Test
	void tierFromTheMenu() {
		HotmTree t = new HotmTree();
		assertFalse(t.read("Tier 8", List.of("LOCKED", "Requires 1,234 HOTM XP")));
		assertEquals(-1, t.tier);
		assertTrue(t.read("Tier 6", List.of("Rewards", "UNLOCKED")));
		assertTrue(t.read("Tier 7", List.of("UNLOCKED")));
		assertEquals(7, t.tier);
	}
}
