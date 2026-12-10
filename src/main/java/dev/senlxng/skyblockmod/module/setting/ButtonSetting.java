package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

/** A button on a module's settings page (e.g. "Open the editor"). Stores nothing. */
public final class ButtonSetting extends Setting {
	public final String label;
	private final Runnable action;

	public ButtonSetting(String id, String name, String description, String label, Runnable action) {
		super(id, name, description);
		this.label = label;
		this.action = action;
	}

	public void press() {
		action.run();
	}

	@Override
	public void reset() {
	}

	@Override
	public JsonElement toJson() {
		return JsonNull.INSTANCE;
	}

	@Override
	public void fromJson(JsonElement json) {
	}
}
