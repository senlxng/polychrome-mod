package dev.senlxng.skyblockmod.garden;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pest messages and the Garden scoreboard line. Pure Java; pass text without colour codes.
 *
 * <pre>
 * YUCK! A ൠ Pest has appeared in Plot - 4!      ("A" may be missing)
 * EWW! 2 ൠ Pests have spawned in Plot - 12!
 * scoreboard: "⏣ Plot - 5 ൠ x2" (zone "Plot - 5 ൠ x2"), "⏣ The Garden ൠ x5"
 * </pre>
 */
public final class PestChat {
	private static final Pattern SPAWN = Pattern.compile(
			"(?i)(?:(\\d+|an?)\\s+)?ൠ\\s*Pests? (?:has|have) (?:appeared|spawned) in (?:the )?Plot - (\\d+)");
	private static final Pattern ZONE_PLOT = Pattern.compile("Plot - (\\d+)");
	private static final Pattern ZONE_PESTS = Pattern.compile("ൠ x(\\d+)");

	private PestChat() {
	}

	/** {count, plot} for a spawn message, or null. */
	public static int[] spawn(String line) {
		Matcher m = SPAWN.matcher(line);
		if (!m.find()) {
			return null;
		}
		String n = m.group(1);
		int count = n != null && Character.isDigit(n.charAt(0)) ? Integer.parseInt(n) : 1;
		return new int[] {count, Integer.parseInt(m.group(2))};
	}

	/** Plot number in a scoreboard zone ("Plot - 5 ൠ x2" -> 5), or -1. */
	public static int zonePlot(String zone) {
		Matcher m = ZONE_PLOT.matcher(zone);
		return m.find() ? Integer.parseInt(m.group(1)) : -1;
	}

	/** Pest count in a zone ("ൠ x2" -> 2), 0 if the zone has no pest mark. */
	public static int zonePests(String zone) {
		Matcher m = ZONE_PESTS.matcher(zone);
		return m.find() ? Integer.parseInt(m.group(1)) : 0;
	}
}
