package dev.senlxng.skyblockmod.update;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Updater's version maths (0.5.20): reads "polychrome-0.5.19-alpha+26.2.jar" names and compares
 * versions number by number ("0.5.10" is newer than "0.5.9"). Pure Java.
 */
public final class Versions {
	private static final Pattern JAR = Pattern.compile("^polychrome-(\\d+(?:\\.\\d+)*)(-[A-Za-z0-9.]+)?\\+([0-9.]+)\\.jar$");

	private Versions() {
	}

	/** One build jar: its file name and version ("0.5.19-alpha"). */
	public record Jar(String fileName, String version) {
	}

	/** The jar's version if it's a Polychrome build for {@code mc} ("26.2"), else null. */
	public static String versionOf(String fileName, String mc) {
		Matcher m = JAR.matcher(fileName);
		if (!m.matches() || !m.group(3).equals(mc)) {
			return null;
		}
		return m.group(1) + (m.group(2) == null ? "" : m.group(2));
	}

	/** The version without "+26.2" ("0.5.19-alpha+26.2" -> "0.5.19-alpha"). */
	public static String strip(String version) {
		int plus = version.indexOf('+');
		return plus < 0 ? version : version.substring(0, plus);
	}

	/**
	 * Negative when {@code a} is older than {@code b}. The numbers decide; with equal numbers a plain
	 * release is newer than "-alpha"/"-beta" (alpha < beta < release).
	 */
	public static int compare(String a, String b) {
		String[] pa = numbers(a);
		String[] pb = numbers(b);
		for (int i = 0; i < Math.max(pa.length, pb.length); i++) {
			long x = i < pa.length ? parse(pa[i]) : 0;
			long y = i < pb.length ? parse(pb[i]) : 0;
			if (x != y) {
				return Long.compare(x, y);
			}
		}
		return Integer.compare(stage(a), stage(b));
	}

	/** The newest Polychrome jar for {@code mc} among file names, or null. */
	public static Jar newest(Iterable<String> fileNames, String mc) {
		Jar best = null;
		for (String n : fileNames) {
			String v = versionOf(n, mc);
			if (v != null && (best == null || compare(v, best.version()) > 0)) {
				best = new Jar(n, v);
			}
		}
		return best;
	}

	private static String[] numbers(String v) {
		String s = strip(v);
		int dash = s.indexOf('-');
		return (dash < 0 ? s : s.substring(0, dash)).split("\\.");
	}

	private static int stage(String v) {
		String s = strip(v).toLowerCase(java.util.Locale.ROOT);
		return s.contains("-alpha") ? 0 : s.contains("-beta") ? 1 : s.contains("-") ? 2 : 3;
	}

	private static long parse(String s) {
		try {
			return Long.parseLong(s);
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
