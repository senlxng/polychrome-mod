package dev.senlxng.skyblockmod.economy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Net worth by category, pure Java. Storage menus (ender chest pages, backpacks, wardrobe,
 * pets, accessory bag) are remembered by their title when you open them: each page keeps its
 * last value. Live things (purse, bank, inventory, armour) are added when you ask.
 */
public final class NetWorth {
	public static final String[] CATEGORIES = {"Purse", "Bank", "Inventory", "Armor", "Storage", "Wardrobe", "Pets", "Accessories"};

	/** Menu title -> [category index, value, time]. */
	private final Map<String, double[]> pages = new TreeMap<>();

	/** Which category a menu belongs to, or -1 if it isn't one we remember. */
	public static int category(String title) {
		String t = title.toLowerCase(Locale.ROOT);
		if (t.startsWith("ender chest") || t.contains("backpack") || t.startsWith("personal vault")) {
			return 4;
		}
		if (t.startsWith("wardrobe")) {
			return 5;
		}
		if (t.startsWith("pets")) {
			return 6;
		}
		if (t.startsWith("accessory bag")) {
			return 7;
		}
		return -1;
	}

	/** Stores what one storage page is worth now. */
	public void page(String title, double value, long now) {
		int c = category(title);
		if (c >= 0) {
			pages.put(title, new double[] {c, value, now});
		}
	}

	public int pageCount() {
		return pages.size();
	}

	/**
	 * Totals per category: the remembered pages plus the live values given here (NaN = unknown).
	 * Keeps the {@link #CATEGORIES} order; categories with nothing are left out.
	 */
	public Map<String, Double> totals(double purse, double bank, double inventory, double armor) {
		double[] sum = new double[CATEGORIES.length];
		boolean[] known = new boolean[CATEGORIES.length];
		double[] live = {purse, bank, inventory, armor};
		for (int i = 0; i < live.length; i++) {
			if (!Double.isNaN(live[i])) {
				sum[i] = live[i];
				known[i] = true;
			}
		}
		for (double[] p : pages.values()) {
			int c = (int) p[0];
			sum[c] += p[1];
			known[c] = true;
		}
		Map<String, Double> out = new LinkedHashMap<>();
		for (int i = 0; i < CATEGORIES.length; i++) {
			if (known[i]) {
				out.put(CATEGORIES[i], sum[i]);
			}
		}
		return out;
	}

	public void clear() {
		pages.clear();
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		pages.forEach((k, v) -> {
			JsonObject p = new JsonObject();
			p.addProperty("v", v[1]);
			p.addProperty("t", (long) v[2]);
			o.add(k, p);
		});
		return o;
	}

	public void fromJson(JsonElement el) {
		pages.clear();
		if (el == null || !el.isJsonObject()) {
			return;
		}
		for (var e : el.getAsJsonObject().entrySet()) {
			try {
				JsonObject p = e.getValue().getAsJsonObject();
				int c = category(e.getKey());
				if (c >= 0) {
					pages.put(e.getKey(), new double[] {c, p.get("v").getAsDouble(), p.get("t").getAsLong()});
				}
			} catch (RuntimeException ignored) {
				// skip a broken entry
			}
		}
	}
}
