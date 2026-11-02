package dev.senlxng.skyblockmod.events;

import dev.senlxng.skyblockmod.QuietLog;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Downloads the current mayor from Hypixel's public election endpoint (no key needed) on one
 * background thread, at most every 20 minutes. {@link #current()} is a plain read.
 */
public final class ElectionService {
	private static final String URL = "https://api.hypixel.net/v2/resources/skyblock/election";
	private static final long EVERY_MS = 20 * 60_000;

	private static volatile Election current;
	private static volatile long lastAsked;
	private static volatile boolean busy;
	private static ExecutorService io;
	private static HttpClient client;

	private ElectionService() {
	}

	public static Election current() {
		return current;
	}

	/** Smoke test: pretend this is the current election. */
	public static void setForTest(Election e) {
		current = e;
	}

	/** Call now and then from the game thread; downloads when it's time. */
	public static synchronized void tick(long now) {
		if (busy || now - lastAsked < EVERY_MS) {
			return;
		}
		lastAsked = now;
		busy = true;
		if (io == null) {
			io = Executors.newSingleThreadExecutor(r -> {
				Thread t = new Thread(r, "Polychrome-Election");
				t.setDaemon(true);
				return t;
			});
			client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
		}
		io.execute(() -> {
			try {
				HttpRequest req = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(10))
						.header("User-Agent", "Polychrome").GET().build();
				HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
				Election e = res.statusCode() == 200 ? Election.parse(res.body()) : null;
				if (e != null) {
					current = e;
				} else {
					QuietLog.warnOnce("election", "Election data not readable (HTTP " + res.statusCode() + ")", null);
				}
			} catch (Exception ex) {
				QuietLog.warnOnce("election", "Could not download the election data", ex);
			} finally {
				busy = false;
			}
		});
	}
}
