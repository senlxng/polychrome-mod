package dev.senlxng.skyblockmod.economy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.QuietLog;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * Opens the cheapest Buy It Now auction of an item, for a snipe alert you clicked: the active BIN
 * auctions come from sky.coflnet.com (public, off the game thread), then {@code /viewauction <id>}
 * is sent. If that doesn't work, {@code /ahs <name>} searches the auction house instead. Only
 * ever runs because you clicked; never bids or buys.
 */
public final class AuctionLookup {
	private static final String URL = "https://sky.coflnet.com/api/auctions/tag/%s/active/bin";
	private static volatile HttpClient client;

	private AuctionLookup() {
	}

	/** The uuid of the cheapest auction in Coflnet's list, or null. Pure (smoke test, unit test). */
	public static String cheapestUuid(String json) {
		try {
			JsonElement root = JsonParser.parseString(json);
			if (!root.isJsonArray()) {
				return null;
			}
			JsonArray a = root.getAsJsonArray();
			String best = null;
			double bestPrice = Double.MAX_VALUE;
			for (JsonElement e : a) {
				if (!e.isJsonObject()) {
					continue;
				}
				JsonObject o = e.getAsJsonObject();
				String uuid = o.has("uuid") && o.get("uuid").isJsonPrimitive() ? o.get("uuid").getAsString() : null;
				double price = number(o, "startingBid");
				if (Double.isNaN(price)) {
					price = number(o, "price");
				}
				if (uuid != null && !uuid.isBlank() && (best == null || price < bestPrice)) {
					best = uuid.replace("-", "");
					bestPrice = Double.isNaN(price) ? Double.MAX_VALUE : price;
				}
			}
			return best;
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static double number(JsonObject o, String key) {
		try {
			return o.has(key) ? o.get(key).getAsDouble() : Double.NaN;
		} catch (RuntimeException e) {
			return Double.NaN;
		}
	}

	/** Looks the item up and opens its cheapest BIN. Main thread in, main thread out. */
	public static void open(String itemId, String name) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		mc.player.sendOverlayMessage(Component.literal("Finding the cheapest " + name + "…").withStyle(ChatFormatting.GOLD));
		HttpClient c = client;
		if (c == null) {
			c = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
			client = c;
		}
		HttpRequest req = HttpRequest.newBuilder(URI.create(String.format(Locale.ROOT, URL,
						URLEncoder.encode(itemId, StandardCharsets.UTF_8))))
				.timeout(Duration.ofSeconds(10))
				.header("User-Agent", Polychrome.NAME + "/" + Polychrome.VERSION + " (Minecraft mod)")
				.GET().build();
		c.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
				.thenApply(r -> r.statusCode() == 200 ? cheapestUuid(r.body()) : null)
				.exceptionally(t -> {
					QuietLog.warnOnce("auction-lookup", "Couldn't look up auctions (" + t + ")", null);
					return null;
				})
				.thenAccept(uuid -> mc.execute(() -> {
					if (mc.player == null || mc.getConnection() == null) {
						return;
					}
					if (uuid != null) {
						mc.player.connection.sendCommand("viewauction " + uuid);
					} else {
						mc.player.connection.sendCommand("ahs " + name);
					}
				}));
	}
}
