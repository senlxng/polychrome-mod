package dev.senlxng.skyblockmod.fishing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FishingTest {
	@Test
	void creatures() {
		assertEquals(SeaCreature.SEA_WALKER, SeaCreature.fromChat("You caught a Sea Walker."));
		assertEquals(SeaCreature.LORD_JAWBUS, SeaCreature.fromChat("You have angered a legendary creature... Lord Jawbus has arrived."));
		assertNull(SeaCreature.fromChat("You caught a fish!"));
		assertEquals(SeaCreature.NIGHT_SQUID, SeaCreature.fromTag("[Lv6] Night Squid 1,200❤"));
		assertEquals(SeaCreature.SQUID, SeaCreature.fromTag("[Lv1] Squid 120❤"));
	}

	@Test
	void trophies() {
		TrophyFish.Catch c = TrophyFish.fromChat("TROPHY FISH! You caught a Steaming-Hot Flounder BRONZE.");
		assertEquals(TrophyFish.STEAMING_HOT_FLOUNDER, c.fish());
		assertEquals(0, c.tier());
		assertEquals(3, TrophyFish.fromChat("TROPHY FISH! You caught an Obfuscated 1 DIAMOND.").tier());
		assertNull(TrophyFish.fromChat("TROPHY FISH! You caught a Banana GOLD."));
	}

	@Test
	void stats() {
		FishingStats s = new FishingStats();
		s.caught(SeaCreature.SQUID, 1);
		s.doubleHook();
		s.caught(SeaCreature.SEA_WALKER, 2);
		assertEquals(3, s.total());
		assertEquals(3, s.sinceRare());
		s.caught(SeaCreature.WATER_HYDRA, 5);
		assertEquals(0, s.sinceRare());
		assertEquals(5, s.lastRareAt());
		s.trophy(new TrophyFish.Catch(TrophyFish.GUSHER, 1));
		assertEquals(1, s.trophyTiersDone());
		FishingStats back = new FishingStats();
		back.fromJson(s.toJson());
		assertEquals(2, back.count(SeaCreature.SEA_WALKER));
		assertEquals(1, back.trophies(TrophyFish.GUSHER, 1));
		assertEquals(5, back.lastRareAt());
	}
}
