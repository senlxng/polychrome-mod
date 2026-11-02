package dev.senlxng.skyblockmod.economy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Craft flips, pure Java: for every item whose recipe we've looked at, what the ingredients
 * cost to buy and what the result sells for. {@link #best} ranks them by profit.
 */
public final class CraftFlips {
	public record Flip(String id, double cost, double sell, double profit, double percent) {
	}

	private final Map<String, Flip> known = new HashMap<>();

	/** Records one item (NaN cost or sell = forget it). Returns the flip or null. */
	public Flip put(String id, double cost, double sell) {
		if (Double.isNaN(cost) || Double.isNaN(sell) || cost <= 0) {
			known.remove(id);
			return null;
		}
		Flip f = new Flip(id, cost, sell, sell - cost, (sell - cost) / cost * 100);
		known.put(id, f);
		return f;
	}

	public Flip get(String id) {
		return known.get(id);
	}

	public int size() {
		return known.size();
	}

	/** Profitable flips, biggest profit first, those with at least {@code minProfit}. */
	public List<Flip> best(double minProfit, int max) {
		List<Flip> out = new ArrayList<>();
		for (Flip f : known.values()) {
			if (f.profit() >= minProfit) {
				out.add(f);
			}
		}
		out.sort(Comparator.comparingDouble(Flip::profit).reversed());
		return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
	}

	public void clear() {
		known.clear();
	}
}
