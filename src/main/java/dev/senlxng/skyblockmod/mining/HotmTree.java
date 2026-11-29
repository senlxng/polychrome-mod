package dev.senlxng.skyblockmod.mining;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Heart of the Mountain powder maths, pure Java: how much powder you've put into your perks and
 * how much is left to max them. Perk levels (and which powder a perk costs) are read from the HOTM
 * menu; the cost of each level comes from the community formulas (SkyHanni / wiki, 2024 tree).
 * Each formula is checked against the "Cost" Hypixel shows for the next level; a perk whose
 * formula doesn't match is counted as unknown instead of guessed. The "Reset Heart of the
 * Mountain" item says exactly what you've spent; when it's been seen, that number wins.
 */
public final class HotmTree {
	public enum Powder {
		MITHRIL, GEMSTONE, GLACITE;

		public String label() {
			return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
		}
	}

	/** Cost of going from level {@code l} to {@code l + 1}. */
	private record Perk(String name, int max, Powder powder, double base, double exp, double linear) {
		double cost(int l) {
			if (linear != 0) {
				return Math.floor(base + l * linear);
			}
			return Math.floor(Math.pow(l + 1.0, exp) * (base == 0 ? 1 : base));
		}
	}

	private static final Map<String, Perk> PERKS = new HashMap<>();

	private static void pow(String name, int max, Powder p, double exp) {
		PERKS.put(name.toLowerCase(Locale.ROOT), new Perk(name, max, p, 0, exp, 0));
	}

	static {
		pow("Mining Speed", 50, Powder.MITHRIL, 3.0);
		pow("Mining Fortune", 50, Powder.MITHRIL, 3.05);
		pow("Quick Forge", 20, Powder.MITHRIL, 4.0);
		pow("Titanium Insanium", 50, Powder.MITHRIL, 3.1);
		PERKS.put("daily powder", new Perk("Daily Powder", 100, Powder.MITHRIL, 200, 0, 18));
		pow("Luck of the Cave", 45, Powder.MITHRIL, 3.07);
		pow("Crystallized", 30, Powder.MITHRIL, 3.4);
		pow("Efficient Miner", 100, Powder.MITHRIL, 2.6);
		PERKS.put("orbiter", new Perk("Orbiter", 80, Powder.MITHRIL, 70, 0, 70));
		pow("Seasoned Mineman", 100, Powder.MITHRIL, 2.3);
		pow("Mole", 190, Powder.GEMSTONE, 2.2);
		pow("Professional", 140, Powder.GEMSTONE, 2.3);
		pow("Lonesome Miner", 45, Powder.GEMSTONE, 3.07);
		pow("Great Explorer", 20, Powder.GEMSTONE, 4.0);
		pow("Fortunate", 20, Powder.MITHRIL, 3.05);
		pow("Powder Buff", 50, Powder.GEMSTONE, 3.2);
		pow("Mining Speed II", 50, Powder.GEMSTONE, 3.2);
		pow("Mining Fortune II", 50, Powder.GEMSTONE, 3.2);
		pow("Strong Arm", 100, Powder.GLACITE, 2.3);
		pow("No Stone Unturned", 50, Powder.GLACITE, 3.05);
		pow("Sub-Zero Mining", 100, Powder.GLACITE, 2.3);
		pow("Surveyor", 20, Powder.GLACITE, 4.0);
		pow("Eager Adventurer", 100, Powder.GLACITE, 2.3);
		pow("Warm Hearted", 50, Powder.GLACITE, 3.1);
		pow("Dust Collector", 20, Powder.GLACITE, 4.0);
		pow("Gifts from the Departed", 100, Powder.GLACITE, 2.45);
		pow("Excavator", 50, Powder.GLACITE, 3.0);
		pow("Rags to Riches", 50, Powder.GLACITE, 3.05);
	}

	private static final Pattern LEVEL = Pattern.compile("^Level (\\d+)(?:/(\\d+))?");
	private static final Pattern COST = Pattern.compile("^([\\d,]+) (Mithril|Gemstone|Glacite) Powder");
	private static final Pattern POWDER_AMOUNT = Pattern.compile("([\\d,]+)\\s*\\S*\\s*(Mithril|Gemstone|Glacite) Powder");

	/** What the menu showed for one perk. */
	public static final class Seen {
		public final String name;
		public int level;
		public int max;
		/** Powder the next level costs (from the menu), else the table's. */
		public Powder powder;
		/** Cost shown for the next level, -1 if none (maxed or not shown). */
		public long shownCost = -1;

		Seen(String name) {
			this.name = name;
		}
	}

	private final Map<String, Seen> seen = new HashMap<>();
	/** Your HOTM tier (highest "Tier N" item marked UNLOCKED), -1 = not seen. */
	public int tier = -1;
	private static final Pattern TIER = Pattern.compile("^Tier (\\d+)$");
	/** Exact powder spent from the Reset item, -1 = not seen. */
	public final long[] resetSpent = {-1, -1, -1};

	public Map<String, Seen> perks() {
		return seen;
	}

	public void clear() {
		seen.clear();
		tier = -1;
		java.util.Arrays.fill(resetSpent, -1);
	}

	/**
	 * One item of the HOTM menu (name and lore without colours). Perks have "Level X/Y"; the
	 * reset item lists your powder. Returns true if something was learned.
	 */
	public boolean read(String name, List<String> lore) {
		if (name == null || lore == null || lore.isEmpty()) {
			return false;
		}
		if (name.contains("Reset Heart of the Mountain")) {
			boolean any = false;
			for (String l : lore) {
				Matcher m = POWDER_AMOUNT.matcher(l);
				if (m.find()) {
					resetSpent[Powder.valueOf(m.group(2).toUpperCase(Locale.ROOT)).ordinal()] = parse(m.group(1));
					any = true;
				}
			}
			return any;
		}
		Matcher tm = TIER.matcher(name.trim());
		if (tm.matches()) {
			for (String l : lore) {
				String t = l.trim();
				if (t.startsWith("UNLOCKED") || t.contains("You have unlocked")) {
					tier = Math.max(tier, Integer.parseInt(tm.group(1)));
					return true;
				}
			}
			return false;
		}
		Matcher lv = LEVEL.matcher(lore.get(0).trim());
		if (!lv.find()) {
			return false;
		}
		String perk = name.trim();
		Seen s = seen.computeIfAbsent(perk.toLowerCase(Locale.ROOT), k -> new Seen(perk));
		s.level = Integer.parseInt(lv.group(1));
		Perk p = PERKS.get(perk.toLowerCase(Locale.ROOT));
		s.max = lv.group(2) != null ? Integer.parseInt(lv.group(2)) : p != null ? p.max() : s.level;
		s.powder = p != null ? p.powder() : null;
		s.shownCost = -1;
		for (int i = 0; i + 1 < lore.size(); i++) {
			if (lore.get(i).trim().equals("Cost")) {
				Matcher c = COST.matcher(lore.get(i + 1).trim());
				if (c.find()) {
					s.shownCost = parse(c.group(1));
					s.powder = Powder.valueOf(c.group(2).toUpperCase(Locale.ROOT));
				}
			}
		}
		return true;
	}

	/** Totals per powder: [spent, to max]; plus how many perks have no known formula. */
	public static final class Totals {
		public final long[] spent = new long[3];
		public final long[] toMax = new long[3];
		public int unknown;
		public int perks;
		/** Spent comes from the Reset item (exact), not from adding up levels. */
		public boolean exactSpent;
	}

	public Totals totals() {
		Totals t = new Totals();
		for (Seen s : seen.values()) {
			t.perks++;
			Perk p = PERKS.get(s.name.toLowerCase(Locale.ROOT));
			if (p == null || s.powder == null || !formulaMatches(p, s)) {
				if (s.level < s.max) {
					t.unknown++;
				}
				continue;
			}
			int pi = s.powder.ordinal();
			t.spent[pi] += spent(p, s.level);
			t.toMax[pi] += toMax(p, s.level, s.max);
		}
		if (resetSpent[0] >= 0 || resetSpent[1] >= 0 || resetSpent[2] >= 0) {
			for (int i = 0; i < 3; i++) {
				t.spent[i] = Math.max(0, resetSpent[i]);
			}
			t.exactSpent = true;
		}
		return t;
	}

	/** Powder put into one perk to reach {@code level} (level 1 is free). */
	static long spent(Perk p, int level) {
		long sum = 0;
		for (int l = 1; l < level; l++) {
			sum += (long) p.cost(l);
		}
		return sum;
	}

	static long toMax(Perk p, int level, int max) {
		long sum = 0;
		for (int l = Math.max(1, level); l < max; l++) {
			sum += (long) p.cost(l);
		}
		return sum;
	}

	/** One perk: [spent, to max, powder ordinal], or null when its formula is unknown or wrong. */
	public long[] perk(String name) {
		Seen s = seen.get(name.toLowerCase(Locale.ROOT));
		Perk p = PERKS.get(name.toLowerCase(Locale.ROOT));
		if (s == null || p == null || s.powder == null || !formulaMatches(p, s)) {
			return null;
		}
		return new long[] {spent(p, s.level), toMax(p, s.level, s.max), s.powder.ordinal()};
	}

	/** The formula agrees with the cost Hypixel shows (within 1% or 2 powder); no shown cost = trust it. */
	private static boolean formulaMatches(Perk p, Seen s) {
		if (s.shownCost < 0 || s.level >= s.max) {
			return true;
		}
		double f = p.cost(s.level);
		return Math.abs(f - s.shownCost) <= Math.max(2, s.shownCost * 0.01);
	}

	private static long parse(String n) {
		try {
			return Long.parseLong(n.replace(",", ""));
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
