package dev.senlxng.skyblockmod.mining;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Reads routes people share from other mods, pure Java. One paste may hold several routes.
 * <ul>
 * <li>Skyblocker: {@code [Skyblocker-Waypoint-Data-V1]} + base64(gzip(JSON list of groups))</li>
 * <li>Skytils: {@code <Skytils-Waypoint-Data>(V1):} + base64(gzip(JSON with "categories"))</li>
 * <li>ColeWeight / Soopy / SkyHanni: a JSON list of {x, y, z, options.name}</li>
 * <li>Plain "x y z" lines</li>
 * </ul>
 * Waypointer's own {@code WP:} codes use a private packing; we say how to turn them into one of
 * the formats above instead of guessing.
 */
public final class RouteImport {
	public static final String SKYBLOCKER = "[Skyblocker-Waypoint-Data-V1]";
	public static final String SKYTILS = "<Skytils-Waypoint-Data>";
	private static final int MAX_UNPACKED = 4 << 20;

	/** Skyblocker / Skytils island ids -> our island names. */
	private static final Map<String, String> ISLANDS = Map.ofEntries(
			Map.entry("mining_3", "Dwarven Mines"),
			Map.entry("mining_2", "Deep Caverns"),
			Map.entry("mining_1", "Gold Mine"),
			Map.entry("crystal_hollows", "Crystal Hollows"),
			Map.entry("mineshaft", "Mineshaft"),
			Map.entry("hub", "Hub"),
			Map.entry("crimson_isle", "Crimson Isle"),
			Map.entry("foraging_1", "The Park"),
			Map.entry("garden", "Garden"),
			Map.entry("dynamic", "Private Island"),
			Map.entry("winter", "Jerry's Workshop"),
			Map.entry("rift", "The Rift"),
			Map.entry("combat_3", "The End"),
			Map.entry("combat_1", "Spider's Den"));

	/** What was read: the routes, or why nothing was. */
	public record Result(List<MiningRoute> routes, String problem) {
		public boolean ok() {
			return !routes.isEmpty();
		}
	}

	private RouteImport() {
	}

	public static Result read(String text) {
		if (text == null || text.isBlank()) {
			return fail("The clipboard is empty. Copy a route first.");
		}
		String t = text.trim();
		if (t.startsWith("WP:") || t.startsWith("WPL:")) {
			return fail("That's a Waypointer code. Paste it into waypointermod.com/converter, pick Skyblocker as the "
					+ "output, copy that and import again.");
		}
		try {
			int sb = t.indexOf(SKYBLOCKER);
			if (sb >= 0) {
				return groups(JsonParser.parseString(unpack(t.substring(sb + SKYBLOCKER.length()))), "pos", "waypoints");
			}
			int st = t.indexOf(SKYTILS);
			if (st >= 0) {
				String rest = t.substring(st + SKYTILS.length());
				int colon = rest.indexOf(':');
				JsonElement e = JsonParser.parseString(unpack(rest.substring(colon + 1)));
				JsonElement cats = e.isJsonObject() ? e.getAsJsonObject().get("categories") : e;
				return groups(cats, null, "waypoints");
			}
		} catch (RuntimeException | IOException e) {
			return fail("That route code is broken or cut off. Copy the whole code and try again.");
		}
		MiningRoute r = MiningRoute.importText(t);
		return r == null ? fail("No route found. Supported: Skyblocker, Skytils, ColeWeight/SkyHanni lists, or x y z lines.")
				: new Result(List.of(r), "");
	}

	private static Result fail(String why) {
		return new Result(List.of(), why);
	}

	/** base64 (gzip or plain) -> text. */
	static String unpack(String b64) throws IOException {
		byte[] raw = Base64.getDecoder().decode(b64.replaceAll("\\s", ""));
		if (raw.length > 1 && (raw[0] & 0xFF) == 0x1F && (raw[1] & 0xFF) == 0x8B) {
			try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(raw))) {
				byte[] out = in.readNBytes(MAX_UNPACKED);
				return new String(out, StandardCharsets.UTF_8);
			}
		}
		return new String(raw, StandardCharsets.UTF_8);
	}

	/** A JSON list of groups, each with a name, island and its points. */
	private static Result groups(JsonElement e, String posKey, String listKey) {
		List<MiningRoute> out = new ArrayList<>();
		JsonArray arr = e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
		if (e != null && e.isJsonObject()) {
			arr.add(e);
		}
		for (JsonElement ge : arr) {
			if (!ge.isJsonObject()) {
				continue;
			}
			JsonObject g = ge.getAsJsonObject();
			MiningRoute r = new MiningRoute();
			r.name = str(g, "name").trim();
			r.island = ISLANDS.getOrDefault(str(g, "island").toLowerCase(Locale.ROOT), "");
			if (g.has("ordered") && g.get("ordered").isJsonPrimitive()) {
				r.ordered = g.get("ordered").getAsBoolean();
			}
			JsonElement list = g.get(listKey);
			if (list == null || !list.isJsonArray()) {
				continue;
			}
			for (JsonElement we : list.getAsJsonArray()) {
				if (!we.isJsonObject()) {
					continue;
				}
				JsonObject w = we.getAsJsonObject();
				try {
					int x, y, z;
					if (posKey != null && w.has(posKey) && w.get(posKey).isJsonArray()) {
						JsonArray p = w.getAsJsonArray(posKey);
						x = (int) Math.floor(p.get(0).getAsDouble());
						y = (int) Math.floor(p.get(1).getAsDouble());
						z = (int) Math.floor(p.get(2).getAsDouble());
					} else {
						x = (int) Math.floor(w.get("x").getAsDouble());
						y = (int) Math.floor(w.get("y").getAsDouble());
						z = (int) Math.floor(w.get("z").getAsDouble());
					}
					r.add(x, y, z, str(w, "name"));
				} catch (RuntimeException ignored) {
					// a point without numbers: skip it
				}
			}
			if (r.size() > 0) {
				out.add(r);
			}
		}
		return out.isEmpty() ? fail("That code has no points in it.") : new Result(out, "");
	}

	private static String str(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
	}
}
