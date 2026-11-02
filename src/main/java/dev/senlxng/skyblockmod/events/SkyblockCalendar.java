package dev.senlxng.skyblockmod.events;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * SkyBlock time from the real clock, pure Java. A SkyBlock day is 20 real minutes, a month
 * 31 days, a year 12 months (124 real hours), counted from Year 1 Early Spring 1st
 * (2019-06-11 17:55 UTC, the date community mods use). Events are fixed dates in that
 * calendar, plus a few that follow the real hour (Dark Auction at :55, Jacob's contest at :15).
 * Event dates written from memory: approximate.
 */
public final class SkyblockCalendar {
	public static final long EPOCH_MS = 1_560_275_700_000L;
	public static final long DAY_MS = 20 * 60_000L;
	public static final long HOUR_MS = DAY_MS / 24; // 50 s
	public static final long MONTH_MS = 31 * DAY_MS;
	public static final long YEAR_MS = 12 * MONTH_MS;

	public static final String[] MONTHS = {"Early Spring", "Spring", "Late Spring", "Early Summer", "Summer",
			"Late Summer", "Early Autumn", "Autumn", "Late Autumn", "Early Winter", "Winter", "Late Winter"};

	/** A date: year from 1, month 0-11, day 1-31, hour 0-23, minute 0-59. */
	public record Date(int year, int month, int day, int hour, int minute) {
		@Override
		public String toString() {
			return MONTHS[month] + " " + day + suffix(day) + ", Year " + year;
		}
	}

	/** A dated event: month 0-11, first and last day (inclusive). */
	public record Seasonal(String name, int month, int firstDay, int lastDay) {
	}

	/** One upcoming (or running) event: starts in ms (0 or less = running, ends in endsIn). */
	public record Upcoming(String name, long startsIn, long endsIn) {
		public boolean running() {
			return startsIn <= 0;
		}
	}

	static final List<Seasonal> SEASONAL = List.of(
			new Seasonal("Bank interest", 0, 1, 1), new Seasonal("Bank interest", 3, 1, 1),
			new Seasonal("Bank interest", 6, 1, 1), new Seasonal("Bank interest", 9, 1, 1),
			new Seasonal("Hoppity's Hunt", 0, 1, 31), new Seasonal("Hoppity's Hunt", 1, 1, 31),
			new Seasonal("Hoppity's Hunt", 2, 1, 31), new Seasonal("New mayor", 2, 27, 27),
			new Seasonal("Traveling Zoo", 3, 1, 3), new Seasonal("Traveling Zoo", 9, 1, 3),
			new Seasonal("Spooky Festival", 7, 29, 31), new Seasonal("Jerry's Workshop open", 11, 1, 31),
			new Seasonal("Season of Jerry", 11, 24, 26), new Seasonal("New Year Celebration", 11, 29, 31));

	private SkyblockCalendar() {
	}

	public static Date at(long nowMs) {
		long t = nowMs - EPOCH_MS;
		int year = (int) Math.floorDiv(t, YEAR_MS) + 1;
		long inYear = Math.floorMod(t, YEAR_MS);
		int month = (int) (inYear / MONTH_MS);
		long inMonth = inYear % MONTH_MS;
		int day = (int) (inMonth / DAY_MS) + 1;
		long inDay = inMonth % DAY_MS;
		int hour = (int) (inDay / HOUR_MS);
		int minute = (int) ((inDay % HOUR_MS) * 60 / HOUR_MS);
		return new Date(year, month, day, hour, minute);
	}

	/** Real time (ms) when this SkyBlock date starts. */
	public static long startOf(int year, int month, int day) {
		return EPOCH_MS + (year - 1) * YEAR_MS + month * MONTH_MS + (day - 1) * DAY_MS;
	}

	/** The next {@code max} events (running ones first), soonest first. */
	public static List<Upcoming> upcoming(long now, int max) {
		List<Upcoming> out = new ArrayList<>();
		Date d = at(now);
		for (Seasonal s : SEASONAL) {
			for (int y = d.year(); y <= d.year() + 1; y++) {
				long start = startOf(y, s.month(), s.firstDay());
				long end = startOf(y, s.month(), s.lastDay()) + DAY_MS;
				if (end > now) {
					out.add(new Upcoming(s.name(), start - now, end - now));
					break;
				}
			}
		}
		// Real-hour events
		out.add(hourly("Dark Auction", now, 55, 5));
		out.add(hourly("Jacob's Contest", now, 15, 20));
		// Cult of the Fallen Star: days 7, 14, 21, 28, from 00:00 to 06:00 SkyBlock time
		long monthStart = startOf(d.year(), d.month(), 1);
		for (int i = 0; i < 8; i++) {
			int dayN = 7 * (i % 4 + 1);
			long start = monthStart + (i / 4) * MONTH_MS + (dayN - 1) * DAY_MS;
			long end = start + 6 * HOUR_MS;
			if (end > now) {
				out.add(new Upcoming("Cult of the Fallen Star", start - now, end - now));
				break;
			}
		}
		out.sort(Comparator.comparingLong((Upcoming u) -> Math.max(0, u.startsIn())).thenComparingLong(Upcoming::endsIn));
		return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
	}

	/** An event at minute {@code minute} of every real hour, lasting {@code minutes}. */
	static Upcoming hourly(String name, long now, int minute, int minutes) {
		long hour = 3_600_000L;
		long start = now - Math.floorMod(now, hour) + minute * 60_000L;
		if (start + minutes * 60_000L <= now) {
			start += hour;
		}
		return new Upcoming(name, start - now, start + minutes * 60_000L - now);
	}

	static String suffix(int day) {
		if (day >= 11 && day <= 13) {
			return "th";
		}
		return switch (day % 10) {
			case 1 -> "st";
			case 2 -> "nd";
			case 3 -> "rd";
			default -> "th";
		};
	}
}
