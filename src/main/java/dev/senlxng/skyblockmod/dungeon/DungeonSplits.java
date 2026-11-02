package dev.senlxng.skyblockmod.dungeon;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Split times of a dungeon run: start -> blood open -> blood done -> boss -> end, and your best
 * time for each part per floor. Pure Java; times in ms.
 */
public final class DungeonSplits {
	public static final String[] PARTS = {"Blood open", "Blood done", "To boss", "Boss", "Total"};
	private static final DungeonText.Split[][] SPANS = {
			{DungeonText.Split.START, DungeonText.Split.BLOOD_OPEN},
			{DungeonText.Split.BLOOD_OPEN, DungeonText.Split.BLOOD_DONE},
			{DungeonText.Split.BLOOD_DONE, DungeonText.Split.BOSS},
			{DungeonText.Split.BOSS, DungeonText.Split.END},
			{DungeonText.Split.START, DungeonText.Split.END}};

	private final long[] at = new long[DungeonText.Split.values().length];
	private final Map<String, long[]> best = new HashMap<>();

	public DungeonSplits() {
		reset();
	}

	public void reset() {
		java.util.Arrays.fill(at, -1);
	}

	/** Records a split. A new START (after the last run ended) starts over. Returns true if it counted. */
	public boolean mark(DungeonText.Split s, long now) {
		if (s == DungeonText.Split.START) {
			if (at[0] >= 0 && at[DungeonText.Split.END.ordinal()] < 0 && now - at[0] < 60_000) {
				return false; // "Starting in 1 second" and Mort's line: same start
			}
			reset();
		} else if (at[0] < 0 || at[s.ordinal()] >= 0) {
			return false; // no run going, or already marked (e.g. many boss lines)
		}
		at[s.ordinal()] = now;
		return true;
	}

	public boolean running() {
		return at[0] >= 0 && at[DungeonText.Split.END.ordinal()] < 0;
	}

	public boolean ended() {
		return at[0] >= 0 && at[DungeonText.Split.END.ordinal()] >= 0;
	}

	/** Length of part i ({@link #PARTS}), -1 if not done; a running part counts up to {@code now}. */
	public long part(int i, long now) {
		long from = at[SPANS[i][0].ordinal()];
		long to = at[SPANS[i][1].ordinal()];
		if (from < 0) {
			return -1;
		}
		if (to < 0) {
			return running() && isCurrent(i) ? now - from : -1;
		}
		return to - from;
	}

	/** True if part i is the one going on now. */
	private boolean isCurrent(int i) {
		if (i == 4) {
			return true;
		}
		return at[SPANS[i][1].ordinal()] < 0 && (i == 3 || at[SPANS[i + 1][0].ordinal()] < 0 || i == 0);
	}

	/** Saves bests for a finished run on {@code floor}; returns parts that are new bests (as a bit set). */
	public int saveBests(String floor) {
		if (!ended() || floor.isEmpty()) {
			return 0;
		}
		long[] b = best.computeIfAbsent(floor, k -> {
			long[] a = new long[PARTS.length];
			java.util.Arrays.fill(a, -1);
			return a;
		});
		int news = 0;
		for (int i = 0; i < PARTS.length; i++) {
			long v = part(i, 0);
			if (v > 0 && (b[i] < 0 || v < b[i])) {
				b[i] = v;
				news |= 1 << i;
			}
		}
		return news;
	}

	public long best(String floor, int i) {
		long[] b = best.get(floor);
		return b == null ? -1 : b[i];
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		best.forEach((f, b) -> {
			JsonObject e = new JsonObject();
			for (int i = 0; i < PARTS.length; i++) {
				e.addProperty(String.valueOf(i), b[i]);
			}
			o.add(f, e);
		});
		return o;
	}

	public void fromJson(JsonObject o) {
		best.clear();
		if (o == null) {
			return;
		}
		for (String f : o.keySet()) {
			JsonObject e = o.getAsJsonObject(f);
			long[] b = new long[PARTS.length];
			for (int i = 0; i < PARTS.length; i++) {
				b[i] = e.has(String.valueOf(i)) ? e.get(String.valueOf(i)).getAsLong() : -1;
			}
			best.put(f, b);
		}
	}
}
