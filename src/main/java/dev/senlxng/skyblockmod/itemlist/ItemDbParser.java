package dev.senlxng.skyblockmod.itemlist;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads Hypixel's {@code /v2/resources/skyblock/items} with a streaming reader, keeping only
 * the fields the item list uses (the full answer is ~5 MB of stats and museum data).
 */
public final class ItemDbParser {
	private ItemDbParser() {
	}

	public static ItemDb parse(Reader in) throws IOException {
		List<SkyItem> list = new ArrayList<>(6000);
		boolean success = false;
		try (JsonReader r = new JsonReader(in)) {
			r.beginObject();
			while (r.hasNext()) {
				String name = r.nextName();
				if (name.equals("success")) {
					success = r.nextBoolean();
				} else if (name.equals("items")) {
					r.beginArray();
					while (r.hasNext()) {
						SkyItem item = readItem(r);
						if (item != null) {
							list.add(item);
						}
					}
					r.endArray();
				} else {
					r.skipValue();
				}
			}
			r.endObject();
		}
		if (!success || list.isEmpty()) {
			throw new IOException("Item list is empty or the API said success=false");
		}
		return new ItemDb(list);
	}

	private static SkyItem readItem(JsonReader r) throws IOException {
		String id = null;
		String name = null;
		String tier = null;
		String category = null;
		String material = null;
		int durability = 0;
		String skin = null;
		int color = -1;
		boolean glowing = false;
		double npcSell = Double.NaN;
		String itemModel = null;
		r.beginObject();
		while (r.hasNext()) {
			switch (r.nextName()) {
				case "id" -> id = string(r);
				case "name" -> name = string(r);
				case "tier" -> tier = string(r);
				case "category" -> category = string(r);
				case "material" -> material = string(r);
				case "durability" -> durability = r.peek() == JsonToken.NUMBER ? r.nextInt() : skip(r);
				case "glowing" -> glowing = r.peek() == JsonToken.BOOLEAN ? r.nextBoolean() : skip(r) != 0;
				case "npc_sell_price" -> npcSell = r.peek() == JsonToken.NUMBER ? r.nextDouble() : skip(r);
				case "color" -> color = parseColor(string(r));
				case "skin" -> skin = readSkin(r);
				case "item_model" -> itemModel = string(r);
				default -> r.skipValue();
			}
		}
		r.endObject();
		if (id == null || id.isEmpty() || name == null) {
			return null;
		}
		return new SkyItem(id, name, tier, category, material, durability, skin, color, glowing, npcSell, itemModel);
	}

	/** "skin": {"value": "...", "signature": "..."} (older entries had a plain string). */
	private static String readSkin(JsonReader r) throws IOException {
		if (r.peek() == JsonToken.STRING) {
			return r.nextString();
		}
		if (r.peek() != JsonToken.BEGIN_OBJECT) {
			r.skipValue();
			return null;
		}
		String value = null;
		r.beginObject();
		while (r.hasNext()) {
			if (r.nextName().equals("value")) {
				value = string(r);
			} else {
				r.skipValue();
			}
		}
		r.endObject();
		return value;
	}

	private static String string(JsonReader r) throws IOException {
		if (r.peek() == JsonToken.STRING || r.peek() == JsonToken.NUMBER) {
			return r.nextString();
		}
		r.skipValue();
		return null;
	}

	private static int skip(JsonReader r) throws IOException {
		r.skipValue();
		return 0;
	}

	/** "255,0,128" -> 0xFF0080, or -1. */
	static int parseColor(String s) {
		if (s == null) {
			return -1;
		}
		String[] parts = s.split(",");
		if (parts.length != 3) {
			return -1;
		}
		try {
			int rgb = 0;
			for (String p : parts) {
				int v = Integer.parseInt(p.trim());
				if (v < 0 || v > 255) {
					return -1;
				}
				rgb = rgb << 8 | v;
			}
			return rgb;
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}
