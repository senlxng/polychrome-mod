package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Number shown as a slider. The value is clamped to [min, max] and snapped to step. */
public final class NumberSetting extends Setting {
	public final double min;
	public final double max;
	public final double step;
	/** Shown after the number, e.g. "%" or "s". */
	public final String suffix;
	private final double defaultValue;
	private double value;
	/** Text for the menu, rebuilt only when the value changes. */
	private String display;

	public NumberSetting(String id, String name, String description,
			double defaultValue, double min, double max, double step, String suffix) {
		super(id, name, description);
		this.min = min;
		this.max = max;
		this.step = step;
		this.suffix = suffix;
		this.defaultValue = clampSnap(defaultValue);
		this.value = this.defaultValue;
		updateDisplay();
	}

	public double get() {
		return value;
	}

	public int getInt() {
		return (int) Math.round(value);
	}

	public float getFloat() {
		return (float) value;
	}

	public void set(double v) {
		double snapped = clampSnap(v);
		if (snapped != value) {
			value = snapped;
			updateDisplay();
			changed();
		}
	}

	/** Position of the value between min and max, 0..1 (for sliders). */
	public double fraction() {
		return max == min ? 0 : (value - min) / (max - min);
	}

	public void setFraction(double f) {
		set(min + Math.max(0, Math.min(1, f)) * (max - min));
	}

	public String display() {
		return display;
	}

	double clampSnap(double v) {
		if (Double.isNaN(v)) {
			return min;
		}
		double c = Math.max(min, Math.min(max, v));
		if (step > 0) {
			c = min + Math.round((c - min) / step) * step;
			c = Math.max(min, Math.min(max, c));
			// Remove floating point noise like 0.30000000000000004
			c = Math.round(c * 1e6) / 1e6;
		}
		return c;
	}

	private void updateDisplay() {
		String number = step >= 1 && value == Math.rint(value)
				? Long.toString((long) value)
				: Double.toString(value);
		display = number + suffix;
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
		if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
			value = clampSnap(json.getAsDouble());
			updateDisplay();
		}
	}
}
