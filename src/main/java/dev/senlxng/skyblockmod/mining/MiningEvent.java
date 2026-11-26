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

	/** Result of {@link #read}: event name (null if none), seconds left (NaN unknown), area (null). */
	public String name;
	public double secondsLeft = Double.NaN;
	public String area;

	/** Mining areas an event line may name (longest first where one contains another). */
	public static final String[] AREAS = {"Lava Springs", "Cliffside Veins", "Royal Mines", "Rampart's Quarry",
			"Upper Mines", "Dwarven Village", "Goblin Burrows", "Far Reserve", "Great Ice Wall", "Divan's Gateway",
			"The Forge", "Forge Basin", "Palace Bridge", "Royal Palace", "Aristocrat Passage", "Hanging Court",
			"The Mist", "Barracks of Heroes", "Grand Library", "Royal Quarters", "Dwarven Tavern", "Gates to the Mines",
			"Glacite Tunnels", "Great Glacite Lake"};

	/**
	 * Reads lines (no colour codes). Only a real event line counts: the event's name alone
	 * ("GOBLIN RAID", maybe with a time after it), or after "Event:". Commission lines in the
	 * tab list ("Goblin Raid Slayer: 20%", "Raffle: DONE") are not events. The time is on the
	 * line or the next one; an area name on the line or the next two is where it happens.
	 */
	public static MiningEvent read(String[] lines, int count) {
		MiningEvent e = new MiningEvent();
		for (int i = 0; i < count && e.name == null; i++) {
			String line = lines[i] == null ? "" : lines[i].strip();
			String n = eventLine(line);
			if (n == null) {
				continue;
			}
			e.name = n;
			double t = timeIn(line);
			if (Double.isNaN(t) && i + 1 < count && lines[i + 1] != null) {
				t = timeIn(lines[i + 1]);
			}
			e.secondsLeft = t;
			for (int j = i; j < Math.min(count, i + 3) && e.area == null; j++) {
				e.area = areaIn(lines[j]);
			}
		}
		return e;
	}

	/** The event if {@code line} announces one, else null. */
	static String eventLine(String line) {
		if (line.matches("^.+: (DONE|[\\d.]+%)$")) {
			return null; // a commission
		}
		String l = line;
		int colon = l.indexOf(':');
		if (colon >= 0 && l.substring(0, colon).toLowerCase(Locale.ROOT).contains("event")) {
			l = l.substring(colon + 1).strip(); // "Event: GOBLIN RAID"
		}
		String n = nameIn(l);
		if (n == null) {
			return null;
		}
		String rest = l.toLowerCase(Locale.ROOT).replace(n.toLowerCase(Locale.ROOT), "")
				.replaceAll("[\\d]+[hms]", "").replaceAll("[^a-z]", "");
		// Nothing but the name (and a time) may be on the line, or words like "ends in"/"remaining"
		return rest.isEmpty() || rest.equals("endsin") || rest.equals("remaining") || rest.equals("active")
				|| rest.equals("event") ? n : null;
	}

	/** A known area named in the line, or null. */
	public static String areaIn(String line) {
		if (line == null || line.indexOf('\u23E3') >= 0 || line.indexOf('\u0444') >= 0) {
			return null; // "⏣ Royal Mines" is where YOU are, not the event
		}
		String l = line.toLowerCase(Locale.ROOT);
		for (String a : AREAS) {
			if (l.contains(a.toLowerCase(Locale.ROOT))) {
				return a;
			}
		}
		return null;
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
