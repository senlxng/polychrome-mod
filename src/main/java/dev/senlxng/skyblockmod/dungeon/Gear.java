package dev.senlxng.skyblockmod.dungeon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * A player's weapon and armour from Hypixel's SkyBlock profile data. Hypixel sends items as
 * base64 + gzip + NBT ({@code inventory.inv_armor.data}, {@code inventory.inv_contents.data});
 * they're only there if the player turned on inventory API access, otherwise
 * {@link #hidden} is true. Pure Java with a tiny NBT reader; bad data gives nothing, never
 * an exception.
 */
public final class Gear {
	/** "Hyperion", or "" if none found. */
	public String weapon = "";
	/** "Necron's armor", "Storm's armor (3/4)", or the helmet's name when the set is mixed. */
	public String armor = "";
	public boolean hidden = true;

	private static final Pattern COLOR = Pattern.compile("§.");
	private static final Pattern STARS = Pattern.compile("[✪➊➋➌➍➎]+");
	private static final Pattern WEAPON_TYPE = Pattern.compile(
			"\\b(?:DUNGEON )?(?:SWORD|LONGSWORD|BOW)\\b");
	private static final java.util.Set<String> PIECES = java.util.Set.of("helmet", "hat", "hood", "crown", "mask",
			"cap", "head", "chestplate", "tunic", "jacket", "shirt", "leggings", "pants", "trousers", "boots", "shoes",
			"slippers", "sandals", "galoshes");

	/**
	 * One item: display name (with § colours), lore without colour codes, lore with colours,
	 * the SkyBlock id ("HYPERION", "" if none) and stack size.
	 */
	public record Item(String name, List<String> lore, List<String> rawLore, String id, int count) {
		public Item(String name, List<String> lore) {
			this(name, lore, lore, "", 1);
		}
	}

	/** Reads gear from one profile member object. */
	public static Gear parse(JsonObject member) {
		Gear g = new Gear();
		try {
			JsonObject inv = member.has("inventory") ? member.getAsJsonObject("inventory") : member; // v2, or old v1 shape
			String armorData = data(inv, "inv_armor");
			String invData = data(inv, "inv_contents");
			if (armorData == null && invData == null) {
				return g;
			}
			g.hidden = false;
			if (armorData != null) {
				g.armor = armorName(items(armorData));
			}
			if (invData != null) {
				for (Item it : items(invData)) {
					if (it != null && isWeapon(it)) {
						g.weapon = cleanName(it.name);
						break;
					}
				}
			}
		} catch (RuntimeException | IOException e) {
			// keep what we have
		}
		return g;
	}

	private static String data(JsonObject inv, String key) {
		JsonElement e = inv.get(key);
		if (e == null || !e.isJsonObject() || !e.getAsJsonObject().has("data")) {
			return null;
		}
		return e.getAsJsonObject().get("data").getAsString();
	}

	static boolean isWeapon(Item it) {
		for (int i = it.lore.size() - 1; i >= 0; i--) {
			String l = it.lore.get(i).trim();
			if (!l.isEmpty()) {
				return WEAPON_TYPE.matcher(l).find(); // the rarity line, e.g. "LEGENDARY DUNGEON SWORD"
			}
		}
		return false;
	}

	/** "§d✪✪✪✪✪ Heroic Hyperion §c➎" -> "Heroic Hyperion". */
	public static String cleanName(String raw) {
		String s = STARS.matcher(COLOR.matcher(raw).replaceAll("")).replaceAll("");
		return s.replaceAll("\\s+", " ").trim();
	}

	/** Armour list as Hypixel sends it (boots, leggings, chestplate, helmet; nulls for empty). */
	static String armorName(List<Item> pieces) {
		List<String[]> words = new ArrayList<>();
		String helmet = null;
		for (Item it : pieces) {
			if (it == null) {
				continue;
			}
			String name = cleanName(it.name);
			helmet = name; // last one in the list is the helmet
			String[] w = name.split(" ");
			if (w.length > 1 && PIECES.contains(w[w.length - 1].toLowerCase(Locale.ROOT))) {
				w = java.util.Arrays.copyOf(w, w.length - 1);
			}
			words.add(w);
		}
		if (words.isEmpty()) {
			return "";
		}
		// The words every piece ends with ("Ancient Necron's", "Necron's" -> "Necron's")
		int common = 0;
		outer:
		while (true) {
			String word = null;
			for (String[] w : words) {
				if (w.length <= common) {
					break outer;
				}
				String x = w[w.length - 1 - common];
				if (word == null) {
					word = x;
				} else if (!word.equals(x)) {
					break outer;
				}
			}
			common++;
		}
		if (common == 0 || words.size() < 2) {
			return helmet == null ? "" : helmet;
		}
		String[] w = words.get(0);
		String set = String.join(" ", java.util.Arrays.copyOfRange(w, w.length - common, w.length));
		return set + " armor" + (words.size() < 4 ? " (" + words.size() + "/4)" : "");
	}

	// ---- base64 + gzip + NBT ----

	/** The items in an inventory blob: list "i" of compounds; null for empty slots. */
	public static List<Item> items(String base64) throws IOException {
		byte[] raw = Base64.getDecoder().decode(base64);
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(raw)))) {
			int type = in.readByte();
			if (type != 10) {
				return List.of();
			}
			in.readUTF();
			Object root = read(in, 10, 0);
			List<Item> out = new ArrayList<>();
			if (root instanceof Map<?, ?> m && m.get("i") instanceof List<?> list) {
				for (Object o : list) {
					out.add(toItem(o));
				}
			}
			return out;
		}
	}

	private static Item toItem(Object o) {
		if (!(o instanceof Map<?, ?> m) || !(m.get("tag") instanceof Map<?, ?> tag)
				|| !(tag.get("display") instanceof Map<?, ?> display) || !(display.get("Name") instanceof String name)) {
			return null;
		}
		List<String> lore = new ArrayList<>();
		List<String> raw = new ArrayList<>();
		if (display.get("Lore") instanceof List<?> l) {
			for (Object x : l) {
				if (x instanceof String s) {
					raw.add(s);
					lore.add(COLOR.matcher(s).replaceAll(""));
				}
			}
		}
		String id = tag.get("ExtraAttributes") instanceof Map<?, ?> ea && ea.get("id") instanceof String i ? i : "";
		int count = m.get("Count") instanceof Number n ? Math.max(1, n.intValue()) : 1;
		return new Item(name, lore, raw, id, count);
	}

	/** NBT payload of the given type: Map for compounds, List for lists, String, numbers; arrays skipped. */
	private static Object read(DataInputStream in, int type, int depth) throws IOException {
		if (depth > 32) {
			throw new IOException("NBT too deep");
		}
		switch (type) {
			case 1:
				return in.readByte();
			case 2:
				return in.readShort();
			case 3:
				return in.readInt();
			case 4:
				return in.readLong();
			case 5:
				return in.readFloat();
			case 6:
				return in.readDouble();
			case 7:
				in.skipNBytes(checked(in.readInt()));
				return null;
			case 8:
				return in.readUTF();
			case 9: {
				int inner = in.readByte();
				int n = checked(in.readInt());
				List<Object> list = new ArrayList<>(Math.min(n, 256));
				for (int i = 0; i < n; i++) {
					list.add(read(in, inner, depth + 1));
				}
				return list;
			}
			case 10: {
				Map<String, Object> map = new HashMap<>();
				while (true) {
					int t = in.readByte();
					if (t == 0) {
						return map;
					}
					String key = in.readUTF();
					map.put(key, read(in, t, depth + 1));
				}
			}
			case 11:
				in.skipNBytes(checked(in.readInt()) * 4L);
				return null;
			case 12:
				in.skipNBytes(checked(in.readInt()) * 8L);
				return null;
			default:
				throw new IOException("Bad NBT type " + type);
		}
	}

	private static int checked(int n) throws IOException {
		if (n < 0 || n > 1_000_000) {
			throw new IOException("Bad NBT length");
		}
		return n;
	}
}
