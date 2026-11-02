package dev.senlxng.skyblockmod.economy;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minion maths, pure Java. The minion menu title gives the type and tier ("Cobblestone Minion
 * XI"); its lore "Time Between Actions: 14s" the delay (unverified live). Fuel and upgrades
 * are recognised by item name anywhere in the menu. A minion harvests every second action.
 * Produce amounts and fuel numbers are written from memory: approximate, so the module also
 * measures the real rate from how fast the minion's storage fills.
 */
public final class Minions {
	private static final Pattern TITLE = Pattern.compile("^(.+?) Minion ([IVXL]+)$");
	private static final Pattern DELAY = Pattern.compile("Time Between Actions:\\s*([\\d.]+)s");

	/** What one harvest gives: item id + how many. */
	public record Produce(String id, String name, double perHarvest) {
	}

	/** A fuel: speed bonus in percent, drop multiplier, hours it lasts (0 = forever). */
	public record Fuel(String name, double speedPercent, double multiplier, double hours) {
	}

	static final Map<String, Produce> PRODUCE = Map.ofEntries(
			p("Cobblestone", "COBBLESTONE", "Cobblestone", 1), p("Obsidian", "OBSIDIAN", "Obsidian", 1),
			p("Glowstone", "GLOWSTONE_DUST", "Glowstone Dust", 3), p("Gravel", "GRAVEL", "Gravel", 1),
			p("Sand", "SAND", "Sand", 1), p("Clay", "CLAY_BALL", "Clay", 4), p("Ice", "ICE", "Ice", 1),
			p("Snow", "SNOW_BALL", "Snowball", 4), p("Coal", "COAL", "Coal", 1),
			p("Iron", "IRON_INGOT", "Iron Ingot", 1), p("Gold", "GOLD_INGOT", "Gold Ingot", 1),
			p("Diamond", "DIAMOND", "Diamond", 1), p("Lapis", "INK_SACK:4", "Lapis Lazuli", 6),
			p("Redstone", "REDSTONE", "Redstone", 4.5), p("Emerald", "EMERALD", "Emerald", 1),
			p("Quartz", "QUARTZ", "Nether Quartz", 1), p("End Stone", "ENDER_STONE", "End Stone", 1),
			p("Mithril", "MITHRIL_ORE", "Mithril", 2), p("Hard Stone", "HARD_STONE", "Hard Stone", 1),
			p("Wheat", "WHEAT", "Wheat", 1), p("Melon", "MELON", "Melon", 5), p("Pumpkin", "PUMPKIN", "Pumpkin", 1),
			p("Carrot", "CARROT_ITEM", "Carrot", 3), p("Potato", "POTATO_ITEM", "Potato", 3),
			p("Sugar Cane", "SUGAR_CANE", "Sugar Cane", 3), p("Cactus", "CACTUS", "Cactus", 3),
			p("Cocoa Beans", "INK_SACK:3", "Cocoa Beans", 4), p("Nether Wart", "NETHER_STALK", "Nether Wart", 3),
			p("Mushroom", "RED_MUSHROOM", "Red Mushroom", 1), p("Chicken", "RAW_CHICKEN", "Raw Chicken", 1),
			p("Cow", "RAW_BEEF", "Raw Beef", 1), p("Pig", "PORK", "Raw Porkchop", 1),
			p("Sheep", "MUTTON", "Mutton", 1), p("Rabbit", "RABBIT", "Raw Rabbit", 1),
			p("Zombie", "ROTTEN_FLESH", "Rotten Flesh", 1), p("Skeleton", "BONE", "Bone", 1),
			p("Spider", "STRING", "String", 1), p("Creeper", "SULPHUR", "Gunpowder", 1),
			p("Enderman", "ENDER_PEARL", "Ender Pearl", 1), p("Blaze", "BLAZE_ROD", "Blaze Rod", 1),
			p("Slime", "SLIME_BALL", "Slimeball", 1), p("Magma Cube", "MAGMA_CREAM", "Magma Cream", 1),
			p("Ghast", "GHAST_TEAR", "Ghast Tear", 1), p("Oak", "LOG", "Oak Wood", 1),
			p("Birch", "LOG:2", "Birch Wood", 1), p("Spruce", "LOG:1", "Spruce Wood", 1),
			p("Dark Oak", "LOG_2:1", "Dark Oak Wood", 1), p("Acacia", "LOG_2", "Acacia Wood", 1),
			p("Jungle", "LOG:3", "Jungle Wood", 1), p("Fishing", "RAW_FISH", "Raw Cod", 1),
			p("Revenant", "ROTTEN_FLESH", "Rotten Flesh", 3), p("Tarantula", "STRING", "String", 3),
			p("Voidling", "ENDER_PEARL", "Ender Pearl", 1), p("Flower", "YELLOW_FLOWER", "Dandelion", 1));

	static final List<Fuel> FUELS = List.of(
			new Fuel("Hyper Catalyst", 0, 4, 6), new Fuel("Catalyst", 0, 3, 3), new Fuel("Tasty Cheese", 0, 2, 1),
			new Fuel("Foul Flesh", 90, 1, 5), new Fuel("Hamster Wheel", 50, 1, 24),
			new Fuel("Plasma Bucket", 35, 1, 0), new Fuel("Everburning Flame", 35, 1, 0),
			new Fuel("Magma Bucket", 30, 1, 0), new Fuel("Enchanted Lava Bucket", 25, 1, 0),
			new Fuel("Solar Panel", 25, 1, 0), new Fuel("Enchanted Charcoal", 20, 1, 36),
			new Fuel("Enchanted Coal", 10, 1, 24), new Fuel("Enchanted Bread", 5, 1, 12),
			new Fuel("Block of Coal", 5, 1, 5), new Fuel("Coal", 5, 1, 0.5));

	/** Upgrade item name -> speed bonus in percent (0 = an upgrade that doesn't change speed). */
	static final Map<String, Double> UPGRADES = Map.of(
			"Flycatcher", 20.0, "Minion Expander", 5.0, "Diamond Spreading", 0.0,
			"Super Compactor 3000", 0.0, "Compactor", 0.0, "Enchanted Hopper", 0.0, "Budget Hopper", 0.0);

	private Minions() {
	}

	private static Map.Entry<String, Produce> p(String type, String id, String name, double n) {
		return Map.entry(type.toLowerCase(Locale.ROOT), new Produce(id, name, n));
	}

	/** "Cobblestone Minion XI" -> ["Cobblestone", "11"]; null if not a minion menu. */
	public static String[] title(String title) {
		Matcher m = TITLE.matcher(title.trim());
		if (!m.matches()) {
			return null;
		}
		int tier = TextUtil.parseLevel(m.group(2));
		return tier <= 0 ? null : new String[] {m.group(1).trim(), String.valueOf(tier)};
	}

	/** 11 -> "XI" (minion tiers go up to XII). */
	public static String roman(int n) {
		if (n <= 0 || n > 39) {
			return String.valueOf(n);
		}
		String[] tens = {"", "X", "XX", "XXX"};
		String[] ones = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX"};
		return tens[n / 10] + ones[n % 10];
	}

	public static Produce produce(String type) {
		return type == null ? null : PRODUCE.get(type.toLowerCase(Locale.ROOT));
	}

	/** Seconds between actions from a lore line, NaN if none. */
	public static double delay(List<String> lore) {
		for (String l : lore) {
			Matcher m = DELAY.matcher(l);
			if (m.find()) {
				return Double.parseDouble(m.group(1));
			}
		}
		return Double.NaN;
	}

	/** The fuel this item name is, or null (longest names are checked first). */
	public static Fuel fuel(String itemName) {
		for (Fuel f : FUELS) {
			if (itemName.contains(f.name())) {
				return f;
			}
		}
		return null;
	}

	/** Speed bonus of an upgrade, or NaN if the name isn't an upgrade. */
	public static double upgrade(String itemName) {
		for (var e : UPGRADES.entrySet()) {
			if (itemName.contains(e.getKey())) {
				return e.getValue();
			}
		}
		return Double.NaN;
	}

	/**
	 * Items per day: one harvest every two actions, the delay divided by (1 + speed bonus),
	 * times the fuel's drop multiplier.
	 */
	public static double itemsPerDay(double delaySec, double speedPercent, double multiplier, double perHarvest) {
		if (!(delaySec > 0) || !(perHarvest > 0)) {
			return Double.NaN;
		}
		double actionSec = delaySec / (1 + speedPercent / 100.0);
		return 86_400 / (actionSec * 2) * perHarvest * Math.max(1, multiplier);
	}

	/** Coins per day a fuel costs (0 for fuels that last forever). */
	public static double fuelPerDay(Fuel f, double price) {
		if (f == null || f.hours() <= 0 || Double.isNaN(price)) {
			return 0;
		}
		return price * 24 / f.hours();
	}

	/** Items per day measured from two storage counts; NaN if too little time passed or it went down. */
	public static double measured(int countBefore, long before, int countNow, long now) {
		long ms = now - before;
		if (ms < 5 * 60_000 || countNow < countBefore) {
			return Double.NaN;
		}
		return (countNow - countBefore) * 86_400_000.0 / ms;
	}
}
