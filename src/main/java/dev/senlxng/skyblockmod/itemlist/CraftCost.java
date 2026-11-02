package dev.senlxng.skyblockmod.itemlist;

import java.util.function.ToDoubleFunction;

/**
 * What a recipe's ingredients cost to buy right now. Pure Java: prices come in as a function
 * (NaN = no price known). Coins in NPC-shop recipes count as themselves.
 */
public final class CraftCost {
	/** Total cost of the priced ingredients, and how many ingredient kinds had no price. */
	public record Result(double cost, int unpriced) {
	}

	private CraftCost() {
	}

	/** True for recipe kinds whose inputs are a cost (not mob drops or pet upgrades). */
	public static boolean applies(Recipe r) {
		return switch (r.type()) {
			case "crafting", "forge", "npc_shop", "trade", "" -> true;
			default -> false;
		};
	}

	public static Result of(Recipe r, ToDoubleFunction<String> buyPrice) {
		double cost = 0;
		int unpriced = 0;
		if (r.isCrafting()) {
			for (Recipe.Ingredient ing : r.grid()) {
				if (ing != null) {
					double add = price(ing, buyPrice);
					if (Double.isNaN(add)) {
						unpriced++;
					} else {
						cost += add;
					}
				}
			}
		} else {
			for (Recipe.Ingredient ing : r.inputs()) {
				double add = price(ing, buyPrice);
				if (Double.isNaN(add)) {
					unpriced++;
				} else {
					cost += add;
				}
			}
		}
		return new Result(cost, unpriced);
	}

	private static double price(Recipe.Ingredient ing, ToDoubleFunction<String> buyPrice) {
		if (ing.id().equals("SKYBLOCK_COIN")) {
			return ing.count();
		}
		double each = buyPrice.applyAsDouble(ing.id());
		return Double.isNaN(each) ? Double.NaN : each * ing.count();
	}
}
