package dev.senlxng.skyblockmod.iteminfo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Short enchant names, max levels and the "optimal" enchant list per item type, from
 * {@code item_info.json} (built into the jar; a copy in the config folder replaces it).
 * Pure Java (Gson), immutable once loaded.
 */
public final class EnchantData {
	/** Built-in file inside the jar. */
	public static final String RESOURCE = "/polychrome/item_info.json";

	private final Map<String, String> shortNames = new HashMap<>();
	private final Map<String, Integer> maxLevels = new HashMap<>();
	/** Type -> slots, each slot = alternatives ("sharpness", "smite", ...). */
	private final Map<String, List<String[]>> optimal = new HashMap<>();
	private final Map<String, String> sameAs = new HashMap<>();

	private EnchantData() {
	}

	public static EnchantData parse(Reader reader) {
		JsonObject o = JsonParser.parseReader(reader).getAsJsonObject();
		EnchantData d = new EnchantData();
		if (o.has("enchants") && o.get("enchants").isJsonObject()) {
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("enchants").entrySet()) {
				if (e.getValue().isJsonArray()) {
					JsonArray a = e.getValue().getAsJsonArray();
					String id = e.getKey().toLowerCase(Locale.ROOT);
					if (!a.isEmpty() && a.get(0).isJsonPrimitive()) {
						d.shortNames.put(id, a.get(0).getAsString());
					}
					if (a.size() > 1 && a.get(1).isJsonPrimitive()) {
						d.maxLevels.put(id, a.get(1).getAsInt());
					}
				}
			}
		}
		if (o.has("optimal") && o.get("optimal").isJsonObject()) {
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("optimal").entrySet()) {
				if (!e.getValue().isJsonArray()) {
					continue;
				}
				List<String[]> slots = new ArrayList<>();
				for (JsonElement slot : e.getValue().getAsJsonArray()) {
					if (slot.isJsonPrimitive() && !slot.getAsString().isBlank()) {
						slots.add(slot.getAsString().toLowerCase(Locale.ROOT).split("\\|"));
					}
				}
				d.optimal.put(e.getKey().toUpperCase(Locale.ROOT), List.copyOf(slots));
			}
		}
		if (o.has("same_as") && o.get("same_as").isJsonObject()) {
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("same_as").entrySet()) {
				if (e.getValue().isJsonPrimitive()) {
					d.sameAs.put(e.getKey().toUpperCase(Locale.ROOT), e.getValue().getAsString().toUpperCase(Locale.ROOT));
				}
			}
		}
		return d;
	}

	/** The file built into the jar. */
	public static EnchantData builtIn() throws IOException {
		try (InputStream in = EnchantData.class.getResourceAsStream(RESOURCE)) {
			if (in == null) {
				throw new IOException("missing " + RESOURCE);
			}
			return parse(new InputStreamReader(in, StandardCharsets.UTF_8));
		}
	}

	/** "ultimate_wise" -> "Ult Wise"; unknown ids -> "Some Enchant" from the id. */
	public String shortName(String id) {
		String s = shortNames.get(id);
		if (s != null) {
			return s;
		}
		String plain = id.startsWith("ultimate_") ? id.substring(9) : id;
		StringBuilder b = new StringBuilder(plain.length());
		for (String word : plain.split("_")) {
			if (word.isEmpty()) {
				continue;
			}
			if (!b.isEmpty()) {
				b.append(' ');
			}
			b.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return b.toString();
	}

	/** Highest level we know of, or 0 if unknown. */
	public int maxLevel(String id) {
		return maxLevels.getOrDefault(id, 0);
	}

	/** Optimal slots for an item type like "SWORD" (empty if we have no list for it). */
	public List<String[]> optimalFor(String type) {
		if (type == null || type.isEmpty()) {
			return List.of();
		}
		List<String[]> l = optimal.get(type);
		if (l == null && sameAs.containsKey(type)) {
			l = optimal.get(sameAs.get(type));
		}
		return l == null ? List.of() : l;
	}
}
