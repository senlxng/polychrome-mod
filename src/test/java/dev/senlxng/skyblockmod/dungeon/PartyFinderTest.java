package dev.senlxng.skyblockmod.dungeon;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartyFinderTest {
	private static final List<String> LORE = List.of(
			"Dungeon: The Catacombs",
			"Floor: Floor VII",
			"Note: fast run",
			"",
			"Members:",
			" Steve: Mage (42)",
			" alex_99: Archer (38)",
			" Empty",
			" Empty",
			" Empty",
			"",
			"Click to join!");

	@Test
	void readsMembers() {
		var m = PartyFinder.members(LORE);
		assertEquals(2, m.size());
		assertEquals("alex_99", m.get(1).name());
		assertEquals(PartyFinder.DungeonClass.ARCHER, m.get(1).dungeonClass());
		assertEquals(38, m.get(1).level());
	}

	@Test
	void missingLine() {
		assertEquals("Missing: Berserk, Healer, Tank", PartyFinder.missingLine(LORE));
		assertEquals("", PartyFinder.missingLine(List.of("Some other item", "Click to view")));
		assertEquals("", PartyFinder.missingLine(List.of(" A: Mage (1)", " B: Archer (1)", " C: Berserk (1)",
				" D: Healer (1)", " E: Tank (1)")));
	}
}
