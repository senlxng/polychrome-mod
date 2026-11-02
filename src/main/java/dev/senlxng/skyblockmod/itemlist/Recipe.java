package dev.senlxng.skyblockmod.itemlist;

import java.util.List;

/**
 * How to get an item, from the NEU repo. Crafting recipes fill {@link #grid} (9 slots, row
 * by row, null = empty); other kinds (forge, NPC shop) list {@link #inputs}.
 */
public record Recipe(String type, Ingredient[] grid, List<Ingredient> inputs, int outputCount, long durationSeconds) {
	/** "ENCHANTED_DIAMOND:32" -> id + count. */
	public record Ingredient(String id, int count) {
		public static Ingredient parse(String s) {
			if (s == null || s.isBlank()) {
				return null;
			}
			int colon = s.lastIndexOf(':');
			String id = colon > 0 ? s.substring(0, colon) : s;
			int count = 1;
			if (colon > 0) {
				try {
					count = (int) Math.round(Double.parseDouble(s.substring(colon + 1)));
				} catch (NumberFormatException e) {
					count = 1;
				}
			}
			return id.isBlank() ? null : new Ingredient(id.trim(), Math.max(1, count));
		}
	}

	public boolean isCrafting() {
		return grid != null;
	}

	/** Human name for the recipe kind. */
	public String label() {
		return switch (type) {
			case "crafting" -> "Crafting";
			case "forge" -> "Forge";
			case "npc_shop" -> "NPC shop";
			case "trade" -> "Trade";
			case "drops" -> "Mob drop";
			case "katgrade" -> "Kat upgrade";
			default -> type.isEmpty() ? "Recipe" : Character.toUpperCase(type.charAt(0)) + type.substring(1);
		};
	}
}
