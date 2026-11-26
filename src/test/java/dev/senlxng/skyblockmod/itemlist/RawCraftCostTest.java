package dev.senlxng.skyblockmod.itemlist;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Recipes copied from the NEU repo files (2026-11), prices made up. */
class RawCraftCostTest {
	private static final Map<String, String> JSON = new HashMap<>();

	static {
		JSON.put("MITHRIL_PLATE", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"GOLDEN_PLATE:1\",\"REFINED_TITANIUM:1\","
				+ "\"REFINED_MITHRIL:5\",\"ENCHANTED_IRON_BLOCK:1\"],\"count\":1,\"duration\":64800}]}");
		JSON.put("GOLDEN_PLATE", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"ENCHANTED_GOLD_BLOCK:2\",\"REFINED_DIAMOND:1\","
				+ "\"GLACITE_JEWEL:5\"],\"count\":1,\"duration\":21600}]}");
		JSON.put("REFINED_MITHRIL", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"ENCHANTED_MITHRIL:160\"],\"count\":1}]}");
		JSON.put("REFINED_TITANIUM", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"ENCHANTED_TITANIUM:16\"],\"count\":1}]}");
		JSON.put("REFINED_DIAMOND", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"ENCHANTED_DIAMOND_BLOCK:2\"],\"count\":1}]}");
		JSON.put("ENCHANTED_GOLD_BLOCK", grid("ENCHANTED_GOLD:32", 1));
		// Two ways, like the real file: 160 ingots -> 1, or 160 gold blocks -> 9
		JSON.put("ENCHANTED_GOLD", "{\"recipes\":[" + gridBody("GOLD_INGOT:32", 1) + "," + gridBody("GOLD_BLOCK:32", 9) + "]}");
		// Vanilla loops: a gold block <-> 9 gold ingots
		JSON.put("GOLD_INGOT", "{\"recipe\":{\"A1\":\"GOLD_BLOCK:1\",\"count\":9}}");
		JSON.put("GOLD_BLOCK", "{\"recipe\":{\"A1\":\"GOLD_INGOT:1\",\"A2\":\"GOLD_INGOT:1\",\"A3\":\"GOLD_INGOT:1\","
				+ "\"B1\":\"GOLD_INGOT:1\",\"B2\":\"GOLD_INGOT:1\",\"B3\":\"GOLD_INGOT:1\",\"C1\":\"GOLD_INGOT:1\","
				+ "\"C2\":\"GOLD_INGOT:1\",\"C3\":\"GOLD_INGOT:1\"}}");
		JSON.put("ENCHANTED_DIAMOND_BLOCK", grid("ENCHANTED_DIAMOND:32", 1));
		JSON.put("ENCHANTED_DIAMOND", grid("DIAMOND:32", 1));
		JSON.put("DIAMOND", "{\"recipe\":{\"A1\":\"DIAMOND_BLOCK:1\",\"count\":9}}");
		JSON.put("ENCHANTED_MITHRIL", grid("MITHRIL_ORE:32", 1));
		JSON.put("ENCHANTED_TITANIUM", grid("TITANIUM_ORE:32", 1));
		JSON.put("ENCHANTED_IRON_BLOCK", grid("ENCHANTED_IRON:32", 1));
		JSON.put("ENCHANTED_IRON", grid("IRON_INGOT:32", 1));
		JSON.put("MITHRIL_ORE", "{}");
		JSON.put("TITANIUM_ORE", "{}");
		JSON.put("GLACITE_JEWEL", "{}");
		JSON.put("DIAMOND_BLOCK", "{}");
	}

	/** A "+" of 5 slots, 32 each = 160, the way enchanted items are made. */
	private static String grid(String ing, int count) {
		return "{\"recipe\":" + gridBody(ing, count).replace("\"type\":\"crafting\",", "") + "}";
	}

	private static String gridBody(String ing, int count) {
		return "{\"type\":\"crafting\",\"A2\":\"" + ing + "\",\"B1\":\"" + ing + "\",\"B2\":\"" + ing + "\",\"B3\":\"" + ing
				+ "\",\"C2\":\"" + ing + "\",\"count\":" + count + "}";
	}

	private static final RawCraftCost.Recipes RECIPES = id -> {
		String j = JSON.get(id);
		return j == null ? List.of() : NeuItem.parse(j).recipes();
	};

	private static final Map<String, Double> PRICES = Map.ofEntries(
			Map.entry("MITHRIL_ORE", 10.0), Map.entry("ENCHANTED_MITHRIL", 1_700.0), Map.entry("REFINED_MITHRIL", 300_000.0),
			Map.entry("TITANIUM_ORE", 400.0), Map.entry("ENCHANTED_TITANIUM", 80_000.0), Map.entry("REFINED_TITANIUM", 1_500_000.0),
			Map.entry("GOLD_INGOT", 5.0), Map.entry("ENCHANTED_GOLD", 800.0), Map.entry("ENCHANTED_GOLD_BLOCK", 130_000.0),
			Map.entry("DIAMOND", 8.0), Map.entry("ENCHANTED_DIAMOND", 1_300.0), Map.entry("ENCHANTED_DIAMOND_BLOCK", 210_000.0),
			Map.entry("REFINED_DIAMOND", 500_000.0), Map.entry("GLACITE_JEWEL", 20_000.0), Map.entry("GOLDEN_PLATE", 900_000.0),
			Map.entry("IRON_INGOT", 3.0), Map.entry("ENCHANTED_IRON", 500.0), Map.entry("ENCHANTED_IRON_BLOCK", 80_000.0),
			Map.entry("MITHRIL_PLATE", 9_000_000.0));
	private static final ToDoubleFunction<String> BUY = id -> PRICES.getOrDefault(id, Double.NaN);

	private static double count(RawCraftCost.Result r, String id) {
		return r.parts().stream().filter(p -> p.id().equals(id)).mapToDouble(RawCraftCost.Part::count).sum();
	}

	@Test
	void mithrilPlateIsBrokenDownToRawMaterials() {
		RawCraftCost.Result r = RawCraftCost.of("MITHRIL_PLATE", RECIPES, BUY, false);
		assertNotNull(r);
		assertFalse(r.loading());
		assertEquals(0, r.unpriced());
		// Golden Plate: 2 ench gold blocks = 2*160*160 gold ingots, 1 refined diamond = 2*160*160 diamonds, 5 jewels
		assertEquals(51_200, count(r, "GOLD_INGOT"), 1e-6);
		assertEquals(51_200, count(r, "DIAMOND"), 1e-6);
		assertEquals(5, count(r, "GLACITE_JEWEL"), 1e-6);
		// 5 Refined Mithril = 5*160*160 ore, Refined Titanium = 16*160 ore, ench iron block = 160*160 ingots
		assertEquals(128_000, count(r, "MITHRIL_ORE"), 1e-6);
		assertEquals(2_560, count(r, "TITANIUM_ORE"), 1e-6);
		assertEquals(25_600, count(r, "IRON_INGOT"), 1e-6);
		// No plate or refined item is bought
		assertEquals(0, count(r, "GOLDEN_PLATE"));
		assertEquals(0, count(r, "REFINED_MITHRIL"));
		double expected = 51_200 * 5.0 + 51_200 * 8.0 + 5 * 20_000.0 + 128_000 * 10.0 + 2_560 * 400.0 + 25_600 * 3.0;
		assertEquals(expected, r.cost(), 1e-3);
		// Most expensive part first
		assertEquals("MITHRIL_ORE", r.parts().get(0).id());
	}

	@Test
	void onlyWhenCheaperBuysPartsThatCostLess() {
		// 16 Enchanted Titanium bought = 1.28M, made from 2,560 ore = 1.024M -> broken down, because it's cheaper
		RawCraftCost.Result r = RawCraftCost.of("REFINED_TITANIUM", RECIPES, BUY, true);
		assertNotNull(r);
		assertEquals(2_560, count(r, "TITANIUM_ORE"), 1e-6);
		assertEquals(1_024_000, r.cost(), 1e-6);
		// Enchanted Gold bought (800) costs the same as 160 ingots (800): buying wins a tie
		RawCraftCost.Result gold = RawCraftCost.of("ENCHANTED_GOLD_BLOCK", RECIPES, BUY, true);
		assertEquals(160, count(gold, "ENCHANTED_GOLD"), 1e-6);
		assertEquals(0, count(gold, "GOLD_INGOT"));
	}

	@Test
	void loopsAreCutAndCheapestRecipeWins() {
		// Gold ingot <-> gold block loops; the ingot recipe of Enchanted Gold is priced, the block one isn't
		RawCraftCost.Result r = RawCraftCost.of("ENCHANTED_GOLD", RECIPES, BUY, false);
		assertNotNull(r);
		assertEquals(0, r.unpriced());
		assertEquals(160, count(r, "GOLD_INGOT"), 1e-6);
		assertEquals(800, r.cost(), 1e-6);
		// A gold ingot has a price, so it's never "made" from 1/9 of a gold block
		assertNull(RawCraftCost.of("GOLD_INGOT", RECIPES, BUY, false));
	}

	@Test
	void uncraftingOnlyForItemsWithoutAPrice() {
		// The smoke test found this: diamonds were "made" from 1/9 of a Block of Diamond with an odd AH price
		ToDoubleFunction<String> odd = id -> id.equals("DIAMOND_BLOCK") ? 1_440.0 : BUY.applyAsDouble(id);
		RawCraftCost.Result r = RawCraftCost.of("ENCHANTED_DIAMOND", RECIPES, odd, false);
		assertEquals(160, count(r, "DIAMOND"), 1e-6);
		assertEquals(0, count(r, "DIAMOND_BLOCK"));
		assertEquals(1_280, r.cost(), 1e-6);
		// Planks have no price: 1 log makes 4, so a plank is a quarter of a log
		Map<String, String> json = Map.of("WOOD_THING", grid("OAK_PLANKS:2", 1), "OAK_PLANKS", "{\"recipe\":{\"A1\":\"LOG:1\",\"count\":4}}");
		RawCraftCost.Result planks = RawCraftCost.of("WOOD_THING", id -> json.containsKey(id) ? NeuItem.parse(json.get(id)).recipes() : List.of(),
				id -> id.equals("LOG") ? 4.0 : Double.NaN, false);
		assertEquals(2.5, count(planks, "LOG"), 1e-6); // 10 planks
		assertEquals(10, planks.cost(), 1e-6);
		assertEquals(0, planks.unpriced());
	}

	@Test
	void noRecipeLoadingAndMissingPrices() {
		assertNull(RawCraftCost.of("GLACITE_JEWEL", RECIPES, BUY, false));
		assertNull(RawCraftCost.of("SOMETHING_ELSE", RECIPES, BUY, false));
		// Still loading: the top item, or a part deeper down
		RawCraftCost.Result top = RawCraftCost.of("MITHRIL_PLATE", id -> null, BUY, false);
		assertTrue(top.loading());
		RawCraftCost.Result deep = RawCraftCost.of("REFINED_MITHRIL", id -> id.equals("ENCHANTED_MITHRIL") ? null : RECIPES.of(id), BUY, false);
		assertTrue(deep.loading());
		assertEquals(160, count(deep, "ENCHANTED_MITHRIL"), 1e-6); // bought meanwhile
		// No price for the ore: the part is listed with NaN and counted as unpriced
		RawCraftCost.Result noOre = RawCraftCost.of("ENCHANTED_MITHRIL", RECIPES, id -> id.equals("MITHRIL_ORE") ? Double.NaN : BUY.applyAsDouble(id), false);
		assertEquals(1, noOre.unpriced());
		assertTrue(Double.isNaN(noOre.parts().get(0).cost()));
	}

	@Test
	void coinsCountAsThemselves() {
		Map<String, String> json = Map.of("THING", "{\"recipes\":[{\"type\":\"forge\",\"inputs\":[\"SKYBLOCK_COIN:5000\",\"GLACITE_JEWEL:2\"]}]}");
		RawCraftCost.Result r = RawCraftCost.of("THING", id -> json.containsKey(id) ? NeuItem.parse(json.get(id)).recipes() : List.of(), BUY, false);
		assertEquals(45_000, r.cost(), 1e-6);
	}
}
