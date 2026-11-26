package dev.senlxng.skyblockmod.economy;

import dev.senlxng.skyblockmod.forge.ForgeFlips;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuctionLookupTest {
	@Test
	void picksTheCheapest() {
		String json = "[{\"uuid\":\"aaaa-1\",\"startingBid\":900},{\"uuid\":\"bbbb2\",\"startingBid\":500},{\"startingBid\":1}]";
		assertEquals("bbbb2", AuctionLookup.cheapestUuid(json));
		assertEquals("aaaa1", AuctionLookup.cheapestUuid("[{\"uuid\":\"aaaa-1\"}]"));
		assertNull(AuctionLookup.cheapestUuid("[]"));
		assertNull(AuctionLookup.cheapestUuid("{\"error\":1}"));
		assertNull(AuctionLookup.cheapestUuid("not json"));
	}

	@Test
	void forgeSorting() {
		ForgeFlips.Row plate = new ForgeFlips.Row("MITHRIL_PLATE", "Mithril Plate", ForgeFlips.Category.MATERIALS, 8e6, 9e6, 9.5e6, 64800, 0);
		ForgeFlips.Row refined = new ForgeFlips.Row("REFINED_MITHRIL", "Refined Mithril", ForgeFlips.Category.MATERIALS, 200e3, 210e3, 260e3, 21600, 0);
		ForgeFlips.Row drill = new ForgeFlips.Row("DIVAN_DRILL", "Divan's Drill", ForgeFlips.Category.TOOLS, 60e6, 70e6, 64e6, 216000, 0);
		ForgeFlips.Row unknown = new ForgeFlips.Row("HELIX", "Helix", ForgeFlips.Category.OTHER, Double.NaN, Double.NaN, 1e6, 3600, 2);
		List<ForgeFlips.Row> rows = List.of(refined, unknown, drill, plate);
		assertEquals(List.of(drill, plate, refined, unknown), ForgeFlips.view(rows, ForgeFlips.Category.ALL, ForgeFlips.Sort.PROFIT, Double.NaN));
		// Per hour: refined 60k / 6h = 10k/h beats the plate (1.5M / 18h = 83k/h)? no: the plate wins
		assertEquals(plate, ForgeFlips.view(rows, ForgeFlips.Category.ALL, ForgeFlips.Sort.PER_HOUR, 0).get(0));
		// What I can afford with 10M: no drill
		assertEquals(List.of(plate, refined), ForgeFlips.view(rows, ForgeFlips.Category.ALL, ForgeFlips.Sort.AFFORD, 10e6));
		assertEquals(List.of(refined, plate), ForgeFlips.view(rows, ForgeFlips.Category.MATERIALS, ForgeFlips.Sort.SHORT, 0));
		assertEquals(drill, ForgeFlips.view(rows, ForgeFlips.Category.ALL, ForgeFlips.Sort.LONG, 0).get(0));
		assertEquals(ForgeFlips.Category.PARTS, ForgeFlips.categoryOf("MITHRIL_DRILL_ENGINE"));
		assertEquals(ForgeFlips.Category.MATERIALS, ForgeFlips.categoryOf("FUEL_TANK"));
		assertEquals(ForgeFlips.Category.PARTS, ForgeFlips.categoryOf("GEMSTONE_FUEL_TANK"));
		assertEquals(ForgeFlips.Category.TOOLS, ForgeFlips.categoryOf("TITANIUM_DRILL_2"));
		assertEquals(ForgeFlips.Category.GEAR, ForgeFlips.categoryOf("DIVAN_HELMET"));
		assertEquals(45360, ForgeFlips.withQuickForge(64800, 20)); // 30% faster
		assertEquals(64800, ForgeFlips.withQuickForge(64800, 0));
		assertEquals(21, ForgeFlips.withQuickForge(30, 20)); // a 30 s forge with maxed Quick Forge
		assertEquals(0.30, ForgeFlips.quickForgeCut(20), 1e-9);
		assertEquals("18h", ForgeFlips.time(64800));
		assertEquals("2d 12h", ForgeFlips.time(216000));
	}
}
