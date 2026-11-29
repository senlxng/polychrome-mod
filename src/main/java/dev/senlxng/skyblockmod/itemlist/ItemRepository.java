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

	private static final URI PETNUMS_URI = URI.create(
			"https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/constants/petnums.json");
	private static final long PETS_MAX_AGE_MS = 7 * 24 * 3600_000L;
	private static final long SKINS_MAX_AGE_MS = 30 * 24 * 3600_000L;

	private static volatile ItemDb db = ItemDb.EMPTY;
	/** Hypixel's items, and the pets added from the NEU repo; the list shows both. */
	private static java.util.List<SkyItem> baseItems = java.util.List.of();
	private static java.util.List<SkyItem> petItems = java.util.List.of();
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
			startPets();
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
		synchronized (ItemRepository.class) {
			baseItems = java.util.List.of();
			petItems = java.util.List.of();
		}
		PetCatalog.setNums(null);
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
		synchronized (ItemRepository.class) {
			baseItems = parsed.list();
			rebuild();
		}
	}

	/** Builds the list from Hypixel's items plus the pets. Nothing is shown before Hypixel's items are in. */
	private static synchronized void rebuild() {
		if (!running || baseItems.isEmpty()) {
			return;
		}
		if (petItems.isEmpty()) {
			db = new ItemDb(baseItems);
		} else {
			java.util.List<SkyItem> all = new java.util.ArrayList<>(baseItems.size() + petItems.size());
			all.addAll(baseItems);
			all.addAll(petItems);
			db = new ItemDb(all);
		}
		version++;
	}

	// ---- Pets (Hypixel's item list has none) ----

	/** Pets load on their own thread: the head textures take a while to fetch the first time. */
	private static void startPets() {
		Thread t = new Thread(ItemRepository::loadPets, "Polychrome-Pets");
		t.setDaemon(true);
		t.start();
	}

	private static void loadPets() {
		try {
			com.google.gson.JsonObject nums = readPetnums();
			if (nums == null || !running) {
				return;
			}
			PetCatalog.setNums(nums);
			Path skinFile = cacheDir().resolve("pet_skins.json");
			java.util.Map<String, String> skins = readSkins(skinFile);
			synchronized (ItemRepository.class) {
				petItems = PetCatalog.items(nums, skins);
				rebuild();
			}
			boolean changed = false;
			for (String type : PetCatalog.types(nums)) {
				if (!running) {
					return;
				}
				String id = PetCatalog.bestId(nums, type);
				if (skins.containsKey(type) || id == null) {
					continue;
				}
				String skin = fetchSkin(id);
				if (skin != null) { // null = network trouble: try again next start
					skins.put(type, skin);
					changed = true;
				}
			}
			if (changed && running) {
				writeAtomically(skinFile, new com.google.gson.Gson().toJson(skins).getBytes(StandardCharsets.UTF_8));
				synchronized (ItemRepository.class) {
					petItems = PetCatalog.items(nums, skins);
					rebuild();
				}
			}
			Polychrome.LOGGER.info("Added {} pets to the item list", petItems.size());
		} catch (Throwable t) {
			QuietLog.warnOnce("pets", "Could not add pets to the item list (" + t + ")", null);
		}
	}

	private static com.google.gson.JsonObject readPetnums() {
		Path file = cacheDir().resolve("petnums.json");
		try {
			boolean fresh = Files.exists(file)
					&& System.currentTimeMillis() - Files.getLastModifiedTime(file).toMillis() < PETS_MAX_AGE_MS;
			if (!fresh) {
				HttpClient c = client;
				if (c != null) {
					try {
						HttpResponse<byte[]> r = c.send(HttpRequest.newBuilder(PETNUMS_URI).timeout(Duration.ofSeconds(30))
								.header("User-Agent", userAgent()).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
						if (r.statusCode() == 200) {
							writeAtomically(file, r.body());
						}
					} catch (IOException | InterruptedException e) {
						// fall back to an older copy below
						if (e instanceof InterruptedException) {
							Thread.currentThread().interrupt();
						}
					}
				}
			}
			if (Files.exists(file)) {
				return com.google.gson.JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			}
		} catch (Exception e) {
			QuietLog.warnOnce("petnums", "Could not read the pet list (" + e + ")", null);
		}
		return null;
	}

	private static java.util.Map<String, String> readSkins(Path file) {
		java.util.Map<String, String> out = new java.util.HashMap<>();
		try {
			if (Files.exists(file)
					&& System.currentTimeMillis() - Files.getLastModifiedTime(file).toMillis() < SKINS_MAX_AGE_MS) {
				for (var e : com.google.gson.JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
						.getAsJsonObject().entrySet()) {
					out.put(e.getKey(), e.getValue().getAsString());
				}
			}
		} catch (Exception e) {
			out.clear(); // broken file: fetch again
		}
		return out;
	}

	/** The head texture of one pet from its NEU file; "" when there is none (so it isn't asked again), null on network trouble. */
	private static String fetchSkin(String id) {
		HttpClient c = client;
		String file = neuFileName(id);
		if (c == null || file == null) {
			return null;
		}
		try {
			HttpResponse<String> r = c.send(HttpRequest.newBuilder(URI.create(NEU_URL + file + ".json"))
					.timeout(Duration.ofSeconds(20)).header("User-Agent", userAgent()).GET().build(),
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			if (r.statusCode() == 200) {
				var o = com.google.gson.JsonParser.parseString(r.body()).getAsJsonObject();
				String skin = o.has("nbttag") ? PetCatalog.skinFromNbt(o.get("nbttag").getAsString()) : null;
				return skin == null ? "" : skin;
			}
			return r.statusCode() == 404 ? "" : null;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (Exception e) {
			// network trouble or a file we can't read
		}
		return null;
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
