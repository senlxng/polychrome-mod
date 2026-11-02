package dev.senlxng.skyblockmod.fishing;

import com.google.gson.JsonObject;

/**
 * What you've caught: sea creatures per kind (with double hooks counted twice), when you last
 * caught a rare one and how many catches since; trophy fish per fish and tier. Pure Java,
 * saved as JSON. Times in ms (wall clock, so "time since" survives restarts).
 */
public final class FishingStats {
	/** The one shared copy (saved by the Sea Creatures module, also used by Trophy Fish). */
	public static final FishingStats SHARED = new FishingStats();
	private final long[] creatures = new long[SeaCreature.VALUES.length];
	private final long[] lastSeen = new long[SeaCreature.VALUES.length];
	private final long[][] trophies = new long[TrophyFish.VALUES.length][TrophyFish.TIERS.length];
	private long total;
	private long lastRareAt;
	private long sinceRare;
	private boolean doubleHook;
	private boolean dirty;

	/** Next catch is a double hook (two creatures). */
	public void doubleHook() {
		doubleHook = true;
	}

	public void caught(SeaCreature c, long now) {
		int n = doubleHook ? 2 : 1;
		doubleHook = false;
		creatures[c.ordinal()] += n;
		lastSeen[c.ordinal()] = now;
		total += n;
		if (c.rare) {
			lastRareAt = now;
			sinceRare = 0;
		} else {
			sinceRare += n;
		}
		dirty = true;
	}

	public void trophy(TrophyFish.Catch c) {
		trophies[c.fish().ordinal()][c.tier()]++;
		dirty = true;
	}

	public long count(SeaCreature c) {
		return creatures[c.ordinal()];
	}

	public long lastSeen(SeaCreature c) {
		return lastSeen[c.ordinal()];
	}

	public long total() {
		return total;
	}

	/** When you last caught a rare sea creature (0 = never). */
	public long lastRareAt() {
		return lastRareAt;
	}

	public long sinceRare() {
		return sinceRare;
	}

	public long trophies(TrophyFish f, int tier) {
		return trophies[f.ordinal()][tier];
	}

	/** Fish+tier pairs caught at least once (out of 72). */
	public int trophyTiersDone() {
		int n = 0;
		for (long[] row : trophies) {
			for (long v : row) {
				n += v > 0 ? 1 : 0;
			}
		}
		return n;
	}

	public boolean takeDirty() {
		boolean d = dirty;
		dirty = false;
		return d;
	}

	public void resetCreatures() {
		java.util.Arrays.fill(creatures, 0);
		total = 0;
		sinceRare = 0;
		dirty = true;
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		JsonObject c = new JsonObject();
		for (SeaCreature s : SeaCreature.VALUES) {
			if (creatures[s.ordinal()] > 0 || lastSeen[s.ordinal()] > 0) {
				JsonObject e = new JsonObject();
				e.addProperty("n", creatures[s.ordinal()]);
				e.addProperty("last", lastSeen[s.ordinal()]);
				c.add(s.name(), e);
			}
		}
		o.add("creatures", c);
		o.addProperty("total", total);
		o.addProperty("last_rare", lastRareAt);
		o.addProperty("since_rare", sinceRare);
		JsonObject t = new JsonObject();
		for (TrophyFish f : TrophyFish.VALUES) {
			com.google.gson.JsonArray a = new com.google.gson.JsonArray();
			for (long v : trophies[f.ordinal()]) {
				a.add(v);
			}
			t.add(f.name(), a);
		}
		o.add("trophies", t);
		return o;
	}

	public void fromJson(JsonObject o) {
		java.util.Arrays.fill(creatures, 0);
		java.util.Arrays.fill(lastSeen, 0);
		for (long[] row : trophies) {
			java.util.Arrays.fill(row, 0);
		}
		total = 0;
		lastRareAt = 0;
		sinceRare = 0;
		if (o == null) {
			return;
		}
		if (o.has("creatures")) {
			JsonObject c = o.getAsJsonObject("creatures");
			for (SeaCreature s : SeaCreature.VALUES) {
				if (c.has(s.name())) {
					creatures[s.ordinal()] = c.getAsJsonObject(s.name()).get("n").getAsLong();
					lastSeen[s.ordinal()] = c.getAsJsonObject(s.name()).get("last").getAsLong();
				}
			}
		}
		total = o.has("total") ? o.get("total").getAsLong() : 0;
		lastRareAt = o.has("last_rare") ? o.get("last_rare").getAsLong() : 0;
		sinceRare = o.has("since_rare") ? o.get("since_rare").getAsLong() : 0;
		if (o.has("trophies")) {
			JsonObject t = o.getAsJsonObject("trophies");
			for (TrophyFish f : TrophyFish.VALUES) {
				if (t.has(f.name())) {
					var a = t.getAsJsonArray(f.name());
					for (int i = 0; i < Math.min(a.size(), TrophyFish.TIERS.length); i++) {
						trophies[f.ordinal()][i] = a.get(i).getAsLong();
					}
				}
			}
		}
	}
}
