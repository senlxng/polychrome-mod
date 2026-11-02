package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Pick one of a fixed list of options (a dropdown/cycle button). Saved by option text. */
public final class ChoiceSetting extends Setting {
	private final String[] options;
	private final int defaultIndex;
	private int index;

	public ChoiceSetting(String id, String name, String description, int defaultIndex, String... options) {
		super(id, name, description);
		if (options.length == 0) {
			throw new IllegalArgumentException("ChoiceSetting needs at least one option");
		}
		this.options = options;
		this.defaultIndex = Math.max(0, Math.min(options.length - 1, defaultIndex));
		this.index = this.defaultIndex;
	}

	/** The name of option {@code i}. */
	public String option(int i) {
		return options[i];
	}

	public int index() {
		return index;
	}

	public String selected() {
		return options[index];
	}

	public int size() {
		return options.length;
	}

	public void setIndex(int i) {
		int wrapped = Math.floorMod(i, options.length);
		if (wrapped != index) {
			index = wrapped;
			changed();
		}
	}

	public void next() {
		setIndex(index + 1);
	}

	public void previous() {
		setIndex(index - 1);
	}

	@Override
	public void reset() {
		setIndex(defaultIndex);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(options[index]);
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json == null || !json.isJsonPrimitive()) {
			return;
		}
		String s = json.getAsString();
		for (int i = 0; i < options.length; i++) {
			if (options[i].equalsIgnoreCase(s)) {
				index = i;
				return;
			}
		}
	}
}
