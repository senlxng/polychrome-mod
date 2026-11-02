package dev.senlxng.skyblockmod.pets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pet text readers. Pure Java; pass text without colour codes unless a method says otherwise.
 * Formats written from memory (unverified live):
 * <pre>
 * Tab widget "Pet:"  " [Lvl 87] Ender Dragon"  " 12,345.6/68,800 XP (17.9%)"  or " MAX LEVEL"
 * Chat               "You summoned your Ender Dragon!"  "You despawned your Ender Dragon!"
 *                    "Your Ender Dragon leveled up to level 88!"
 *                    "Autopet equipped your [Lvl 100] Ender Dragon! VIEW RULE"
 * Item custom_data   petInfo = {"type":"ENDER_DRAGON","tier":"LEGENDARY","exp":1.2E7,"heldItem":"PET_ITEM_..."}
 * </pre>
 */
public final class PetText {
	private static final Pattern LVL = Pattern.compile("\\[Lvl (\\d+)](?:\\s*\\[[^]]*])?\\s*(.+?)\\s*[✦⭐]?$");
	private static final Pattern XP = Pattern.compile("^([\\d,.]+[kMB]?)\\s*/\\s*([\\d,.]+[kMB]?)\\s*XP");
	private static final Pattern SUMMON = Pattern.compile("^You summoned your (.+?)!");
	private static final Pattern DESPAWN = Pattern.compile("^You despawned your (.+?)!");
	private static final Pattern LEVEL_UP = Pattern.compile("^Your (.+?) leveled up to level (\\d+)!");
	private static final Pattern AUTOPET = Pattern.compile("^Autopet equipped your \\[Lvl (\\d+)] (.+?)!");

	private PetText() {
	}

	/** What the tab list's Pet widget says. */
	public static final class Widget {
		public String name;
		public int level = -1;
		public double xp = Double.NaN;
		public double needed = Double.NaN;
		public boolean max;
	}

	/** Reads the Pet widget (title "Pet:" or "Pet: [Lvl 87] Ender Dragon" + its lines); null if no pet. */
	public static Widget widget(String title, List<String> lines) {
		Widget w = new Widget();
		if (title != null) {
			int colon = title.indexOf(':');
			if (colon >= 0) {
				nameLine(title.substring(colon + 1).trim(), w);
			}
		}
		for (String raw : lines) {
			String l = raw.trim();
			if (w.name == null && nameLine(l, w)) {
				continue;
			}
			if (l.toUpperCase(Locale.ROOT).startsWith("MAX LEVEL")) {
				w.max = true;
				continue;
			}
			Matcher m = XP.matcher(l.replace(" ", ""));
			if (m.find()) {
				w.xp = TextUtil.parseCompact(m.group(1));
				w.needed = TextUtil.parseCompact(m.group(2));
			}
		}
		return w.name == null ? null : w;
	}

	private static boolean nameLine(String l, Widget w) {
		Matcher m = LVL.matcher(l);
		if (!m.find()) {
			return false;
		}
		w.level = Integer.parseInt(m.group(1));
		w.name = m.group(2).trim();
		return true;
	}

	/** "You summoned your X!" / Autopet -> pet name; "" for despawn; null if not a pet line. */
	public static String summoned(String chat) {
		String s = chat.trim();
		Matcher m = SUMMON.matcher(s);
		if (m.find()) {
			return m.group(1).trim();
		}
		m = AUTOPET.matcher(s);
		if (m.find()) {
			return m.group(2).trim();
		}
		return DESPAWN.matcher(s).find() ? "" : null;
	}

	/** "Your X leveled up to level 88!" -> 88, or -1. */
	public static int levelUp(String chat) {
		Matcher m = LEVEL_UP.matcher(chat.trim());
		return m.find() ? Integer.parseInt(m.group(2)) : -1;
	}

	/** Pet data from an item's petInfo JSON. */
	public static final class Info {
		public String type;
		public String tier;
		public double exp = Double.NaN;
		public String heldItem;
		public int candyUsed;
		public boolean active;
	}

	public static Info info(String petInfoJson) {
		if (petInfoJson == null || petInfoJson.isEmpty()) {
			return null;
		}
		try {
			JsonObject o = JsonParser.parseString(petInfoJson).getAsJsonObject();
			Info i = new Info();
			i.type = o.has("type") ? o.get("type").getAsString() : null;
			i.tier = o.has("tier") ? o.get("tier").getAsString() : null;
			i.exp = o.has("exp") ? o.get("exp").getAsDouble() : Double.NaN;
			i.heldItem = o.has("heldItem") && !o.get("heldItem").isJsonNull() ? o.get("heldItem").getAsString() : null;
			i.candyUsed = o.has("candyUsed") ? o.get("candyUsed").getAsInt() : 0;
			i.active = o.has("active") && o.get("active").getAsBoolean();
			return i.type == null ? null : i;
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** "ENDER_DRAGON" -> "Ender Dragon"; "PET_ITEM_TIER_BOOST" -> "Tier Boost". */
	public static String pretty(String id) {
		if (id == null) {
			return "";
		}
		String s = id.startsWith("PET_ITEM_") ? id.substring(9) : id;
		StringBuilder b = new StringBuilder();
		for (String part : s.split("_")) {
			if (part.isEmpty()) {
				continue;
			}
			if (b.length() > 0) {
				b.append(' ');
			}
			b.append(part.charAt(0)).append(part.substring(1).toLowerCase(Locale.ROOT));
		}
		return b.toString();
	}

	/** Rarity index from a "§x" colour code before a pet name (§6 = Legendary), -1 if unknown. */
	public static int rarityFromColor(char code) {
		return switch (Character.toLowerCase(code)) {
			case 'f' -> 0;
			case 'a' -> 1;
			case '9' -> 2;
			case '5' -> 3;
			case '6' -> 4;
			case 'd' -> 5;
			default -> -1;
		};
	}

	/** Rarity index of the pet name in a raw tab/chat line ("§7[Lvl 87] §6Ender Dragon"), -1 if none. */
	public static int rarityInRaw(String raw) {
		int i = raw.indexOf(']');
		if (i < 0) {
			return -1;
		}
		int found = -1;
		for (int j = i + 1; j + 1 < raw.length(); j++) {
			char c = raw.charAt(j);
			if (c == '§') {
				int r = rarityFromColor(raw.charAt(j + 1));
				if (r >= 0) {
					found = r;
				}
				j++;
			} else if (c != ' ') {
				return found;
			}
		}
		return found;
	}
}
