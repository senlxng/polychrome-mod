package dev.senlxng.skyblockmod.profile;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

/**
 * No-key profile data (0.5.29-alpha): a player's recent auctions and bids from Coflnet's public API
 * (sky.coflnet.com/api/player/{uuid}/auctions and /bids). Hypixel's own profile data needs a key,
 * so this is what the Profile Viewer can show without one. Pure Java; bad JSON gives an empty list.
 */
public final class PublicTrades {
	/** One auction: name with § codes, price = highest bid (or starting bid if none), end time "2026-09-04T12:08". */
	public record Trade(String item, String tag, long price, long ownBid, boolean bin, String end) {
	}

	private PublicTrades() {
	}

	public static List<Trade> parse(String json) {
		List<Trade> out = new ArrayList<>();
		if (json == null || json.isBlank()) {
			return out;
		}
		try {
			JsonElement root = JsonParser.parseString(json);
			if (!root.isJsonArray()) {
				return out;
			}
			JsonArray a = root.getAsJsonArray();
			for (JsonElement e : a) {
				if (!e.isJsonObject()) {
					continue;
				}
				JsonObject o = e.getAsJsonObject();
				String item = str(o, "itemName");
				if (item.isEmpty()) {
					continue;
				}
				long high = num(o, "highestBid");
				long start = num(o, "startingBid");
				String end = str(o, "end");
				if (end.length() > 16) {
					end = end.substring(0, 16);
				}
				out.add(new Trade(item, str(o, "tag"), high > 0 ? high : start, num(o, "highestOwnBid"),
						o.has("bin") && o.get("bin").getAsBoolean(), end));
			}
		} catch (RuntimeException ex) {
			out.clear();
		}
		return out;
	}

	private static String str(JsonObject o, String k) {
		JsonElement e = o.get(k);
		return e == null || e.isJsonNull() ? "" : e.getAsString();
	}

	private static long num(JsonObject o, String k) {
		JsonElement e = o.get(k);
		return e == null || e.isJsonNull() ? 0 : e.getAsLong();
	}
}
