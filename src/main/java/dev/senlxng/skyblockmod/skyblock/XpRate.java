package dev.senlxng.skyblockmod.skyblock;

/**
 * XP per hour over a rolling window of <b>active</b> time.
 *
 * <p>Time only counts while you keep gaining XP: a gap longer than the idle limit is not
 * added, so stopping for a break pauses the rate instead of dragging it down.
 * Fixed-size ring buffer, no allocations after creation. Times are in milliseconds.
 */
public final class XpRate {
	private static final int CAPACITY = 2048; // ~34 min of one gain per second
	private static final long MIN_SPAN_MS = 5_000; // too little data before this

	private final long[] clock = new long[CAPACITY];
	private final double[] amount = new double[CAPACITY];
	private int head; // next write position
	private int size;
	private long activeMs;
	private long lastGainAt = -1;
	private double sessionXp;

	/** Records XP gained since the previous gain. */
	public void add(long now, double xp, long idleMs) {
		// The first gain, or the first after a break, only marks where active time starts:
		// we don't know how long that XP took, so it is left out of the rate (not the session).
		boolean start = true;
		if (lastGainAt >= 0) {
			long gap = now - lastGainAt;
			if (gap >= 0 && gap <= idleMs) {
				activeMs += gap;
				start = false;
			}
		}
		lastGainAt = now;
		clock[head] = activeMs;
		amount[head] = start ? 0 : xp;
		head = (head + 1) % CAPACITY;
		if (size < CAPACITY) {
			size++;
		}
		sessionXp += xp;
	}

	/** XP/hour over the last {@code windowMs} of active time, or NaN if there isn't enough data yet. */
	public double perHour(long windowMs) {
		if (size < 2) {
			return Double.NaN;
		}
		long from = activeMs - windowMs;
		// Walk from newest to oldest; the oldest gain inside the window only marks the start
		// (its XP was earned before the window), so it is not summed.
		double sum = 0;
		int oldest = -1;
		int counted = 0;
		for (int i = 1; i <= size; i++) {
			int idx = (head - i + CAPACITY) % CAPACITY;
			if (clock[idx] < from) {
				break;
			}
			sum += amount[idx];
			oldest = idx;
			counted++;
		}
		if (counted < 2) {
			return Double.NaN;
		}
		sum -= amount[oldest];
		long span = activeMs - clock[oldest];
		if (span < MIN_SPAN_MS) {
			return Double.NaN;
		}
		return sum / span * 3_600_000.0;
	}

	public boolean idle(long now, long idleMs) {
		return lastGainAt < 0 || now - lastGainAt > idleMs;
	}

	/** Milliseconds since the last gain, or -1 if none yet. */
	public long sinceLastGain(long now) {
		return lastGainAt < 0 ? -1 : now - lastGainAt;
	}

	/** XP gained since the last reset. */
	public double sessionXp() {
		return sessionXp;
	}

	/** Active time since the last reset. */
	public long activeMs() {
		return activeMs;
	}

	public void reset() {
		head = 0;
		size = 0;
		activeMs = 0;
		lastGainAt = -1;
		sessionXp = 0;
	}
}
