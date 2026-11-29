package dev.senlxng.skyblockmod.itemlist;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pets for the item list. Hypixel's item list has no pets, so they come from the NEU repo's
 * {@code constants/petnums.json} (every pet type with the rarities it exists in, and its stats).
 * One list entry per pet and rarity, with the id SkyBlock uses ("ENDER_DRAGON;4" = legendary).
 * The description (NEU's item file) has placeholders like {STRENGTH} and {0}; they are filled in
 * for level 100. Pure Java (Gson).
 */
public final class PetCatalog {
	private static final String[] RARITIES = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};
	private static final Pattern TEXTURE = Pattern.compile("Value:\"([A-Za-z0-9+/=]{20,})\"");
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z_0-9]+)}");
	/** What the placeholders are filled in for. */
	public static final String LEVEL = "100";

	private static volatile JsonObject nums;

	private PetCatalog() {
	}

	/** The loaded petnums file (null until it's there); the descriptions use it. */
	public static void setNums(JsonObject n) {
		nums = n;
	}

	/** "ENDER_DRAGON;4" -> true. Only the pets this catalog made have an id like that. */
	public static boolean isPetId(String id) {
		int i = id == null ? -1 : id.indexOf(';');
		return i > 0 && i == id.length() - 2 && id.charAt(i + 1) >= '0' && id.charAt(i + 1) <= '5'
				&& nums != null && nums.has(id.substring(0, i));
	}

	public static List<String> types(JsonObject petnums) {
		return new ArrayList<>(petnums.keySet());
	}

	/** The id of the highest rarity a pet type exists in ("ENDER_DRAGON;4"), or null. */
	public static String bestId(JsonObject petnums, String type) {
		JsonElement e = petnums.get(type);
		if (e == null || !e.isJsonObject()) {
			return null;
		}
		for (int i = RARITIES.length - 1; i >= 0; i--) {
			if (e.getAsJsonObject().has(RARITIES[i])) {
				return type + ";" + i;
			}
		}
		return null;
	}

	/** "ENDER_DRAGON" -> "Ender Dragon". */
	static String prettyName(String type) {
		StringBuilder sb = new StringBuilder(type.length());
		for (String word : type.toLowerCase(Locale.ROOT).split("_")) {
			if (word.isEmpty()) {
				continue;
			}
			if (sb.length() > 0) {
				sb.append(' ');
			}
			sb.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
		}
		return sb.toString();
	}

	/** One list entry per pet type and rarity; {@code skins} maps a type to its head texture (may lack some). */
	public static List<SkyItem> items(JsonObject petnums, Map<String, String> skins) {
		List<SkyItem> out = new ArrayList<>(petnums.size() * 3);
		for (Map.Entry<String, JsonElement> type : petnums.entrySet()) {
			if (!type.getValue().isJsonObject()) {
				continue;
			}
			String skin = skins == null ? null : skins.get(type.getKey());
			if (skin != null && skin.isEmpty()) {
				skin = null;
			}
			JsonObject byRarity = type.getValue().getAsJsonObject();
			for (int i = 0; i < RARITIES.length; i++) {
				if (byRarity.has(RARITIES[i])) {
					out.add(new SkyItem(type.getKey() + ";" + i, prettyName(type.getKey()), RARITIES[i], "PET",
							"SKULL_ITEM", 3, skin, -1, false, Double.NaN, null));
				}
			}
		}
		return out;
	}

	/** The head texture inside an NEU item file's "nbttag" text, or null. */
	public static String skinFromNbt(String nbttag) {
		if (nbttag == null) {
			return null;
		}
		Matcher m = TEXTURE.matcher(nbttag);
		return m.find() ? m.group(1) : null;
	}

	/** Fills the {LVL}, {STAT} and {0} placeholders of one description line, for level 100. */
	public static String fill(String id, String line) {
		JsonObject n = nums;
		if (n == null || line.indexOf('{') < 0 || !isPetId(id)) {
			return line;
		}
		JsonObject level = level(n, id);
		if (level == null) {
			return line.replace("{LVL}", LEVEL);
		}
		Matcher m = PLACEHOLDER.matcher(line);
		StringBuilder sb = new StringBuilder(line.length());
		while (m.find()) {
			String key = m.group(1);
			String value = value(level, key);
			m.appendReplacement(sb, Matcher.quoteReplacement(value == null ? m.group() : value));
		}
		m.appendTail(sb);
		return sb.toString();
	}

	private static JsonObject level(JsonObject n, String id) {
		int semi = id.indexOf(';');
		JsonElement type = n.get(id.substring(0, semi));
		if (type == null || !type.isJsonObject()) {
			return null;
		}
		JsonElement rarity = type.getAsJsonObject().get(RARITIES[id.charAt(semi + 1) - '0']);
		if (rarity == null || !rarity.isJsonObject()) {
			return null;
		}
		JsonElement lvl = rarity.getAsJsonObject().get(LEVEL);
		return lvl != null && lvl.isJsonObject() ? lvl.getAsJsonObject() : null;
	}

	private static String value(JsonObject level, String key) {
		if (key.equals("LVL")) {
			return LEVEL;
		}
		try {
			if (Character.isDigit(key.charAt(0))) {
				JsonElement arr = level.get("otherNums");
				int i = Integer.parseInt(key);
				if (arr != null && arr.isJsonArray() && i < arr.getAsJsonArray().size()) {
					return number(arr.getAsJsonArray().get(i).getAsDouble());
				}
				return null;
			}
			JsonElement stats = level.get("statNums");
			if (stats != null && stats.isJsonObject() && stats.getAsJsonObject().has(key)) {
				return number(stats.getAsJsonObject().get(key).getAsDouble());
			}
		} catch (RuntimeException e) {
			// a number we can't read: leave the placeholder
		}
		return null;
	}

	/** 200.0 -> "200", 0.5 -> "0.5". */
	static String number(double v) {
		if (v == Math.rint(v) && Math.abs(v) < 1e12) {
			return Long.toString((long) v);
		}
		String s = String.format(Locale.ROOT, "%.2f", v);
		return s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
	}
}
