package dev.senlxng.skyblockmod.qol;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * What's in your ender chest pages and backpacks, remembered when you open them (by menu
 * title). Search finds which page holds an item. Pure Java.
 */
public final class StorageStore {
	/** One remembered item: SkyBlock id (may be empty), name as shown, count. */
	public record Item(String id, String name, int count) {
	}

	public record Hit(String page, Item item) {
	}

	private final Map<String, List<Item>> pages = new TreeMap<>(StorageStore::compareTitles);
	private final Map<String, Long> seenAt = new TreeMap<>();

	/** Menus we remember: ender chest pages, backpacks, the personal vault. */
	public static boolean isStorage(String title) {
		String t = title.toLowerCase(Locale.ROOT);
		return t.startsWith("ender chest") || t.contains("backpack") || t.startsWith("personal vault");
	}

	/** Ender chest pages before backpacks, then by name with numbers in order ("(2/9)" before "(10/9)"). */
	static int compareTitles(String a, String b) {
		boolean ea = a.toLowerCase(Locale.ROOT).startsWith("ender chest");
		boolean eb = b.toLowerCase(Locale.ROOT).startsWith("ender chest");
		if (ea != eb) {
			return ea ? -1 : 1;
		}
		String na = a.replaceAll("\\d+", "");
		String nb = b.replaceAll("\\d+", "");
		int c = na.compareTo(nb);
		if (c != 0) {
			return c;
		}
		return Integer.compare(firstNumber(a), firstNumber(b));
	}

	private static int firstNumber(String s) {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(s);
		return m.find() ? Integer.parseInt(m.group(1)) : 0;
	}

	public void put(String title, List<Item> items, long now) {
		pages.put(title, new ArrayList<>(items));
		seenAt.put(title, now);
	}

	public Map<String, List<Item>> pages() {
		return pages;
	}

	public long seenAt(String title) {
		return seenAt.getOrDefault(title, 0L);
	}

	/** Items whose name or id contain every word (case-insensitive). */
	public List<Hit> search(String words) {
		String[] w = words.trim().toLowerCase(Locale.ROOT).split("\\s+");
		List<Hit> out = new ArrayList<>();
		if (words.isBlank()) {
			return out;
		}
		for (var e : pages.entrySet()) {
			for (Item it : e.getValue()) {
				String hay = (it.name() + " " + it.id().replace('_', ' ')).toLowerCase(Locale.ROOT);
				boolean all = true;
				for (String x : w) {
					if (!hay.contains(x)) {
						all = false;
						break;
					}
				}
				if (all) {
					out.add(new Hit(e.getKey(), it));
				}
			}
		}
		return out;
	}

	public int itemCount() {
		int n = 0;
		for (List<Item> l : pages.values()) {
			n += l.size();
		}
		return n;
	}

	public void clear() {
		pages.clear();
		seenAt.clear();
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		for (var e : pages.entrySet()) {
			JsonObject p = new JsonObject();
			p.addProperty("t", seenAt(e.getKey()));
			JsonArray a = new JsonArray();
			for (Item it : e.getValue()) {
				JsonObject i = new JsonObject();
				i.addProperty("id", it.id());
				i.addProperty("n", it.name());
				i.addProperty("c", it.count());
				a.add(i);
			}
			p.add("items", a);
			o.add(e.getKey(), p);
		}
		return o;
	}

	public void fromJson(JsonElement el) {
		clear();
		if (el == null || !el.isJsonObject()) {
			return;
		}
		for (var e : el.getAsJsonObject().entrySet()) {
			try {
				JsonObject p = e.getValue().getAsJsonObject();
				List<Item> items = new ArrayList<>();
				for (JsonElement ie : p.getAsJsonArray("items")) {
					JsonObject i = ie.getAsJsonObject();
					items.add(new Item(i.get("id").getAsString(), i.get("n").getAsString(), i.get("c").getAsInt()));
				}
				put(e.getKey(), items, p.get("t").getAsLong());
			} catch (RuntimeException ignored) {
				// skip a broken page
			}
		}
	}
}
