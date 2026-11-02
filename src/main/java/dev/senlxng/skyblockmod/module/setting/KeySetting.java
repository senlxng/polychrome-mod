package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/**
 * A key for a module action (e.g. "reset XP/hour"). Stores a GLFW key code; -1 means unbound.
 * Kept separate from vanilla's Controls screen so modules can have many keys without clutter.
 */
public final class KeySetting extends Setting {
	public static final int NONE = -1;
	private final int defaultKey;
	private int key;

	public KeySetting(String id, String name, String description, int defaultKey) {
		super(id, name, description);
		this.defaultKey = defaultKey;
		this.key = defaultKey;
	}

	public int get() {
		return key;
	}

	public boolean isBound() {
		return key != NONE;
	}

	public void set(int k) {
		if (k != key) {
			key = k;
			changed();
		}
	}

	@Override
	public void reset() {
		set(defaultKey);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(key);
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
			key = json.getAsInt();
		}
	}
}
