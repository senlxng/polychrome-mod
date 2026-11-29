package dev.senlxng.skyblockmod.itemlist;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetCatalogTest {
	private static final String NUMS = """
			{"ENDER_DRAGON":{"EPIC":{"1":{"otherNums":[2.0],"statNums":{"STRENGTH":0.5}},"100":{"otherNums":[200,0.5],"statNums":{"STRENGTH":50.0,"CRIT_CHANCE":10.5}}},
			"LEGENDARY":{"1":{"otherNums":[2.0],"statNums":{"STRENGTH":0.5}},"100":{"otherNums":[200,0.5],"statNums":{"STRENGTH":50.0,"CRIT_CHANCE":10.5}}}},
			"BLUE_WHALE":{"LEGENDARY":{"100":{"otherNums":[],"statNums":{}}}}}""";

	private static JsonObject nums() {
		return JsonParser.parseString(NUMS).getAsJsonObject();
	}

	@AfterEach
	void reset() {
		PetCatalog.setNums(null);
	}

	@Test
	void oneEntryPerPetAndRarity() {
		List<SkyItem> items = PetCatalog.items(nums(), Map.of("ENDER_DRAGON", "TEXTURE"));
		assertEquals(3, items.size());
		SkyItem epic = items.stream().filter(i -> i.id.equals("ENDER_DRAGON;3")).findFirst().orElseThrow();
		assertEquals("Ender Dragon", epic.name);
		assertEquals("EPIC", epic.tier);
		assertEquals("PET", epic.category);
		assertEquals("TEXTURE", epic.skin);
		assertTrue(items.stream().anyMatch(i -> i.id.equals("ENDER_DRAGON;4")));
		SkyItem whale = items.stream().filter(i -> i.id.equals("BLUE_WHALE;4")).findFirst().orElseThrow();
		assertEquals("Blue Whale", whale.name);
		assertNull(whale.skin, "no texture known yet");
	}

	@Test
	void searchFindsPets() {
		ItemDb db = new ItemDb(PetCatalog.items(nums(), Map.of()));
		int[] out = new int[db.size()];
		assertEquals(3, ItemSearch.search(db, "@pet", out));
		assertEquals(2, ItemSearch.search(db, "dragon", out));
		assertEquals(1, ItemSearch.search(db, "whale @legendary", out));
	}

	@Test
	void bestIdIsTheHighestRarity() {
		assertEquals("ENDER_DRAGON;4", PetCatalog.bestId(nums(), "ENDER_DRAGON"));
		assertNull(PetCatalog.bestId(nums(), "NOPE"));
	}

	@Test
	void placeholdersAreFilledForLevel100() {
		PetCatalog.setNums(nums());
		assertEquals("Strength: +50", PetCatalog.fill("ENDER_DRAGON;4", "Strength: +{STRENGTH}"));
		assertEquals("Crit Chance: +10.5%", PetCatalog.fill("ENDER_DRAGON;4", "Crit Chance: +{CRIT_CHANCE}%"));
		assertEquals("Deal 200% more, 0.5 dmg, Lvl 100", PetCatalog.fill("ENDER_DRAGON;4", "Deal {0}% more, {1} dmg, Lvl {LVL}"));
		assertEquals("{9} stays", PetCatalog.fill("ENDER_DRAGON;4", "{9} stays"));
		assertEquals("no {0} change", PetCatalog.fill("HYPERION", "no {0} change"), "only pets are filled in");
	}

	@Test
	void headTextureIsReadFromTheNbtText() {
		String nbt = "{SkullOwner:{Properties:{textures:[0:{Value:\"eyJ0aW1lc3RhbXAiOjE1MTg5ODE1ODYzNTl9\"}]}}}";
		assertEquals("eyJ0aW1lc3RhbXAiOjE1MTg5ODE1ODYzNTl9", PetCatalog.skinFromNbt(nbt));
		assertNull(PetCatalog.skinFromNbt("{nothing}"));
		assertNull(PetCatalog.skinFromNbt(null));
	}
}
