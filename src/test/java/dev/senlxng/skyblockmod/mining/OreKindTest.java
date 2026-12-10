package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreKindTest {
	private static Set<OreKind> of(String commission) {
		Set<OreKind> out = EnumSet.noneOf(OreKind.class);
		OreKind.forCommission(commission, out);
		return out;
	}

	@Test
	void commissionsNeedTheirOre() {
		assertEquals(EnumSet.of(OreKind.UMBER), of("Umber Collector"));
		assertEquals(EnumSet.of(OreKind.TUNGSTEN), of("Tungsten Collector"));
		assertEquals(EnumSet.of(OreKind.GLACITE), of("Glacite Collector"));
		assertEquals(EnumSet.of(OreKind.ONYX), of("Onyx Gemstone Collector"));
		assertEquals(EnumSet.of(OreKind.PERIDOT), of("Peridot Gemstone Collector"));
		assertEquals(EnumSet.of(OreKind.MITHRIL), of("Lava Springs Mithril"));
		assertEquals(EnumSet.of(OreKind.TITANIUM), of("Titanium Miner"));
		assertEquals(EnumSet.of(OreKind.RUBY), of("Ruby Gemstone Collector"));
		// Crystal Hollows "Gemstone Collector": any of its gems, not the tunnel ones
		Set<OreKind> any = of("Gemstone Collector");
		assertTrue(any.contains(OreKind.AMBER) && any.contains(OreKind.JASPER));
		assertFalse(any.contains(OreKind.ONYX));
		// No ore for these
		assertTrue(of("Glacite Walker Slayer").isEmpty());
		assertTrue(of("Goblin Raid Slayer").isEmpty());
		assertTrue(of("Mineshaft Explorer").isEmpty());
		assertTrue(of("Scrap Collector").isEmpty());
		assertTrue(of("Hard Stone Miner").isEmpty());
		assertTrue(of("Treasure Hoarder Puncher").isEmpty());
		assertTrue(of(null).isEmpty());
	}

	@Test
	void royalPigeonMenu() {
		Set<OreKind> out = EnumSet.noneOf(OreKind.class);
		assertTrue(OreKind.fromMenuItem("Commission #1", List.of("Umber Collector", "", "Collect 1,500 Umber.", "",
				"Progress: 12%", "", "Rewards", "+12 HOTM Exp"), out));
		assertTrue(OreKind.fromMenuItem("Commission #2", List.of("Onyx Gemstone Collector", "COMPLETED", "Click to claim rewards!"), out));
		assertFalse(OreKind.fromMenuItem("Royal Pigeon", List.of("Mithril Powder"), out));
		assertEquals(EnumSet.of(OreKind.UMBER), out);
	}
}
