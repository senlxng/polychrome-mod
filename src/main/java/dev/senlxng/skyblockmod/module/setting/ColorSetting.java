package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** ARGB colour, saved as "#AARRGGBB". */
public final class ColorSetting extends Setting {
	private final int defaultValue;
	private int argb;
	private String hex;

	public ColorSetting(String id, String name, String description, int defaultArgb) {
		super(id, name, description);
		this.defaultValue = defaultArgb;
		this.argb = defaultArgb;
		this.hex = toHex(defaultArgb);
	}

	public int get() {
		return argb;
	}

	public void set(int v) {
		if (v != argb) {
			argb = v;
			hex = toHex(v);
			changed();
		}
	}

	/** "#AARRGGBB", cached. */
	public String hex() {
		return hex;
	}

	static String toHex(int argb) {
		return String.format("#%08X", argb);
	}

	/** Parses "#RRGGBB" or "#AARRGGBB"; returns fallback if invalid. */
	public static int parse(String s, int fallback) {
		if (s == null) {
			return fallback;
		}
		String t = s.startsWith("#") ? s.substring(1) : s;
		try {
			if (t.length() == 6) {
				return 0xFF000000 | Integer.parseUnsignedInt(t, 16);
			}
			if (t.length() == 8) {
				return Integer.parseUnsignedInt(t, 16);
			}
		} catch (NumberFormatException ignored) {
			// fall through
		}
		return fallback;
	}

	@Override
	public void reset() {
		set(defaultValue);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(hex);
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive()) {
			argb = parse(json.getAsString(), argb);
			hex = toHex(argb);
		}
	}
}
