package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiningParsersTest {
	@Test
	void tabWidgets() {
		String[] lines = {"Area: Dwarven Mines", "Commissions:", "Mithril Miner: 45.5%", "Goblin Slayer: DONE",
				"Lava Springs Mithril: 0%", "Powders:", "Mithril: 1,234,567", "Gemstone: 456.8k", "Glacite: 12,345",
				"Skills:"};
		boolean[] ind = {false, false, true, true, true, false, true, true, true, false};
		MiningTab t = new MiningTab();
		t.parse(lines, ind, lines.length);
		assertTrue(t.commissionsSeen);
		assertEquals(3, t.commissions.size());
		assertEquals(new MiningTab.Commission("Mithril Miner", 45.5, false), t.commissions.get(0));
		assertTrue(t.commissions.get(1).done());
		assertEquals(1_234_567, t.powder[0]);
		assertEquals(456_800, t.powder[1]);
		assertEquals(12_345, t.powder[2]);
		t.parse(new String[] {"Area: Hub"}, new boolean[] {false}, 1);
		assertFalse(t.commissionsSeen);
		assertTrue(Double.isNaN(t.powder[0]));
	}

	@Test
	void commissionPlaces() {
		assertEquals("Lava Springs", CommissionPlaces.zoneFor("Lava Springs Mithril"));
		assertEquals("Rampart's Quarry", CommissionPlaces.zoneFor("Rampart's Quarry Titanium"));
		assertEquals("Goblin Burrows", CommissionPlaces.zoneFor("Goblin Slayer"));
		assertNull(CommissionPlaces.zoneFor("Mithril Miner"));
		assertNull(CommissionPlaces.zoneFor("2x Mithril Powder Collector"));
	}

	@Test
	void zoneMap() {
		ZoneMap m = new ZoneMap();
		m.learn("Dwarven Mines", "Lava Springs", 10, 100, 20);
		m.learn("Dwarven Mines", "Lava Springs", 30, 100, 40);
		double[] p = m.find("dwarven mines", "LAVA SPRINGS");
		assertEquals(20, p[0], 1e-9);
		assertEquals(30, p[2], 1e-9);
		assertNull(m.find("Hub", "Lava Springs"));
		ZoneMap back = new ZoneMap();
		back.fromJson(m.toJson());
		assertEquals(20, back.find("Dwarven Mines", "Lava Springs")[0], 1e-9);
	}

	@Test
	void events() {
		MiningEvent e = MiningEvent.read(new String[] {"Purse: 1", "Event: 2X POWDER", "Remaining: 12m 3s"}, 3);
		assertEquals("2x Powder", e.name);
		assertEquals(723, e.secondsLeft);
		e = MiningEvent.read(new String[] {"Gone with the Wind 4m 10s"}, 1);
		assertEquals("Gone with the Wind", e.name);
		assertEquals(250, e.secondsLeft);
		assertNull(MiningEvent.read(new String[] {"Purse: 1"}, 1).name);
	}

	@Test
	void pickaxe() {
		PickaxeAbility a = new PickaxeAbility();
		assertEquals(-1, a.remaining(0));
		assertTrue(a.onChat("You used your Mining Speed Boost Pickaxe Ability!", 1000));
		assertEquals(PickaxeAbility.DEFAULT_COOLDOWN_MS - 1000, a.remaining(2000));
		assertTrue(a.onChat("Your Mining Speed Boost is now available!", 91_000));
		assertEquals(0, a.remaining(91_000));
		assertEquals(90_000, a.cooldownMs("Mining Speed Boost")); // learned
		a.onChat("You used your Mining Speed Boost Pickaxe Ability!", 100_000);
		assertEquals(80_000, a.remaining(110_000));
		assertFalse(a.onChat("Hello", 0));
	}

	@Test
	void drill() {
		Drill d = Drill.parse(List.of("Breaking Power 9", "Fuel: 2,345/3k", "Fuel Tank: Titanium-Infused Fuel Tank",
				"Drill Engine: Not Installed", "Upgrade Module: Goblin Omelette"));
		assertEquals(2345, d.fuel);
		assertEquals(3000, d.maxFuel);
		assertEquals("Titanium-Infused Fuel Tank", d.tank);
		assertEquals("Not Installed", d.engine);
		assertEquals("Goblin Omelette", d.module);
		assertNull(Drill.parse(List.of("Breaking Power 4")));
	}

	@Test
	void fossil() {
		int[] g = new int[FossilSolver.W * FossilSolver.H];
		int first = FossilSolver.best(g);
		assertEquals(2, first / 9); // a middle row first
		g[2 * 9 + 4] = FossilSolver.FOSSIL;
		g[2 * 9 + 5] = FossilSolver.EMPTY;
		int next = FossilSolver.best(g);
		int r = next / 9;
		int c = next % 9;
		assertEquals(1, Math.abs(r - 2) + Math.abs(c - 4)); // right next to the piece
		assertTrue(next != 2 * 9 + 5); // never a cell already dug
	}
}
