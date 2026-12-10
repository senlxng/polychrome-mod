package dev.senlxng.skyblockmod.mining;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The built-in route library (pure; the module loads {@code assets/polychrome/routes/library.json}).
 * Routes the community shared, converted to our format, each with its group ("Glacite
 * Mineshafts"), Mineshaft code and who made it. Library routes are never changed in place:
 * editing one makes your own copy.
 */
public final class RouteLibrary {
	/** One entry: the route plus where it shows in the Routes menu. */
	public record Entry(String id, String group, MiningRoute route) {
	}

	private final List<Entry> entries;

	private RouteLibrary(List<Entry> entries) {
		this.entries = Collections.unmodifiableList(entries);
	}

	public static RouteLibrary empty() {
		return new RouteLibrary(new ArrayList<>());
	}

	/** Reads the library file; broken entries are skipped (never throws). */
	public static RouteLibrary parse(String json) {
		List<Entry> out = new ArrayList<>();
		try {
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			for (JsonElement e : root.getAsJsonArray("routes")) {
				if (!e.isJsonObject()) {
					continue;
				}
				JsonObject o = e.getAsJsonObject();
				MiningRoute r = MiningRoute.fromJson(o);
				String id = o.has("id") ? o.get("id").getAsString() : "";
				if (r.size() == 0 || id.isEmpty()) {
					continue;
				}
				r.libraryId = id;
				String group = o.has("group") ? o.get("group").getAsString() : "Other";
				out.add(new Entry(id, group, r));
			}
		} catch (RuntimeException ignored) {
			// a broken file: an empty library
		}
		return new RouteLibrary(out);
	}

	public List<Entry> entries() {
		return entries;
	}

	public Entry byId(String id) {
		for (Entry e : entries) {
			if (e.id.equals(id)) {
				return e;
			}
		}
		return null;
	}

	/** The library route for a Mineshaft type (exact type first, then a crystal route), or null. */
	public MiningRoute forShaft(String code) {
		MiningRoute best = null;
		int bestScore = 0;
		for (Entry e : entries) {
			int s = Mineshafts.fitScore(e.route.area, code);
			if (s > bestScore) {
				bestScore = s;
				best = e.route;
			}
		}
		return best;
	}
}
