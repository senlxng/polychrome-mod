package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;

import java.util.Arrays;

/**
 * A key for a module action (e.g. "reset XP/hour"). Stores key codes (SDL scancodes since Minecraft 26.3; old GLFW ones are converted by ConfigMigrations v4); NONE (-1) means
 * unbound. Since 0.5.17 a key can be a combo of up to {@link #MAX} keys held together
 * ("Left Shift + G"): every key in it must be down. Saved as a number (one key, like before)
 * or a list of numbers (a combo). Kept separate from vanilla's Controls screen so modules can
 * have many keys without clutter.
 */
public final class KeySetting extends Setting {
	public static final int NONE = -1;
	/** Most keys in one combo. */
	public static final int MAX = 3;
	private static final int[] UNBOUND = {};

	private final int[] defaultKeys;
	private int[] keys;

	public KeySetting(String id, String name, String description, int defaultKey) {
		super(id, name, description);
		this.defaultKeys = defaultKey == NONE ? UNBOUND : new int[] {defaultKey};
		this.keys = defaultKeys;
	}

	/** The main key (the last one of a combo), or NONE. */
	public int get() {
		return keys.length == 0 ? NONE : keys[keys.length - 1];
	}

	/** All keys of the combo (empty when unbound). Don't change the array. */
	public int[] keys() {
		return keys;
	}

	public boolean isBound() {
		return keys.length > 0;
	}

	/** True while every key of the combo is held. No allocation (called every tick). */
	public boolean isDown(Window window) {
		if (keys.length == 0) {
			return false;
		}
		for (int k : keys) {
			if (!InputConstants.isKeyDown(k)) {
				return false;
			}
		}
		return true;
	}

	/** One key (NONE = unbind). */
	public void set(int k) {
		set(k == NONE ? UNBOUND : new int[] {k});
	}

	/** A combo; duplicates and NONE are dropped, at most {@link #MAX} keys, order kept. */
	public void set(int[] combo) {
		int[] clean = clean(combo);
		if (!Arrays.equals(clean, keys)) {
			keys = clean;
			changed();
		}
	}

	static int[] clean(int[] combo) {
		if (combo == null || combo.length == 0) {
			return UNBOUND;
		}
		int[] out = new int[Math.min(MAX, combo.length)];
		int n = 0;
		for (int k : combo) {
			if (k == NONE || n == out.length) {
				continue;
			}
			boolean dup = false;
			for (int i = 0; i < n; i++) {
				dup |= out[i] == k;
			}
			if (!dup) {
				out[n++] = k;
			}
		}
		return n == 0 ? UNBOUND : Arrays.copyOf(out, n);
	}

	@Override
	public void reset() {
		set(defaultKeys);
	}

	@Override
	public JsonElement toJson() {
		if (keys.length <= 1) {
			return new JsonPrimitive(get());
		}
		JsonArray a = new JsonArray();
		for (int k : keys) {
			a.add(k);
		}
		return a;
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json == null) {
			return;
		}
		if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
			int k = json.getAsInt();
			keys = k == NONE ? UNBOUND : new int[] {k};
		} else if (json.isJsonArray()) {
			JsonArray a = json.getAsJsonArray();
			int[] combo = new int[a.size()];
			try {
				for (int i = 0; i < combo.length; i++) {
					combo[i] = a.get(i).getAsInt();
				}
				keys = clean(combo);
			} catch (RuntimeException ignored) {
				// keep the current keys
			}
		}
	}
}
