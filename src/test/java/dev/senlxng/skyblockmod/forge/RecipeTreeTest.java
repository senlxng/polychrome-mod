package dev.senlxng.skyblockmod.forge;

import dev.senlxng.skyblockmod.itemlist.NeuItem;
import dev.senlxng.skyblockmod.itemlist.RawCraftCost;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeTreeTest {
	private static final Map<String, String> JSON = Map.of(
			"MITHRIL_PLATE", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"GOLDEN_PLATE:1\",\"REFINED_MITHRIL:5\"],\"duration\":64800}]}",
			"GOLDEN_PLATE", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"ENCHANTED_GOLD_BLOCK:2\",\"GLACITE_JEWEL:5\"],\"duration\":21600}]}",
			"REFINED_MITHRIL", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"ENCHANTED_MITHRIL:160\"],\"duration\":21600}]}",
			"ENCHANTED_GOLD_BLOCK", "{\"recipe\":{\"A2\":\"ENCHANTED_GOLD:32\",\"B1\":\"ENCHANTED_GOLD:32\",\"B2\":\"ENCHANTED_GOLD:32\","
					+ "\"B3\":\"ENCHANTED_GOLD:32\",\"C2\":\"ENCHANTED_GOLD:32\"}}",
			"GOLD_INGOT", "{\"recipe\":{\"A1\":\"GOLD_BLOCK:1\",\"count\":9}}");
	private static final RawCraftCost.Recipes RECIPES = id -> JSON.containsKey(id) ? NeuItem.parse(JSON.get(id)).recipes() : List.of();
	private static final ToDoubleFunction<String> BUY = id -> id.equals("GOLD_INGOT") ? 5 : 100;

	@Test
	void treeOfAPlate() {
		List<RecipeTree.Line> t = RecipeTree.of("MITHRIL_PLATE", RECIPES, BUY);
		assertEquals("GOLDEN_PLATE", t.get(0).id());
		assertEquals(0, t.get(0).depth());
		assertTrue(t.get(0).forge());
		assertEquals("ENCHANTED_GOLD_BLOCK", t.get(1).id());
		assertEquals(1, t.get(1).depth());
		assertEquals(2, t.get(1).count(), 1e-9);
		assertEquals("ENCHANTED_GOLD", t.get(2).id()); // crafting, one more level down
		assertEquals(320, t.get(2).count(), 1e-9);
		assertEquals("REFINED_MITHRIL", t.get(4).id());
		assertEquals(800, t.get(5).count(), 1e-9); // 5 refined x 160 enchanted mithril
		// Recipe used: Forge first; a priced ingot is never "made" from a block
		assertEquals("forge", RecipeTree.recipeFor("MITHRIL_PLATE", RECIPES, BUY).type());
		assertNull(RecipeTree.recipeFor("GOLD_INGOT", RECIPES, BUY));
		assertTrue(RecipeTree.of("GLACITE_JEWEL", RECIPES, BUY).isEmpty());
	}

	@Test
	void bookmarksAndCanMake() {
		ForgeFlips.Row plate = new ForgeFlips.Row("MITHRIL_PLATE", "Mithril Plate", ForgeFlips.Category.MATERIALS, 8e6, 9e6, 9.5e6,
				64800, 0, false, 3);
		ForgeFlips.Row drill = new ForgeFlips.Row("DIVAN_DRILL", "Divan's Drill", ForgeFlips.Category.TOOLS, 60e6, 70e6, 64e6,
				30, 0, false, 7);
		ForgeFlips.Row unknown = new ForgeFlips.Row("HELIX", "Helix", ForgeFlips.Category.OTHER, Double.NaN, Double.NaN, 1e6, 30, 2);
		List<ForgeFlips.Row> rows = List.of(plate, drill, unknown);
		assertEquals(List.of(drill), ForgeFlips.view(rows, ForgeFlips.Category.BOOKMARKS, ForgeFlips.Sort.PROFIT, 0,
				Set.of("DIVAN_DRILL"), false, -1));
		// Can make with HOTM 5: the plate (HotM 3) yes, the drill (HotM 7) no, no-price rows no
		assertEquals(List.of(plate), ForgeFlips.view(rows, ForgeFlips.Category.ALL, ForgeFlips.Sort.PROFIT, 0, Set.of(), true, 5));
		// Tier unknown: only the price is checked
		assertEquals(List.of(drill, plate), ForgeFlips.view(rows, ForgeFlips.Category.ALL, ForgeFlips.Sort.PROFIT, 0, Set.of(), true, -1));
		assertEquals(5, ForgeFlips.hotmNeeded("Requires: Mithril X & HotM 5"));
		assertEquals(0, ForgeFlips.hotmNeeded(""));
	}
}
