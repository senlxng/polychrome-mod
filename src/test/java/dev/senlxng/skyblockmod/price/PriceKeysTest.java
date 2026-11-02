package dev.senlxng.skyblockmod.price;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PriceKeysTest {
	@Test
	void normalItemUsesIdEverywhere() {
		PriceKeys k = PriceKeys.build("HYPERION", null, null, -1, null, 0, null, 0);
		assertEquals("HYPERION", k.bazaar());
		assertEquals("HYPERION", k.lowestBin());
		assertEquals("HYPERION", k.average());
		assertNull(k.note());
	}

	@Test
	void petKeys() {
		PriceKeys max = PriceKeys.build("PET", "ENDER_DRAGON", "LEGENDARY", 100, null, 0, null, 0);
		assertNull(max.bazaar());
		assertEquals("LVL_100_LEGENDARY_ENDER_DRAGON", max.lowestBin());
		assertEquals("ENDER_DRAGON;4", max.average());
		assertNull(max.note());

		PriceKeys mid = PriceKeys.build("PET", "ender_dragon", "epic", 57, null, 0, null, 0);
		assertEquals("LVL_1_EPIC_ENDER_DRAGON", mid.lowestBin());
		assertEquals("ENDER_DRAGON;3", mid.average());
		assertEquals("Lvl 1", mid.note()); // tells the player the price is for a level 1 pet

		PriceKeys golden = PriceKeys.build("PET", "GOLDEN_DRAGON", "LEGENDARY", 200, null, 0, null, 0);
		assertEquals("LVL_200_LEGENDARY_GOLDEN_DRAGON", golden.lowestBin());
	}

	@Test
	void enchantedBookUsesBazaarName() {
		PriceKeys k = PriceKeys.build("ENCHANTED_BOOK", null, null, -1, "ultimate_wise", 5, null, 0);
		assertEquals("ENCHANTMENT_ULTIMATE_WISE_5", k.bazaar());
		assertNull(k.lowestBin());
	}

	@Test
	void runeKeys() {
		PriceKeys k = PriceKeys.build("RUNE", null, null, -1, null, 0, "ZAP", 1);
		assertEquals("ZAP_RUNE_1", k.lowestBin());
		assertEquals("RUNE_ZAP_1", k.average());
	}

	@Test
	void missingDetailsFallBackToId() {
		assertEquals("PET", PriceKeys.build("PET", null, null, -1, null, 0, null, 0).lowestBin());
		assertEquals("ENCHANTED_BOOK", PriceKeys.build("ENCHANTED_BOOK", null, null, -1, null, 0, null, 0).bazaar());
		assertNull(PriceKeys.build("", null, null, -1, null, 0, null, 0));
		assertNull(PriceKeys.build(null, null, null, -1, null, 0, null, 0));
	}
}
