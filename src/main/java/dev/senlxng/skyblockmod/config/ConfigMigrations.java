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
	public static final int CURRENT_VERSION = 4;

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
			case 3:
				// v3 -> v4: Minecraft 26.3 numbers keys differently (GLFW -> SDL scancodes).
				convertKeys(object(root, "modules"));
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

	/** Key settings are the ones named "key", "bypass", "..._key" or "key_..." (all KeySettings). */
	static boolean isKeySetting(String id) {
		return id.equals("key") || id.equals("bypass") || id.endsWith("_key") || id.startsWith("key_");
	}

	private static void convertKeys(JsonObject modules) {
		if (modules == null) {
			return;
		}
		for (var entry : modules.entrySet()) {
			if (!entry.getValue().isJsonObject()) {
				continue;
			}
			JsonObject module = entry.getValue().getAsJsonObject();
			JsonObject settings = object(module, "settings");
			if (settings != null) {
				for (var s : settings.entrySet()) {
					if (isKeySetting(s.getKey())) {
						s.setValue(convertKey(s.getValue()));
					}
				}
			}
			// Rule Hotkeys keep their own keys: the rule's key and "also holding key" blocks
			JsonObject data = object(module, "data");
			JsonElement rules = data == null ? null : data.get("rules");
			if (rules != null && rules.isJsonArray()) {
				for (JsonElement r : rules.getAsJsonArray()) {
					if (r.isJsonObject()) {
						convertRule(r.getAsJsonObject());
					}
				}
			}
		}
	}

	private static void convertRule(JsonObject rule) {
		if (rule.has("key")) {
			rule.add("key", convertKey(rule.get("key")));
		}
		JsonElement branches = rule.get("branches");
		if (branches == null || !branches.isJsonArray()) {
			return;
		}
		for (JsonElement b : branches.getAsJsonArray()) {
			JsonElement conds = b.isJsonObject() ? b.getAsJsonObject().get("if") : null;
			if (conds == null || !conds.isJsonArray()) {
				continue;
			}
			for (JsonElement c : conds.getAsJsonArray()) {
				if (!c.isJsonObject()) {
					continue;
				}
				JsonObject co = c.getAsJsonObject();
				JsonElement type = co.get("type");
				JsonElement value = co.get("value");
				if (type != null && type.isJsonPrimitive() && "KEY_HELD".equals(type.getAsString())
						&& value != null && value.isJsonPrimitive()) {
					try {
						co.addProperty("value", String.valueOf(GlfwToSdl.key(Integer.parseInt(value.getAsString().trim()))));
					} catch (NumberFormatException ignored) {
						// not a number: leave it
					}
				}
			}
		}
	}

	/** One key (a number) or a combo (a list of numbers); anything else is left alone. */
	private static JsonElement convertKey(JsonElement v) {
		if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber()) {
			int k = v.getAsInt();
			return new com.google.gson.JsonPrimitive(k < 0 ? k : GlfwToSdl.key(k));
		}
		if (v.isJsonArray()) {
			com.google.gson.JsonArray out = new com.google.gson.JsonArray();
			for (JsonElement e : v.getAsJsonArray()) {
				if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
					int k = GlfwToSdl.key(e.getAsInt());
					if (k >= 0) {
						out.add(k);
					}
				} else {
					return v; // odd data: leave it
				}
			}
			return out;
		}
		return v;
	}

	private static JsonObject object(JsonObject parent, String key) {
		JsonElement el = parent == null ? null : parent.get(key);
		return el != null && el.isJsonObject() ? el.getAsJsonObject() : null;
	}
}
