package dev.senlxng.skyblockmod.itemlist;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Item list search. Words must all appear in the name, id or category ("sword" finds
 * Hyperion). Words starting with
 * {@code @} filter by rarity or category, e.g. {@code @legendary}, {@code @sword},
 * {@code @rarity:epic}, {@code @category:helmet}; a prefix is enough ({@code @leg}).
 * Pure Java; runs over pre-lowercased keys, so a search over all items takes well under a
 * millisecond.
 */
public final class ItemSearch {
	private ItemSearch() {
	}

	/** Writes matching item indexes (in list order) into {@code out}; returns how many. */
	public static int search(ItemDb db, String query, int[] out) {
		List<String> words = new ArrayList<>(4);
		List<String> rarities = new ArrayList<>(2);
		List<String> categories = new ArrayList<>(2);
		List<String> either = new ArrayList<>(2);
		for (String raw : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
			if (raw.isEmpty()) {
				continue;
			}
			if (raw.charAt(0) != '@') {
				words.add(raw);
				continue;
			}
			String f = raw.substring(1);
			if (f.startsWith("rarity:") || f.startsWith("r:")) {
				add(rarities, f.substring(f.indexOf(':') + 1));
			} else if (f.startsWith("category:") || f.startsWith("c:")) {
				add(categories, f.substring(f.indexOf(':') + 1));
			} else {
				add(either, f);
			}
		}
		int n = 0;
		int limit = Math.min(out.length, db.size());
		for (int i = 0; i < db.size() && n < limit; i++) {
			SkyItem it = db.get(i);
			if (matches(it, words, rarities, categories, either)) {
				out[n++] = i;
			}
		}
		return n;
	}

	private static void add(List<String> list, String value) {
		String k = SkyItem.key(value);
		if (!k.isEmpty()) {
			list.add(k);
		}
	}

	private static boolean matches(SkyItem it, List<String> words, List<String> rarities,
			List<String> categories, List<String> either) {
		for (String w : words) {
			if (!it.nameKey.contains(w) && !it.idKey.contains(w) && !it.categoryKey.startsWith(w)) {
				return false;
			}
		}
		for (String r : rarities) {
			if (!it.tierKey.startsWith(r)) {
				return false;
			}
		}
		for (String c : categories) {
			if (!it.categoryKey.startsWith(c)) {
				return false;
			}
		}
		for (String e : either) {
			if (!it.tierKey.startsWith(e) && !it.categoryKey.startsWith(e)) {
				return false;
			}
		}
		return true;
	}
}
