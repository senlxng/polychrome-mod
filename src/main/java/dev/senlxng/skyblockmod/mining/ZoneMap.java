package dev.senlxng.skyblockmod.mining;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Where each named zone is, learned while you walk around ("⏣ Lava Springs" on the
 * scoreboard + your position). A running average, so it settles near the middle of the
 * places you've been in that zone. Keyed by island + zone. Pure Java.
 */
public final class ZoneMap {
	private static final int MAX_WEIGHT = 200;

	private static final class Spot {
		double x;
		double y;
		double z;
		int n;
	}

	private final Map<String, Spot> spots = new HashMap<>();
	private boolean dirty;

	private static String key(String island, String zone) {
		return island.toLowerCase(Locale.ROOT) + "|" + zone.toLowerCase(Locale.ROOT);
	}

	public void learn(String island, String zone, double x, double y, double z) {
		if (zone == null || zone.isBlank()) {
			return;
		}
		Spot s = spots.computeIfAbsent(key(island, zone), k -> new Spot());
		int n = Math.min(s.n, MAX_WEIGHT);
		s.x = (s.x * n + x) / (n + 1);
		s.y = (s.y * n + y) / (n + 1);
		s.z = (s.z * n + z) / (n + 1);
		s.n = n + 1;
		dirty = true;
	}

	/** {x, y, z} of a zone, or null if never visited. */
	public double[] find(String island, String zone) {
		Spot s = spots.get(key(island, zone));
		return s == null ? null : new double[] {s.x, s.y, s.z};
	}

	public int size() {
		return spots.size();
	}

	public boolean takeDirty() {
		boolean d = dirty;
		dirty = false;
		return d;
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		for (Map.Entry<String, Spot> e : spots.entrySet()) {
			JsonObject s = new JsonObject();
			s.addProperty("x", Math.round(e.getValue().x * 10) / 10.0);
			s.addProperty("y", Math.round(e.getValue().y * 10) / 10.0);
			s.addProperty("z", Math.round(e.getValue().z * 10) / 10.0);
			s.addProperty("n", e.getValue().n);
			o.add(e.getKey(), s);
		}
		return o;
	}

	public void fromJson(JsonObject o) {
		spots.clear();
		if (o == null) {
			return;
		}
		for (String k : o.keySet()) {
			if (!o.get(k).isJsonObject()) {
				continue;
			}
			JsonObject j = o.getAsJsonObject(k);
			Spot s = new Spot();
			s.x = j.get("x").getAsDouble();
			s.y = j.get("y").getAsDouble();
			s.z = j.get("z").getAsDouble();
			s.n = j.has("n") ? j.get("n").getAsInt() : 1;
			spots.put(k, s);
		}
	}
}
