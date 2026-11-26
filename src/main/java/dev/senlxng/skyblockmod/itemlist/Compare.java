package dev.senlxng.skyblockmod.itemlist;

import dev.senlxng.skyblockmod.iteminfo.ItemInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Item comparison: pick two items (press the compare key on an item in the item list or in
 * any menu) and their stats and value are shown side by side, with the difference. Pure Java:
 * the overlay reads the items and draws the rows.
 */
public final class Compare {
	/**
	 * One picked item: its name, name colour, lore lines (plain text), value (NaN unknown) and
	 * its item list id when picked from the list (its description may still be downloading).
	 */
	public record Item(String name, int color, List<String> lore, double value, String listId) {
	}

	/** One row: label, value of A and B as text ("" if the item has none), and which is higher. */
	public record Row(String label, String a, String b, int better) {
	}

	private static Item first;
	private static Item second;
	private static int version;

	private Compare() {
	}

	/** Adds an item: the first pick waits for a second; a third starts over. */
	public static void add(Item item) {
		if (first == null || second != null) {
			first = item;
			second = null;
		} else {
			second = item;
		}
		version++;
	}

	/** Replaces a picked item with a newer copy of itself (its description arrived). */
	public static void refresh(Item old, Item now) {
		if (first == old) {
			first = now;
			version++;
		} else if (second == old) {
			second = now;
			version++;
		}
	}

	public static void clear() {
		first = null;
		second = null;
		version++;
	}

	public static Item first() {
		return first;
	}

	public static Item second() {
		return second;
	}

	/** Both items picked: the comparison is open. */
	public static boolean ready() {
		return first != null && second != null;
	}

	/** Changes on every pick (the overlay rebuilds its text only then). */
	public static int version() {
		return version;
	}

	/** Stat rows for two lores, in the order they first appear, then a "Value" row. */
	public static List<Row> rows(Item a, Item b) {
		List<ItemInfo.Stat> sa = ItemInfo.stats(a.lore());
		List<ItemInfo.Stat> sb = ItemInfo.stats(b.lore());
		List<String> labels = new ArrayList<>();
		for (ItemInfo.Stat s : sa) {
			if (!labels.contains(s.label())) {
				labels.add(s.label());
			}
		}
		for (ItemInfo.Stat s : sb) {
			if (!labels.contains(s.label())) {
				labels.add(s.label());
			}
		}
		List<Row> out = new ArrayList<>(labels.size() + 1);
		for (String label : labels) {
			String va = valueOf(sa, label);
			String vb = valueOf(sb, label);
			out.add(new Row(label, va, vb, better(number(va), number(vb))));
		}
		return out;
	}

	/** 1 if A is higher, 2 if B is, 0 if equal or not comparable. A missing stat counts as 0. */
	static int better(double a, double b) {
		double x = Double.isNaN(a) ? 0 : a;
		double y = Double.isNaN(b) ? 0 : b;
		if (Double.isNaN(a) && Double.isNaN(b) || Math.abs(x - y) < 1e-9) {
			return 0;
		}
		return x > y ? 1 : 2;
	}

	/** "+12.5%" -> 12.5; NaN for "". */
	static double number(String v) {
		if (v == null || v.isEmpty()) {
			return Double.NaN;
		}
		try {
			return Double.parseDouble(v.replace("+", "").replace("%", "").replace(",", ""));
		} catch (NumberFormatException e) {
			return Double.NaN;
		}
	}

	/** "+20" / "-3.5%" difference B minus A, or "" when equal / unknown. */
	public static String diff(String a, String b) {
		double x = number(a);
		double y = number(b);
		if (Double.isNaN(x) && Double.isNaN(y)) {
			return "";
		}
		double d = (Double.isNaN(y) ? 0 : y) - (Double.isNaN(x) ? 0 : x);
		if (Math.abs(d) < 1e-9) {
			return "";
		}
		String pct = (a != null && a.endsWith("%")) || (b != null && b.endsWith("%")) ? "%" : "";
		String n = d == Math.rint(d) ? String.valueOf((long) d) : String.format(java.util.Locale.ROOT, "%.1f", d);
		return (d > 0 ? "+" : "") + n + pct;
	}

	private static String valueOf(List<ItemInfo.Stat> stats, String label) {
		for (ItemInfo.Stat s : stats) {
			if (s.label().equals(label)) {
				return s.value();
			}
		}
		return "";
	}
}
