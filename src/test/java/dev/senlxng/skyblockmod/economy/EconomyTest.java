package dev.senlxng.skyblockmod.economy;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EconomyTest {
	@Test
	void minionMenu() {
		assertArrayEquals(new String[] {"Cobblestone", "11"}, Minions.title("Cobblestone Minion XI"));
		assertArrayEquals(new String[] {"Sugar Cane", "4"}, Minions.title("Sugar Cane Minion IV"));
		assertNull(Minions.title("Minion Chest"));
		assertEquals(14, Minions.delay(List.of("Cobblestone Minion", "Time Between Actions: 14s", "Max Storage: 960")));
		assertTrue(Double.isNaN(Minions.delay(List.of("Click to collect"))));
		assertEquals("COBBLESTONE", Minions.produce("cobblestone").id());
		assertNull(Minions.produce("Unknown"));
		assertEquals("XI", Minions.roman(11));
		assertEquals("XII", Minions.roman(12));
		assertEquals("IV", Minions.roman(4));
	}

	@Test
	void fuelsAndUpgrades() {
		assertEquals(25, Minions.fuel("Enchanted Lava Bucket").speedPercent());
		assertEquals("Enchanted Coal", Minions.fuel("Enchanted Coal").name());
		assertEquals("Enchanted Charcoal", Minions.fuel("Enchanted Charcoal").name());
		assertEquals("Block of Coal", Minions.fuel("Block of Coal").name());
		assertEquals(4, Minions.fuel("Hyper Catalyst").multiplier());
		assertNull(Minions.fuel("Cobblestone"));
		assertEquals(20, Minions.upgrade("Flycatcher"));
		assertEquals(0, Minions.upgrade("Super Compactor 3000"));
		assertTrue(Double.isNaN(Minions.upgrade("Stone")));
	}

	@Test
	void minionRates() {
		// 14 s per action, harvest every 2 actions: 86,400 / 28 = 3,085.7 per day
		assertEquals(3085.7, Minions.itemsPerDay(14, 0, 1, 1), 0.1);
		// +25% speed: 14 / 1.25 = 11.2 s
		assertEquals(86_400 / 22.4, Minions.itemsPerDay(14, 25, 1, 1), 1e-6);
		assertEquals(3 * 3085.7, Minions.itemsPerDay(14, 0, 3, 1), 0.5);
		assertEquals(24 * 100, Minions.fuelPerDay(new Minions.Fuel("x", 0, 1, 1), 100));
		assertEquals(0, Minions.fuelPerDay(Minions.fuel("Plasma Bucket"), 1e6));
		assertEquals(2400, Minions.measured(100, 0, 200, 3_600_000), 1e-9);
		assertTrue(Double.isNaN(Minions.measured(100, 0, 200, 60_000))); // too soon
		assertTrue(Double.isNaN(Minions.measured(200, 0, 100, 3_600_000))); // emptied
	}

	@Test
	void snipes() {
		Snipes s = new Snipes();
		Map<String, Double> bin = Map.of("HYPERION", 600e6, "ASPECT_OF_THE_END", 900e3, "JUNK", 50.0, "NOAVG", 1.0);
		Map<String, Double> avg = Map.of("HYPERION", 1e9, "ASPECT_OF_THE_END", 1e6, "JUNK", 1000.0);
		List<Snipes.Deal> d = s.scan(bin, avg, 30, 1e6, Set.of(), 0, 3_600_000, 5);
		assertEquals(1, d.size()); // AOTE is only 10% off, JUNK's profit is tiny
		assertEquals("HYPERION", d.get(0).id());
		assertEquals(40, d.get(0).percentOff(), 1e-9);
		assertTrue(s.scan(bin, avg, 30, 1e6, Set.of(), 1000, 3_600_000, 5).isEmpty()); // cooldown
		assertEquals(1, s.scan(bin, avg, 30, 1e6, Set.of(), 3_700_000, 3_600_000, 5).size());
		assertTrue(new Snipes().scan(bin, avg, 30, 1e6, Set.of("ASPECT_OF_THE_END"), 0, 1, 5).isEmpty());
	}

	@Test
	void netWorth() {
		NetWorth n = new NetWorth();
		assertEquals(4, NetWorth.category("Ender Chest (1/9)"));
		assertEquals(4, NetWorth.category("Large Backpack (Slot #2)"));
		assertEquals(5, NetWorth.category("Wardrobe (1/2)"));
		assertEquals(-1, NetWorth.category("SkyBlock Menu"));
		n.page("Ender Chest (1/9)", 1000, 0);
		n.page("Ender Chest (1/9)", 2000, 1); // same page again: replaces
		n.page("Ender Chest (2/9)", 500, 1);
		n.page("Pets", 300, 1);
		Map<String, Double> t = n.totals(10, Double.NaN, 5, 0);
		assertEquals(List.of("Purse", "Inventory", "Armor", "Storage", "Pets"), List.copyOf(t.keySet()));
		assertEquals(2500, t.get("Storage"));
		NetWorth copy = new NetWorth();
		copy.fromJson(n.toJson());
		assertEquals(3, copy.pageCount());
	}

	@Test
	void trades() {
		assertTrue(TradeText.isTrade("You                  Steve"));
		assertFalse(TradeText.isTrade("Your Bags"));
		assertEquals("Steve", TradeText.partner("You                  Steve"));
		assertEquals(1_500_000, TradeText.coins("1.5M coins"));
		assertEquals(250_000, TradeText.coins("250,000 Coins"));
		assertTrue(Double.isNaN(TradeText.coins("Hyperion")));
		assertTrue(TradeText.yourSide(9 + 3));
		assertTrue(TradeText.theirSide(9 + 5));
		assertFalse(TradeText.yourSide(4));
		assertEquals(TradeText.Verdict.LOWBALL, TradeText.verdict(10e6, 7e6, 20));
		assertEquals(TradeText.Verdict.FAIR, TradeText.verdict(10e6, 9e6, 20));
		assertEquals(TradeText.Verdict.OVERPAY, TradeText.verdict(10e6, 13e6, 20));
		assertEquals(TradeText.Verdict.UNKNOWN, TradeText.verdict(0, 5, 20));
	}

	@Test
	void craftFlips() {
		CraftFlips f = new CraftFlips();
		assertNotNull(f.put("A", 100, 150));
		f.put("B", 1000, 1300);
		f.put("C", 500, 400);
		assertNull(f.put("D", Double.NaN, 5));
		List<CraftFlips.Flip> best = f.best(0, 10);
		assertEquals(List.of("B", "A"), best.stream().map(CraftFlips.Flip::id).toList());
		assertEquals(50, f.get("A").percent(), 1e-9);
		assertEquals(1, f.best(100, 10).size());
	}
}
