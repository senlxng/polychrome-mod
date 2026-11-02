package dev.senlxng.skyblockmod.garden;

/**
 * Turns a farming tool's running counter (Hypixel's "mined_crops" / "farmed_cultivating"
 * item data) into crops gained. Switching tools or a big jump (e.g. a menu refresh with a
 * different number) is not counted. Pure Java.
 */
public final class CropCounter {
	/** One update bigger than this is a misread or a tool swap, not farming. */
	private static final long MAX_STEP = 20_000;

	private String lastTool;
	private long lastValue = -1;

	/** Feeds the held tool's id + counter; returns crops gained since the last call (0 if unknown). */
	public long update(String toolKey, long value) {
		if (toolKey == null || value < 0) {
			return 0;
		}
		long gain = 0;
		if (toolKey.equals(lastTool) && lastValue >= 0) {
			long d = value - lastValue;
			if (d > 0 && d <= MAX_STEP) {
				gain = d;
			}
		}
		lastTool = toolKey;
		lastValue = value;
		return gain;
	}

	public void reset() {
		lastTool = null;
		lastValue = -1;
	}
}
