package dev.senlxng.skyblockmod.bazaar;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chat lines and menu lore written from known Hypixel formats (with their colour codes). */
class BazaarOrdersTest {
	private static final String SETUP_BUY = "§6[Bazaar] §r§7§7Buy Order Setup! §r§a64§r§7x §r§fEnchanted Diamond §r§7for §r§683,776 coins§r§7.";
	private static final String SETUP_SELL = "§6[Bazaar] §r§7§7Sell Offer Setup! §r§a160§r§7x §r§aEnchanted Gold §r§7for §r§6140,800 coins§r§7.";

	@Test
	void setupFillClaim() {
		BazaarOrders o = new BazaarOrders();
		assertTrue(o.onChat(SETUP_BUY));
		assertTrue(o.onChat(SETUP_SELL));
		assertEquals(2, o.list().size());
		BazaarOrders.Order buy = o.list().get(0);
		assertEquals(BazaarOrders.Type.BUY, buy.type());
		assertEquals("Enchanted Diamond", buy.item());
		assertEquals(64, buy.amount());
		assertEquals(1309, buy.price(), 0.001);
		assertEquals(880, o.list().get(1).price(), 0.001);

		assertTrue(o.onChat("§6[Bazaar] §r§7Your §r§aBuy Order §r§7for §r§a64§r§7x §r§fEnchanted Diamond §r§7was filled!"));
		assertTrue(o.list().get(0).isFilled());

		// Claiming part of the sell offer leaves the rest
		assertTrue(o.onChat("[Bazaar] Claimed 70,400 coins from selling 80x Enchanted Gold at 880 each!"));
		assertEquals(80, o.list().get(1).amount());
		// Claiming the whole buy order removes it
		assertTrue(o.onChat("[Bazaar] Claimed 64x Enchanted Diamond worth 83,776 coins bought for 1,309 each!"));
		assertEquals(1, o.list().size());
		assertEquals(BazaarOrders.Type.SELL, o.list().get(0).type());
	}

	@Test
	void cancelling() {
		BazaarOrders o = new BazaarOrders();
		o.onChat(SETUP_BUY);
		o.onChat(SETUP_SELL);
		// Buy refunds have no item name: matched by the coins
		assertFalse(o.onChat("[Bazaar] Cancelled! Refunded 5 coins from cancelling Buy Order!"));
		assertTrue(o.onChat("[Bazaar] Cancelled! Refunded 83,776 coins from cancelling Buy Order!"));
		assertTrue(o.onChat("[Bazaar] Cancelled! Refunded 160x Enchanted Gold from cancelling Sell Offer!"));
		assertTrue(o.list().isEmpty());
	}

	@Test
	void otherChatIsIgnored() {
		BazaarOrders o = new BazaarOrders();
		int v = o.version();
		assertFalse(o.onChat("[Bazaar] Bought 64x Enchanted Diamond for 83,776 coins!"));
		assertFalse(o.onChat("Hello [Bazaar] Buy Order Setup! 1x A for 1 coins"));
		assertFalse(o.onChat("[Bazaar] Your Buy Order for 5x Nothing was filled!")); // unknown order
		assertEquals(v, o.version());
	}

	@Test
	void menuItems() {
		BazaarOrders.Order buy = BazaarOrders.parseMenuItem("§a§lBUY §fEnchanted Diamond", List.of(
				"§8Worth 83.8k coins", "", "§7Order amount: §a64§7x", "§7Filled: §632§7/64 §e50%", "",
				"§7Price per unit: §61,309.0 coins", "", "§eClick to view options!"));
		assertEquals(new BazaarOrders.Order(BazaarOrders.Type.BUY, "Enchanted Diamond", 64, 32, 1309), buy);
		BazaarOrders.Order sell = BazaarOrders.parseMenuItem("§6§lSELL §aEnchanted Gold", List.of(
				"§7Offer amount: §a160§7x", "§7Price per unit: §6880.0 coins"));
		assertEquals(0, sell.filled());
		assertEquals(160, sell.amount());
		assertNull(BazaarOrders.parseMenuItem("Go Back", List.of("To Bazaar")));
		assertNull(BazaarOrders.parseMenuItem("BUY Something", List.of("no numbers here")));

		BazaarOrders o = new BazaarOrders();
		o.onChat(SETUP_BUY);
		o.replaceAll(List.of(buy, sell));
		assertEquals(2, o.list().size());
		assertEquals(32, o.list().get(0).filled()); // the menu wins over what chat said
	}

	@Test
	void savesAndLoads() {
		BazaarOrders o = new BazaarOrders();
		o.onChat(SETUP_BUY);
		o.onChat(SETUP_SELL);
		BazaarOrders back = new BazaarOrders();
		back.fromJson(o.toJson());
		assertEquals(o.list(), back.list());
		back.fromJson(com.google.gson.JsonParser.parseString("[{\"type\":\"NOPE\"},{\"amount\":0}]"));
		assertTrue(back.list().isEmpty()); // broken entries skipped, no crash
	}
}
