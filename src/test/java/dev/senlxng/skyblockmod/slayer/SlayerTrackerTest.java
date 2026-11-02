package dev.senlxng.skyblockmod.slayer;

import org.junit.jupiter.api.Test;

import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chat lines written from known Hypixel formats. */
class SlayerTrackerTest {
	private static final ToDoubleFunction<String> PRICES = name -> switch (name) {
		case "Foul Flesh" -> 30_000;
		case "Revenant Viscera" -> 1_000;
		default -> Double.NaN;
	};

	@Test
	void questNames() {
		assertEquals(new SlayerType.Quest(SlayerType.ZOMBIE, 4), SlayerType.parse("Revenant Horror IV"));
		assertEquals(new SlayerType.Quest(SlayerType.ZOMBIE, 5), SlayerType.parse("Atoned Horror"));
		assertEquals(new SlayerType.Quest(SlayerType.ENDERMAN, 2), SlayerType.parse("Voidgloom Seraph II"));
		assertEquals(new SlayerType.Quest(SlayerType.VAMPIRE, 1), SlayerType.parse("Riftstalker Bloodfiend I"));
		assertNull(SlayerType.parse("Talk to the Banker"));
		assertNull(SlayerType.parse(null));
		assertEquals(500, SlayerType.ZOMBIE.xp(4));
		assertEquals(50_000, SlayerType.ZOMBIE.cost(4));
		assertEquals(0, SlayerType.WOLF.xp(5)); // Sven has no tier V
	}

	@Test
	void killsDropsAndProfit() {
		SlayerTracker t = new SlayerTracker();
		assertFalse(t.onChat("  SLAYER QUEST COMPLETE!", 0, PRICES)); // no quest seen yet: unknown boss
		t.tick("Revenant Horror IV", 1_000, 0);
		assertTrue(t.onChat("§a§l  SLAYER QUEST COMPLETE!", 2_000, PRICES));
		assertTrue(t.onChat("§9§lRARE DROP! §r§7(§r§9Foul Flesh§r§7) §r§b(+213% ✯ Magic Find)", 3_000, PRICES));
		assertTrue(t.onChat("RARE DROP! 2x Foul Flesh (+150% ✯ Magic Find)", 4_000, PRICES));
		assertTrue(t.onChat("RARE DROP! (Revenant Catalyst)", 5_000, PRICES)); // no price: counted, worth 0
		assertTrue(t.onChat("  SLAYER QUEST FAILED!", 6_000, PRICES));

		SlayerTracker.Stats s = t.stats(SlayerType.ZOMBIE, false);
		assertEquals(1, s.kills);
		assertEquals(1, s.fails);
		assertEquals(500, s.xp);
		assertEquals(100_000, s.cost);              // the failed quest was paid for too
		assertEquals(4, s.dropCount);
		assertEquals(90_000, s.dropValue, 0.01);
		assertEquals(3, (int) s.drops.get("Foul Flesh"));
		assertEquals(-10_000, s.profit(), 0.01);
		assertEquals(s.kills, t.stats(SlayerType.ZOMBIE, true).kills); // all-time counts too
	}

	@Test
	void dropsOnlyNearAQuest() {
		SlayerTracker t = new SlayerTracker();
		t.tick("Sven Packmaster III", 0, 0);
		assertTrue(t.onChat("RARE DROP! (Hamster Wheel)", 50_000, PRICES));
		assertFalse(t.onChat("RARE DROP! (Hamster Wheel)", 120_000, PRICES)); // > 1 min after the quest
	}

	@Test
	void activeTimeAndPerHour() {
		SlayerTracker t = new SlayerTracker();
		t.tick("", 0, 500);                          // no quest: no time
		for (int i = 1; i <= 240; i++) {
			t.tick("Revenant Horror I", i * 500L, 500); // 2 minutes of quest
		}
		t.tick("Revenant Horror I", 200_000, 60_000); // a 60 s gap (paused game) is not counted
		SlayerTracker.Stats s = t.stats(SlayerType.ZOMBIE, false);
		assertEquals(120_000, s.activeMs);
		assertEquals(30, s.perHour(1), 0.001);       // 1 per 2 minutes = 30/h
		assertTrue(Double.isNaN(new SlayerTracker.Stats().perHour(1)));
	}

	@Test
	void resetAndSave() {
		SlayerTracker t = new SlayerTracker();
		t.tick("Revenant Horror II", 0, 0);
		t.onChat("SLAYER QUEST COMPLETE!", 1, PRICES);
		t.onChat("RARE DROP! (Foul Flesh)", 2, PRICES);
		t.resetSession();
		assertEquals(0, t.stats(SlayerType.ZOMBIE, false).kills);
		assertEquals(1, t.stats(SlayerType.ZOMBIE, true).kills);

		SlayerTracker back = new SlayerTracker();
		back.fromJson(t.toJson());
		SlayerTracker.Stats s = back.stats(SlayerType.ZOMBIE, true);
		assertEquals(1, s.kills);
		assertEquals(25, s.xp);
		assertEquals(30_000, s.dropValues.get("Foul Flesh"), 0.01);
		back.fromJson(com.google.gson.JsonParser.parseString("{\"ZOMBIE\":{\"kills\":\"x\"}}").getAsJsonObject());
		assertEquals(0, back.stats(SlayerType.ZOMBIE, true).kills); // broken: starts fresh, no crash
	}

	@Test
	void slayerLevelFromChat() {
		SlayerTracker t = new SlayerTracker();
		assertEquals(-1, t.toNextLevel(SlayerType.ZOMBIE));
		assertTrue(t.onChat("   §5➜ §cZombie Slayer LVL 6 §5- §7Next LVL in §d50,000 XP§7!", 0, PRICES));
		assertEquals(6, t.level(SlayerType.ZOMBIE));
		assertEquals(50_000, t.toNextLevel(SlayerType.ZOMBIE));
		assertTrue(t.onChat("   ➜ Enderman Slayer LVL 9 - LVL MAXED OUT!", 0, PRICES));
		assertEquals(0, t.toNextLevel(SlayerType.ENDERMAN));
	}
}
