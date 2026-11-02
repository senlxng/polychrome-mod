package dev.senlxng.skyblockmod.pets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Pet score: each different pet counts once, with its best rarity (Common 1 ... Mythic 6),
 * plus 1 for a max-level pet. Score milestones give Magic Find. Rules written from memory
 * (unverified live). Pure Java.
 */
public final class PetScore {
	/** Score needed for each +1 Magic Find. */
	public static final int[] MAGIC_FIND_AT = {10, 25, 50, 75, 100, 130, 175, 225, 275, 325};

	/** Best score per pet type ("ENDER_DRAGON" -> 6). */
	private final Map<String, Integer> best = new HashMap<>();

	/** Score one pet gives: rarity + 1 (+1 more at max level). 0 if the rarity is unknown. */
	public static int of(int rarity, boolean maxLevel) {
		return rarity < 0 ? 0 : rarity + 1 + (maxLevel ? 1 : 0);
	}

	/** Records a pet you own. */
	public void add(String type, int rarity, boolean maxLevel) {
		if (type == null) {
			return;
		}
		best.merge(type, of(rarity, maxLevel), Math::max);
	}

	/** How much your score would go up if you owned this pet (0 = no gain). */
	public int gain(String type, int rarity, boolean maxLevel) {
		return Math.max(0, of(rarity, maxLevel) - best.getOrDefault(type, 0));
	}

	/** Best score you have for this pet type, 0 if none. */
	public int bestFor(String type) {
		return best.getOrDefault(type, 0);
	}

	public int total() {
		int t = 0;
		for (int v : best.values()) {
			t += v;
		}
		return t;
	}

	public int pets() {
		return best.size();
	}

	public static int magicFind(int score) {
		int mf = 0;
		for (int at : MAGIC_FIND_AT) {
			if (score >= at) {
				mf++;
			}
		}
		return mf;
	}

	/** Next milestone above {@code score}, or -1 past the last. */
	public static int nextMilestone(int score) {
		for (int at : MAGIC_FIND_AT) {
			if (score < at) {
				return at;
			}
		}
		return -1;
	}

	public void clear() {
		best.clear();
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		best.forEach(o::addProperty);
		return o;
	}

	public void fromJson(JsonElement el) {
		best.clear();
		if (el == null || !el.isJsonObject()) {
			return;
		}
		for (var e : el.getAsJsonObject().entrySet()) {
			try {
				best.put(e.getKey(), e.getValue().getAsInt());
			} catch (RuntimeException ignored) {
				// skip a broken entry
			}
		}
	}
}
