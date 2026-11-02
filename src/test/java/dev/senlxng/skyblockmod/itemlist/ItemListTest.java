package dev.senlxng.skyblockmod.itemlist;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemListTest {
	private static ItemDb db() throws IOException {
		return ItemDbParser.parse(new InputStreamReader(
				ItemListTest.class.getResourceAsStream("/samples/items.json"), StandardCharsets.UTF_8));
	}

	@Test
	void parsesOnlyValidItemsSortedByName() throws IOException {
		ItemDb db = db();
		assertEquals(6, db.size()); // entries without id or name are skipped
		assertEquals("Aspect of the Dragons", db.get(0).name);
		assertEquals("Lapis Lazuli", db.get(db.size() - 1).name);
		SkyItem hype = db.byId("HYPERION");
		assertEquals("LEGENDARY", hype.tier);
		assertEquals("SWORD", hype.category);
		assertTrue(Double.isNaN(hype.npcSell));
		SkyItem diamond = db.byId("ENCHANTED_DIAMOND");
		assertTrue(diamond.glowing);
		assertEquals(1280, diamond.npcSell);
		assertEquals("", diamond.category);
		assertNotNull(db.byId("DIVAN_HELMET").skin);
		assertEquals(3, db.byId("DIVAN_HELMET").durability);
		assertEquals(0x000000, db.byId("BAT_PERSON_BOOTS").color);
		assertEquals(-1, hype.color);
		assertEquals("hypixel_skyblock:item/uncategorized/hyperion", hype.itemModel);
		assertNull(diamond.itemModel);
	}

	@Test
	void neuStyleIdsFindHypixelIds() throws IOException {
		ItemDb db = db();
		assertEquals("Lapis Lazuli", db.byId("INK_SACK-4").name); // NEU "-4", Hypixel ":4"
		assertNull(db.byId("NOPE"));
		assertNull(db.byId(null));
	}

	@Test
	void badAnswersAreErrors() {
		assertThrows(IOException.class, () -> ItemDbParser.parse(new StringReader("{\"success\":false}")));
		assertThrows(IOException.class, () -> ItemDbParser.parse(new StringReader("{\"success\":true,\"items\":[]}")));
	}

	@Test
	void search() throws IOException {
		ItemDb db = db();
		int[] out = new int[db.size()];
		assertEquals(6, ItemSearch.search(db, "", out));
		assertEquals(1, ItemSearch.search(db, "hyper", out));
		assertEquals(2, ItemSearch.search(db, "  ASPECT   ", out) + ItemSearch.search(db, "boots", out) - 0);
		assertEquals(3, ItemSearch.search(db, "@legendary", out));
		assertEquals(3, ItemSearch.search(db, "@leg", out));
		assertEquals(2, ItemSearch.search(db, "@sword", out));
		assertEquals(1, ItemSearch.search(db, "@legendary @sword", out));
		assertEquals(1, ItemSearch.search(db, "@rarity:very_special", out));
		assertEquals(1, ItemSearch.search(db, "@c:helmet", out));
		assertEquals(0, ItemSearch.search(db, "@r:sword", out)); // sword is a category, not a rarity
		assertEquals(1, ItemSearch.search(db, "divan helm", out));
		assertEquals(1, ItemSearch.search(db, "@legendary sword", out)); // plain words match the category too
		assertEquals(2, ItemSearch.search(db, "sword", out));
		assertEquals(1, ItemSearch.search(db, "enchanted_diamond", out)); // id search
		assertEquals(0, ItemSearch.search(db, "zzz", out));
		assertEquals(6, ItemSearch.search(db, "@", out)); // empty filter is ignored
	}

	@Test
	void legacyMaterials() {
		assertEquals("player_head", LegacyMaterials.modernId("SKULL_ITEM", 3));
		assertEquals("skeleton_skull", LegacyMaterials.modernId("SKULL_ITEM", 0));
		assertEquals("lapis_lazuli", LegacyMaterials.modernId("INK_SACK", 4));
		assertEquals("bone_meal", LegacyMaterials.modernId("INK_SACK", 15));
		assertEquals("red_stained_glass_pane", LegacyMaterials.modernId("STAINED_GLASS_PANE", 14));
		assertEquals("white_banner", LegacyMaterials.modernId("BANNER", 15));
		assertEquals("dark_oak_planks", LegacyMaterials.modernId("WOOD", 5));
		assertEquals("golden_sword", LegacyMaterials.modernId("GOLD_SWORD", 0));
		assertEquals("wooden_shovel", LegacyMaterials.modernId("WOOD_SPADE", 0));
		assertEquals("music_disc_cat", LegacyMaterials.modernId("GREEN_RECORD", 0));
		assertEquals("diamond_sword", LegacyMaterials.modernId("DIAMOND_SWORD", 0));
		assertEquals("oak_log", LegacyMaterials.modernId("LOG", 99)); // unknown damage: first variant
		assertEquals("paper", LegacyMaterials.modernId(null, 0));
	}

	@Test
	void neuFileNamesAreSafe() {
		assertEquals("INK_SACK-4", ItemRepository.neuFileName("INK_SACK:4"));
		assertEquals("HYPERION", ItemRepository.neuFileName("HYPERION"));
		assertNull(ItemRepository.neuFileName("../../evil"));
		assertNull(ItemRepository.neuFileName("A/B"));
		assertNull(ItemRepository.neuFileName(""));
		assertNull(ItemRepository.neuFileName(null));
	}

	@Test
	void neuRecipes() {
		NeuItem hype = NeuItem.parse("{\"recipe\":{\"A1\":\"GIANT_FRAGMENT_LASER:1\",\"A2\":\"GIANT_FRAGMENT_LASER:1\","
				+ "\"A3\":\"\",\"B2\":\"NECRON_BLADE:1\"},\"info\":[\"https://hypixelskyblock.minecraft.wiki/w/Hyperion\"],"
				+ "\"crafttext\":\"\"}");
		assertEquals(1, hype.recipes().size());
		Recipe r = hype.recipes().get(0);
		assertTrue(r.isCrafting());
		assertEquals("GIANT_FRAGMENT_LASER", r.grid()[0].id());
		assertNull(r.grid()[2]);
		assertEquals("NECRON_BLADE", r.grid()[4].id());
		assertEquals(1, hype.wikiUrls().size());

		NeuItem lapis = NeuItem.parse("{\"recipes\":[{\"type\":\"crafting\",\"A2\":\"INK_SACK-4:32\",\"B1\":\"INK_SACK-4:32\","
				+ "\"count\":1},{\"type\":\"forge\",\"inputs\":[\"FLAWLESS_RUBY_GEM:1\",\"GEMSTONE_MIXTURE:10\"],\"count\":1,"
				+ "\"duration\":86400}],\"crafttext\":\"Requires: Lapis Lazuli IV\"}");
		assertEquals(2, lapis.recipes().size());
		assertEquals("INK_SACK-4", lapis.recipes().get(0).grid()[1].id());
		assertEquals(32, lapis.recipes().get(0).grid()[1].count());
		Recipe forge = lapis.recipes().get(1);
		assertFalse(forge.isCrafting());
		assertEquals("Forge", forge.label());
		assertEquals(86400, forge.durationSeconds());
		assertEquals(10, forge.inputs().get(1).count());
		assertEquals("Requires: Lapis Lazuli IV", lapis.craftText());

		NeuItem none = NeuItem.parse("{\"displayname\":\"x\"}");
		assertTrue(none.recipes().isEmpty());
		assertEquals("", none.craftText());
		assertTrue(none.lore().isEmpty());
	}

	@Test
	void neuLore() {
		NeuItem hype = NeuItem.parse("{\"lore\":[\"§7Damage: §c+270\",\"\",\"§6Ability: Wither Impact\",\"§6§l§kU§r §6§lLEGENDARY SWORD\"],"
				+ "\"recipe\":{\"B2\":\"NECRON_BLADE:1\"}}");
		assertEquals(4, hype.lore().size());
		assertEquals("§7Damage: §c+270", hype.lore().get(0));
		assertEquals("", hype.lore().get(1));
		// Only text lines are kept, and very long descriptions are cut at 60 lines
		StringBuilder big = new StringBuilder("{\"lore\":[1,{},");
		for (int i = 0; i < 80; i++) {
			big.append(i == 0 ? "" : ",").append("\"line\"");
		}
		assertEquals(60, NeuItem.parse(big.append("]}").toString()).lore().size());
	}

	@Test
	void legacyColourCodes() {
		var runs = LegacyText.parse("§7Damage: §c+270 §l§nbig§r plain");
		assertEquals(4, runs.size());
		assertEquals(new LegacyText.Run("Damage: ", 0xAAAAAA, false, false, false, false, false), runs.get(0));
		assertEquals(new LegacyText.Run("+270 ", 0xFF5555, false, false, false, false, false), runs.get(1));
		assertEquals(new LegacyText.Run("big", 0xFF5555, true, false, true, false, false), runs.get(2));
		assertEquals(new LegacyText.Run(" plain", -1, false, false, false, false, false), runs.get(3));
		// A colour code ends bold (Minecraft 1.8 rules, which Hypixel's text follows)
		var reset = LegacyText.parse("§6§lLEGENDARY§6 SWORD");
		assertTrue(reset.get(0).bold());
		assertFalse(reset.get(1).bold());
		// Unknown codes are dropped, a lone § at the end is kept, upper case works
		assertEquals("ab§", String.join("", LegacyText.parse("a§zb§").stream().map(LegacyText.Run::text).toList()));
		assertEquals(0x55FF55, LegacyText.parse("§Agreen").get(0).color());
		assertTrue(LegacyText.parse("").isEmpty());
		assertTrue(LegacyText.parse(null).isEmpty());
	}

	@Test
	void ingredientParsing() {
		assertEquals(new Recipe.Ingredient("DIAMOND", 32), Recipe.Ingredient.parse("DIAMOND:32"));
		assertEquals(new Recipe.Ingredient("SKYBLOCK_COIN", 1000), Recipe.Ingredient.parse("SKYBLOCK_COIN:1000.0"));
		assertEquals(new Recipe.Ingredient("NECRON_BLADE", 1), Recipe.Ingredient.parse("NECRON_BLADE"));
		assertNull(Recipe.Ingredient.parse(""));
		assertNull(Recipe.Ingredient.parse(null));
	}

	@Test
	void namesWithSymbolsInFront() {
		ItemDb db = new ItemDb(java.util.List.of(
				new SkyItem("SNAKE_RUNE", "Snake Rune I", "RARE", "", "SKULL_ITEM", 3, null, -1, false, Double.NaN, null),
				new SkyItem("FOUL_FLESH", "Foul Flesh", "RARE", "", "COAL", 0, null, -1, false, Double.NaN, null)));
		assertEquals("SNAKE_RUNE", db.byName("◆ Snake Rune I").id);
		assertEquals("FOUL_FLESH", db.byName("foul flesh").id);
		assertNull(db.byName("◆"));
		assertNull(db.byName("Nothing"));
	}

	@Test
	void craftCost() {
		java.util.Map<String, Double> prices = java.util.Map.of("ENCHANTED_DIAMOND", 1300.0, "INK_SACK-4", 2.0);
		java.util.function.ToDoubleFunction<String> buy = id -> prices.getOrDefault(id, Double.NaN);
		Recipe.Ingredient[] grid = new Recipe.Ingredient[9];
		grid[1] = new Recipe.Ingredient("INK_SACK-4", 32);
		grid[4] = new Recipe.Ingredient("ENCHANTED_DIAMOND", 2);
		grid[7] = new Recipe.Ingredient("STICK", 1); // no price
		CraftCost.Result r = CraftCost.of(new Recipe("crafting", grid, java.util.List.of(), 1, 0), buy);
		assertEquals(64 + 2600, r.cost(), 0.001);
		assertEquals(1, r.unpriced());
		// NPC shop: coins count as themselves
		CraftCost.Result shop = CraftCost.of(new Recipe("npc_shop", null,
				java.util.List.of(new Recipe.Ingredient("SKYBLOCK_COIN", 5000), new Recipe.Ingredient("ENCHANTED_DIAMOND", 1)), 1, 0), buy);
		assertEquals(6300, shop.cost(), 0.001);
		assertFalse(CraftCost.applies(new Recipe("drops", null, java.util.List.of(), 1, 0)));
		assertTrue(CraftCost.applies(new Recipe("forge", null, java.util.List.of(), 1, 3600)));
	}
}
