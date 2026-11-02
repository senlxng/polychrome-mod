package dev.senlxng.skyblockmod.itemlist;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

/**
 * The parts of an NEU repo item file we use: recipes, the "Requires: ..." text, wiki links
 * and the item's description (lore, "§"-coded like in game). Pure Java (Gson).
 */
public record NeuItem(List<Recipe> recipes, String craftText, List<String> wikiUrls, List<String> lore) {
	private static final String[] GRID_KEYS = {"A1", "A2", "A3", "B1", "B2", "B3", "C1", "C2", "C3"};

	public static NeuItem parse(String json) {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		List<Recipe> recipes = new ArrayList<>();
		if (o.has("recipe") && o.get("recipe").isJsonObject()) {
			Recipe r = grid("crafting", o.getAsJsonObject("recipe"));
			if (r != null) {
				recipes.add(r);
			}
		}
		if (o.has("recipes") && o.get("recipes").isJsonArray()) {
			for (JsonElement e : o.getAsJsonArray("recipes")) {
				if (e.isJsonObject()) {
					Recipe r = recipe(e.getAsJsonObject());
					if (r != null) {
						recipes.add(r);
					}
				}
			}
		}
		// Crafting first: it is the one most people look for
		recipes.sort((a, b) -> Boolean.compare(b.isCrafting(), a.isCrafting()));
		List<String> wiki = new ArrayList<>();
		if (o.has("info") && o.get("info").isJsonArray()) {
			for (JsonElement e : o.getAsJsonArray("info")) {
				if (e.isJsonPrimitive() && e.getAsString().startsWith("http")) {
					wiki.add(e.getAsString());
				}
			}
		}
		List<String> lore = new ArrayList<>();
		if (o.has("lore") && o.get("lore").isJsonArray()) {
			for (JsonElement e : o.getAsJsonArray("lore")) {
				if (e.isJsonPrimitive() && lore.size() < 60) {
					lore.add(e.getAsString());
				}
			}
		}
		return new NeuItem(recipes, string(o, "crafttext"), wiki, List.copyOf(lore));
	}

	private static Recipe recipe(JsonObject r) {
		String type = string(r, "type");
		if (type.isEmpty() || type.equals("crafting")) {
			return grid("crafting", r);
		}
		List<Recipe.Ingredient> inputs = new ArrayList<>();
		addAll(inputs, r, "inputs");
		addAll(inputs, r, "cost");
		addAll(inputs, r, "drops");
		if (inputs.isEmpty() && !type.equals("drops")) {
			return null;
		}
		int count = r.has("count") && r.get("count").isJsonPrimitive() ? r.get("count").getAsInt() : 1;
		long duration = r.has("duration") && r.get("duration").isJsonPrimitive() ? r.get("duration").getAsLong() : 0;
		return new Recipe(type, null, inputs, count, duration);
	}

	private static Recipe grid(String type, JsonObject r) {
		Recipe.Ingredient[] grid = new Recipe.Ingredient[9];
		boolean any = false;
		for (int i = 0; i < 9; i++) {
			JsonElement e = r.get(GRID_KEYS[i]);
			grid[i] = e != null && e.isJsonPrimitive() ? Recipe.Ingredient.parse(e.getAsString()) : null;
			any |= grid[i] != null;
		}
		if (!any) {
			return null;
		}
		int count = r.has("count") && r.get("count").isJsonPrimitive() ? r.get("count").getAsInt() : 1;
		return new Recipe(type, grid, List.of(), Math.max(1, count), 0);
	}

	private static void addAll(List<Recipe.Ingredient> out, JsonObject r, String key) {
		if (!r.has(key) || !r.get(key).isJsonArray()) {
			return;
		}
		JsonArray a = r.getAsJsonArray(key);
		for (JsonElement e : a) {
			Recipe.Ingredient ing = null;
			if (e.isJsonPrimitive()) {
				ing = Recipe.Ingredient.parse(e.getAsString());
			} else if (e.isJsonObject() && e.getAsJsonObject().has("id")) {
				ing = Recipe.Ingredient.parse(e.getAsJsonObject().get("id").getAsString());
			}
			if (ing != null) {
				out.add(ing);
			}
		}
	}

	private static String string(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
	}
}
