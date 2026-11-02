package dev.senlxng.skyblockmod.mining;

import dev.senlxng.skyblockmod.garden.GardenText;

import java.util.Locale;

/**
 * Mining island events and how long they have left, read from scoreboard or tab lines like
 * "Event: 2X POWDER" followed by "Remaining: 12m 3s" (or "Ends In: 12m"). Pure Java.
 */
public final class MiningEvent {
	public static final String[] NAMES = {"2x Powder", "Gone with the Wind", "Goblin Raid", "Better Together",
			"Raffle", "Mithril Gourmand"};

	/** The event name in a line (case-insensitive), or null. */
	public static String nameIn(String line) {
		String l = line.toLowerCase(Locale.ROOT);
		for (String n : NAMES) {
			if (l.contains(n.toLowerCase(Locale.ROOT))) {
				return n;
			}
		}
		return null;
	}

	/** Result of {@link #read}: event name (null if none) and seconds left (NaN unknown). */
	public String name;
	public double secondsLeft = Double.NaN;

	/** Reads lines (no colour codes); an event line, then a time on it or the next line. */
	public static MiningEvent read(String[] lines, int count) {
		MiningEvent e = new MiningEvent();
		for (int i = 0; i < count; i++) {
			String line = lines[i] == null ? "" : lines[i];
			String n = nameIn(line);
			if (n == null || e.name != null) {
				continue;
			}
			e.name = n;
			double t = timeIn(line);
			if (Double.isNaN(t) && i + 1 < count && lines[i + 1] != null) {
				t = timeIn(lines[i + 1]);
			}
			e.secondsLeft = t;
		}
		return e;
	}

	private static double timeIn(String line) {
		String l = line.toLowerCase(Locale.ROOT);
		if (!(l.contains("remaining") || l.contains("ends in") || l.matches(".*\\d+[ms]\\s*$"))) {
			return Double.NaN;
		}
		int colon = line.lastIndexOf(':');
		return GardenText.parseDuration(colon >= 0 ? line.substring(colon + 1) : line);
	}
}
