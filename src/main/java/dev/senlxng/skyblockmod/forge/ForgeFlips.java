package dev.senlxng.skyblockmod.forge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Forge Helper maths, pure Java: the items the Dwarven Forge makes, their category, and the
 * sorted / filtered list of what's worth forging (raw cost = every part made from scratch, see
 * {@code RawCraftCost}; profit = what it sells for minus that).
 */
public final class ForgeFlips {
	/** Items the Forge makes (ids that don't exist or have no forge recipe simply don't show). */
	public static final List<String> KNOWN = List.of(
			"REFINED_DIAMOND", "REFINED_MITHRIL", "REFINED_TITANIUM", "REFINED_UMBER", "REFINED_TUNGSTEN", "REFINED_MINERAL",
			"FUEL_TANK", "BEJEWELED_HANDLE", "DRILL_ENGINE", "GOLDEN_PLATE", "MITHRIL_PLATE", "TUNGSTEN_PLATE", "UMBER_PLATE",
			"PERFECT_PLATE", "GEMSTONE_MIXTURE", "GLACITE_AMALGAMATION", "BEJEWELED_COLLAR", "OIL_BARREL",
			"MITHRIL_DRILL_ENGINE", "TITANIUM_DRILL_ENGINE", "RUBY_POLISHED_DRILL_ENGINE", "SAPPHIRE_POLISHED_DRILL_ENGINE",
			"AMBER_POLISHED_DRILL_ENGINE", "MITHRIL_FUEL_TANK", "TITANIUM_FUEL_TANK", "GEMSTONE_FUEL_TANK",
			"PERFECTLY_CUT_FUEL_TANK", "GEMSTONE_CHAMBER",
			"MITHRIL_DRILL_1", "MITHRIL_DRILL_2", "TITANIUM_DRILL_1", "TITANIUM_DRILL_2", "TITANIUM_DRILL_3", "TITANIUM_DRILL_4",
			"GEMSTONE_DRILL_1", "GEMSTONE_DRILL_2", "GEMSTONE_DRILL_3", "GEMSTONE_DRILL_4", "DIVAN_DRILL",
			"BANDAGED_MITHRIL_PICKAXE", "PICKONIMBUS", "CHISEL", "REINFORCED_CHISEL", "GLACITE_CHISEL", "PERFECT_CHISEL",
			"MITHRIL_BELT", "MITHRIL_CLOAK", "MITHRIL_NECKLACE", "MITHRIL_GAUNTLET", "TITANIUM_BELT", "TITANIUM_CLOAK",
			"TITANIUM_NECKLACE", "TITANIUM_GAUNTLET", "DIVAN_HELMET", "DIVAN_CHESTPLATE", "DIVAN_LEGGINGS", "DIVAN_BOOTS",
			"DIVAN_PENDANT", "DWARVEN_HANDWARMERS", "DWARVEN_METAL", "TITANIUM_TALISMAN", "TITANIUM_RING",
			"TITANIUM_ARTIFACT", "TITANIUM_RELIC", "MINERAL_HELMET", "MINERAL_CHESTPLATE", "MINERAL_LEGGINGS", "MINERAL_BOOTS",
			"BEACON_2", "BEACON_3", "BEACON_4", "BEACON_5", "FORGE_TRAVEL_SCROLL", "SKELETON_KEY", "PORTABLE_CAMPFIRE",
			"TITANIUM_TESSERACT", "GLEAMING_CRYSTAL", "SCORCHED_TOPAZ", "AMBER_MATERIAL", "FRIGID_HUSK", "HELIX",
			"POWER_CRYSTAL", "SECRET_RAILROAD_PASS", "TUNGSTEN_KEY", "UMBER_KEY", "GOBLIN_OMELETTE", "SPINACH_OMELETTE",
			"SPICY_GOBLIN_OMELETTE", "PESTO_GOBLIN_OMELETTE", "SUNNY_SIDE_GOBLIN_OMELETTE", "BLUE_CHEESE_GOBLIN_OMELETTE");

	public enum Category {
		ALL("All"), MATERIALS("Materials"), PARTS("Drill parts"), TOOLS("Tools"), GEAR("Gear"), OTHER("Other"),
		BOOKMARKS("Bookmarks");

		public final String label;

		Category(String label) {
			this.label = label;
		}
	}

	public enum Sort {
		PROFIT("Max profit"), PER_HOUR("Profit / hour"), AFFORD("What I can afford"), SHORT("Shortest time"),
		LONG("Longest time"), CHEAP("Cheapest to make");

		public final String label;

		Sort(String label) {
			this.label = label;
		}
	}

	/** One forgeable item, worked out from its recipe and today's prices. */
	public record Row(String id, String name, Category category, double rawCost, double buyPartsCost, double sell,
			long seconds, int unpriced, boolean loading, int hotm) {
		/** No HOTM requirement. */
		public Row(String id, String name, Category category, double rawCost, double buyPartsCost, double sell,
				long seconds, int unpriced, boolean loading) {
			this(id, name, category, rawCost, buyPartsCost, sell, seconds, unpriced, loading, 0);
		}

		/** A row whose recipes are all loaded. */
		public Row(String id, String name, Category category, double rawCost, double buyPartsCost, double sell,
				long seconds, int unpriced) {
			this(id, name, category, rawCost, buyPartsCost, sell, seconds, unpriced, false);
		}

		public double profit() {
			return sell - rawCost;
		}

		/** Profit per hour of forge time (NaN without a time). */
		public double perHour() {
			return seconds > 0 ? profit() / (seconds / 3600.0) : Double.NaN;
		}

		public boolean priced() {
			return !Double.isNaN(sell) && !Double.isNaN(rawCost) && unpriced == 0;
		}
	}

	private ForgeFlips() {
	}

	public static Category categoryOf(String id) {
		String i = id.toUpperCase(Locale.ROOT);
		if (i.endsWith("_DRILL_ENGINE") || i.endsWith("_FUEL_TANK") && !i.equals("FUEL_TANK") || i.equals("GEMSTONE_CHAMBER")) {
			return Category.PARTS;
		}
		if (i.startsWith("REFINED_") || i.endsWith("_PLATE") || i.equals("GEMSTONE_MIXTURE") || i.equals("GLACITE_AMALGAMATION")
				|| i.equals("FUEL_TANK") || i.equals("BEJEWELED_HANDLE") || i.equals("DRILL_ENGINE") || i.equals("OIL_BARREL")
				|| i.equals("BEJEWELED_COLLAR")) {
			return Category.MATERIALS;
		}
		if (i.contains("DRILL") || i.contains("PICKAXE") || i.equals("PICKONIMBUS") || i.contains("CHISEL")) {
			return Category.TOOLS;
		}
		if (i.endsWith("_BELT") || i.endsWith("_CLOAK") || i.endsWith("_NECKLACE") || i.endsWith("_GAUNTLET")
				|| i.endsWith("_HELMET") || i.endsWith("_CHESTPLATE") || i.endsWith("_LEGGINGS") || i.endsWith("_BOOTS")
				|| i.endsWith("_TALISMAN") || i.endsWith("_RING") || i.endsWith("_ARTIFACT") || i.endsWith("_RELIC")
				|| i.endsWith("_PENDANT") || i.startsWith("DWARVEN_")) {
			return Category.GEAR;
		}
		return Category.OTHER;
	}

	/**
	 * The rows to show: in {@code cat} (ALL = every one), sorted. Rows without a price go last
	 * (they can't be compared). AFFORD keeps only what costs at most {@code purse}.
	 */
	public static List<Row> view(List<Row> rows, Category cat, Sort sort, double purse) {
		return view(rows, cat, sort, purse, java.util.Set.of(), false, -1);
	}

	/**
	 * Like {@link #view(List, Category, Sort, double)}, plus: BOOKMARKS shows the bookmarked ones;
	 * {@code onlyCanMake} keeps rows with a price whose HOTM tier you have ({@code hotmTier} -1 =
	 * tier unknown: not checked).
	 */
	public static List<Row> view(List<Row> rows, Category cat, Sort sort, double purse, java.util.Set<String> bookmarks,
			boolean onlyCanMake, int hotmTier) {
		List<Row> out = new ArrayList<>();
		for (Row r : rows) {
			if (cat == Category.BOOKMARKS ? !bookmarks.contains(r.id()) : cat != Category.ALL && r.category() != cat) {
				continue;
			}
			if (onlyCanMake && (!r.priced() || hotmTier >= 0 && r.hotm() > hotmTier)) {
				continue;
			}
			if (sort == Sort.AFFORD && (Double.isNaN(purse) || !(r.rawCost() <= purse))) {
				continue;
			}
			out.add(r);
		}
		Comparator<Row> by = switch (sort) {
			case PROFIT, AFFORD -> Comparator.comparingDouble((Row r) -> -r.profit());
			case PER_HOUR -> Comparator.comparingDouble((Row r) -> Double.isNaN(r.perHour()) ? Double.MAX_VALUE : -r.perHour());
			case SHORT -> Comparator.comparingLong(Row::seconds);
			case LONG -> Comparator.comparingLong((Row r) -> -r.seconds());
			case CHEAP -> Comparator.comparingDouble(Row::rawCost);
		};
		out.sort(Comparator.comparing((Row r) -> !r.priced()).thenComparing(by).thenComparing(Row::name));
		return out;
	}

	/** "Requires: Mithril X & HotM 5" -> 5; 0 when no HOTM tier is needed. */
	public static int hotmNeeded(String craftText) {
		if (craftText == null) {
			return 0;
		}
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("HotM (\\d+)").matcher(craftText);
		return m.find() ? Integer.parseInt(m.group(1)) : 0;
	}

	/**
	 * Forge time after Quick Forge (a HOTM perk): 10.5% faster at level 1, +0.5% a level, 30% at
	 * level 20 (the wiki's numbers). {@code level} 0 = none / unknown.
	 */
	public static long withQuickForge(long seconds, int level) {
		return Math.round(seconds * (1 - quickForgeCut(level)));
	}

	/** How much faster Quick Forge makes the Forge: 0 to 0.30 (30% at level 20). */
	public static double quickForgeCut(int level) {
		if (level <= 0) {
			return 0;
		}
		return level >= 20 ? 0.30 : 0.10 + 0.005 * level;
	}

	/** "6h", "1d 6h", "45m", "30s". */
	public static String time(long seconds) {
		if (seconds <= 0) {
			return "?";
		}
		long d = seconds / 86400;
		long h = seconds % 86400 / 3600;
		long m = seconds % 3600 / 60;
		if (d > 0) {
			return h > 0 ? d + "d " + h + "h" : d + "d";
		}
		if (h > 0) {
			return m > 0 ? h + "h " + m + "m" : h + "h";
		}
		return m > 0 ? m + "m" : seconds + "s";
	}
}
