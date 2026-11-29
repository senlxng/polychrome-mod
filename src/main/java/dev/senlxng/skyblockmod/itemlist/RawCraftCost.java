package dev.senlxng.skyblockmod.itemlist;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * Raw craft cost, pure Java: what an item costs when every part that is itself crafted or
 * forged (plates, refined ores, enchanted items) is counted from what <i>it</i> is made of, all
 * the way down. So a Mithril Plate = the Golden Plate's ingredients + the Refined Mithril's +
 * the Refined Titanium's + an Enchanted Iron Block's, each broken down again.
 *
 * <p>Recipes come in through {@link Recipes} (null = that item's recipes are still loading),
 * prices through a function (NaN = no price). Only crafting and forge recipes are broken down;
 * an item with several recipes uses its cheapest one. "Un-crafting" recipes that make more items than
 * they use (a diamond block -> 9 diamonds, a log -> 4 planks) only count for items with no price of
 * their own: a diamond is never "made" from a block, planks are. Loops (gold ingot from a gold block, a gold
 * block from gold ingots) are cut: a recipe that needs an item we're already breaking down is skipped.
 */
public final class RawCraftCost {
	/** An item's recipes, or null while they're still loading. */
	@FunctionalInterface
	public interface Recipes {
		List<Recipe> of(String id);
	}

	/** One raw material: how many of it, and what they cost together (NaN = no price). */
	public record Part(String id, double count, double cost) {
	}

	/**
	 * The result: total cost of the priced parts, how many kinds of part have no price, whether
	 * some recipes were still loading (the number may still change), and the parts, most expensive first.
	 */
	public record Result(double cost, int unpriced, boolean loading, List<Part> parts) {
	}

	static final String COINS = "SKYBLOCK_COIN";
	private static final int MAX_DEPTH = 12;
	private static final int MAX_ITEMS = 400;

	private RawCraftCost() {
	}

	/** True for recipe kinds we break down: crafting and the Forge. */
	public static boolean expands(Recipe r) {
		return r.isCrafting() || "forge".equals(r.type());
	}

	/** Makes more items than it uses (a block -> 9 ingots): going up, not down to raw materials. */
	public static boolean uncrafts(Recipe r) {
		int in = 0;
		if (r.isCrafting()) {
			for (Recipe.Ingredient ing : r.grid()) {
				in += ing == null ? 0 : ing.count();
			}
		} else {
			for (Recipe.Ingredient ing : r.inputs()) {
				in += ing.count();
			}
		}
		return r.outputCount() > in;
	}

	/**
	 * The raw craft cost of one {@code id}. The item itself is always made from its recipe;
	 * its parts are broken down too, unless {@code onlyWhenCheaper} and buying a part is cheaper.
	 * Null when the item has no crafting or forge recipe.
	 */
	public static Result of(String id, Recipes recipes, ToDoubleFunction<String> buy, boolean onlyWhenCheaper) {
		Calc c = new Calc(recipes, buy, onlyWhenCheaper);
		List<Recipe> rs = c.lookup(id);
		Node best = null;
		if (rs != null) {
			c.onStack.add(id);
			boolean priced = !Double.isNaN(c.price(id));
			for (Recipe r : rs) {
				if (expands(r) && !(priced && uncrafts(r))) {
					best = better(best, c.recipe(r, 1));
				}
			}
		}
		if (best == null) {
			return c.loading ? new Result(Double.NaN, 0, true, List.of()) : null;
		}
		List<Part> parts = new ArrayList<>(best.leaves.size());
		double cost = 0;
		int unpriced = 0;
		for (Map.Entry<String, Double> e : best.leaves.entrySet()) {
			double each = c.price(e.getKey());
			double total = each * e.getValue();
			parts.add(new Part(e.getKey(), e.getValue(), total));
			if (Double.isNaN(total)) {
				unpriced++;
			} else {
				cost += total;
			}
		}
		parts.sort((a, b) -> {
			boolean an = Double.isNaN(a.cost());
			boolean bn = Double.isNaN(b.cost());
			if (an != bn) {
				return an ? 1 : -1;
			}
			return an ? Double.compare(b.count(), a.count()) : Double.compare(b.cost(), a.cost());
		});
		return new Result(cost, unpriced, c.loading, List.copyOf(parts));
	}

	/** One item (or one recipe) broken down: cost of the priced parts, unpriced count, raw parts per 1. */
	private record Node(double cost, int unpriced, Map<String, Double> leaves) {
	}

	/** Fewer unpriced parts wins, then the lower cost. */
	private static Node better(Node a, Node b) {
		if (b == null) {
			return a;
		}
		if (a == null) {
			return b;
		}
		if (a.unpriced != b.unpriced) {
			return a.unpriced < b.unpriced ? a : b;
		}
		return b.cost < a.cost ? b : a;
	}

	private static final class Calc {
		final Recipes recipes;
		final ToDoubleFunction<String> buy;
		final boolean onlyWhenCheaper;
		final Map<String, Node> memo = new HashMap<>();
		final Map<String, Double> prices = new HashMap<>();
		final Set<String> onStack = new HashSet<>();
		boolean loading;
		int visited;

		Calc(Recipes recipes, ToDoubleFunction<String> buy, boolean onlyWhenCheaper) {
			this.recipes = recipes;
			this.buy = buy;
			this.onlyWhenCheaper = onlyWhenCheaper;
		}

		List<Recipe> lookup(String id) {
			List<Recipe> r = recipes.of(id);
			if (r == null) {
				loading = true;
			}
			return r;
		}

		double price(String id) {
			if (id.equals(COINS)) {
				return 1;
			}
			Double p = prices.get(id);
			if (p == null) {
				p = buy.applyAsDouble(id);
				prices.put(id, p);
			}
			return p;
		}

		Node item(String id, int depth) {
			Node known = memo.get(id);
			if (known != null) {
				return known;
			}
			double p = price(id);
			Node leaf = Double.isNaN(p) ? new Node(0, 1, Map.of(id, 1.0)) : new Node(p, 0, Map.of(id, 1.0));
			Node best = null;
			if (depth < MAX_DEPTH && visited < MAX_ITEMS && !id.equals(COINS)) {
				visited++;
				List<Recipe> rs = lookup(id);
				if (rs != null && !rs.isEmpty()) {
					onStack.add(id);
					for (Recipe r : rs) {
						if (expands(r) && !(leaf.unpriced == 0 && uncrafts(r))) {
							best = better(best, recipe(r, depth + 1));
						}
					}
					onStack.remove(id);
				}
			}
			Node chosen = choose(leaf, best);
			memo.put(id, chosen);
			return chosen;
		}

		/** Break it down (raw) unless that leaves parts without a price that buying it wouldn't. */
		private Node choose(Node leaf, Node made) {
			if (made == null) {
				return leaf;
			}
			if (made.unpriced == 0) {
				return onlyWhenCheaper && leaf.unpriced == 0 && leaf.cost <= made.cost ? leaf : made;
			}
			return leaf.unpriced == 0 ? leaf : made;
		}

		/** One recipe's parts, per item it makes; null if it needs an item we're already breaking down. */
		Node recipe(Recipe r, int depth) {
			Map<String, Integer> counts = new LinkedHashMap<>();
			if (r.isCrafting()) {
				for (Recipe.Ingredient ing : r.grid()) {
					if (ing != null) {
						counts.merge(ing.id(), ing.count(), Integer::sum);
					}
				}
			} else {
				for (Recipe.Ingredient ing : r.inputs()) {
					counts.merge(ing.id(), ing.count(), Integer::sum);
				}
			}
			if (counts.isEmpty()) {
				return null;
			}
			for (String id : counts.keySet()) {
				if (onStack.contains(id)) {
					return null; // a loop
				}
			}
			double per = 1.0 / Math.max(1, r.outputCount());
			double cost = 0;
			int unpriced = 0;
			Map<String, Double> leaves = new HashMap<>();
			for (Map.Entry<String, Integer> e : counts.entrySet()) {
				Node n = item(e.getKey(), depth);
				double k = e.getValue() * per;
				cost += n.cost * k;
				unpriced += n.unpriced;
				for (Map.Entry<String, Double> l : n.leaves.entrySet()) {
					leaves.merge(l.getKey(), l.getValue() * k, Double::sum);
				}
			}
			return new Node(cost, unpriced, leaves);
		}
	}
}
