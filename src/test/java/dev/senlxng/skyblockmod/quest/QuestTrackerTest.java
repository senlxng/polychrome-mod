package dev.senlxng.skyblockmod.quest;

import dev.senlxng.skyblockmod.skyblock.ContextData;
import dev.senlxng.skyblockmod.skyblock.ScoreboardParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestTrackerTest {
	@Test
	void scoreboardObjectiveAndSlayerBlocks() throws IOException {
		String[] all;
		try (InputStream in = getClass().getResourceAsStream("/samples/scoreboard_slayer.txt")) {
			all = new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n", -1);
		}
		String[] body = new String[all.length - 1];
		System.arraycopy(all, 1, body, 0, body.length);
		ContextData d = new ContextData();
		ScoreboardParser.parse(all[0], body, body.length, d);
		assertEquals(2, d.objectiveCount);
		assertEquals("Collect 50 Rotten", d.objectiveLines[0]);
		assertEquals("Flesh from Zombies", d.objectiveLines[1]);
		assertEquals("Collect 50 Rotten", d.objective);
		assertEquals("Revenant Horror I", d.slayerBoss);
		assertEquals("(12/100) Combat XP", d.slayerProgress);
		assertEquals("Graveyard", d.zone);
		assertEquals(500_000, d.purse);
	}

	@Test
	void listShowsObjectiveAndSlayer() {
		QuestTracker t = new QuestTracker();
		t.update("Talk to the Banker", "Revenant Horror I", "(12/100) Combat XP", 0);
		List<String> lines = t.lines(0);
		assertEquals("Quests", lines.get(0));
		assertEquals("» Talk to the Banker", lines.get(1));
		assertEquals("Slayer: Revenant Horror I  (12/100) Combat XP", lines.get(2));
	}

	@Test
	void changedObjectiveCountsAsDoneForAMinute() {
		QuestTracker t = new QuestTracker();
		t.update("Talk to the Banker", "", "", 0);
		t.update("Collect 10 Wheat", "", "", 1000);
		assertTrue(t.lines(2000).contains("✔ Talk to the Banker"));
		assertTrue(!t.lines(1000 + QuestTracker.DONE_SHOWN_MS + 1).contains("✔ Talk to the Banker"));
	}

	@Test
	void progressChangesDoNotListEveryStep() {
		QuestTracker t = new QuestTracker();
		t.update("Kill Endermen 0/5", "", "", 0);
		t.update("Kill Endermen 1/5", "", "", 1000);
		t.update("Kill Endermen (2/5)", "", "", 2000);
		List<String> lines = t.lines(3000);
		assertEquals(List.of("Quests", "» Kill Endermen (2/5)"), lines);
		t.update("Kill Endermen 5/5", "", "", 4000);
		t.update("Talk to the Banker", "", "", 5000);
		assertEquals(List.of("Quests", "» Talk to the Banker", "✔ Kill Endermen 5/5"), t.lines(6000));
		t.onChat("OBJECTIVE COMPLETE\nKill Endermen", 6500);
		assertEquals(1, t.lines(7000).stream().filter(l -> l.startsWith("✔")).count());
	}

	@Test
	void chatMessages() {
		QuestTracker t = new QuestTracker();
		t.onChat("§6§l  OBJECTIVE COMPLETE\n§f  Talk to the Banker", 0);
		assertTrue(t.lines(10).contains("✔ Talk to the Banker"));
		t.onChat("  §5§lSLAYER QUEST STARTED!", 0);
		assertTrue(t.lines(10).contains("Slayer quest started"));
		t.onChat("  §a§lNICE! SLAYER BOSS SLAIN!", 20);
		assertTrue(t.lines(30).contains("Slayer quest complete"));
		t.onChat("random chat", 40);
		t.onChat(null, 40);
	}

	@Test
	void nothingToShowIsEmpty() {
		QuestTracker t = new QuestTracker();
		assertTrue(t.lines(0).isEmpty());
		t.update("", "", "", 0);
		assertTrue(t.lines(0).isEmpty());
	}
}
