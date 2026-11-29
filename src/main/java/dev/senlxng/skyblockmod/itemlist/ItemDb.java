package dev.senlxng.skyblockmod.itemlist;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All SkyBlock items, sorted by name, with lookup by id. Immutable once built. */
public final class ItemDb {
	public static final ItemDb EMPTY = new ItemDb(List.of());

	private final SkyItem[] items;
	private final Map<String, Integer> byId;
	/** Lower-case display name -> index (first item with that name wins). */
	private final Map<String, Integer> byName;

	public ItemDb(List<SkyItem> list) {
		items = list.toArray(new SkyItem[0]);
		Arrays.sort(items, (a, b) -> {
			int c = a.nameKey.compareTo(b.nameKey);
			return c != 0 ? c : a.id.compareTo(b.id);
		});
		byId = new HashMap<>(items.length * 2);
		byName = new HashMap<>(items.length * 2);
		for (int i = 0; i < items.length; i++) {
			byId.put(items[i].id, i);
			byName.putIfAbsent(items[i].nameKey, i);
		}
	}

	/** Every item, in list order. */
	public List<SkyItem> list() {
		return List.of(items);
	}

	public int size() {
		return items.length;
	}

	public SkyItem get(int index) {
		return items[index];
	}

	/** Index of an id, or -1. Also accepts NEU-style ids like "INK_SACK-4" (Hypixel writes "INK_SACK:4"). */
	public int indexOf(String id) {
		if (id == null) {
			return -1;
		}
		Integer i = byId.get(id);
		if (i == null && id.indexOf('-') > 0) {
			i = byId.get(id.replace('-', ':'));
		}
		return i == null ? -1 : i;
	}

	/** The item with this display name ("Enchanted Diamond"), any case, or null. */
	public SkyItem byName(String name) {
		if (name == null) {
			return null;
		}
		String key = name.strip().toLowerCase(java.util.Locale.ROOT);
		Integer i = byName.get(key);
		if (i == null) {
			// Hypixel puts symbols in front of some names in chat ("◆ Snake Rune I"): try without
			int start = 0;
			while (start < key.length() && !Character.isLetterOrDigit(key.charAt(start))) {
				start++;
			}
			if (start > 0 && start < key.length()) {
				i = byName.get(key.substring(start).strip());
			}
		}
		return i == null ? null : items[i];
	}

	public SkyItem byId(String id) {
		int i = indexOf(id);
		return i < 0 ? null : items[i];
	}
}
