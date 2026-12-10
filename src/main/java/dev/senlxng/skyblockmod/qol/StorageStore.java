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
	/** One remembered item: SkyBlock id (may be empty), name as shown, count, menu slot (-1 = unknown). */
	public record Item(String id, String name, int count, int slot) {
		public Item(String id, String name, int count) {
			this(id, name, count, -1);
		}
	}

	public record Hit(String page, Item item) {
	}

	private final Map<String, List<Item>> pages = new TreeMap<>(StorageStore::compareTitles);
	private final Map<String, Long> seenAt = new TreeMap<>();
	/** Per page: first and last menu row that holds storage (items or empty space, not buttons). */
	private final Map<String, int[]> rows = new TreeMap<>();

	/** Menus we remember: ender chest pages, backpacks, the personal vault. */
	public static boolean isStorage(String title) {
		String t = title.toLowerCase(Locale.ROOT);
		return t.startsWith("ender chest") || t.contains("backpack") || t.startsWith("personal vault");
	}

	/** Ender chest pages before backpacks, then by name with numbers in order ("(2/9)" before "(10/9)"). */
	public static int compareTitles(String a, String b) {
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
		put(title, items, -1, -1, now);
	}

	/** A page with its storage rows ({@code firstRow} -1 = unknown: the items are packed in order). */
	public void put(String title, List<Item> items, int firstRow, int lastRow, long now) {
		pages.put(title, new ArrayList<>(items));
		seenAt.put(title, now);
		if (firstRow >= 0 && lastRow >= firstRow) {
			rows.put(title, new int[] {firstRow, lastRow});
		} else {
			rows.remove(title);
		}
	}

	/**
	 * Where each item of a page sits, as a cell index from the page's first storage row (9 per
	 * row), and how many rows the page has: {@code [rows, cell0, cell1, ...]}. Pages saved before
	 * 0.5.17 (no slots) are packed in order.
	 */
	public int[] cells(String title) {
		List<Item> items = pages.getOrDefault(title, List.of());
		int[] out = new int[items.size() + 1];
		int[] r = rows.get(title);
		boolean slots = r != null;
		for (int i = 0; slots && i < items.size(); i++) {
			int slot = items.get(i).slot();
			slots = slot >= r[0] * 9 && slot < (r[1] + 1) * 9;
		}
		if (slots) {
			out[0] = r[1] - r[0] + 1;
			for (int i = 0; i < items.size(); i++) {
				out[i + 1] = items.get(i).slot() - r[0] * 9;
			}
		} else {
			out[0] = Math.max(1, (items.size() + 8) / 9);
			for (int i = 0; i < items.size(); i++) {
				out[i + 1] = i;
			}
		}
		return out;
	}

	/** Forgets one page. */
	public void remove(String title) {
		pages.remove(title);
		seenAt.remove(title);
		rows.remove(title);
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
		rows.clear();
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		for (var e : pages.entrySet()) {
			JsonObject p = new JsonObject();
			p.addProperty("t", seenAt(e.getKey()));
			int[] r = rows.get(e.getKey());
			if (r != null) {
				p.addProperty("r0", r[0]);
				p.addProperty("r1", r[1]);
			}
			JsonArray a = new JsonArray();
			for (Item it : e.getValue()) {
				JsonObject i = new JsonObject();
				i.addProperty("id", it.id());
				i.addProperty("n", it.name());
				i.addProperty("c", it.count());
				if (it.slot() >= 0) {
					i.addProperty("s", it.slot());
				}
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
					items.add(new Item(i.get("id").getAsString(), i.get("n").getAsString(), i.get("c").getAsInt(),
							i.has("s") ? i.get("s").getAsInt() : -1));
				}
				put(e.getKey(), items, p.has("r0") ? p.get("r0").getAsInt() : -1, p.has("r1") ? p.get("r1").getAsInt() : -1,
						p.get("t").getAsLong());
			} catch (RuntimeException ignored) {
				// skip a broken page
			}
		}
	}
}
