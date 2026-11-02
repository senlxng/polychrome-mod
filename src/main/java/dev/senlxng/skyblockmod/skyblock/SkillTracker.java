package dev.senlxng.skyblockmod.skyblock;

/**
 * Keeps level, progress and XP/hour per skill, fed by action bar messages (and the tab list
 * for the level when the action bar can't tell). Pure Java; times in milliseconds.
 *
 * <p>XP gained is worked out from how much the progress number went up, not from the "+X"
 * text, because Hypixel repeats the same action bar message for a while; counting "+X"
 * each time would count the same XP many times.
 */
public final class SkillTracker {
	/** A computed gain bigger than this many times the shown "+X" is treated as a misread. */
	private static final double MAX_GAIN_FACTOR = 50;

	private enum Mode { NONE, NORMAL, PERCENT, TOTAL }

	/** Everything we know about one skill. Read-only for callers. */
	public static final class State {
		public final Skill skill;
		/** Current level, -1 if unknown. */
		public int level = -1;
		public boolean maxed;
		/** XP into the current level (NaN if unknown). */
		public double current = Double.NaN;
		/** XP needed for the current level (NaN if unknown or maxed). */
		public double needed = Double.NaN;
		/** Total XP, only for maxed skills shown as a total. */
		public double total = Double.NaN;
		public final XpRate rate = new XpRate();
		private Mode mode = Mode.NONE;
		private double lastPercent = Double.NaN;

		State(Skill skill) {
			this.skill = skill;
		}

		/** Progress to the next level, 0..1, or NaN. */
		public double fraction() {
			if (maxed) {
				return 1;
			}
			return current >= 0 && needed > 0 ? Math.min(1, current / needed) : Double.NaN;
		}
	}

	private final State[] states = new State[Skill.VALUES.length];
	private Skill active;
	private long idleMs = 60_000;

	public void setIdleMs(long ms) {
		idleMs = ms;
	}

	public long idleMs() {
		return idleMs;
	}

	/** The skill that gained XP most recently, or null. */
	public State active() {
		return active == null ? null : states[active.ordinal()];
	}

	/** The state for a skill (created on first use, so unused skills cost nothing). */
	public State state(Skill skill) {
		State s = states[skill.ordinal()];
		if (s == null) {
			s = new State(skill);
			states[skill.ordinal()] = s;
		}
		return s;
	}

	/** Feeds one parsed action bar message. Returns the XP counted (0 for a repeat). */
	public double onActionBar(ActionBarParser.Result r, long now) {
		if (r.skill == null) {
			return 0;
		}
		State st = state(r.skill);
		double gain;
		boolean exact = true; // percent mode moves in coarse steps, so no spike check there
		if (r.needed > 0 && r.current >= 0) {
			gain = normal(st, r);
		} else if (r.percent >= 0) {
			gain = percent(st, r);
			exact = false;
		} else if (r.totalOnly && r.current >= 0) {
			gain = total(st, r);
		} else {
			return 0;
		}
		// Guard against a misread number creating a huge spike
		if (!(gain >= 0) || (exact && r.gain > 0 && gain > r.gain * MAX_GAIN_FACTOR)) {
			gain = r.gain > 0 ? r.gain : 0;
		}
		active = r.skill;
		if (gain > 0) {
			st.rate.add(now, gain, idleMs);
		}
		return gain;
	}

	private double normal(State st, ActionBarParser.Result r) {
		int level = r.skill.levelFromNeeded(r.needed);
		double gain;
		if (st.mode != Mode.NORMAL || Double.isNaN(st.current)) {
			gain = r.gain; // first message we see: trust the "+X"
		} else if (r.current >= st.current && Math.abs(r.needed - st.needed) < 1) {
			gain = r.current - st.current; // same level, number went up (0 for a repeat)
		} else {
			gain = Math.max(0, st.needed - st.current) + r.current; // levelled up
			if (level < 0 && st.level >= 0) {
				level = st.level + 1;
			}
		}
		if (level >= 0) {
			st.level = level;
		}
		st.mode = Mode.NORMAL;
		st.current = r.current;
		st.needed = r.needed;
		st.maxed = false;
		return gain;
	}

	private double percent(State st, ActionBarParser.Result r) {
		double gain = r.gain;
		if (st.mode == Mode.PERCENT && st.level >= 0 && st.lastPercent >= 0) {
			double needed = st.skill.xpToNext(st.level);
			if (r.percent >= st.lastPercent) {
				gain = (r.percent - st.lastPercent) / 100 * needed;
			} else {
				gain = (100 - st.lastPercent) / 100 * needed
						+ r.percent / 100 * st.skill.xpToNext(st.level + 1);
				st.level++;
			}
		}
		st.mode = Mode.PERCENT;
		st.lastPercent = r.percent;
		if (st.level >= 0) {
			st.needed = st.skill.xpToNext(st.level);
			st.current = r.percent / 100 * st.needed;
		} else {
			st.needed = Double.NaN;
			st.current = Double.NaN;
		}
		st.maxed = false;
		return gain;
	}

	private double total(State st, ActionBarParser.Result r) {
		double gain = st.mode == Mode.TOTAL && r.current >= st.total ? r.current - st.total : r.gain;
		st.mode = Mode.TOTAL;
		st.total = r.current;
		st.maxed = true;
		st.current = Double.NaN;
		st.needed = Double.NaN;
		return gain;
	}

	/**
	 * Level info from the tab list. Fills gaps only: the action bar is fresher, so the tab
	 * level is used only when we don't know it yet.
	 */
	public void onTab(Skill skill, int level, double percent, boolean maxed) {
		if (level < 0) {
			return;
		}
		State st = state(skill);
		if (maxed) {
			st.maxed = true;
		}
		if (st.level < 0) {
			st.level = level;
			if (st.mode == Mode.NONE && percent >= 0) {
				st.needed = skill.xpToNext(level);
				st.current = percent / 100 * st.needed;
			}
		}
	}

	/** Clears XP/hour for every skill (levels are kept). */
	public void resetRates() {
		for (State s : states) {
			if (s != null) {
				s.rate.reset();
			}
		}
	}

	/** Forgets everything (e.g. switching profile). */
	public void clear() {
		java.util.Arrays.fill(states, null);
		active = null;
	}
}
