package dev.senlxng.skyblockmod.itemfind;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What Item Finder looks for: one or more words separated by commas ("hyperion, wither"),
 * matched against an item's name and lore, ignoring case. Pure Java.
 */
public final class ItemQuery {
	private final List<String> terms = new ArrayList<>();
	private final String text;

	public ItemQuery(String text) {
		this.text = text == null ? "" : text.trim();
		for (String t : this.text.split(",")) {
			String s = t.trim().toLowerCase(Locale.ROOT);
			if (!s.isEmpty()) {
				terms.add(s);
			}
		}
	}

	public String text() {
		return text;
	}

	public boolean isEmpty() {
		return terms.isEmpty();
	}

	/** True if any term is in the name or in one of the lore lines (all cleaned of colour codes). */
	public boolean matches(String name, List<String> lore) {
		String n = name.toLowerCase(Locale.ROOT);
		for (String t : terms) {
			if (n.contains(t)) {
				return true;
			}
			for (String l : lore) {
				if (l.toLowerCase(Locale.ROOT).contains(t)) {
					return true;
				}
			}
		}
		return false;
	}
}
