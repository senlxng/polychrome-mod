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
