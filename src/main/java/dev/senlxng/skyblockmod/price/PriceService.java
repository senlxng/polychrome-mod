package dev.senlxng.skyblockmod.price;

import com.google.gson.stream.JsonWriter;
import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.QuietLog;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;

/**
 * Downloads and caches prices. Everything slow happens on one background thread; the
 * game only reads finished maps (swapped in whole, so no locking is needed).
 *
 * <ul>
 *   <li>Bazaar: Hypixel's public API, every 60 s.</li>
 *   <li>Lowest BIN: hysky.de (run by the Skyblocker team), every 60 s.</li>
 *   <li>Average: Coflnet's NEU-format price list, every 10 min (it is cached for 10 min anyway).</li>
 * </ul>
 *
 * The last good lists are saved under {@code config/polychrome/cache/} and loaded on start,
 * so tooltips have prices right away. A failing source is retried with growing delays
 * (up to 10 minutes) and logged once.
 */
public final class PriceService {
	private static final long MAX_BACKOFF_MS = 10 * 60_000;
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

	public enum Source {
		BAZAAR("Bazaar", "https://api.hypixel.net/v2/skyblock/bazaar", 60_000),
		LOWEST_BIN("Lowest BIN", "https://hysky.de/api/auctions/lowestbins", 60_000),
		AVERAGE("Average", "https://sky.coflnet.com/api/prices/neu", 600_000);

		public final String label;
		final URI uri;
		final long intervalMs;
		// Written by the background thread, read by the game thread
		volatile boolean inFlight;
		volatile long nextFetchAt;
		volatile int failures;
		volatile long updatedAt; // wall clock, 0 = never

		Source(String label, String url, long intervalMs) {
			this.label = label;
			this.uri = URI.create(url);
			this.intervalMs = intervalMs;
		}
	}

	private static volatile Map<String, Double> bazaarBuy = Map.of();
	private static volatile Map<String, Double> bazaarSell = Map.of();
	private static volatile Map<String, Double> lowestBin = Map.of();
	private static volatile Map<String, Double> average = Map.of();
	private static volatile int version;

	private static ExecutorService io;
	private static volatile HttpClient client;
	private static volatile boolean running;

	private PriceService() {
	}

	// ---- Lifecycle (called by the Item Prices module) ----

	public static synchronized void start() {
		if (running) {
			return;
		}
		io = Executors.newSingleThreadExecutor(r -> {
			Thread t = new Thread(r, "Polychrome-Prices");
			t.setDaemon(true);
			return t;
		});
		for (Source s : Source.values()) {
			s.inFlight = false;
			s.failures = 0;
			s.nextFetchAt = 0;
		}
		running = true;
		// Creating the HTTP client takes tens of milliseconds, so it is done off the game thread
		// (downloads start once it exists).
		io.execute(() -> {
			// The client keeps its own threads: the body is read on our thread, and if that were
			// also the client's thread it would wait for data only it can deliver.
			HttpClient c = HttpClient.newBuilder()
					.connectTimeout(CONNECT_TIMEOUT)
					.followRedirects(HttpClient.Redirect.NORMAL)
					.build();
			synchronized (PriceService.class) {
				if (running) {
					client = c;
				} else {
					c.shutdownNow();
				}
			}
			loadDiskCache();
		});
	}

	/** Stops downloads and drops the price lists, so a disabled module holds no memory. */
	public static synchronized void stop() {
		if (!running) {
			return;
		}
		running = false;
		if (client != null) {
			client.shutdownNow();
		}
		io.shutdownNow();
		client = null;
		io = null;
		bazaarBuy = Map.of();
		bazaarSell = Map.of();
		lowestBin = Map.of();
		average = Map.of();
		version++;
	}

	/**
	 * Call every tick from the game thread. Starts any download that is due.
	 *
	 * @param refresh false = only fetch sources that have no data at all (used off Hypixel,
	 *                so we don't keep downloading when prices aren't needed)
	 */
	public static void tick(boolean refresh) {
		if (!running) {
			return;
		}
		long now = System.nanoTime() / 1_000_000;
		for (Source s : Source.values()) {
			if (!s.inFlight && now >= s.nextFetchAt && (refresh || s.updatedAt == 0)) {
				fetch(s, now);
			}
		}
	}

	// ---- Reading (game thread; plain map lookups) ----

	/** Changes whenever any price list is replaced; use it to invalidate caches. */
	public static int version() {
		return version;
	}

	public static double bazaarBuy(String key) {
		return get(bazaarBuy, key);
	}

	public static double bazaarSell(String key) {
		return get(bazaarSell, key);
	}

	public static double lowestBin(String key) {
		return get(lowestBin, key);
	}

	public static double average(String key) {
		return get(average, key);
	}

	/** The whole lowest BIN list (read-only, replaced on refresh). */
	public static Map<String, Double> lowestBinAll() {
		return lowestBin;
	}

	/** The whole average price list (read-only, replaced on refresh). */
	public static Map<String, Double> averageAll() {
		return average;
	}

	private static double get(Map<String, Double> map, String key) {
		if (key == null) {
			return Double.NaN;
		}
		Double v = map.get(key);
		return v == null ? Double.NaN : v;
	}

	public static boolean running() {
		return running;
	}

	/** Item counts per source, for the debug overlay: "BZ 2201 · BIN 4969 · Avg 3133". */
	public static String describe() {
		return "BZ " + bazaarSell.size() + "  BIN " + lowestBin.size() + "  Avg " + average.size();
	}

	// ---- Downloading (background thread) ----

	private static void fetch(Source s, long now) {
		HttpClient c = client;
		ExecutorService exec = io;
		if (c == null || exec == null) {
			return;
		}
		s.inFlight = true;
		HttpRequest request = HttpRequest.newBuilder(s.uri)
				.timeout(REQUEST_TIMEOUT)
				.header("User-Agent", Polychrome.NAME + "/" + Polychrome.VERSION + " (Minecraft mod)")
				.header("Accept-Encoding", "gzip")
				.GET()
				.build();
		c.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
				.thenAcceptAsync(response -> handle(s, response), exec)
				.exceptionally(t -> {
					failed(s, t);
					return null;
				});
	}

	private static void handle(Source s, HttpResponse<InputStream> response) {
		try (InputStream raw = response.body()) {
			if (response.statusCode() != 200) {
				throw new IOException("HTTP " + response.statusCode());
			}
			boolean gzip = response.headers().firstValue("Content-Encoding")
					.map(v -> v.equalsIgnoreCase("gzip")).orElse(false);
			InputStream body = gzip ? new GZIPInputStream(raw, 65536) : raw;
			try (Reader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8), 65536)) {
				parseAndPublish(s, reader);
			}
			if (!running) {
				return;
			}
			s.failures = 0;
			s.updatedAt = System.currentTimeMillis();
			s.nextFetchAt = System.nanoTime() / 1_000_000 + s.intervalMs;
			s.inFlight = false;
			writeDiskCache(s);
		} catch (Throwable t) {
			failed(s, t);
		}
	}

	private static void parseAndPublish(Source s, Reader reader) throws IOException {
		switch (s) {
			case BAZAAR -> {
				PriceParsers.Bazaar b = PriceParsers.bazaar(reader);
				if (b.sell().isEmpty() && b.buy().isEmpty()) {
					throw new IOException("empty bazaar");
				}
				bazaarBuy = b.buy();
				bazaarSell = b.sell();
			}
			case LOWEST_BIN -> lowestBin = requireData(PriceParsers.flat(reader));
			case AVERAGE -> average = requireData(PriceParsers.flat(reader));
		}
		version++;
		dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.PRICES);
	}

	private static Map<String, Double> requireData(Map<String, Double> map) throws IOException {
		if (map.isEmpty()) {
			throw new IOException("empty price list");
		}
		return map;
	}

	private static void failed(Source s, Throwable t) {
		int f = Math.min(s.failures + 1, 10);
		s.failures = f;
		long backoff = Math.min(MAX_BACKOFF_MS, s.intervalMs * (1L << Math.min(f, 5)));
		s.nextFetchAt = System.nanoTime() / 1_000_000 + backoff;
		s.inFlight = false;
		if (running) {
			QuietLog.warnOnce("prices-" + s.name(), "Could not download " + s.label + " prices from " + s.uri
					+ ", will keep retrying (" + t + ")", null);
		}
	}

	// ---- Disk cache (background thread) ----

	private static Path cacheDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(Polychrome.MOD_ID).resolve("cache");
	}

	private static void loadDiskCache() {
		try {
			Path dir = cacheDir();
			Map<String, Double> buy = readCache(dir.resolve("bazaar_buy.json"));
			Map<String, Double> sell = readCache(dir.resolve("bazaar_sell.json"));
			Map<String, Double> bin = readCache(dir.resolve("lowest_bin.json"));
			Map<String, Double> avg = readCache(dir.resolve("average.json"));
			// Only fill lists the network hasn't already filled
			if (bazaarSell.isEmpty() && sell != null && buy != null) {
				bazaarBuy = buy;
				bazaarSell = sell;
			}
			if (lowestBin.isEmpty() && bin != null) {
				lowestBin = bin;
			}
			if (average.isEmpty() && avg != null) {
				average = avg;
			}
			version++;
			Polychrome.LOGGER.info("Loaded cached prices ({})", describe());
		} catch (Throwable t) {
			QuietLog.warnOnce("prices-cache-read", "Could not read the price cache", t);
		}
	}

	private static Map<String, Double> readCache(Path file) throws IOException {
		if (!Files.exists(file)) {
			return null;
		}
		try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			Map<String, Double> map = PriceParsers.flat(r);
			return map.isEmpty() ? null : map;
		} catch (Exception e) {
			QuietLog.warnOnce("prices-cache-" + file.getFileName(), "Ignoring broken price cache " + file, e);
			return null;
		}
	}

	private static void writeDiskCache(Source s) {
		try {
			Path dir = cacheDir();
			Files.createDirectories(dir);
			switch (s) {
				case BAZAAR -> {
					writeCache(dir.resolve("bazaar_buy.json"), bazaarBuy);
					writeCache(dir.resolve("bazaar_sell.json"), bazaarSell);
				}
				case LOWEST_BIN -> writeCache(dir.resolve("lowest_bin.json"), lowestBin);
				case AVERAGE -> writeCache(dir.resolve("average.json"), average);
			}
		} catch (Throwable t) {
			QuietLog.warnOnce("prices-cache-write", "Could not write the price cache", t);
		}
	}

	private static void writeCache(Path file, Map<String, Double> map) throws IOException {
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8); JsonWriter jw = new JsonWriter(w)) {
			jw.beginObject();
			for (Map.Entry<String, Double> e : map.entrySet()) {
				jw.name(e.getKey()).value(e.getValue());
			}
			jw.endObject();
		}
		Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
	}
}
