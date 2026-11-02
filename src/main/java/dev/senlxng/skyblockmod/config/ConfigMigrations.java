package dev.senlxng.skyblockmod.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Upgrades old config files step by step.
 *
 * <p>When you change the config format: bump {@link #CURRENT_VERSION} and add a
 * {@code case} that converts version N-1 into N. Cases fall through on purpose, so a
 * very old file runs every step in order.
 */
public final class ConfigMigrations {
	public static final int CURRENT_VERSION = 3;

	private ConfigMigrations() {
	}

	/** Returns the root upgraded to {@link #CURRENT_VERSION}. Changes the object in place. */
	public static JsonObject migrate(JsonObject root) {
		int version = root.has("version") && root.get("version").isJsonPrimitive()
				? root.get("version").getAsInt()
				: 0;

		switch (version) {
			case 0:
				// v0 -> v1: the very first format had no "version" or "modules" object.
				if (!root.has("modules") || !root.get("modules").isJsonObject()) {
					root.add("modules", new JsonObject());
				}
				// fall through
			case 1:
				// v1 -> v2: the Debug Overlay's "corner" setting became a movable HUD element.
				moveDebugOverlayCorner(object(root, "modules"));
				// fall through
			case 2:
				// v2 -> v3: new default HUD layout (boxes overlapped). Boxes still exactly at
				// their old default go to the new one; boxes the player moved stay put.
				resetOldDefaults(object(root, "modules"));
				// fall through
			default:
				break;
		}

		root.addProperty("version", CURRENT_VERSION);
		return root;
	}

	private static void moveDebugOverlayCorner(JsonObject modules) {
		JsonObject debug = object(modules, "debug_overlay");
		JsonObject settings = debug == null ? null : object(debug, "settings");
		if (settings == null || !settings.has("corner")) {
			return;
		}
		JsonElement corner = settings.remove("corner");
		boolean left = corner.isJsonPrimitive() && "top left".equalsIgnoreCase(corner.getAsString());
		JsonObject timings = new JsonObject();
		timings.addProperty("x", left ? 0f : 1f);
		timings.addProperty("y", 0f);
		timings.addProperty("scale", 1f);
		JsonObject hud = object(debug, "hud");
		if (hud == null) {
			hud = new JsonObject();
			debug.add("hud", hud);
		}
		hud.add("timings", timings);
	}

	/** Module id, HUD element id, old default x and y (before M18). */
	private static final Object[][] OLD_DEFAULTS = {
			{"skill_tracker", "skill", 1f, 0.35f},
			{"item_info", "held_item", 1f, 0.42f},
			{"dungeon_map", "dungeon_map", 1f, 0f},
			{"bazaar_orders", "bazaar_orders", 0f, 0.2f},
			{"quest_tracker", "quests", 0f, 0.42f},
			{"slayer_tracker", "slayer", 0f, 0.62f},
			{"run_profit", "run_profit", 0f, 0.8f},
			{"npc_highlight", "waypoint", 0.5f, 0.02f},
	};

	private static void resetOldDefaults(JsonObject modules) {
		for (Object[] d : OLD_DEFAULTS) {
			JsonObject module = object(modules, (String) d[0]);
			JsonObject hud = module == null ? null : object(module, "hud");
			JsonObject pos = hud == null ? null : object(hud, (String) d[1]);
			if (pos == null) {
				continue;
			}
			try {
				boolean atDefault = Math.abs(pos.get("x").getAsFloat() - (float) d[2]) < 1e-4
						&& Math.abs(pos.get("y").getAsFloat() - (float) d[3]) < 1e-4
						&& (!pos.has("scale") || Math.abs(pos.get("scale").getAsFloat() - 1f) < 1e-4);
				if (atDefault) {
					hud.remove((String) d[1]); // no saved position = the new default
				}
			} catch (RuntimeException ignored) {
				// odd values: leave them alone
			}
		}
	}

	private static JsonObject object(JsonObject parent, String key) {
		JsonElement el = parent == null ? null : parent.get(key);
		return el != null && el.isJsonObject() ? el.getAsJsonObject() : null;
	}
}
