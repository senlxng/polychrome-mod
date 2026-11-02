package dev.senlxng.skyblockmod.garden;

import com.google.gson.JsonObject;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Jacob's Farming Contests: when they run, what the scoreboard says during one, and your
 * own records. Contests start every hour at minute 15 and last 20 minutes. Pure Java.
 *
 * <pre>
 * Jacob's Contest
 * ○ Wheat 18m17s
 *  Collected 123,456
 *  GOLD with 812,345          (your current bracket)
 * </pre>
 */
public final class JacobContest {
	public static final long LENGTH_MS = 20 * 60_000L;
	private static final long HOUR_MS = 3_600_000L;
	private static final long OFFSET_MS = 15 * 60_000L;

	public enum Medal { BRONZE, SILVER, GOLD, PLATINUM, DIAMOND }

	private static final Pattern CROP_TIME = Pattern.compile("^\\W*([A-Za-z ]+?)\\s+((?:\\d+m\\s?)?\\d+s|\\d+m)$");
	private static final Pattern COLLECTED = Pattern.compile("Collected:? ([\\d,]+)");
	private static final Pattern BRACKET = Pattern.compile("(?i)\\b(BRONZE|SILVER|GOLD|PLATINUM|DIAMOND) with ([\\d,]+)");

	private JacobContest() {
	}

	/** Start time (ms) of the contest running at {@code now}, or of the next one. */
	public static long currentOrNextStart(long now) {
		long start = Math.floorDiv(now - OFFSET_MS, HOUR_MS) * HOUR_MS + OFFSET_MS;
		return now < start + LENGTH_MS ? start : start + HOUR_MS;
	}

	public static boolean running(long now) {
		return now >= currentOrNextStart(now);
	}

	/** What the scoreboard shows during a contest. */
	public static final class Status {
		public Crop crop;
		public double timeLeft = Double.NaN;
		public long collected = -1;
		public Medal medal;

		public boolean active() {
			return crop != null;
		}
	}

	/** Reads the sidebar lines (no colour codes). {@code out.crop} stays null outside a contest. */
	public static void parseSidebar(String[] lines, int count, Status out) {
		out.crop = null;
		out.timeLeft = Double.NaN;
		out.collected = -1;
		out.medal = null;
		boolean in = false;
		for (int i = 0; i < count; i++) {
			String line = lines[i] == null ? "" : lines[i].trim();
			if (line.startsWith("Jacob's Contest")) {
				in = true;
				continue;
			}
			if (!in) {
				continue;
			}
			Matcher ct = CROP_TIME.matcher(line);
			if (out.crop == null && ct.matches()) {
				Crop c = Crop.find(ct.group(1));
				if (c != null) {
					out.crop = c;
					out.timeLeft = GardenText.parseDuration(ct.group(2));
					continue;
				}
			}
			Matcher co = COLLECTED.matcher(line);
			if (co.find()) {
				out.collected = Long.parseLong(co.group(1).replace(",", ""));
			}
			Matcher b = BRACKET.matcher(line);
			if (b.find()) {
				out.medal = Medal.valueOf(b.group(1).toUpperCase(java.util.Locale.ROOT));
				if (out.collected < 0) {
					out.collected = Long.parseLong(b.group(2).replace(",", ""));
				}
			}
		}
	}

	/**
	 * Your records per crop: best amount collected, and for each medal the lowest amount you
	 * have held it with (so the real cut-off is at most that).
	 */
	public static final class Records {
		private final long[] best = new long[Crop.VALUES.length];
		private final long[][] medalAt = new long[Crop.VALUES.length][Medal.values().length];
		private boolean dirty;

		public Records() {
			for (long[] row : medalAt) {
				java.util.Arrays.fill(row, -1);
			}
		}

		public void record(Crop crop, long collected, Medal medal) {
			if (crop == null || collected < 0) {
				return;
			}
			int c = crop.ordinal();
			if (collected > best[c]) {
				best[c] = collected;
				dirty = true;
			}
			if (medal != null) {
				long old = medalAt[c][medal.ordinal()];
				if (old < 0 || collected < old) {
					medalAt[c][medal.ordinal()] = collected;
					dirty = true;
				}
			}
		}

		public long best(Crop crop) {
			return best[crop.ordinal()];
		}

		/** Lowest amount you held this medal with, -1 if never. */
		public long medalAt(Crop crop, Medal medal) {
			return medalAt[crop.ordinal()][medal.ordinal()];
		}

		public void clear() {
			java.util.Arrays.fill(best, 0);
			for (long[] row : medalAt) {
				java.util.Arrays.fill(row, -1);
			}
			dirty = true;
		}

		public boolean takeDirty() {
			boolean d = dirty;
			dirty = false;
			return d;
		}

		public JsonObject toJson() {
			JsonObject o = new JsonObject();
			for (Crop c : Crop.VALUES) {
				JsonObject e = new JsonObject();
				e.addProperty("best", best[c.ordinal()]);
				for (Medal m : Medal.values()) {
					if (medalAt[c.ordinal()][m.ordinal()] >= 0) {
						e.addProperty(m.name().toLowerCase(java.util.Locale.ROOT), medalAt[c.ordinal()][m.ordinal()]);
					}
				}
				o.add(c.name(), e);
			}
			return o;
		}

		public void fromJson(JsonObject o) {
			if (o == null) {
				return;
			}
			for (Crop c : Crop.VALUES) {
				if (!o.has(c.name()) || !o.get(c.name()).isJsonObject()) {
					continue;
				}
				JsonObject e = o.getAsJsonObject(c.name());
				best[c.ordinal()] = e.has("best") ? e.get("best").getAsLong() : 0;
				for (Medal m : Medal.values()) {
					String k = m.name().toLowerCase(java.util.Locale.ROOT);
					medalAt[c.ordinal()][m.ordinal()] = e.has(k) ? e.get(k).getAsLong() : -1;
				}
			}
		}
	}
}
