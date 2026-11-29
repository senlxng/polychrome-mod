package dev.senlxng.skyblockmod.forge;

import dev.senlxng.skyblockmod.itemlist.RawCraftCost;
import dev.senlxng.skyblockmod.itemlist.Recipe;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * The crafting tree of an item, pure Java: what it's made of, and what those parts are made of,
 * as indented lines ("2× Golden Plate", then under it "4× Enchanted Gold Block"...). Follows the
 * same rules as {@link RawCraftCost}: crafting and Forge recipes are opened, a block -> 9 ingots
 * "un-craft" only for items without a price, and loops are cut.
 */
public final class RecipeTree {
	/** One line: how deep, which item, how many (for one of the top item). */
	public record Line(int depth, String id, double count, boolean forge) {
	}

	public static final int MAX_DEPTH = 6;
	public static final int MAX_LINES = 80;

	private RecipeTree() {
	}

	/** The recipe used to make {@code id} (Forge first, then crafting), or null for a raw material. */
	public static Recipe recipeFor(String id, RawCraftCost.Recipes recipes, ToDoubleFunction<String> buy) {
		List<Recipe> rs = recipes.of(id);
		if (rs == null) {
			return null;
		}
		boolean priced = !Double.isNaN(buy.applyAsDouble(id));
		Recipe crafting = null;
		for (Recipe r : rs) {
			if (!RawCraftCost.expands(r) || priced && RawCraftCost.uncrafts(r)) {
				continue;
			}
			if ("forge".equals(r.type())) {
				return r;
			}
			if (crafting == null) {
				crafting = r;
			}
		}
		return crafting;
	}

	/** The ingredients of a recipe added up by id, per item it makes. */
	public static Map<String, Double> parts(Recipe r) {
		Map<String, Double> out = new LinkedHashMap<>();
		double per = 1.0 / Math.max(1, r.outputCount());
		if (r.isCrafting()) {
			for (Recipe.Ingredient ing : r.grid()) {
				if (ing != null) {
					out.merge(ing.id(), ing.count() * per, Double::sum);
				}
			}
		} else {
			for (Recipe.Ingredient ing : r.inputs()) {
				out.merge(ing.id(), ing.count() * per, Double::sum);
			}
		}
		return out;
	}

	/** The tree under {@code id} (not including it). */
	public static List<Line> of(String id, RawCraftCost.Recipes recipes, ToDoubleFunction<String> buy) {
		List<Line> out = new ArrayList<>();
		Set<String> path = new HashSet<>();
		path.add(id);
		walk(id, 1, 0, recipes, buy, path, out);
		return out;
	}

	private static void walk(String id, double times, int depth, RawCraftCost.Recipes recipes, ToDoubleFunction<String> buy,
			Set<String> path, List<Line> out) {
		if (depth >= MAX_DEPTH || out.size() >= MAX_LINES) {
			return;
		}
		Recipe r = recipeFor(id, recipes, buy);
		if (r == null) {
			return;
		}
		for (Map.Entry<String, Double> e : parts(r).entrySet()) {
			if (out.size() >= MAX_LINES) {
				return;
			}
			String part = e.getKey();
			double n = e.getValue() * times;
			Recipe sub = path.contains(part) ? null : recipeFor(part, recipes, buy);
			out.add(new Line(depth, part, n, sub != null && "forge".equals(sub.type())));
			if (sub != null) {
				path.add(part);
				walk(part, n, depth + 1, recipes, buy, path, out);
				path.remove(part);
			}
		}
	}
}
