package dev.senlxng.skyblockmod.combat;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatParsersTest {
	@Test
	void rngMeter() {
		assertEquals(12_345, CombatText.rngStored("   RNG Meter - 12,345 Stored XP"));
		assertEquals(-1, CombatText.rngStored("RNG Meter"));
		assertArrayEquals(new double[] {12_345, 50_000},
				CombatText.rngFromLore(List.of("Scythe Blade", "Progress: 24.7%", "12,345/50k", "SELECTED")));
		assertNull(CombatText.rngFromLore(List.of("12,345/50k", "Click to select!")));
	}

	@Test
	void drops() {
		assertEquals(new CombatText.Drop("RARE DROP", "Foul Flesh", 1),
				CombatText.drop("RARE DROP! Foul Flesh (+123% ✯ Magic Find)"));
		assertEquals(new CombatText.Drop("RARE DROP", "Revenant Viscera", 2),
				CombatText.drop("RARE DROP! (2x Revenant Viscera) (+80 ✯ Magic Find)"));
		assertEquals(new CombatText.Drop("CRAZY RARE DROP", "Scythe Blade", 1),
				CombatText.drop("CRAZY RARE DROP! (Scythe Blade)"));
		assertEquals("Ender Dragon", CombatText.drop("PET DROP! Ender Dragon").item());
		assertNull(CombatText.drop("You dropped an item"));
	}

	@Test
	void damage() {
		assertEquals(12_345, CombatText.damage("✧12,345✧"));
		assertEquals(1_234, CombatText.damage("1,234"));
		assertEquals(1_200_000, CombatText.damage("1.2M"));
		assertTrue(Double.isNaN(CombatText.damage("Zombie 100❤")));
		assertTrue(Double.isNaN(CombatText.damage("Spawned by: Steve")));
	}

	@Test
	void mechanics() {
		assertEquals("Shield: 15 hits", BossMechanics.tip("15 Hits").text());
		assertEquals("Attunement: ASHEN (8)", BossMechanics.tip("ASHEN ♨8").text());
		assertTrue(BossMechanics.tip("TWINCLAWS").urgent());
		assertNull(BossMechanics.tip("Spawned by: Steve"));
	}

	@Test
	void killTimes() {
		KillTimes k = new KillTimes();
		assertTrue(k.record("Revenant Horror IV", 42_000));
		assertFalse(k.record("Revenant Horror IV", 50_000));
		assertTrue(k.record("Revenant Horror IV", 31_000));
		KillTimes back = new KillTimes();
		back.fromJson(k.toJson());
		assertEquals(31_000, back.best("Revenant Horror IV"));
		assertEquals(-1, back.best("Sven"));
	}

	@Test
	void bestiary() {
		assertEquals("Zombie", Bestiary.mobName("Zombie VII"));
		assertEquals("Crypt Ghoul", Bestiary.mobName("Crypt Ghoul 12"));
		assertEquals("Yeti", Bestiary.mobName("Yeti"));
		Bestiary b = new Bestiary();
		b.set("Zombie", 5, 2);
		b.set("Zombie Villager", 3, 10);
		assertEquals("Zombie Villager", b.match("[Lv1] Zombie Villager 120❤").name);
		Bestiary.Progress z = b.match("[Lv1] Zombie 100❤");
		assertEquals("Zombie", z.name);
		b.kill(z, 1);
		b.kill(z, 2);
		b.kill(z, 3);
		assertEquals(0, z.left);
		assertNull(b.match("Skeleton 50❤"));
		Bestiary back = new Bestiary();
		back.fromJson(b.toJson());
		assertEquals(10, back.get("zombie villager").left);
	}
}
