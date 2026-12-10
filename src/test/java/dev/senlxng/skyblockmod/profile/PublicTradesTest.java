package dev.senlxng.skyblockmod.profile;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicTradesTest {
	@Test
	void readsCoflnetAuctionsAndBids() {
		// Shapes copied from real answers (2026-12-10)
		List<PublicTrades.Trade> a = PublicTrades.parse("[{\"auctionId\":\"ad11\",\"highestBid\":244444,"
				+ "\"itemName\":\"§aSword of Bad Health\",\"tag\":\"SWORD_OF_BAD_HEALTH\",\"end\":\"2026-09-04T12:08:38\","
				+ "\"startingBid\":0,\"bin\":true},{\"auctionId\":\"f655\",\"highestBid\":0,\"itemName\":\"[Lvl 100] Griffin\","
				+ "\"tag\":\"PET_GRIFFIN\",\"end\":\"2025-11-11T20:03:46\",\"startingBid\":374444444,\"bin\":true}]");
		assertEquals(2, a.size());
		assertEquals(244444, a.get(0).price());
		assertEquals("2026-09-04T12:08", a.get(0).end());
		assertEquals(374444444, a.get(1).price()); // unsold: starting price
		List<PublicTrades.Trade> b = PublicTrades.parse("[{\"highestOwnBid\":115000000,\"auctionId\":\"87f9\","
				+ "\"highestBid\":115000000,\"itemName\":\"Baby Jade Dragon Skin\",\"tag\":\"X\",\"end\":\"2026-09-09T13:52:55\","
				+ "\"startingBid\":115000000,\"bin\":true}]");
		assertEquals(115000000, b.get(0).ownBid());
	}

	@Test
	void badAnswersGiveNothing() {
		assertTrue(PublicTrades.parse(null).isEmpty());
		assertTrue(PublicTrades.parse("{\"error\":1}").isEmpty());
		assertTrue(PublicTrades.parse("not json").isEmpty());
	}
}
