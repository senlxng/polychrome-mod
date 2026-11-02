package dev.senlxng.skyblockmod.carpentry;

import dev.senlxng.skyblockmod.runes.RuneText;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarpentryRunesTest {
	@Test
	void learnsFromCrafts() {
		CarpentryXp c = new CarpentryXp();
		assertNull(c.xpGained(10, 0)); // XP with no craft before it
		c.crafted("OAK_CHAIR", 2, 1_000);
		assertEquals("OAK_CHAIR", c.xpGained(30, 1_500));
		assertEquals(15, c.xpFor("OAK_CHAIR"));
		c.crafted("ARMCHAIR", 1, 10_000);
		assertNull(c.xpGained(5, 10_000 + CarpentryXp.WINDOW_MS + 1)); // too late
		assertTrue(Double.isNaN(c.xpFor("ARMCHAIR")));
	}

	@Test
	void ranking() {
		CarpentryXp c = new CarpentryXp();
		c.put("A", 10);
		c.put("B", 50);
		c.put("C", 100);
		Map<String, Double> cost = Map.of("A", 10.0, "B", 100.0);
		List<CarpentryXp.Row> rows = c.ranked(id -> cost.getOrDefault(id, Double.NaN));
		assertEquals(2, rows.size()); // C has no price
		assertEquals("A", rows.get(0).id());
		assertEquals(1.0, rows.get(0).xpPerCoin());
		CarpentryXp copy = new CarpentryXp();
		copy.fromJson(c.toJson());
		assertEquals(3, copy.size());
	}

	@Test
	void runes() {
		assertEquals("Music Note", RuneText.name("MUSIC_NOTE"));
		assertEquals("III", RuneText.roman(3));
		assertEquals(1_000, RuneText.fusionProfit(500, 2_000));
		assertEquals(-200, RuneText.fusionProfit(600, 1_000));
		assertTrue(Double.isNaN(RuneText.fusionProfit(Double.NaN, 1)));
		assertEquals(4, RuneText.baseRunesFor(3));
	}
}
