package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** On/off switch. */
public final class BooleanSetting extends Setting {
	private final boolean defaultValue;
	private boolean value;

	public BooleanSetting(String id, String name, String description, boolean defaultValue) {
		super(id, name, description);
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public boolean get() {
		return value;
	}

	public void set(boolean v) {
		if (value != v) {
			value = v;
			changed();
		}
	}

	public void toggle() {
		set(!value);
	}

	@Override
	public void reset() {
		set(defaultValue);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isBoolean()) {
			value = json.getAsBoolean();
		}
	}
}
