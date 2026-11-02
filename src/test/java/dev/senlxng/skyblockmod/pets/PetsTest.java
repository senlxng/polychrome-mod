package dev.senlxng.skyblockmod.pets;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetsTest {
	@Test
	void knownTotals() {
		assertEquals(5_624_785, PetLevels.toReach(1, 0, 0, 100, 100));
		assertEquals(12_626_665, PetLevels.toReach(1, 0, 2, 100, 100));
		assertEquals(18_608_500, PetLevels.toReach(1, 0, 3, 100, 100));
		assertEquals(25_353_230, PetLevels.toReach(1, 0, 4, 100, 100));
		assertEquals(25_353_230, PetLevels.toReach(1, 0, 5, 100, 100)); // mythic = legendary
	}

	@Test
	void levels() {
		assertEquals(100, PetLevels.toNext(1, 0, 100));
		assertEquals(660, PetLevels.toNext(1, 4, 100));
		assertTrue(Double.isNaN(PetLevels.toNext(100, 4, 100)));
		assertEquals(1_886_700, PetLevels.toNext(150, 4, 200));
		assertEquals(200, PetLevels.maxLevel("Golden Dragon"));
		assertEquals(100, PetLevels.maxLevel("Ender Dragon"));
		assertEquals(1886700 - 100, PetLevels.toReach(99, 100, 4, 100, 100));
		double[] lv = PetLevels.fromTotal(25_353_230, 4, 100);
		assertEquals(100, lv[0]);
		lv = PetLevels.fromTotal(760, 4, 100); // 660 for level 1 -> 2, then 100 of 730
		assertEquals(2, lv[0]);
		assertEquals(100, lv[1]);
		assertEquals(730, lv[2]);
		assertEquals(4, PetLevels.rarityIndex("legendary"));
	}

	@Test
	void rarityFromNeeded() {
		// Level 87 legendary needs table[20 + 86] = 726,700
		assertEquals(4, PetLevels.rarityFromNeeded(87, 726_700));
		assertEquals(0, PetLevels.rarityFromNeeded(1, 100));
		assertEquals(2, PetLevels.rarityFromNeeded(1, 275));
		assertEquals(-1, PetLevels.rarityFromNeeded(5, 12_345));
	}

	@Test
	void widget() {
		PetText.Widget w = PetText.widget("Pet:", List.of(" [Lvl 87] Ender Dragon", " 12,345.6/1,016,700 XP (1.2%)"));
		assertNotNull(w);
		assertEquals("Ender Dragon", w.name);
		assertEquals(87, w.level);
		assertEquals(12_345.6, w.xp, 1e-6);
		assertEquals(1_016_700, w.needed);
		w = PetText.widget("Pet: [Lvl 100] Golden Dragon ✦", List.of(" MAX LEVEL"));
		assertNotNull(w);
		assertEquals("Golden Dragon", w.name);
		assertTrue(w.max);
		w = PetText.widget("Pet:", List.of(" 1.2k/2k XP"));
		assertNull(w);
		assertEquals(4, PetText.rarityInRaw("§7[Lvl 87] §6Ender Dragon"));
		assertEquals(-1, PetText.rarityInRaw("no pet"));
	}

	@Test
	void chat() {
		assertEquals("Ender Dragon", PetText.summoned("You summoned your Ender Dragon!"));
		assertEquals("Blue Whale", PetText.summoned("Autopet equipped your [Lvl 100] Blue Whale! VIEW RULE"));
		assertEquals("", PetText.summoned("You despawned your Ender Dragon!"));
		assertNull(PetText.summoned("You summoned a friend"));
		assertEquals(88, PetText.levelUp("Your Ender Dragon leveled up to level 88!"));
		assertEquals(-1, PetText.levelUp("Your Ender Dragon is hungry"));
	}

	@Test
	void petInfo() {
		PetText.Info i = PetText.info("{\"type\":\"ENDER_DRAGON\",\"active\":true,\"exp\":1.2E7,\"tier\":\"LEGENDARY\","
				+ "\"heldItem\":\"PET_ITEM_TIER_BOOST\",\"candyUsed\":2}");
		assertNotNull(i);
		assertEquals("ENDER_DRAGON", i.type);
		assertEquals("LEGENDARY", i.tier);
		assertEquals(12_000_000, i.exp);
		assertTrue(i.active);
		assertEquals("Tier Boost", PetText.pretty(i.heldItem));
		assertEquals("Ender Dragon", PetText.pretty(i.type));
		assertNull(PetText.info("not json"));
	}

	@Test
	void progress() {
		PetProgress p = new PetProgress();
		assertEquals(0, p.observe("Ender Dragon", 87, 100, 1000));
		assertEquals(50, p.observe("Ender Dragon", 87, 150, 1000));
		assertEquals(850 + 20, p.observe("Ender Dragon", 88, 20, 1100)); // level up
		assertEquals(0, p.observe("Blue Whale", 50, 500, 900)); // switched pets
	}

	@Test
	void score() {
		PetScore s = new PetScore();
		s.add("ENDER_DRAGON", 4, false);
		s.add("ENDER_DRAGON", 3, false); // worse copy doesn't count
		s.add("BEE", 0, true);
		assertEquals(5 + 2, s.total());
		assertEquals(2, s.pets());
		assertEquals(1, s.gain("ENDER_DRAGON", 5, false));
		assertEquals(0, s.gain("ENDER_DRAGON", 2, false));
		assertEquals(3, s.gain("ROCK", 2, false));
		assertEquals(0, PetScore.magicFind(9));
		assertEquals(2, PetScore.magicFind(25));
		assertEquals(50, PetScore.nextMilestone(25));
		assertEquals(-1, PetScore.nextMilestone(400));
		PetScore copy = new PetScore();
		copy.fromJson(s.toJson());
		assertEquals(7, copy.total());
	}
}
