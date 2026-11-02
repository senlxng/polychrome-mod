package dev.senlxng.skyblockmod.itemfind;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemQueryTest {
	@Test
	void nameLoreAndSeveralWords() {
		ItemQuery q = new ItemQuery("hyperion, Wither Essence");
		assertTrue(q.matches("Heroic Hyperion", List.of()));
		assertTrue(q.matches("Undead Essence", List.of("Used to upgrade", "Wither Essence x5")));
		assertFalse(q.matches("Aspect of the End", List.of("Teleports you")));
	}

	@Test
	void empty() {
		assertTrue(new ItemQuery("  , ").isEmpty());
		assertFalse(new ItemQuery(" , ").matches("anything", List.of()));
	}
}
