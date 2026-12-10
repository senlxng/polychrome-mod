package dev.senlxng.skyblockmod.economy;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuctionPricesTest {
	@Test
	void kinds() {
		assertEquals("BIOHAZARD", AuctionPrices.kind("BIOHAZARD_HELMET"));
		assertEquals("BIOHAZARD", AuctionPrices.kind("BIOHAZARD_BOOTS"));
		assertEquals("SUPERIOR_DRAGON", AuctionPrices.kind("SUPERIOR_DRAGON_CHESTPLATE"));
		assertEquals("SHADOW_ASSASSIN", AuctionPrices.kind("STARRED_SHADOW_ASSASSIN_LEGGINGS"));
		assertEquals("HYPERION", AuctionPrices.kind("HYPERION"));
		assertEquals("", AuctionPrices.kind(null));
		assertEquals("", AuctionPrices.kind(" "));
		assertEquals("Superior Dragon", AuctionPrices.kindName("SUPERIOR_DRAGON"));
		assertTrue(AuctionPrices.isCreateMenu("Create BIN Auction"));
		assertTrue(AuctionPrices.isCreateMenu("Create Auction"));
		assertFalse(AuctionPrices.isCreateMenu("Auction House"));
		assertFalse(AuctionPrices.isCreateMenu("Auction Duration"));
	}

	@Test
	void prices() {
		assertEquals("1500000", AuctionPrices.price("1.5m"));
		assertEquals("1250000", AuctionPrices.price(" 1,250,000 ".replace(",", "")));
		assertEquals("2000", AuctionPrices.price("2k"));
		assertNull(AuctionPrices.price(""));
		assertNull(AuctionPrices.price("^^^^^^^^^^^^^^^"));
		assertNull(AuctionPrices.price("Your auction"));
		assertNull(AuctionPrices.price("0"));
		assertNull(AuctionPrices.price("-5"));
	}

	@Test
	void remembersLastAndPerKind() {
		AuctionPrices p = new AuctionPrices();
		assertNull(p.last());
		assertFalse(p.remember("BIOHAZARD", "starting bid"));
		assertTrue(p.remember("BIOHAZARD", "1.2m"));
		assertTrue(p.remember("HYPERION", "900m"));
		assertEquals("900000000", p.last());
		assertEquals("1200000", p.forKind("BIOHAZARD"));
		assertNull(p.forKind(""));
		assertTrue(p.remember("", "5k")); // unknown item: only "last"
		assertEquals("5000", p.last());
		assertEquals("900000000", p.forKind("HYPERION"));

		// Save and load
		AuctionPrices q = new AuctionPrices();
		Map<String, String> kinds = new LinkedHashMap<>(p.kinds());
		kinds.put("BAD", "not a price");
		q.load(p.last(), kinds);
		assertEquals("5000", q.last());
		assertEquals("1200000", q.forKind("BIOHAZARD"));
		assertNull(q.forKind("BAD"));
	}

	@Test
	void keepsOnlyTheNewestKinds() {
		AuctionPrices p = new AuctionPrices();
		for (int k = 0; k <= AuctionPrices.MAX_KINDS; k++) {
			p.remember("KIND_" + k, "1000");
		}
		assertEquals(AuctionPrices.MAX_KINDS, p.kinds().size());
		assertNull(p.forKind("KIND_0"));
		assertEquals("1000", p.forKind("KIND_" + AuctionPrices.MAX_KINDS));
	}
}
