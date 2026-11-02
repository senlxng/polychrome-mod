package dev.senlxng.skyblockmod.itemlist;

import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.QuietLog;
import net.fabricmc.loader.api.FabricLoader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Where the item list gets its data.
 *
 * <ul>
 *   <li><b>All items</b>: Hypixel's public {@code /v2/resources/skyblock/items} (names,
 *       rarity, category, NPC price, head textures). Downloaded once a day, kept gzipped in
 *       {@code config/polychrome/cache/items.json.gz} so the list is there right away.</li>
 *   <li><b>Recipes, descriptions and wiki links</b>: one small file per item from the NEU item repo on
 *       GitHub, fetched only when you open or hover an item, cached for a week.</li>
 * </ul>
 * All network and disk work runs on one background thread.
 */
public final class ItemRepository {
	private static final URI ITEMS_URI = URI.create("https://api.hypixel.net/v2/resources/skyblock/items");
	private static final String NEU_URL = "https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/items/";
	private static final long ITEMS_MAX_AGE_MS = 24 * 3600_000L;
	private static final long NEU_MAX_AGE_MS = 7 * 24 * 3600_000L;
	private static final long RETRY_MS = 5 * 60_000L;
	/** Item ids are used as file names, so only allow safe characters. */
	private static final Pattern SAFE_ID = Pattern.compile("^[A-Za-z0-9_\\-;]{1,64}$");

	/** What we know about an item's NEU file. */
	public enum Status { LOADING, READY, MISSING, FAILED }

	public record NeuResult(Status status, NeuItem item) {
	}

	private static volatile ItemDb db = ItemDb.EMPTY;
	private static volatile int version;
	private static final Map<String, NeuResult> NEU = new ConcurrentHashMap<>();

	private static ExecutorService io;
	private static volatile HttpClient client;
	private static volatile boolean running;
	private static volatile boolean fetching;
	private static volatile long nextFetchAt = Long.MAX_VALUE; // set once the cache was checked

	private ItemRepository() {
	}

	public static synchronized void start() {
		if (running) {
			return;
		}
		running = true;
		io = Executors.newSingleThreadExecutor(r -> {
			Thread t = new Thread(r, "Polychrome-Items");
			t.setDaemon(true);
			return t;
		});
		io.execute(() -> {
			HttpClient c = HttpClient.newBuilder()
					.connectTimeout(Duration.ofSeconds(10))
					.followRedirects(HttpClient.Redirect.NORMAL)
					.build();
			synchronized (ItemRepository.class) {
				if (running) {
					client = c;
				} else {
					c.shutdownNow();
				}
			}
			loadCache();
		});
	}

	public static synchronized void stop() {
		if (!running) {
			return;
		}
		running = false;
		if (client != null) {
			client.shutdownNow();
			client = null;
		}
		io.shutdownNow();
		io = null;
		db = ItemDb.EMPTY;
		NEU.clear();
		fetching = false;
		nextFetchAt = Long.MAX_VALUE;
		version++;
	}

	/** Call every tick: starts the daily download when it's due. */
	public static void tick() {
		if (running && !fetching && System.currentTimeMillis() >= nextFetchAt && client != null) {
			fetching = true;
			io.execute(ItemRepository::downloadItems);
		}
	}

	public static ItemDb db() {
		return db;
	}

	/** Changes whenever the item list is replaced. */
	public static int version() {
		return version;
	}

	public static boolean loading() {
		return running && db.size() == 0;
	}

	// ---- Item list ----

	private static Path cacheDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(Polychrome.MOD_ID).resolve("cache");
	}

	private static void loadCache() {
		Path file = cacheDir().resolve("items.json.gz");
		long age = Long.MAX_VALUE;
		try {
			if (Files.exists(file)) {
				age = System.currentTimeMillis() - Files.getLastModifiedTime(file).toMillis();
				try (Reader r = new InputStreamReader(new GZIPInputStream(Files.newInputStream(file), 65536),
						StandardCharsets.UTF_8)) {
					publish(ItemDbParser.parse(r));
					Polychrome.LOGGER.info("Loaded {} cached SkyBlock items", db.size());
				}
			}
		} catch (Exception e) {
			QuietLog.warnOnce("items-cache", "Ignoring broken item cache " + file, e);
			age = Long.MAX_VALUE;
		}
		// Fresh cache: next download in a day. Old or missing: right away.
		nextFetchAt = age < ITEMS_MAX_AGE_MS ? System.currentTimeMillis() + (ITEMS_MAX_AGE_MS - age) : 0;
	}

	private static void downloadItems() {
		try {
			HttpRequest request = HttpRequest.newBuilder(ITEMS_URI)
					.timeout(Duration.ofSeconds(60))
					.header("User-Agent", userAgent())
					.header("Accept-Encoding", "gzip")
					.GET().build();
			HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
			if (response.statusCode() != 200) {
				throw new IOException("HTTP " + response.statusCode());
			}
			byte[] body = response.body();
			boolean gzip = response.headers().firstValue("Content-Encoding")
					.map(v -> v.equalsIgnoreCase("gzip")).orElse(false);
			byte[] gz = gzip ? body : gzip(body);
			ItemDb parsed;
			try (Reader r = new InputStreamReader(new GZIPInputStream(new ByteArrayInputStream(gz), 65536),
					StandardCharsets.UTF_8)) {
				parsed = ItemDbParser.parse(r);
			}
			if (!running) {
				return;
			}
			publish(parsed);
			writeAtomically(cacheDir().resolve("items.json.gz"), gz);
			Polychrome.LOGGER.info("Downloaded {} SkyBlock items", parsed.size());
			nextFetchAt = System.currentTimeMillis() + ITEMS_MAX_AGE_MS;
		} catch (Throwable t) {
			if (running) {
				QuietLog.warnOnce("items-download", "Could not download the SkyBlock item list (" + t + "), will retry", null);
			}
			nextFetchAt = System.currentTimeMillis() + RETRY_MS;
		} finally {
			fetching = false;
		}
	}

	private static void publish(ItemDb parsed) {
		db = parsed;
		version++;
	}

	// ---- NEU item files (recipes) ----

	/** Recipe info for an item; starts loading it the first time (returns LOADING meanwhile). */
	public static NeuResult neu(String id) {
		String file = neuFileName(id);
		if (file == null || !running) {
			return new NeuResult(Status.MISSING, null);
		}
		NeuResult r = NEU.get(file);
		if (r != null) {
			return r;
		}
		NeuResult loading = new NeuResult(Status.LOADING, null);
		if (NEU.putIfAbsent(file, loading) == null) {
			io.execute(() -> loadNeu(file));
		}
		return loading;
	}

	/** What is already known about an item's NEU file, without starting a download (null if nothing). */
	public static NeuResult peekNeu(String id) {
		String file = neuFileName(id);
		return file == null || !running ? null : NEU.get(file);
	}

	/** "INK_SACK:4" -> "INK_SACK-4", or null if the id has odd characters. */
	static String neuFileName(String id) {
		if (id == null) {
			return null;
		}
		String f = id.replace(':', '-');
		return SAFE_ID.matcher(f).matches() ? f : null;
	}

	private static void loadNeu(String file) {
		Path cached = cacheDir().resolve("neu").resolve(file + ".json");
		try {
			String json = null;
			if (Files.exists(cached)
					&& System.currentTimeMillis() - Files.getLastModifiedTime(cached).toMillis() < NEU_MAX_AGE_MS) {
				json = Files.readString(cached, StandardCharsets.UTF_8);
			}
			if (json == null) {
				HttpClient c = client;
				if (c == null) {
					NEU.remove(file); // client not ready yet: try again next time it's asked for
					return;
				}
				HttpRequest request = HttpRequest.newBuilder(URI.create(NEU_URL + file + ".json"))
						.timeout(Duration.ofSeconds(20))
						.header("User-Agent", userAgent())
						.GET().build();
				HttpResponse<String> response = c.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
				if (response.statusCode() == 404) {
					NEU.put(file, new NeuResult(Status.MISSING, null));
					return;
				}
				if (response.statusCode() != 200) {
					throw new IOException("HTTP " + response.statusCode());
				}
				json = response.body();
				writeAtomically(cached, json.getBytes(StandardCharsets.UTF_8));
			}
			NEU.put(file, new NeuResult(Status.READY, NeuItem.parse(json)));
		} catch (Throwable t) {
			QuietLog.warnOnce("neu-" + file, "Could not load NEU data for " + file + " (" + t + ")", null);
			NEU.put(file, new NeuResult(Status.FAILED, null));
		}
	}

	// ---- Helpers ----

	private static String userAgent() {
		return Polychrome.NAME + "/" + Polychrome.VERSION + " (Minecraft mod)";
	}

	private static byte[] gzip(byte[] plain) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream(plain.length / 3);
		try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
			gz.write(plain);
		}
		return out.toByteArray();
	}

	private static void writeAtomically(Path file, byte[] data) throws IOException {
		Files.createDirectories(file.getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		Files.write(tmp, data);
		Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
	}
}
