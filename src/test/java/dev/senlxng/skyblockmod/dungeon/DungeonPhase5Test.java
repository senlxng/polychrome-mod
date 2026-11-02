package dev.senlxng.skyblockmod.dungeon;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DungeonPhase5Test {
	@Test
	void splitsFromChat() {
		assertEquals(DungeonText.Split.START, DungeonText.split("Starting in 1 second."));
		assertEquals(DungeonText.Split.BLOOD_OPEN, DungeonText.split("The BLOOD DOOR has been opened!"));
		assertEquals(DungeonText.Split.BLOOD_DONE, DungeonText.split("[BOSS] The Watcher: You have proven yourself. You may pass."));
		assertNull(DungeonText.split("[BOSS] The Watcher: Let's see how you can handle this."));
		assertEquals(DungeonText.Split.BOSS, DungeonText.split("[BOSS] Maxor: WELL WELL WELL LOOK WHO'S HERE!"));
		assertEquals(DungeonText.Split.END, DungeonText.split("                    > EXTRA STATS <"));
	}

	@Test
	void splitTimes() {
		DungeonSplits s = new DungeonSplits();
		assertFalse(s.mark(DungeonText.Split.BOSS, 0)); // no run yet
		s.mark(DungeonText.Split.START, 1_000);
		assertFalse(s.mark(DungeonText.Split.START, 2_000)); // Mort's line right after
		s.mark(DungeonText.Split.BLOOD_OPEN, 61_000);
		assertEquals(60_000, s.part(0, 0));
		assertEquals(10_000, s.part(1, 71_000)); // running
		s.mark(DungeonText.Split.BLOOD_DONE, 121_000);
		s.mark(DungeonText.Split.BOSS, 151_000);
		assertFalse(s.mark(DungeonText.Split.BOSS, 160_000));
		s.mark(DungeonText.Split.END, 301_000);
		assertEquals(150_000, s.part(3, 0));
		assertEquals(300_000, s.part(4, 0));
		assertEquals(0b11111, s.saveBests("F7"));
		DungeonSplits back = new DungeonSplits();
		back.fromJson(s.toJson());
		assertEquals(300_000, back.best("F7", 4));
	}

	@Test
	void deathsAndMates() {
		assertEquals("Steve", DungeonText.death(" ☠ Steve was killed by Lost Adventurer and became a ghost."));
		assertEquals("You", DungeonText.death("☠ You were killed by Shadow Assassin."));
		assertNull(DungeonText.death("Steve picked up a secret"));
		DungeonText.Mate m = DungeonText.mate("[M] Steve 1,234❤");
		assertEquals('M', m.cls());
		assertEquals(1234, m.health());
		assertTrue(DungeonText.mate("[H] alex_99 DEAD").dead());
		assertEquals(12_300, DungeonText.mate("[A] Bob 12.3k❤").health());
		assertNull(DungeonText.mate("Purse: 1,000"));
		assertEquals("F7", DungeonText.floor("The Catacombs (F7)"));
		assertEquals("M3", DungeonText.floor("The Catacombs (M3)"));
	}

	@Test
	void puzzles() {
		assertEquals("Rosetta", DungeonText.weirdo("[NPC] Rosetta: My chest has the reward and I'm telling the truth!"));
		assertEquals("Ardis", DungeonText.weirdo("[NPC] Ardis: Both of them are telling the truth. Also, Hope has the reward in their chest!"));
		assertNull(DungeonText.weirdo("[NPC] Hope: The reward is in my chest!"));
		assertEquals(1234, DungeonText.blazeHealth("[Lv15] Blaze 1,234/2,000❤"));
		assertTrue(Double.isNaN(DungeonText.blazeHealth("[Lv15] Zombie 100❤")));
	}

	@Test
	void croesusContents() {
		List<String> c = DungeonText.contents(List.of("Contents", "Recombobulator 3000", "Wither Essence x20", "",
				"Cost", "100,000 Coins", "", "Click to open!"));
		assertEquals(List.of("Recombobulator 3000", "Wither Essence x20"), c);
		assertEquals("Wither Essence", DungeonText.nameCount("Wither Essence x20")[0]);
		assertEquals("20", DungeonText.nameCount("Wither Essence x20")[1]);
		assertEquals("1", DungeonText.nameCount("Recombobulator 3000")[1]);
	}

	@Test
	void catacombsAndStats() {
		assertEquals(0, Catacombs.level(0), 1e-9);
		assertEquals(1, Catacombs.level(50), 1e-9);
		assertEquals(1.5, Catacombs.level(50 + 37.5), 1e-9);
		assertEquals(50, Catacombs.level(569_809_640), 0.01);
		String uuid = "abc";
		PlayerStats s = PlayerStats.parse("{\"player\":{\"achievements\":{\"skyblock_treasure_hunter\":31200}}}",
				"{\"profiles\":[{\"selected\":false,\"members\":{}},{\"selected\":true,\"members\":{\"abc\":{\"dungeons\":"
						+ "{\"dungeon_types\":{\"catacombs\":{\"experience\":50}}}}}}]}", uuid);
		assertEquals(31_200, s.secrets);
		assertEquals(1, s.cataLevel, 1e-9);
		PlayerStats bad = PlayerStats.parse("not json", null, uuid);
		assertEquals(-1, bad.secrets);
		assertTrue(Double.isNaN(bad.cataLevel));
	}
}
