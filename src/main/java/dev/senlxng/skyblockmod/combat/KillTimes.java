package dev.senlxng.skyblockmod.combat;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/** Your fastest boss kill per boss name ("Revenant Horror IV"). Pure Java; times in ms. */
public final class KillTimes {
	private final Map<String, Long> best = new HashMap<>();

	/** Records a kill; returns true if it's a new best. */
	public boolean record(String boss, long ms) {
		if (boss == null || ms <= 0) {
			return false;
		}
		Long old = best.get(boss);
		if (old == null || ms < old) {
			best.put(boss, ms);
			return true;
		}
		return false;
	}

	/** Best time in ms, or -1. */
	public long best(String boss) {
		return best.getOrDefault(boss, -1L);
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		best.forEach(o::addProperty);
		return o;
	}

	public void fromJson(JsonObject o) {
		best.clear();
		if (o != null) {
			for (String k : o.keySet()) {
				best.put(k, o.get(k).getAsLong());
			}
		}
	}
}
