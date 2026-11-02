package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonElement;
import dev.senlxng.skyblockmod.config.ConfigManager;

/**
 * One configurable value of a module. Subclasses store their value as a primitive
 * so reading it in hot paths never boxes.
 */
public abstract class Setting {
	public final String id;
	public final String name;
	public final String description;

	protected Setting(String id, String name, String description) {
		this.id = id;
		this.name = name;
		this.description = description;
	}

	/** Call after the value changed: schedules a config save. */
	protected final void changed() {
		ConfigManager.markDirty();
	}

	public abstract void reset();

	public abstract JsonElement toJson();

	/** Loads the value; bad or missing data keeps the default. */
	public abstract void fromJson(JsonElement json);
}
