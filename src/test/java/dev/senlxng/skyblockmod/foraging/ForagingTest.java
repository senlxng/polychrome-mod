package dev.senlxng.skyblockmod.foraging;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForagingTest {
	@Test
	void logs() {
		assertTrue(ForagingText.isLogItem("Oak Log"));
		assertTrue(ForagingText.isLogItem("Mangrove Wood"));
		assertFalse(ForagingText.isLogItem("Enchanted Oak Log"));
		assertFalse(ForagingText.isLogItem("Logger's Hat"));
	}

	@Test
	void lore() {
		assertEquals(2, ForagingText.cooldown(List.of("Ability: Treecapitator", "Cooldown: 2s")));
		assertTrue(Double.isNaN(ForagingText.cooldown(List.of("Damage: +10"))));
		assertEquals(45, ForagingText.fortune(List.of("Foraging Fortune: +45")));
		assertEquals(0, ForagingText.fortune(List.of("Speed: +5")));
	}

	@Test
	void regrow() {
		RegrowTimes r = new RegrowTimes();
		assertEquals(-1, r.expected("Hub"));
		r.learn("Hub", 10_000);
		r.learn("Hub", 20_000);
		r.learn("Hub", 100); // too quick: ignored
		assertEquals(15_000, r.expected("Hub"));
		RegrowTimes back = new RegrowTimes();
		back.fromJson(r.toJson());
		assertEquals(15_000, back.expected("Hub"));
	}
}
