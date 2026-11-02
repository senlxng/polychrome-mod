package dev.senlxng.skyblockmod.garden;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GardenParsersTest {
	@Test
	void crops() {
		assertEquals(Crop.COCOA, Crop.find("○ Cocoa Beans 12m"));
		assertEquals(Crop.NETHER_WART, Crop.find("Nether Wart XII"));
		assertEquals(Crop.SUGAR_CANE, Crop.find("sugar cane"));
		assertEquals(Crop.MUSHROOM, Crop.find("Mushroom"));
		assertNull(Crop.find("Diamond"));
		assertEquals(Crop.WHEAT, Crop.ofTool("THEORETICAL_HOE_WHEAT_3"));
		assertEquals(Crop.MELON, Crop.ofTool("MELON_DICER_2"));
		assertNull(Crop.ofTool("HYPERION"));
	}

	@Test
	void plots() {
		assertEquals(0, GardenPlots.plotAt(0, 0));
		assertEquals(1, GardenPlots.plotAt(0, -96));
		assertEquals(2, GardenPlots.plotAt(-96, 0));
		assertEquals(3, GardenPlots.plotAt(96, 0));
		assertEquals(4, GardenPlots.plotAt(0, 96));
		assertEquals(21, GardenPlots.plotAt(-200, -200));
		assertEquals(24, GardenPlots.plotAt(239, 239));
		assertEquals(-1, GardenPlots.plotAt(300, 0));
		assertArrayEquals(new int[] {-96, -96}, GardenPlots.center(5));
		assertArrayEquals(new int[] {192, 192}, GardenPlots.center(24));
		assertNull(GardenPlots.center(0));
		for (int p = 1; p <= 24; p++) {
			int[] c = GardenPlots.center(p);
			assertEquals(p, GardenPlots.plotAt(c[0], c[1]));
		}
	}

	@Test
	void durationsAndValues() {
		assertEquals(184, GardenText.parseDuration("3m 4s"));
		assertEquals(1097, GardenText.parseDuration("18m17s"));
		assertEquals(3723, GardenText.parseDuration("1h 2m 3s"));
		assertEquals(720, GardenText.parseDuration("12m"));
		assertTrue(Double.isNaN(GardenText.parseDuration("soon")));
		assertEquals(12_500, GardenText.valueAfterColon("Organic Matter: 12.5k"));
		assertEquals(1234, GardenText.valueAfterColon("Farming Fortune: ☘1,234"));
	}

	@Test
	void tabWidgets() {
		String[] lines = {"Pests:", "Alive: 4", "Infested Plots: 3, 5, 12", "Spray: None",
				"Composter:", "Organic Matter: 12.5k", "Fuel: 20k", "Time Left: 3m 4s", "Stored Compost: 4",
				"Visitors: (3)", "✔ Liam", "Jacob", "Duke",
				"Jacob's Contest: 12m 30s", "○ Wheat", "○ Carrot", "○ Cactus",
				"Stats:", "Farming Fortune: ☘1,234"};
		boolean[] ind = {false, true, true, true, false, true, true, true, true, false, true, true, true,
				false, true, true, true, false, true};
		GardenTab.Data d = new GardenTab.Data();
		GardenTab.parse(lines, ind, lines.length, d);
		assertEquals(4, d.pestsAlive);
		assertEquals(List.of(3, 5, 12), d.infestedPlots);
		assertEquals(12_500, d.organicMatter);
		assertEquals(20_000, d.fuel);
		assertEquals(184, d.composterTimeLeft);
		assertEquals(4, d.storedCompost);
		assertFalse(d.composterInactive);
		assertEquals(3, d.visitorCount);
		assertEquals(List.of("Liam", "Jacob", "Duke"), d.visitors);
		assertEquals(List.of(Crop.WHEAT, Crop.CARROT, Crop.CACTUS), d.jacobCrops);
		assertEquals(750, d.jacobStartsIn);
		assertEquals(1234, d.farmingFortune);
	}

	@Test
	void composterInactive() {
		GardenTab.Data d = new GardenTab.Data();
		GardenTab.parse(new String[] {"Composter:", "Organic Matter: 0", "Time Left: INACTIVE"},
				new boolean[] {false, true, true}, 3, d);
		assertTrue(d.composterInactive);
		assertEquals(0, d.organicMatter);
		assertTrue(d.composterSeen);
		assertFalse(d.pestsSeen);
	}

	@Test
	void pestMessages() {
		assertArrayEquals(new int[] {1, 4}, PestChat.spawn("YUCK! A ൠ Pest has appeared in Plot - 4!"));
		assertArrayEquals(new int[] {2, 12}, PestChat.spawn("EWW! 2 ൠ Pests have spawned in Plot - 12!"));
		assertArrayEquals(new int[] {1, 7}, PestChat.spawn("YUCK! ൠ Pest has appeared in Plot - 7!"));
		assertNull(PestChat.spawn("You killed a ൠ Pest"));
		assertEquals(5, PestChat.zonePlot("Plot - 5 ൠ x2"));
		assertEquals(2, PestChat.zonePests("Plot - 5 ൠ x2"));
		assertEquals(0, PestChat.zonePests("Plot - 5"));
		assertEquals(-1, PestChat.zonePlot("The Garden ൠ x5"));
	}

	@Test
	void visitorOffer() {
		VisitorOffer o = VisitorOffer.parse(List.of("Items Required:", " Enchanted Hay Bale x2", " Wheat x64", "",
				"Rewards:", " +1,543 Farming XP", " +3 Garden Experience", " +12 Copper", " Jungle Key", "",
				"Click to give!"));
		assertEquals(2, o.required.size());
		assertEquals(new VisitorOffer.Stack("Enchanted Hay Bale", 2), o.required.get(0));
		assertEquals(64, o.required.get(1).count());
		assertEquals(12, o.copper);
		assertEquals(3, o.gardenXp);
		assertEquals(1543, o.farmingXp);
		assertEquals(List.of(new VisitorOffer.Stack("Jungle Key", 1)), o.rewardItems);
		Map<String, Double> prices = Map.of("Enchanted Hay Bale", 1000.0, "Wheat", 5.0, "Jungle Key", 100.0);
		assertEquals(2320, o.cost(n -> prices.getOrDefault(n, Double.NaN)));
		assertEquals(100, o.rewardValue(n -> prices.getOrDefault(n, Double.NaN)));
		assertTrue(Double.isNaN(o.cost(n -> Double.NaN)));
		assertNull(VisitorOffer.parse(List.of("Some item", "Click to view")));
	}

	@Test
	void menuProgress() {
		MenuProgress p = MenuProgress.parse(List.of("Wheat XIV", "", "Progress to Tier XV: 45.2%", "12,345/50k", ""));
		assertEquals(15, p.nextLevel);
		assertEquals(45.2, p.percent);
		assertEquals(37_655, p.remaining());
		MenuProgress g = MenuProgress.parse(List.of("Progress to Level 13: 30%", "1.5k / 5k"));
		assertEquals(13, g.nextLevel);
		assertEquals(3_500, g.remaining());
		assertNull(MenuProgress.parse(List.of("Nothing here")));
	}

	@Test
	void jacobTimes() {
		long hour = 3_600_000L;
		long base = 1_000L * hour; // a whole hour
		assertEquals(base + 15 * 60_000L, JacobContest.currentOrNextStart(base));
		assertEquals(base + 15 * 60_000L, JacobContest.currentOrNextStart(base + 20 * 60_000L)); // running
		assertTrue(JacobContest.running(base + 20 * 60_000L));
		assertEquals(base + hour + 15 * 60_000L, JacobContest.currentOrNextStart(base + 35 * 60_000L)); // just ended
		assertFalse(JacobContest.running(base + 40 * 60_000L));
	}

	@Test
	void jacobSidebar() {
		String[] sb = {"Late Summer 24th", "Jacob's Contest", "○ Wheat 18m17s", "Collected 123,456", "GOLD with 123,456",
				"Purse: 1,000"};
		JacobContest.Status s = new JacobContest.Status();
		JacobContest.parseSidebar(sb, sb.length, s);
		assertEquals(Crop.WHEAT, s.crop);
		assertEquals(1097, s.timeLeft);
		assertEquals(123_456, s.collected);
		assertEquals(JacobContest.Medal.GOLD, s.medal);
		JacobContest.parseSidebar(new String[] {"Purse: 1"}, 1, s);
		assertFalse(s.active());
	}

	@Test
	void jacobRecords() {
		JacobContest.Records r = new JacobContest.Records();
		r.record(Crop.WHEAT, 900_000, JacobContest.Medal.GOLD);
		r.record(Crop.WHEAT, 812_000, JacobContest.Medal.GOLD);
		r.record(Crop.WHEAT, 1_200_000, JacobContest.Medal.PLATINUM);
		assertEquals(1_200_000, r.best(Crop.WHEAT));
		assertEquals(812_000, r.medalAt(Crop.WHEAT, JacobContest.Medal.GOLD));
		assertEquals(-1, r.medalAt(Crop.WHEAT, JacobContest.Medal.DIAMOND));
		JacobContest.Records back = new JacobContest.Records();
		back.fromJson(r.toJson());
		assertEquals(1_200_000, back.best(Crop.WHEAT));
		assertEquals(812_000, back.medalAt(Crop.WHEAT, JacobContest.Medal.GOLD));
	}

	@Test
	void cropCounter() {
		CropCounter c = new CropCounter();
		assertEquals(0, c.update("HOE", 1000)); // first value: nothing to compare with
		assertEquals(50, c.update("HOE", 1050));
		assertEquals(0, c.update("HOE", 1050));
		assertEquals(0, c.update("OTHER", 99_999)); // tool switch
		assertEquals(0, c.update("OTHER", 999_999)); // too big a jump
		assertEquals(0, c.update(null, 5));
	}

	@Test
	void fortune() {
		double[] f = Fortune.ofItem(List.of("Farming Fortune: +45 (+20)", "Wheat Fortune: +25", "Carrot Fortune: +10",
				"Speed: +5"), Crop.WHEAT);
		assertEquals(45, f[0]);
		assertEquals(25, f[1]);
		var ups = Fortune.upgrades(Map.of("harvesting", 5, "turbo_wheat", 2), Crop.WHEAT,
				(id, lvl) -> id.equals("harvesting") ? 5_000_000 : 1_000_000);
		assertEquals(2, ups.size());
		assertEquals("Turbo-Wheat 2 → 3", ups.get(0).name()); // 200k per fortune beats 400k
		assertEquals("Harvesting 5 → 6", ups.get(1).name());
		assertTrue(Fortune.upgrades(Map.of("harvesting", 6, "turbo_wheat", 5), Crop.WHEAT, (a, b) -> 1).isEmpty());
		assertTrue(Fortune.upgrades(Map.of(), Crop.MELON, (a, b) -> Double.NaN).isEmpty());
	}
}
