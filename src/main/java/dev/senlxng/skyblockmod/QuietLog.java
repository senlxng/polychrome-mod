package dev.senlxng.skyblockmod;

import java.util.HashSet;
import java.util.Set;

/**
 * Logs a problem only the first time it happens, so a parser that breaks after a Hypixel
 * update writes one line to the log instead of flooding it every tick.
 */
public final class QuietLog {
	private static final Set<String> SEEN = new HashSet<>();

	private QuietLog() {
	}

	/** Logs once per key. Returns true the first time. */
	public static synchronized boolean warnOnce(String key, String message, Throwable t) {
		if (!SEEN.add(key)) {
			return false;
		}
		Polychrome.LOGGER.warn("{} (shown once)", message, t);
		return true;
	}
}
