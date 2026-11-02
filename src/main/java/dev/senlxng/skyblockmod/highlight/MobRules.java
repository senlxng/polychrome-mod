package dev.senlxng.skyblockmod.highlight;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Which mob names get highlighted, in groups (e.g. 0 = Ice Walkers, 1 = rare mobs). A name
 * matches a rule when it contains the rule's text (case-insensitive), after colour codes are
 * removed, so "[Lv45] Ice Walker 600/600❤" matches "Ice Walker". Pure Java.
 */
public final class MobRules {
	private final List<String> needles = new ArrayList<>();
	private final List<Integer> groups = new ArrayList<>();

	public MobRules add(String name, int group) {
		String n = name.trim().toLowerCase(Locale.ROOT);
		if (!n.isEmpty()) {
			needles.add(n);
			groups.add(group);
		}
		return this;
	}

	public MobRules addAll(int group, String... names) {
		for (String n : names) {
			add(n, group);
		}
		return this;
	}

	public void removeGroup(int group) {
		for (int i = needles.size() - 1; i >= 0; i--) {
			if (groups.get(i) == group) {
				needles.remove(i);
				groups.remove(i);
			}
		}
	}

	public int size() {
		return needles.size();
	}

	/**
	 * The group of the first rule {@code lowerName} contains, or -1. Pass the name already
	 * cleaned and lower-cased; {@code enabled[group]} false skips that group.
	 */
	public int match(String lowerName, boolean[] enabled) {
		for (int i = 0; i < needles.size(); i++) {
			int g = groups.get(i);
			if ((enabled == null || (g < enabled.length && enabled[g])) && lowerName.contains(needles.get(i))) {
				return g;
			}
		}
		return -1;
	}

	/** The rule text that matched (for alerts), or null. */
	public String matchedName(String lowerName, int group) {
		for (int i = 0; i < needles.size(); i++) {
			if (groups.get(i) == group && lowerName.contains(needles.get(i))) {
				return needles.get(i);
			}
		}
		return null;
	}

	/**
	 * The mob's display name without level, health and symbols:
	 * "[Lv45] Ice Walker 600/600❤" -> "Ice Walker". Used for alerts.
	 */
	public static String shortName(String cleaned) {
		String s = cleaned.replaceAll("\\[[^\\]]*\\]", " ");
		s = s.replaceAll("[0-9][0-9.,]*[kKmMbB]?(/[0-9][0-9.,]*[kKmMbB]?)?\\s*[❤♥]?", " ");
		s = s.replaceAll("[^\\p{L}' -]", " ");
		return s.trim().replaceAll("\\s+", " ");
	}
}
