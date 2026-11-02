package dev.senlxng.skyblockmod.carpentry;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Carpentry XP per crafted item, <b>learned</b> from your own crafts: when you take an item
 * out of a crafting result slot and a "+N Carpentry" XP message follows within a moment, that
 * item gives N XP per craft. Then every learned item is ranked by XP per coin (ingredient
 * cost from bazaar prices). No built-in XP numbers, so nothing is guessed. Pure Java.
 */
public final class CarpentryXp {
	/** XP must arrive this soon after the craft to count for it. */
	public static final long WINDOW_MS = 2_000;

	private final Map<String, Double> xpPerItem = new HashMap<>();
	private String pendingId;
	private int pendingCount;
	private long pendingAt;

	public record Row(String id, double xp, double cost, double xpPerCoin) {
	}

	/** You took {@code count} of item {@code id} out of a crafting result slot. */
	public void crafted(String id, int count, long now) {
		pendingId = id;
		pendingCount = Math.max(1, count);
		pendingAt = now;
	}

	/** A "+N Carpentry" XP gain. Returns the item it was learned for, or null. */
	public String xpGained(double xp, long now) {
		if (pendingId == null || now - pendingAt > WINDOW_MS || !(xp > 0)) {
			return null;
		}
		String id = pendingId;
		xpPerItem.put(id, xp / pendingCount);
		pendingId = null;
		return id;
	}

	public void put(String id, double xpEach) {
		xpPerItem.put(id, xpEach);
	}

	public double xpFor(String id) {
		Double v = xpPerItem.get(id);
		return v == null ? Double.NaN : v;
	}

	public int size() {
		return xpPerItem.size();
	}

	/**
	 * Learned items sorted by XP per coin (best first). {@code costEach} gives what one
	 * crafted item costs (NaN = no price yet; those are left out).
	 */
	public List<Row> ranked(ToDoubleFunction<String> costEach) {
		List<Row> rows = new ArrayList<>();
		for (var e : xpPerItem.entrySet()) {
			double cost = costEach.applyAsDouble(e.getKey());
			if (Double.isNaN(cost) || cost <= 0) {
				continue;
			}
			rows.add(new Row(e.getKey(), e.getValue(), cost, e.getValue() / cost));
		}
		rows.sort(Comparator.comparingDouble(Row::xpPerCoin).reversed());
		return rows;
	}

	public void clear() {
		xpPerItem.clear();
		pendingId = null;
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		xpPerItem.forEach(o::addProperty);
		return o;
	}

	public void fromJson(JsonElement el) {
		xpPerItem.clear();
		if (el == null || !el.isJsonObject()) {
			return;
		}
		for (var e : el.getAsJsonObject().entrySet()) {
			try {
				xpPerItem.put(e.getKey(), e.getValue().getAsDouble());
			} catch (RuntimeException ignored) {
				// skip a broken entry
			}
		}
	}
}
