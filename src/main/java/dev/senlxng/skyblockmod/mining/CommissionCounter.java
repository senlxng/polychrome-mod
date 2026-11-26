package dev.senlxng.skyblockmod.mining;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Counts finished commissions this session: a commission that was in progress on the last read
 * and shows DONE now counts once. (One already DONE when you join doesn't count.) Commissions
 * per hour run from the first read. Pure Java; times in ms.
 */
public final class CommissionCounter {
	private final Map<String, Boolean> last = new HashMap<>();
	private int done;
	private long start = -1;

	/** Feeds the commissions widget as just read. Returns how many finished now. */
	public int update(List<MiningTab.Commission> now, long time) {
		if (start < 0) {
			start = time;
		}
		int finished = 0;
		for (MiningTab.Commission c : now) {
			Boolean was = last.get(c.name());
			if (c.done() && was != null && !was) {
				finished++;
			}
		}
		last.clear();
		for (MiningTab.Commission c : now) {
			last.put(c.name(), c.done());
		}
		done += finished;
		return finished;
	}

	public int done() {
		return done;
	}

	/** Commissions per hour since the first read, or -1 when it's too early to say (under 2 minutes). */
	public double perHour(long time) {
		if (start < 0 || done == 0 || time - start < 120_000) {
			return -1;
		}
		return done * 3_600_000.0 / (time - start);
	}

	public void reset() {
		done = 0;
		start = -1;
		last.clear();
	}
}
