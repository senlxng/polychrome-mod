package dev.senlxng.skyblockmod.enchanting;

import dev.senlxng.skyblockmod.garden.GardenText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Experimentation Table helpers (answers only: they say which slot, you click). Pure Java.
 *
 * <ul>
 *   <li><b>Chronomatron</b>: while the clock says "Remember the pattern!", slots light up one
 *       after another; then you repeat them. {@link Chrono} keeps the order.</li>
 *   <li><b>Ultrasequencer</b>: numbers show in slots, then hide; you click 1, 2, 3...
 *       {@link Ultra} keeps where each number was.</li>
 *   <li><b>Superpairs</b>: flipped items stay remembered; {@link Pairs} finds two equal ones.</li>
 * </ul>
 */
public final class Experiments {
	public enum Kind { CHRONOMATRON, ULTRASEQUENCER, SUPERPAIRS }

	private static final Pattern RESET = Pattern.compile("(?i)(?:resets? in|cooldown|available in)\\W*((?:\\d+[dhms]\\s*)+)");
	private static final Pattern DAYS = Pattern.compile("(\\d+)d");

	private Experiments() {
	}

	/** Which experiment a menu title is ("Chronomatron (High)"), or null. */
	public static Kind kind(String title) {
		if (title.startsWith("Chronomatron")) {
			return Kind.CHRONOMATRON;
		}
		if (title.startsWith("Ultrasequencer")) {
			return Kind.ULTRASEQUENCER;
		}
		if (title.startsWith("Superpairs")) {
			return Kind.SUPERPAIRS;
		}
		return null;
	}

	/** True while the experiment shows its pattern (the clock item says "Remember the pattern!"). */
	public static boolean showing(String clockName) {
		return clockName.contains("Remember the pattern");
	}

	/** Seconds until experiments reset, from a table item's lore ("Resets in: 4h 12m"), NaN if none. */
	public static double resetIn(List<String> lore) {
		for (String l : lore) {
			Matcher m = RESET.matcher(l);
			if (m.find()) {
				String t = m.group(1);
				Matcher d = DAYS.matcher(t);
				double days = d.find() ? Integer.parseInt(d.group(1)) * 86_400 : 0;
				double rest = GardenText.parseDuration(t.replaceAll("\\d+d", ""));
				return days + (Double.isNaN(rest) ? 0 : rest);
			}
		}
		return Double.NaN;
	}

	/** Chronomatron: the order slots lit up in, and how far you've clicked. */
	public static final class Chrono {
		private final List<Integer> order = new ArrayList<>();
		private int lastLit = -1;
		private int clicked;
		private boolean wasShowing;

		/** Feeds one look at the menu: is it showing, and which slot is lit now (-1 none). */
		public void observe(boolean showing, int litSlot) {
			if (showing && !wasShowing) {
				order.clear(); // a new round shows the whole pattern again
				clicked = 0;
				lastLit = -1;
			}
			wasShowing = showing;
			if (showing) {
				if (litSlot >= 0 && litSlot != lastLit) {
					order.add(litSlot);
				}
				lastLit = litSlot;
			}
		}

		/** You clicked a slot while repeating. */
		public void click(int slot) {
			if (!wasShowing && clicked < order.size()) {
				clicked++;
			}
		}

		/** Slot to click next, or -1. */
		public int next() {
			return !wasShowing && clicked < order.size() ? order.get(clicked) : -1;
		}

		public List<Integer> order() {
			return order;
		}
	}

	/** Ultrasequencer: slot of each number, and how far you've clicked. */
	public static final class Ultra {
		private final Map<Integer, Integer> slotOf = new HashMap<>();
		private int clicked;
		private boolean wasShowing;

		public void observe(boolean showing) {
			if (showing && !wasShowing) {
				slotOf.clear();
				clicked = 0;
			}
			wasShowing = showing;
		}

		/** While showing: slot {@code slot} shows number {@code n}. */
		public void number(int slot, int n) {
			if (wasShowing && n > 0) {
				slotOf.put(n, slot);
			}
		}

		public void click() {
			if (!wasShowing) {
				clicked++;
			}
		}

		/** Slot holding the next number to click, or -1. */
		public int next() {
			Integer s = wasShowing ? null : slotOf.get(clicked + 1);
			return s == null ? -1 : s;
		}

		/** Slot of number n (for drawing all numbers), or -1. */
		public int slotOf(int n) {
			Integer s = slotOf.get(n);
			return s == null ? -1 : s;
		}

		public int size() {
			return slotOf.size();
		}
	}

	/** Superpairs: what each flipped slot showed. */
	public static final class Pairs {
		private final Map<Integer, String> seen = new HashMap<>();
		private final List<Integer> matched = new ArrayList<>();

		public void reset() {
			seen.clear();
			matched.clear();
		}

		public void reveal(int slot, String item) {
			if (item != null && !item.isEmpty()) {
				seen.put(slot, item);
			}
		}

		/** The slot was taken (pair found): forget it. */
		public void gone(int slot) {
			seen.remove(slot);
		}

		public String at(int slot) {
			return seen.get(slot);
		}

		/** Pairs of slots known to hold the same item: {a, b, a, b, ...}. */
		public List<Integer> knownPairs() {
			matched.clear();
			Map<String, Integer> first = new HashMap<>();
			for (Map.Entry<Integer, String> e : seen.entrySet()) {
				Integer other = first.putIfAbsent(e.getValue(), e.getKey());
				if (other != null) {
					matched.add(other);
					matched.add(e.getKey());
				}
			}
			return matched;
		}
	}
}
