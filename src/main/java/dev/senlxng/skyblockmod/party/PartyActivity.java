package dev.senlxng.skyblockmod.party;

import dev.senlxng.skyblockmod.waypoint.SharedCoords;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads party chat for things worth an alert (0.5.1-alpha). Pure Java, never throws.
 * <ul>
 * <li><b>Diana mobs</b>: a party member shares where a Mythological Ritual mob spawned
 * ("x: 12, y: 70, z: -33 Minos Inquisitor", "Inquisitor at 12 70 -33", "x:12 y:70 z:-33 | inq").
 * Needs coordinates, so people just talking about Inquisitors don't trigger it.</li>
 * <li><b>Drops</b>: a party member posts an RNG / rare drop ("RARE DROP! Chimera I",
 * "PRAY TO RNGESUS", or a known valuable Diana / slayer drop name).</li>
 * </ul>
 * Input is a cleaned chat line (no colour codes). Only "Party > Name: ..." lines count.
 */
public final class PartyActivity {
	private PartyActivity() {
	}

	public enum Kind {
		NONE, DIANA_MOB, DROP
	}

	/** What was found. Reused: one instance per reader, filled by {@link #parse}. */
	public static final class Result {
		public Kind kind = Kind.NONE;
		public String sender = "";
		/** Canonical mob name ("Minos Inquisitor") or the drop text ("RARE DROP! Chimera I"). */
		public String what = "";
		public boolean hasCoords;
		public double x;
		public double y;
		public double z;
		final SharedCoords.Result coords = new SharedCoords.Result();
	}

	/** Diana mobs: words people use -> the real name. Longest words first. */
	private static final String[][] DIANA = {
			{"minos inquisitor", "Minos Inquisitor"},
			{"inquisitor", "Minos Inquisitor"},
			{"minos champion", "Minos Champion"},
			{"minos hunter", "Minos Hunter"},
			{"gaia construct", "Gaia Construct"},
			{"siamese lynxes", "Siamese Lynxes"},
			{"siamese lynx", "Siamese Lynxes"},
			{"minotaur", "Minotaur"},
			{"champion", "Minos Champion"},
			{"inq", "Minos Inquisitor"},
	};

	private static final Pattern DROP = Pattern.compile(
			"(?i)\\b(?:(?:very |crazy |insane )?rare drop|pet drop|rng drop|pray to rngesus|rngesus|insane drop)\\b");
	/** Valuable drops people post without a "RARE DROP" prefix (Diana, slayers, dungeons). */
	private static final String[] VALUABLE = {
			"chimera", "minos relic", "daedalus stick", "dwarf turtle shelmet", "crochet tiger plushie",
			"antique remedies", "judgement core", "overflux capacitor", "warden heart", "shard of the shredded",
			"scythe blade", "necron's handle", "dark claymore", "giant's sword", "shadow warp", "implosion",
			"wither shield", "master skull", "fifth master star", "enrager", "tarantula talisman",
	};
	private static final Pattern PARTY = Pattern.compile("^(?:Party|P) > (?:\\[[^\\]]+\\] )?(\\w{1,16})(?: [^:]*)?: (.*)$");

	/** Reads one cleaned chat line. Returns true if it's a Diana mob share or a drop. */
	public static boolean parse(String line, Result out) {
		out.kind = Kind.NONE;
		out.sender = "";
		out.what = "";
		out.hasCoords = false;
		if (line == null || line.isEmpty()) {
			return false;
		}
		try {
			Matcher p = PARTY.matcher(line);
			if (!p.matches()) {
				return false;
			}
			out.sender = p.group(1);
			String body = p.group(2);
			String lower = body.toLowerCase(Locale.ROOT);
			if (SharedCoords.parse(line, true, out.coords)) {
				out.hasCoords = true;
				out.x = out.coords.x;
				out.y = out.coords.y;
				out.z = out.coords.z;
				String mob = dianaMob(lower);
				if (mob != null) {
					out.kind = Kind.DIANA_MOB;
					out.what = mob;
					return true;
				}
			}
			if (DROP.matcher(body).find() || valuable(lower) != null) {
				out.kind = Kind.DROP;
				out.what = body.length() > 60 ? body.substring(0, 60) : body;
				return true;
			}
		} catch (RuntimeException e) {
			out.kind = Kind.NONE;
		}
		return false;
	}

	/** The Diana mob named in this (lower-case) text, as a whole word, or null. */
	public static String dianaMob(String lower) {
		for (String[] d : DIANA) {
			int i = lower.indexOf(d[0]);
			while (i >= 0) {
				int end = i + d[0].length();
				boolean startOk = i == 0 || !Character.isLetterOrDigit(lower.charAt(i - 1));
				boolean endOk = end == lower.length() || !Character.isLetterOrDigit(lower.charAt(end));
				if (startOk && endOk) {
					return d[1];
				}
				i = lower.indexOf(d[0], i + 1);
			}
		}
		return null;
	}

	private static String valuable(String lower) {
		for (String v : VALUABLE) {
			if (lower.contains(v)) {
				return v;
			}
		}
		return null;
	}

	/** "Uh oh! You dug out a Minos Inquisitor!" -> "Minos Inquisitor" (null if not a dig line). */
	public static String dugOut(String line) {
		if (line == null) {
			return null;
		}
		int i = line.indexOf("You dug out ");
		if (i < 0) {
			return null;
		}
		return dianaMob(line.substring(i + 12).toLowerCase(Locale.ROOT));
	}

	/**
	 * Whether a mob's name tag is a Diana mob ("[Lv750] ✿ Minos Inquisitor 40M❤"). Only the full
	 * names count here (no "inq" / "champion" short forms).
	 */
	public static String dianaTag(String cleanLower) {
		for (String[] d : DIANA) {
			if (d[0].indexOf(' ') > 0 || d[0].equals("minotaur")) {
				if (cleanLower.contains(d[0])) {
					return d[1];
				}
			}
		}
		return null;
	}
}
