package dev.senlxng.skyblockmod.garden;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Farming Fortune: what an item gives (read from its tooltip) and simple upgrade ideas for
 * the held tool. Pure Java.
 *
 * <p>Upgrade values are the well-known ones (Harvesting and Sunder +12.5 per level, Turbo
 * +5 crop fortune per level); costs come from the bazaar price of the next book.
 */
public final class Fortune {
	private static final Pattern LINE = Pattern.compile("^([A-Za-z ]+) Fortune: \\+?([\\d,.]+)");

	/** One possible upgrade: what it is, fortune gained and what it costs. */
	public record Upgrade(String name, double fortune, double cost) {
		public double coinsPerFortune() {
			return cost / fortune;
		}
	}

	/** A price for an enchanted book (enchant id, level), NaN if unknown. */
	public interface BookPrice {
		double price(String enchant, int level);
	}

	private Fortune() {
	}

	/** {farming fortune, fortune for {@code crop}} from an item's lore lines (no colour codes). */
	public static double[] ofItem(List<String> lore, Crop crop) {
		double farming = 0;
		double cropOnly = 0;
		for (String raw : lore) {
			Matcher m = LINE.matcher(raw.trim());
			if (!m.find()) {
				continue;
			}
			double v;
			try {
				v = Double.parseDouble(m.group(2).replace(",", ""));
			} catch (NumberFormatException e) {
				continue;
			}
			String kind = m.group(1).trim();
			if (kind.equals("Farming")) {
				farming += v;
			} else if (crop != null && Crop.find(kind) == crop) {
				cropOnly += v;
			}
		}
		return new double[] {farming, cropOnly};
	}

	private static boolean hoeCrop(Crop c) {
		return c == Crop.WHEAT || c == Crop.CARROT || c == Crop.POTATO || c == Crop.SUGAR_CANE
				|| c == Crop.NETHER_WART || c == Crop.MUSHROOM;
	}

	private static boolean axeCrop(Crop c) {
		return c == Crop.MELON || c == Crop.PUMPKIN || c == Crop.COCOA;
	}

	/** Next-level enchant upgrades for a tool made for {@code crop}, cheapest per fortune first. */
	public static List<Upgrade> upgrades(Map<String, Integer> enchants, Crop crop, BookPrice prices) {
		List<Upgrade> out = new ArrayList<>();
		if (crop == null) {
			return out;
		}
		if (hoeCrop(crop)) {
			add(out, enchants, "harvesting", "Harvesting", 6, 12.5, prices);
		}
		if (axeCrop(crop)) {
			add(out, enchants, "sunder", "Sunder", 6, 12.5, prices);
		}
		add(out, enchants, crop.turboEnchant, "Turbo-" + crop.displayName, 5, 5, prices);
		out.sort((a, b) -> Double.compare(a.coinsPerFortune(), b.coinsPerFortune()));
		return out;
	}

	private static void add(List<Upgrade> out, Map<String, Integer> enchants, String id, String name, int max,
			double perLevel, BookPrice prices) {
		int level = enchants.getOrDefault(id, 0);
		if (level >= max) {
			return;
		}
		double cost = prices.price(id, level + 1);
		if (Double.isNaN(cost) || cost <= 0) {
			return;
		}
		out.add(new Upgrade(name + " " + level + " → " + (level + 1), perLevel, cost));
	}
}
