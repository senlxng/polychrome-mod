package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.2: commission goals / counter / area spots, pickaxe cooldown lines, Pickobulus area. */
class CommissionsAndPickaxeTest {
	@Test
	void goalsLearnedFromMenuLore() {
		CommissionGoals g = new CommissionGoals();
		assertEquals(250, g.goal("Lava Springs Mithril"), "wiki number before the menu was opened");
		assertEquals("45%", g.progress("Raffle", 45, true), "no count for this one: stays percent");
		List<String> names = List.of("Lava Springs Mithril", "Goblin Slayer");
		assertTrue(g.learn("Commission #1", List.of("Lava Springs Mithril", "Mine Mithril in Lava Springs.", "", "12/300"), names));
		assertEquals(300, g.goal("Lava Springs Mithril"), "the menu wins over the wiki");
		assertTrue(g.learn("Commission #1", List.of("Lava Springs Mithril", "", "12/250"), names));
		assertEquals("112/250", g.progress("Lava Springs Mithril", 45, true));
		assertEquals("45%", g.progress("Lava Springs Mithril", 45, false), "percent mode");
		assertFalse(g.learn("Commission #2", List.of("Something else", "3/9"), names));
		// known from the wiki
		assertEquals(15, g.goal("Titanium Miner"));
		assertEquals(10, g.goal("Royal Mines Titanium"));
		assertEquals("5/10", g.progress("Royal Mines Titanium", 50, true));
	}

	@Test
	void builtInGoals() {
		CommissionGoals g = new CommissionGoals();
		assertEquals(350, g.goal("Mithril Miner"));
		assertEquals(100, g.goal("Goblin Slayer", false));
		assertEquals(13, g.goal("Goblin Slayer", true), "Crystal Hollows version");
		assertEquals(1000, g.goal("Amber Gemstone Collector"));
		assertEquals(500, g.goal("2x Mithril Powder Collector"));
		assertEquals(0, g.goal("Goblin Raid"));
		assertEquals("175/350", g.progress("Mithril Miner", 50, true));
	}

	@Test
	void eventsAreNotCommissions() {
		String[] tab = {"Commissions:", "Goblin Raid Slayer: 20%", "Raffle: DONE", "Lucky Raffle: 5%", "Goblin Raid: 0%"};
		assertNull(MiningEvent.read(tab, tab.length).name, "commission names are not events");
		String[] side = {"Event:", "GOBLIN RAID", "Remaining: 4m 10s"};
		MiningEvent e = MiningEvent.read(side, side.length);
		assertEquals("Goblin Raid", e.name);
		assertEquals(250, e.secondsLeft, 1e-9);
		String[] withArea = {"Event: Goblin Raid", "Royal Mines", "Ends In: 2m"};
		assertEquals("Royal Mines", MiningEvent.read(withArea, withArea.length).area);
		String[] mine = {"\u23E3 Lava Springs", "Event: 2X POWDER 12m"};
		MiningEvent p = MiningEvent.read(mine, mine.length);
		assertEquals("2x Powder", p.name);
		assertNull(p.area, "your own location line is not the event's area");
	}

	@Test
	void counterCountsEachFinishOnce() {
		CommissionCounter c = new CommissionCounter();
		var a = new MiningTab.Commission("Mithril Miner", 90, false);
		var b = new MiningTab.Commission("Goblin Slayer", 100, true); // already done when we joined
		c.update(List.of(a, b), 0);
		assertEquals(0, c.done());
		assertEquals(1, c.update(List.of(new MiningTab.Commission("Mithril Miner", 100, true), b), 1000));
		c.update(List.of(new MiningTab.Commission("Mithril Miner", 100, true), b), 2000); // still done: no double count
		assertEquals(1, c.done());
		assertEquals(-1, c.perHour(60_000), "too early for a rate");
		assertEquals(2.0, c.perHour(1_800_000), 1e-9, "1 in half an hour = 2/hr");
		c.reset();
		assertEquals(0, c.done());
	}

	@Test
	void builtInAreaSpots() {
		assertArrayEquals(new double[] {58, 198, -8}, CommissionPlaces.dwarvenSpot(CommissionPlaces.zoneFor("Lava Springs Mithril")));
		assertArrayEquals(new double[] {171, 150, 31}, CommissionPlaces.dwarvenSpot(CommissionPlaces.zoneFor("Royal Mines Titanium")));
		assertNull(CommissionPlaces.dwarvenSpot(CommissionPlaces.zoneFor("Mithril Miner")), "anywhere: no spot");
	}

	@Test
	void cooldownLines() {
		assertEquals(12, PickaxeAbility.cooldownSeconds("This ability is on cooldown for 12s."));
		assertEquals(37, PickaxeAbility.cooldownSeconds("Your pickaxe ability is on cooldown for 37s."));
		assertTrue(PickaxeAbility.isPickaxeCooldownLine("Your pickaxe ability is on cooldown for 37s."));
		assertFalse(PickaxeAbility.isPickaxeCooldownLine("This ability is on cooldown for 12s."));
		assertEquals(-1, PickaxeAbility.cooldownSeconds("Bob: This ability is on cooldown for 12s."), "player chat isn't hidden");
		PickaxeAbility a = new PickaxeAbility();
		a.onChat("You used your Pickobulus Pickaxe Ability!", 0);
		a.setCooldown("Pickobulus", 60_000);
		a.syncRemaining(10_000, 20_000);
		assertEquals(10_000, a.remaining(20_000));
	}

	@Test
	void pickobulusArea() {
		int[] x = new int[Pickobulus.MAX_BLOCKS];
		int[] y = new int[Pickobulus.MAX_BLOCKS];
		int[] z = new int[Pickobulus.MAX_BLOCKS];
		int[] f = new int[Pickobulus.MAX_BLOCKS];
		// solid world below y=0
		int n = Pickobulus.collect(0, 0, 0, 2, (bx, by, bz) -> by <= 0, x, y, z, f);
		assertTrue(n > 0);
		for (int i = 0; i < n; i++) {
			assertTrue(y[i] <= 0, "only solid blocks");
			assertTrue(Pickobulus.inside(x[i], y[i], z[i], 2));
			if (x[i] == 0 && y[i] == 0 && z[i] == 0) {
				assertTrue((f[i] & Pickobulus.UP) != 0, "the top of the impact block is outside");
				assertEquals(0, f[i] & Pickobulus.DOWN, "the block below is in the blast too");
			}
		}
		assertTrue(Pickobulus.inLore(List.of("Ability: Pickobulus  RIGHT CLICK")));
		assertTrue(Pickobulus.isMiningTool(List.of("Breaking Power 9")));
		assertFalse(Pickobulus.isMiningTool(List.of("Damage: +50")));
	}
}
