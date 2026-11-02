package dev.senlxng.skyblockmod.alchemy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Brews you started, one per brewing stand (keyed by its block position). Each knows when it
 * finishes; {@link #tick} returns the ones that just finished, once. Pure Java, times in ms.
 */
public final class BrewTimers {
	public static final class Brew {
		public final long key;
		public final int x;
		public final int y;
		public final int z;
		public long endsAt;
		/** Longest brew time seen for this brew, in seconds (for the progress bar). */
		public double totalSec;
		public boolean done;

		Brew(int x, int y, int z) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.key = key(x, y, z);
		}

		public double secondsLeft(long now) {
			return Math.max(0, (endsAt - now) / 1000.0);
		}

		/** 0..1 how far along the brew is. */
		public double progress(long now) {
			return totalSec <= 0 ? 0 : 1 - secondsLeft(now) / totalSec;
		}
	}

	private final List<Brew> brews = new ArrayList<>();

	public static long key(int x, int y, int z) {
		return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
	}

	/**
	 * What a brewing stand's menu shows: {@code secondsLeft} > 0 means a brew is running.
	 * 0 means nothing is brewing there now (a finished brew was collected or never started).
	 */
	public void observe(int x, int y, int z, double secondsLeft, long now) {
		Brew b = find(key(x, y, z));
		if (secondsLeft <= 0) {
			if (b != null && !b.done) {
				// The menu says it stopped: finished just now (or the potions were taken out)
				b.endsAt = Math.min(b.endsAt, now);
			} else if (b != null) {
				brews.remove(b); // opened a finished stand: you've seen it, forget it
			}
			return;
		}
		if (b == null) {
			b = new Brew(x, y, z);
			brews.add(b);
		}
		b.done = false;
		b.endsAt = now + Math.round(secondsLeft * 1000);
		b.totalSec = Math.max(b.totalSec, secondsLeft);
	}

	/** Adds the brews that finished since the last call to {@code out}. */
	public void tick(long now, List<Brew> out) {
		for (Brew b : brews) {
			if (!b.done && b.endsAt <= now) {
				b.done = true;
				out.add(b);
			}
		}
	}

	public Brew find(long key) {
		for (Brew b : brews) {
			if (b.key == key) {
				return b;
			}
		}
		return null;
	}

	public List<Brew> all() {
		return brews;
	}

	public void clear() {
		brews.clear();
	}

	public JsonArray toJson() {
		JsonArray a = new JsonArray();
		for (Brew b : brews) {
			JsonObject o = new JsonObject();
			o.addProperty("x", b.x);
			o.addProperty("y", b.y);
			o.addProperty("z", b.z);
			o.addProperty("ends", b.endsAt);
			o.addProperty("total", b.totalSec);
			o.addProperty("done", b.done);
			a.add(o);
		}
		return a;
	}

	public void fromJson(JsonElement el) {
		brews.clear();
		if (el == null || !el.isJsonArray()) {
			return;
		}
		for (JsonElement e : el.getAsJsonArray()) {
			try {
				JsonObject o = e.getAsJsonObject();
				Brew b = new Brew(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
				b.endsAt = o.get("ends").getAsLong();
				b.totalSec = o.get("total").getAsDouble();
				b.done = o.has("done") && o.get("done").getAsBoolean();
				brews.add(b);
			} catch (RuntimeException ignored) {
				// skip a broken entry
			}
		}
	}
}
