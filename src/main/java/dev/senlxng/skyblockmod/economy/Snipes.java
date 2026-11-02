package dev.senlxng.skyblockmod.economy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Auction "snipes": items whose lowest BIN right now is far below their usual (average)
 * price. Only finds and reports; buying is always up to you. Each item is reported at most
 * once per cooldown. Pure Java. The price lists come from PriceService (refreshed every
 * minute), so a deal may already be gone.
 */
public final class Snipes {
	public record Deal(String id, double lowestBin, double average, double profit, double percentOff) {
	}

	private final Map<String, Long> lastReported = new HashMap<>();

	/**
	 * Deals in the lists, biggest profit first, at most {@code max}.
	 *
	 * @param minPercent  lowest BIN at least this many percent under the average
	 * @param minProfit   and at least this many coins under it
	 * @param watch       if not empty, only these ids
	 */
	public List<Deal> scan(Map<String, Double> lowestBin, Map<String, Double> average, double minPercent,
			double minProfit, Set<String> watch, long now, long cooldownMs, int max) {
		List<Deal> deals = new ArrayList<>();
		for (var e : lowestBin.entrySet()) {
			String id = e.getKey();
			if (!watch.isEmpty() && !watch.contains(id)) {
				continue;
			}
			Double avg = average.get(id);
			double bin = e.getValue();
			if (avg == null || !(avg > 0) || !(bin > 0)) {
				continue;
			}
			double profit = avg - bin;
			double off = profit / avg * 100;
			if (off < minPercent || profit < minProfit) {
				continue;
			}
			Long last = lastReported.get(id);
			if (last != null && now - last < cooldownMs) {
				continue;
			}
			deals.add(new Deal(id, bin, avg, profit, off));
		}
		deals.sort((a, b) -> Double.compare(b.profit(), a.profit()));
		if (deals.size() > max) {
			deals = new ArrayList<>(deals.subList(0, max));
		}
		for (Deal d : deals) {
			lastReported.put(d.id(), now);
		}
		return deals;
	}

	public void clear() {
		lastReported.clear();
	}
}
