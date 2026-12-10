package dev.senlxng.skyblockmod.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A profile's Garden from Hypixel's {@code /v2/skyblock/garden?profile=<id>} answer (0.5.26-alpha).
 * Pure; missing parts stay -1 / empty, nothing throws.
 */
public final class ProfileGarden {
	/** Cumulative Garden XP for levels 2..15 (from the wiki; unverified live). */
	private static final long[] LEVELS = {70, 140, 280, 520, 1_120, 2_620, 4_620, 7_120, 10_120, 20_120, 30_120,
			40_120, 50_120, 60_120};

	public double experience = -1;
	public int level = -1;
	public int plots = -1;
	public int visitorsServed = -1;
	public int uniqueVisitors = -1;
	/** Crop ("WHEAT") -> Crop Upgrade level. */
	public final Map<String, Integer> cropUpgrades = new LinkedHashMap<>();
	/** Composter upgrade ("speed") -> level. */
	public final Map<String, Integer> composter = new LinkedHashMap<>();
	public boolean found;

	private ProfileGarden() {
	}

	public static ProfileGarden parse(String json) {
		ProfileGarden g = new ProfileGarden();
		if (json == null) {
			return g;
		}
		try {
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			JsonObject garden = root.has("garden") && root.get("garden").isJsonObject() ? root.getAsJsonObject("garden") : null;
			if (garden == null) {
				return g;
			}
			g.found = true;
			if (garden.has("garden_experience")) {
				g.experience = garden.get("garden_experience").getAsDouble();
				g.level = level(g.experience);
			}
			if (garden.has("unlocked_plots_ids") && garden.get("unlocked_plots_ids").isJsonArray()) {
				g.plots = garden.getAsJsonArray("unlocked_plots_ids").size();
			}
			JsonObject com = garden.has("commission_data") && garden.get("commission_data").isJsonObject()
					? garden.getAsJsonObject("commission_data") : null;
			if (com != null) {
				if (com.has("total_completed")) {
					g.visitorsServed = com.get("total_completed").getAsInt();
				}
				if (com.has("unique_npcs_served")) {
					g.uniqueVisitors = com.get("unique_npcs_served").getAsInt();
				}
			}
			ints(garden, "crop_upgrade_levels", g.cropUpgrades);
			if (garden.has("composter_data") && garden.get("composter_data").isJsonObject()) {
				ints(garden.getAsJsonObject("composter_data"), "upgrades", g.composter);
			}
		} catch (RuntimeException e) {
			// keep what we have
		}
		return g;
	}

	private static void ints(JsonObject o, String key, Map<String, Integer> out) {
		if (!o.has(key) || !o.get(key).isJsonObject()) {
			return;
		}
		for (Map.Entry<String, JsonElement> e : o.getAsJsonObject(key).entrySet()) {
			if (e.getValue().isJsonPrimitive()) {
				out.put(e.getKey(), e.getValue().getAsInt());
			}
		}
	}

	public static int level(double xp) {
		int l = 1;
		while (l - 1 < LEVELS.length && xp >= LEVELS[l - 1]) {
			l++;
		}
		return l;
	}
}
