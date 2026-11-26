package dev.senlxng.skyblockmod.mining;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A mining route, pure Java: blocks to Etherwarp / AOTV to, in order (the route loops from the
 * last back to the first). Made by marking blocks in game; saved by name with the island it
 * belongs to. Exports to the ColeWeight / Skyblocker style JSON list
 * ({@code [{"x":..,"y":..,"z":..,"r":0,"g":1,"b":0,"options":{"name":1}}]}) and imports that or
 * plain "x y z" / "x, y, z" lines.
 */
public final class MiningRoute {
	public static final int MAX_POINTS = 500;
	private static final Pattern XYZ = Pattern.compile("(-?\\d+)[\\s,;:]+(-?\\d+)[\\s,;:]+(-?\\d+)");

	/** Saved name; empty = not saved yet. */
	public String name = "";
	/** Island it was made on ("Crystal Hollows"); empty = shown anywhere. */
	public String island = "";
	private final List<int[]> points = new ArrayList<>();

	public int size() {
		return points.size();
	}

	public int x(int i) {
		return points.get(i)[0];
	}

	public int y(int i) {
		return points.get(i)[1];
	}

	public int z(int i) {
		return points.get(i)[2];
	}

	public int indexOf(int x, int y, int z) {
		for (int i = 0; i < points.size(); i++) {
			int[] p = points.get(i);
			if (p[0] == x && p[1] == y && p[2] == z) {
				return i;
			}
		}
		return -1;
	}

	/** Adds the block at the end, or removes it if it's already in the route. Returns true if added. */
	public boolean toggle(int x, int y, int z) {
		int i = indexOf(x, y, z);
		if (i >= 0) {
			points.remove(i);
			return false;
		}
		return add(x, y, z);
	}

	/** Adds at the end (false if full). */
	public boolean add(int x, int y, int z) {
		if (points.size() >= MAX_POINTS) {
			return false;
		}
		points.add(new int[] {x, y, z});
		return true;
	}

	/** Removes the last point; false if there was none. */
	public boolean removeLast() {
		if (points.isEmpty()) {
			return false;
		}
		points.remove(points.size() - 1);
		return true;
	}

	public void clearPoints() {
		points.clear();
	}

	/**
	 * The point you're at: the closest one whose block centre is within {@code maxDist} of
	 * (px, py, pz) (you stand on top of it after a teleport), else -1.
	 */
	public int nearest(double px, double py, double pz, double maxDist) {
		int best = -1;
		double bestSq = maxDist * maxDist;
		for (int i = 0; i < points.size(); i++) {
			int[] p = points.get(i);
			double dx = p[0] + 0.5 - px;
			double dy = p[1] + 1 - py;
			double dz = p[2] + 0.5 - pz;
			double d = dx * dx + dy * dy + dz * dz;
			if (d <= bestSq) {
				bestSq = d;
				best = i;
			}
		}
		return best;
	}

	/** The point after {@code i}, going round. */
	public int next(int i) {
		return points.isEmpty() ? -1 : (i + 1) % points.size();
	}

	public MiningRoute copy(String newName) {
		MiningRoute r = new MiningRoute();
		r.name = newName;
		r.island = island;
		for (int[] p : points) {
			r.points.add(p.clone());
		}
		return r;
	}

	// ---- Saving (config) ----

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("name", name);
		o.addProperty("island", island);
		JsonArray a = new JsonArray();
		for (int[] p : points) {
			JsonArray xyz = new JsonArray();
			xyz.add(p[0]);
			xyz.add(p[1]);
			xyz.add(p[2]);
			a.add(xyz);
		}
		o.add("points", a);
		return o;
	}

	/** Reads a saved route; broken entries are skipped. */
	public static MiningRoute fromJson(JsonObject o) {
		MiningRoute r = new MiningRoute();
		if (o == null) {
			return r;
		}
		r.name = string(o, "name");
		r.island = string(o, "island");
		if (o.has("points") && o.get("points").isJsonArray()) {
			for (JsonElement e : o.getAsJsonArray("points")) {
				if (e.isJsonArray() && e.getAsJsonArray().size() == 3) {
					JsonArray xyz = e.getAsJsonArray();
					try {
						r.add(xyz.get(0).getAsInt(), xyz.get(1).getAsInt(), xyz.get(2).getAsInt());
					} catch (RuntimeException ignored) {
						// not numbers: skip
					}
				}
			}
		}
		return r;
	}

	// ---- Sharing (clipboard) ----

	/** ColeWeight / Skyblocker style: a JSON list of points numbered from 1. */
	public String export() {
		JsonArray a = new JsonArray();
		for (int i = 0; i < points.size(); i++) {
			int[] p = points.get(i);
			JsonObject o = new JsonObject();
			o.addProperty("x", p[0]);
			o.addProperty("y", p[1]);
			o.addProperty("z", p[2]);
			o.addProperty("r", 0);
			o.addProperty("g", 1);
			o.addProperty("b", 0);
			JsonObject opt = new JsonObject();
			opt.addProperty("name", i + 1);
			o.add("options", opt);
			a.add(o);
		}
		return a.toString();
	}

	/**
	 * Reads a route someone shared: the JSON list (sorted by its "name" numbers when they are
	 * numbers), or lines of three numbers. Null if nothing usable was found.
	 */
	public static MiningRoute importText(String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		MiningRoute r = new MiningRoute();
		String t = text.trim();
		if (t.startsWith("[")) {
			try {
				JsonArray a = JsonParser.parseString(t).getAsJsonArray();
				List<double[]> withOrder = new ArrayList<>();
				for (int i = 0; i < a.size(); i++) {
					if (!a.get(i).isJsonObject()) {
						continue;
					}
					JsonObject o = a.get(i).getAsJsonObject();
					if (!o.has("x") || !o.has("y") || !o.has("z")) {
						continue;
					}
					double order = i;
					if (o.has("options") && o.get("options").isJsonObject() && o.getAsJsonObject("options").has("name")) {
						try {
							order = Double.parseDouble(o.getAsJsonObject("options").get("name").getAsString().trim());
						} catch (RuntimeException e) {
							order = i;
						}
					}
					withOrder.add(new double[] {order, i, Math.floor(o.get("x").getAsDouble()),
							Math.floor(o.get("y").getAsDouble()), Math.floor(o.get("z").getAsDouble())});
				}
				withOrder.sort((p, q) -> p[0] != q[0] ? Double.compare(p[0], q[0]) : Double.compare(p[1], q[1]));
				for (double[] p : withOrder) {
					r.add((int) p[2], (int) p[3], (int) p[4]);
				}
			} catch (RuntimeException e) {
				return null;
			}
		} else {
			for (String line : t.split("\\R")) {
				Matcher m = XYZ.matcher(line);
				if (m.find()) {
					r.add(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
				}
			}
		}
		return r.size() == 0 ? null : r;
	}

	private static String string(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
	}
}
