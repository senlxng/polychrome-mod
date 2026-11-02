package dev.senlxng.skyblockmod.combat;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the extra tags floating over a slayer boss into short tips. Pure Java.
 *
 * <pre>
 * "15 Hits"            Voidgloom hit shield     -> "Shield: 15 hits"
 * "ASHEN ♨8"           Inferno attunement        -> "Attunement: ASHEN (8)"
 * "TWINCLAWS"          Riftstalker attack        -> "TWINCLAWS! Get ready" (urgent)
 * </pre>
 */
public final class BossMechanics {
	private static final Pattern HITS = Pattern.compile("^(\\d+) Hits?$");
	private static final Pattern ATTUNE = Pattern.compile("^(ASHEN|SPIRIT|CRYSTAL|AURIC)\\s*\\D*(\\d*)$");

	/** A tip and whether it needs a title right away. */
	public record Tip(String text, boolean urgent) {
	}

	private BossMechanics() {
	}

	/** A tip for one tag line, or null if it isn't a known mechanic. */
	public static Tip tip(String line) {
		String l = line.trim();
		Matcher h = HITS.matcher(l);
		if (h.matches()) {
			return new Tip("Shield: " + h.group(1) + " hits", false);
		}
		Matcher a = ATTUNE.matcher(l);
		if (a.matches()) {
			return new Tip("Attunement: " + a.group(1) + (a.group(2).isEmpty() ? "" : " (" + a.group(2) + ")"), false);
		}
		String u = l.toUpperCase(Locale.ROOT);
		if (u.contains("TWINCLAWS")) {
			return new Tip("TWINCLAWS! Get ready", true);
		}
		if (u.contains("IMPEL")) {
			return new Tip(l, true); // "Impel: JUMP!" etc.: say what it says
		}
		return null;
	}
}
