package dev.senlxng.skyblockmod.npc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Where NPCs are, per island. Filled automatically as you see NPCs, and editable: in the
 * config file (modules.npc_highlight.data.npcs) or with {@code /polychrome waypoint}.
 * Entries marked as waypoint are shown on the HUD and in the world. Pure Java.
 */
public final class NpcLocations {
	public static final int MAX = 500;
	/** An NPC counts as moved (and its spot updated) if it is this many blocks away. */
	private static final double MOVE_SQ = 2 * 2;

	public static final class Entry {
		public final String name;
		public final String island;
		public double x;
		public double y;
		public double z;
		public boolean waypoint;

		public Entry(String name, String island, double x, double y, double z, boolean waypoint) {
			this.name = name;
			this.island = island;
			this.x = x;
			this.y = y;
			this.z = z;
			this.waypoint = waypoint;
		}
	}

	private final List<Entry> entries = new ArrayList<>();
	private final List<Entry> view = Collections.unmodifiableList(entries);
	private boolean dirty;

	public List<Entry> all() {
		return view;
	}

	/** Records that an NPC was seen here. Returns true if something changed. */
	public boolean learn(String name, String island, double x, double y, double z) {
		Entry e = find(name, island);
		if (e != null) {
			double dx = e.x - x;
			double dy = e.y - y;
			double dz = e.z - z;
			if (dx * dx + dy * dy + dz * dz < MOVE_SQ) {
				return false;
			}
			e.x = x;
			e.y = y;
			e.z = z;
		} else {
			if (entries.size() >= MAX) {
				return false;
			}
			entries.add(new Entry(name, island, x, y, z, false));
		}
		dirty = true;
		return true;
	}

	/** Case-insensitive; an empty island matches any island. */
	public Entry find(String name, String island) {
		for (Entry e : entries) {
			if (e.name.equalsIgnoreCase(name) && (island.isEmpty() || e.island.equalsIgnoreCase(island))) {
				return e;
			}
		}
		return null;
	}

	/** Entries whose name contains {@code query} (case-insensitive) on this island. */
	public List<Entry> search(String query, String island) {
		String q = query.toLowerCase(Locale.ROOT);
		List<Entry> out = new ArrayList<>();
		for (Entry e : entries) {
			if (e.name.toLowerCase(Locale.ROOT).contains(q) && (island.isEmpty() || e.island.equalsIgnoreCase(island))) {
				out.add(e);
			}
		}
		return out;
	}

	public Entry add(String name, String island, double x, double y, double z, boolean waypoint) {
		Entry e = find(name, island);
		if (e == null) {
			e = new Entry(name, island, x, y, z, waypoint);
			entries.add(e);
		} else {
			e.x = x;
			e.y = y;
			e.z = z;
			e.waypoint = waypoint;
		}
		dirty = true;
		return e;
	}

	public boolean remove(Entry e) {
		dirty |= entries.remove(e);
		return dirty;
	}

	public void markDirty() {
		dirty = true;
	}

	/** True once after a change (for saving). */
	public boolean takeDirty() {
		boolean d = dirty;
		dirty = false;
		return d;
	}

	public void clear() {
		entries.clear();
	}

	public JsonArray toJson() {
		JsonArray a = new JsonArray();
		for (Entry e : entries) {
			JsonObject o = new JsonObject();
			o.addProperty("name", e.name);
			o.addProperty("island", e.island);
			o.addProperty("x", Math.round(e.x * 10) / 10.0);
			o.addProperty("y", Math.round(e.y * 10) / 10.0);
			o.addProperty("z", Math.round(e.z * 10) / 10.0);
			o.addProperty("waypoint", e.waypoint);
			a.add(o);
		}
		return a;
	}

	/** Loads entries; bad ones are skipped. */
	public void fromJson(JsonElement el) {
		entries.clear();
		if (el == null || !el.isJsonArray()) {
			return;
		}
		for (JsonElement item : el.getAsJsonArray()) {
			if (!item.isJsonObject() || entries.size() >= MAX) {
				continue;
			}
			JsonObject o = item.getAsJsonObject();
			try {
				String name = o.get("name").getAsString().trim();
				if (name.isEmpty()) {
					continue;
				}
				String island = o.has("island") ? o.get("island").getAsString() : "";
				entries.add(new Entry(name, island, o.get("x").getAsDouble(), o.get("y").getAsDouble(),
						o.get("z").getAsDouble(), o.has("waypoint") && o.get("waypoint").getAsBoolean()));
			} catch (RuntimeException ignored) {
				// skip a broken entry, keep the rest
			}
		}
	}
}
