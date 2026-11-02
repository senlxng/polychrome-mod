package dev.senlxng.skyblockmod.foraging;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/**
 * How long chopped trees take to grow back, learned per island from what you see (a log you
 * broke becoming a log again). A running average. Pure Java; times in ms.
 */
public final class RegrowTimes {
	private static final int MAX_WEIGHT = 50;
	private final Map<String, double[]> avg = new HashMap<>(); // island -> {ms, count}

	public void learn(String island, long ms) {
		if (ms < 500 || ms > 30 * 60_000) {
			return; // not a regrow
		}
		double[] a = avg.computeIfAbsent(island, k -> new double[2]);
		double n = Math.min(a[1], MAX_WEIGHT);
		a[0] = (a[0] * n + ms) / (n + 1);
		a[1] = n + 1;
	}

	/** Average regrow time on this island in ms, -1 if not learned yet. */
	public long expected(String island) {
		double[] a = avg.get(island);
		return a == null ? -1 : Math.round(a[0]);
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		avg.forEach((k, a) -> {
			JsonObject e = new JsonObject();
			e.addProperty("ms", a[0]);
			e.addProperty("n", a[1]);
			o.add(k, e);
		});
		return o;
	}

	public void fromJson(JsonObject o) {
		avg.clear();
		if (o != null) {
			for (String k : o.keySet()) {
				JsonObject e = o.getAsJsonObject(k);
				avg.put(k, new double[] {e.get("ms").getAsDouble(), e.get("n").getAsDouble()});
			}
		}
	}
}
