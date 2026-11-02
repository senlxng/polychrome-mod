package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.skyblock.Island;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuSearchTest {
	private static final MenuSearch.Doc EFFECTS = new MenuSearch.Doc("effects", "Active Effects",
			"Booster Cookie and God Potion time left, with a warning before they run out", "Skills",
			new String[] {"Warn before", "List every effect", "Always show"},
			new String[] {"Warn this many minutes before a Booster Cookie runs out", "Also list potion effects", "Show the box all the time"});
	private static final MenuSearch.Doc PETS = new MenuSearch.Doc("pet_score", "Pet Helper",
			"Pet item, XP to max and pet score gain on pet tooltips", "Skills", new String[0], new String[0]);
	private static final MenuSearch.Doc FISH = new MenuSearch.Doc("sea_creatures", "Sea Creatures",
			"Catches, rare alerts and the sea creature cap", "Fishing", new String[] {"Cap"}, new String[] {"Alert at this many"});

	private static MenuSearch.Hit hit(MenuSearch.Doc d, String q) {
		return MenuSearch.match(d, MenuSearch.words(q));
	}

	@Test
	void nameBeatsDescription() {
		MenuSearch.Hit name = hit(EFFECTS, "effects");
		MenuSearch.Hit desc = hit(EFFECTS, "cookie");
		assertNotNull(name);
		assertNotNull(desc);
		assertTrue(name.score() > desc.score());
		assertNull(name.reason());
	}

	@Test
	void settingsAreFoundAndNamed() {
		MenuSearch.Hit h = hit(EFFECTS, "always");
		assertNotNull(h);
		assertEquals(2, h.setting());
		assertEquals("Setting: Always show", h.reason());
		h = hit(EFFECTS, "minutes");
		assertNotNull(h);
		assertEquals(0, h.setting()); // from the setting's description
	}

	@Test
	void everyWordMustMatch() {
		assertNotNull(hit(EFFECTS, "god potion"));
		assertNull(hit(EFFECTS, "god fishing"));
		assertNull(hit(EFFECTS, "   "));
	}

	@Test
	void commandsAndNicknames() {
		MenuSearch.Hit h = hit(PETS, "/polychrome pets");
		assertNotNull(h);
		assertEquals("Command: /polychrome pets", h.reason());
		assertNotNull(hit(PETS, "magic find"));
		assertNotNull(hit(FISH, "scc"));
	}

	@Test
	void typosAndCategories() {
		assertNotNull(hit(FISH, "creaturs")); // one letter missing
		assertNotNull(hit(FISH, "fishing")); // category name
		assertNull(hit(FISH, "xyzzy"));
		assertTrue(MenuSearch.editDistanceAtMostOne("dungeon", "dungon"));
		assertFalse(MenuSearch.editDistanceAtMostOne("dungeon", "dragon"));
		assertTrue(MenuSearch.closeToWord("dungeon map", "dungon"));
	}

	@Test
	void categoriesKnowTheirIslands() {
		assertEquals(Category.GARDEN, Category.forIsland(Island.GARDEN));
		assertEquals(Category.DUNGEONS, Category.forIsland(Island.DUNGEON));
		assertTrue(Category.SLAYER.usefulOn(Island.SPIDERS_DEN));
		assertNull(Category.forIsland(Island.NONE));
	}
}
