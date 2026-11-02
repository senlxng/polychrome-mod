package dev.senlxng.skyblockmod.scoreboard;

import dev.senlxng.skyblockmod.bossbar.BossTag;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sidebar lines written from known Hypixel formats (hidden emoji keep lines unique). */
class ScoreboardTest {
	private static final List<String> HUB = List.of(
			"§707/31/26 §8m45CD🎂", "§7 👾", " Late Summer 24th🌠", " §79:40pm §e☀🔮", " §7⏣ §bVillage🍭",
			"🐍", "Purse: §61,234,567 §e(+12)⚽", "Bits: §b1,234👽", "🎉",
			"Objective🎁", "§eTalk to the Banker👹", "🏀",
			"Slayer Quest🍩", "§cRevenant Horror I🎈", "§c(12§7/§c100) §7Combat XP🎀", "🎃",
			"§ewww.hypixel.net🍫");

	private static List<String> plain(List<String> lines) {
		return lines.stream().map(TextUtil::clean).toList();
	}

	@Test
	void cleanKeepsColours() {
		assertEquals("Purse: §61,234,567 §e(+12)", TextUtil.cleanKeepColors("Purse: §61,234,567 §e(+12)⚽"));
		assertEquals("§7⏣ §bVillage", TextUtil.cleanKeepColors(" §7⏣ §bVillage🍭"));
		assertEquals("§7", TextUtil.cleanKeepColors("§7 👾")); // only a colour code left: blank
		assertEquals("", TextUtil.cleanKeepColors(null));
	}

	@Test
	void questSectionReplacesHypixelBlocks() {
		List<String> out = SidebarFormatter.build("§e§lSKYBLOCK CO-OP", HUB,
				new SidebarFormatter.Options(true, true), List.of("§7Level: §b234"),
				List.of("§e§lQuest", "§f» Talk to the Banker", "§cSlayer: §fRevenant Horror I §7(12/100) Combat XP"));
		// Hypixel's blank line after the date stays (it's on the real sidebar too)
		assertEquals(List.of("SKYBLOCK CO-OP", "07/31/26 m45CD", "", "Late Summer 24th", "9:40pm ☀", "⏣ Village", "",
				"Purse: 1,234,567 (+12)", "Bits: 1,234", "", "Level: 234", "",
				"Quest", "» Talk to the Banker", "Slayer: Revenant Horror I (12/100) Combat XP"), plain(out));
		assertEquals("§e§lSKYBLOCK CO-OP", out.get(0)); // colours stay
	}

	@Test
	void withoutQuestSectionEverythingStays() {
		List<String> out = plain(SidebarFormatter.build("SKYBLOCK", HUB,
				new SidebarFormatter.Options(false, false), List.of(), List.of()));
		assertTrue(out.contains("Objective"));
		assertTrue(out.contains("Slayer Quest"));
		assertEquals("www.hypixel.net", out.get(out.size() - 1));
		// never two blank lines in a row, none at the start or end
		for (int i = 1; i < out.size(); i++) {
			assertTrue(!(out.get(i).isEmpty() && out.get(i - 1).isEmpty()), "double blank at " + i);
		}
		assertTrue(!out.get(1).isEmpty());
	}

	@Test
	void emptySidebar() {
		assertEquals(List.of("SKYBLOCK"), SidebarFormatter.build("SKYBLOCK", List.of("", "§7 "),
				new SidebarFormatter.Options(true, true), List.of(), List.of()));
	}

	@Test
	void bossTags() {
		BossTag.Parsed p = BossTag.parse("☠ Revenant Horror 1.2M❤");
		assertEquals("Revenant Horror", p.name());
		assertEquals(1_200_000, p.health(), 1);
		assertEquals(500, BossTag.parse("02:59 ☠ Tarantula Broodfather IV 500❤").health(), 0.01);
		assertEquals("Tarantula Broodfather IV", BossTag.parse("02:59 ☠ Tarantula Broodfather IV 500❤").name());
		assertEquals(25_000, BossTag.parse("§c☠ §bSven Packmaster §e25k§c❤").health(), 0.01); // colour codes
		assertNull(BossTag.parse("[Lv5] Zombie 100/100❤"));   // normal mob
		assertNull(BossTag.parse("☠ Voidgloom Seraph 3 Hits")); // hits phase: no health
		assertNull(BossTag.parse(null));
		assertEquals("Steve", BossTag.spawnedBy("Spawned by: Steve"));
		assertNull(BossTag.spawnedBy("Spawned in: Hub"));
	}
}
