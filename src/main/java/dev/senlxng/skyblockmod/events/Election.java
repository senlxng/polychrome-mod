package dev.senlxng.skyblockmod.events;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * The current mayor, their perks and the minister, from Hypixel's public
 * /v2/resources/skyblock/election (no API key needed). Pure parser.
 */
public final class Election {
	public record Perk(String name, String description) {
	}

	public final String mayor;
	public final List<Perk> perks;
	public final String minister;
	public final Perk ministerPerk;

	public Election(String mayor, List<Perk> perks, String minister, Perk ministerPerk) {
		this.mayor = mayor;
		this.perks = perks;
		this.minister = minister;
		this.ministerPerk = ministerPerk;
	}

	/** Parses the API answer; null if it has no mayor. */
	public static Election parse(String json) {
		try {
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			JsonObject m = root.getAsJsonObject("mayor");
			if (m == null) {
				return null;
			}
			List<Perk> perks = new ArrayList<>();
			JsonArray arr = m.has("perks") ? m.getAsJsonArray("perks") : new JsonArray();
			for (JsonElement e : arr) {
				perks.add(perk(e.getAsJsonObject()));
			}
			String minister = null;
			Perk mp = null;
			if (m.has("minister") && m.get("minister").isJsonObject()) {
				JsonObject mi = m.getAsJsonObject("minister");
				minister = str(mi, "name");
				if (mi.has("perk") && mi.get("perk").isJsonObject()) {
					mp = perk(mi.getAsJsonObject("perk"));
				}
			}
			String name = str(m, "name");
			return name == null ? null : new Election(name, perks, minister, mp);
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static Perk perk(JsonObject o) {
		return new Perk(str(o, "name"), TextUtil.clean(str(o, "description")));
	}

	private static String str(JsonObject o, String k) {
		return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null;
	}

	/** "Diana (Mythological Ritual, Pet XP Buff) · Minister Paul (EZPZ)". */
	public String summary() {
		StringBuilder b = new StringBuilder(mayor);
		if (!perks.isEmpty()) {
			b.append(" (");
			for (int i = 0; i < perks.size(); i++) {
				b.append(i > 0 ? ", " : "").append(perks.get(i).name());
			}
			b.append(')');
		}
		if (minister != null) {
			b.append(" · Minister ").append(minister);
			if (ministerPerk != null) {
				b.append(" (").append(ministerPerk.name()).append(')');
			}
		}
		return b.toString();
	}
}
