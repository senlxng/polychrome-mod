package dev.senlxng.skyblockmod.dungeon;

import com.google.gson.JsonParser;
import dev.senlxng.skyblockmod.Polychrome;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Looks up a player's Catacombs level and secrets: name -> UUID (Mojang), then Hypixel's
 * player and SkyBlock profile data with the user's own API key. One background thread, at
 * most one request per name every 10 minutes; results are cached. Without a key nothing is
 * downloaded. The key is never logged.
 */
public final class ProfileService {
	private static final long CACHE_MS = 10 * 60_000;
	private static final Duration TIMEOUT = Duration.ofSeconds(10);

	private static final Map<String, PlayerStats> DONE = new ConcurrentHashMap<>();
	private static final Map<String, Long> ASKED = new ConcurrentHashMap<>();
	private static volatile String apiKey = "";
	private static ExecutorService io;
	private static HttpClient client;

	private ProfileService() {
	}

	public static void setKey(String key) {
		apiKey = key == null ? "" : key.trim();
		ASKED.clear();
	}

	public static boolean hasKey() {
		return !apiKey.isEmpty();
	}

	/** Stats if known; otherwise starts a lookup (when a key is set) and returns null. */
	public static PlayerStats get(String name) {
		String k = name.toLowerCase(java.util.Locale.ROOT);
		PlayerStats s = DONE.get(k);
		long now = System.currentTimeMillis();
		Long asked = ASKED.get(k);
		if ((s == null || asked == null || now - asked > CACHE_MS) && hasKey() && (asked == null || now - asked > CACHE_MS)) {
			ASKED.put(k, now);
			executor().execute(() -> fetch(k));
		}
		return s;
	}

	/** Smoke test: pretend a lookup finished. */
	public static void putForTest(String name, PlayerStats s) {
		DONE.put(name.toLowerCase(java.util.Locale.ROOT), s);
		ASKED.put(name.toLowerCase(java.util.Locale.ROOT), System.currentTimeMillis());
	}

	private static synchronized ExecutorService executor() {
		if (io == null) {
			io = Executors.newSingleThreadExecutor(r -> {
				Thread t = new Thread(r, "Polychrome-Profiles");
				t.setDaemon(true);
				return t;
			});
			client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
		}
		return io;
	}

	/** Raw answers for the Profile Viewer: null fields when that part failed. */
	public record Raw(String name, String uuid, String player, String profiles, String error) {
	}

	/**
	 * Full lookup for the Profile Viewer on the background thread; {@code done} runs there too.
	 * No caching here (the viewer keeps its own); without a key it answers with an error at once.
	 */
	public static void fetchRaw(String name, java.util.function.Consumer<Raw> done) {
		if (!hasKey()) {
			done.accept(new Raw(name, "", null, null, "no-key"));
			return;
		}
		executor().execute(() -> {
			try {
				String mojang = get("https://api.mojang.com/users/profiles/minecraft/" + name, false);
				if (mojang == null) {
					done.accept(new Raw(name, "", null, null, "No player called " + name));
					return;
				}
				var mj = JsonParser.parseString(mojang).getAsJsonObject();
				String uuid = mj.get("id").getAsString();
				String real = mj.has("name") ? mj.get("name").getAsString() : name;
				String player = get("https://api.hypixel.net/v2/player?uuid=" + uuid, true);
				String profiles = get("https://api.hypixel.net/v2/skyblock/profiles?uuid=" + uuid, true);
				done.accept(new Raw(real, uuid, player, profiles, profiles == null
						? "Hypixel didn't answer (wrong or expired API key, or too many lookups)" : null));
			} catch (Exception e) {
				done.accept(new Raw(name, "", null, null, "Lookup failed: " + e.getClass().getSimpleName()));
			}
		});
	}

	/** No-key answers (Mojang + Coflnet): null fields when that part failed. */
	public record PublicRaw(String name, String uuid, String auctions, String bids, String error) {
	}

	/**
	 * What can be shown without a key: the player's uuid (Mojang) and recent auctions and bids
	 * from Coflnet's public API. Background thread; {@code done} runs there too.
	 */
	public static void fetchPublic(String name, java.util.function.Consumer<PublicRaw> done) {
		executor().execute(() -> {
			try {
				String mojang = get("https://api.mojang.com/users/profiles/minecraft/" + name, false);
				if (mojang == null) {
					done.accept(new PublicRaw(name, "", null, null, "No player called " + name));
					return;
				}
				var mj = JsonParser.parseString(mojang).getAsJsonObject();
				String uuid = mj.get("id").getAsString();
				String real = mj.has("name") ? mj.get("name").getAsString() : name;
				String auctions = get("https://sky.coflnet.com/api/player/" + uuid + "/auctions?page=0", false);
				String bids = get("https://sky.coflnet.com/api/player/" + uuid + "/bids?page=0", false);
				done.accept(new PublicRaw(real, uuid, auctions, bids, null));
			} catch (Exception e) {
				done.accept(new PublicRaw(name, "", null, null, "Lookup failed: " + e.getClass().getSimpleName()));
			}
		});
	}

	/** The Garden of one profile (Profile Viewer); {@code done} gets the body or null, on the background thread. */
	public static void fetchGarden(String profileId, java.util.function.Consumer<String> done) {
		if (!hasKey() || !profileId.matches("[0-9a-fA-F-]{32,36}")) {
			done.accept(null);
			return;
		}
		executor().execute(() -> {
			try {
				done.accept(get("https://api.hypixel.net/v2/skyblock/garden?profile=" + profileId, true));
			} catch (Exception e) {
				done.accept(null);
			}
		});
	}

	private static void fetch(String name) {
		try {
			String mojang = get("https://api.mojang.com/users/profiles/minecraft/" + name, false);
			if (mojang == null) {
				return;
			}
			String uuid = JsonParser.parseString(mojang).getAsJsonObject().get("id").getAsString();
			String player = get("https://api.hypixel.net/v2/player?uuid=" + uuid, true);
			String profiles = get("https://api.hypixel.net/v2/skyblock/profiles?uuid=" + uuid, true);
			DONE.put(name, PlayerStats.parse(player, profiles, uuid));
		} catch (Exception e) {
			Polychrome.LOGGER.debug("Profile lookup for {} failed: {}", name, e.toString());
		}
	}

	private static String get(String url, boolean hypixel) throws Exception {
		HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT)
				.header("User-Agent", Polychrome.NAME + "/" + Polychrome.VERSION + " (Minecraft mod)");
		if (hypixel) {
			b.header("API-Key", apiKey);
		}
		HttpResponse<String> r = client.send(b.build(), HttpResponse.BodyHandlers.ofString());
		return r.statusCode() == 200 ? r.body() : null;
	}
}
