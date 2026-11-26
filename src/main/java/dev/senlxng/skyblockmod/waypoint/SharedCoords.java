package dev.senlxng.skyblockmod.waypoint;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads coordinates people share in chat, the format most SkyBlock mods send:
 * {@code "Party > [MVP+] Name: x: -12, y: 70, z: 33 Inquisitor"} (Patcher / SkyHanni / Skytils
 * style, with or without commas, "x:-12 y:70 z:33", a "| note" after it). In party chat a plain
 * "-12 70 33" / "-12, 70, 33" / "(-12, 70, 33)" also counts (0.5.1). Pure Java.
 */
public final class SharedCoords {
	private static final Pattern COORDS = Pattern.compile(
			"(?i)\\bx:\\s*(-?\\d+(?:\\.\\d+)?)\\s*,?\\s*y:\\s*(-?\\d+(?:\\.\\d+)?)\\s*,?\\s*z:\\s*(-?\\d+(?:\\.\\d+)?)\\s*(.*)$");
	/** Three whole numbers in a row; only used for party lines (y must be a real height). */
	private static final Pattern TRIPLE = Pattern.compile(
			"(?<![\\w.:-])\\(?(-?\\d{1,7})\\s*[ ,]\\s*(-?\\d{1,3})\\s*[ ,]\\s*(-?\\d{1,7})\\)?(?![\\w.])(.*)$");
	private static final Pattern PARTY = Pattern.compile("^Party > (?:\\[[^\\]]+\\] )?([A-Za-z0-9_]{1,16})(?: [^:]*)?: (.*)$");

	/** What was found in one chat line. */
	public static final class Result {
		public String sender = "";
		public double x;
		public double y;
		public double z;
		/** Text after the coordinates (e.g. "Inquisitor"), may be empty. */
		public String note = "";
		public boolean party;
	}

	private SharedCoords() {
	}

	/**
	 * Parses a cleaned chat line. With {@code partyOnly}, only "Party > ..." lines count.
	 * Returns false when there are no coordinates (or they're far out of the world).
	 */
	public static boolean parse(String line, boolean partyOnly, Result out) {
		String body = line;
		out.sender = "";
		out.party = false;
		Matcher p = PARTY.matcher(line);
		if (p.matches()) {
			out.party = true;
			out.sender = p.group(1);
			body = p.group(2);
		} else if (partyOnly) {
			return false;
		}
		Matcher m = COORDS.matcher(body);
		if (!m.find()) {
			if (!out.party) {
				return false;
			}
			m = TRIPLE.matcher(body);
			if (!m.find()) {
				return false;
			}
			int y = Integer.parseInt(m.group(2));
			if (y < -64 || y > 320) {
				return false;
			}
		}
		try {
			out.x = Double.parseDouble(m.group(1));
			out.y = Double.parseDouble(m.group(2));
			out.z = Double.parseDouble(m.group(3));
		} catch (NumberFormatException e) {
			return false;
		}
		if (Math.abs(out.x) > 30_000_000 || Math.abs(out.z) > 30_000_000 || out.y < -2048 || out.y > 4096) {
			return false;
		}
		String note = m.group(4).trim();
		while (!note.isEmpty() && "|-@>:".indexOf(note.charAt(0)) >= 0) {
			note = note.substring(1).trim(); // "x: 1, y: 2, z: 3 | Minos Inquisitor"
		}
		out.note = note.length() > 32 ? note.substring(0, 32) : note;
		return true;
	}

	/** The text we send when sharing: "x: 12, y: 70, z: -33 note". */
	public static String format(int x, int y, int z, String note) {
		String s = "x: " + x + ", y: " + y + ", z: " + z;
		return note == null || note.isBlank() ? s : s + " " + note.trim();
	}
}
