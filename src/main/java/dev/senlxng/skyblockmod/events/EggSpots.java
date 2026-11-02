package dev.senlxng.skyblockmod.events;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Hoppity egg spots, learned: where you stood when you found an egg, per island. Spots
 * closer than 4 blocks count as the same. Pure Java.
 */
public final class EggSpots {
	public record Spot(String island, double x, double y, double z) {
	}

	private final List<Spot> spots = new ArrayList<>();

	/** Records a spot; returns false if one was already there. */
	public boolean add(String island, double x, double y, double z) {
		if (near(island, x, y, z) != null) {
			return false;
		}
		spots.add(new Spot(island, x, y, z));
		return true;
	}

	/** A known spot within 4 blocks, or null. */
	public Spot near(String island, double x, double y, double z) {
		for (Spot s : spots) {
			double dx = s.x() - x;
			double dy = s.y() - y;
			double dz = s.z() - z;
			if (s.island().equals(island) && dx * dx + dy * dy + dz * dz < 16) {
				return s;
			}
		}
		return null;
	}

	public List<Spot> on(String island) {
		List<Spot> out = new ArrayList<>();
		for (Spot s : spots) {
			if (s.island().equals(island)) {
				out.add(s);
			}
		}
		return out;
	}

	public int size() {
		return spots.size();
	}

	public void clear() {
		spots.clear();
	}

	public JsonArray toJson() {
		JsonArray a = new JsonArray();
		for (Spot s : spots) {
			JsonObject o = new JsonObject();
			o.addProperty("i", s.island());
			o.addProperty("x", s.x());
			o.addProperty("y", s.y());
			o.addProperty("z", s.z());
			a.add(o);
		}
		return a;
	}

	public void fromJson(JsonElement el) {
		spots.clear();
		if (el == null || !el.isJsonArray()) {
			return;
		}
		for (JsonElement e : el.getAsJsonArray()) {
			try {
				JsonObject o = e.getAsJsonObject();
				spots.add(new Spot(o.get("i").getAsString(), o.get("x").getAsDouble(), o.get("y").getAsDouble(),
						o.get("z").getAsDouble()));
			} catch (RuntimeException ignored) {
				// skip a broken entry
			}
		}
	}
}
