package dev.senlxng.skyblockmod.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The burrows we know about in this lobby: confirmed ones (their particles were seen) and at
 * most one guess (from the spade's trail). Pure Java; {@link #version()} changes whenever
 * something a waypoint shows changed. Coordinates are the burrow's grass block.
 */
public final class DianaBurrows {
	public static final int MAX = 24;
	/** Particles of the same type needed before the type counts (one stray one isn't enough). */
	static final int TYPE_HITS = 2;
	/** Both kinds of particles must come within this time. */
	static final long TOGETHER_MS = 2_000;
	/** A dug burrow's last particles may still arrive for this long; they don't bring it back. */
	static final long DUG_QUIET_MS = 10_000;
	/** Standing this close with the spade out and seeing nothing for {@link #GONE_MS}: it's gone. */
	static final double CHECK_RANGE = 8;
	static final long GONE_MS = 5_000;
	/** A burrow this close to the guess is the guessed one. */
	static final double GUESS_MATCH = 8;
	/** A new guess this close to the old one only moves it. */
	static final double GUESS_SAME = 4;
	/** Digging within this distance of the guess means it was (or was meant to be) that burrow. */
	static final double GUESS_DUG = 24;
	static final long GUESS_MS = 5 * 60_000;

	public enum Type {
		START("Start burrow"), MOB("Mob burrow"), TREASURE("Treasure burrow");

		public final String label;

		Type(String label) {
			this.label = label;
		}
	}

	/** A place with particles; a burrow once {@link #type} is known. */
	public static final class Burrow {
		public final int x;
		public final int y;
		public final int z;
		/** Null until confirmed. */
		public Type type;
		private Type candidate;
		private int hits;
		private long sparkleAt = Long.MIN_VALUE / 2;
		private long typeAt = Long.MIN_VALUE / 2;
		private long lastSeen;
		private long missingSince;

		Burrow(int x, int y, int z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}

		public boolean confirmed() {
			return type != null;
		}

		double flatDistSq(double px, double pz) {
			double dx = x + 0.5 - px;
			double dz = z + 0.5 - pz;
			return dx * dx + dz * dz;
		}
	}

	private final List<Burrow> all = new ArrayList<>();
	private final List<Burrow> view = Collections.unmodifiableList(all);
	private final int[] dug = new int[12]; // last 4 dug burrows: x, y, z
	private final long[] dugAt = new long[4];
	private int dugNext;
	private int version;

	private boolean hasGuess;
	private int gx;
	private int gy;
	private int gz;
	private long guessAt;
	private long guessMissingSince;

	/** Includes places that aren't confirmed yet: check {@link Burrow#confirmed()}. */
	public List<Burrow> all() {
		return view;
	}

	public int version() {
		return version;
	}

	public int confirmedCount() {
		int n = 0;
		for (int i = 0; i < all.size(); i++) {
			if (all.get(i).confirmed()) {
				n++;
			}
		}
		return n;
	}

	// ------------------------------------------------------------------ particles

	/** One burrow particle above the block x, y, z. Returns true when this confirmed a new burrow. */
	public boolean seen(DianaParticles.Kind kind, int x, int y, int z, long now) {
		Type type = switch (kind) {
			case START -> Type.START;
			case MOB -> Type.MOB;
			case TREASURE -> Type.TREASURE;
			default -> null;
		};
		if (type == null && kind != DianaParticles.Kind.SPARKLE || recentlyDug(x, y, z, now)) {
			return false;
		}
		Burrow b = at(x, y, z);
		if (b == null) {
			if (all.size() >= MAX && !makeRoom()) {
				return false;
			}
			b = new Burrow(x, y, z);
			all.add(b);
		}
		b.lastSeen = now;
		b.missingSince = 0;
		if (type == null) {
			b.sparkleAt = now;
		} else {
			if (type != b.candidate || now - b.typeAt > TOGETHER_MS) {
				b.candidate = type;
				b.hits = 0;
			}
			b.hits++;
			b.typeAt = now;
		}
		if (b.hits < TYPE_HITS || b.candidate == b.type
				|| now - b.sparkleAt > TOGETHER_MS || now - b.typeAt > TOGETHER_MS) {
			return false;
		}
		boolean isNew = b.type == null;
		b.type = b.candidate;
		version++;
		if (isNew && hasGuess && b.flatDistSq(gx + 0.5, gz + 0.5) <= GUESS_MATCH * GUESS_MATCH) {
			hasGuess = false; // found it: the confirmed burrow takes over
		}
		return isNew;
	}

	private Burrow at(int x, int y, int z) {
		for (int i = 0; i < all.size(); i++) {
			Burrow b = all.get(i);
			if (b.x == x && b.y == y && b.z == z) {
				return b;
			}
		}
		return null;
	}

	/** Drops the place seen longest ago, unconfirmed ones first. */
	private boolean makeRoom() {
		int worst = -1;
		for (int i = 0; i < all.size(); i++) {
			Burrow b = all.get(i);
			if (worst < 0) {
				worst = i;
				continue;
			}
			Burrow w = all.get(worst);
			if (b.confirmed() != w.confirmed() ? !b.confirmed() : b.lastSeen < w.lastSeen) {
				worst = i;
			}
		}
		if (worst < 0) {
			return false;
		}
		if (all.remove(worst).confirmed()) {
			version++;
		}
		return true;
	}

	private boolean recentlyDug(int x, int y, int z, long now) {
		for (int i = 0; i < dugAt.length; i++) {
			if (dugAt[i] != 0 && now - dugAt[i] < DUG_QUIET_MS
					&& dug[i * 3] == x && dug[i * 3 + 1] == y && dug[i * 3 + 2] == z) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ digging, time

	/**
	 * A burrow was dug out at (or next to) this block: forgets it, and the guess if that was it.
	 * With {@code exact} false the spot is only where you stand, so the nearest confirmed burrow
	 * within 5 blocks is taken.
	 */
	public void dug(int x, int y, int z, boolean exact, long now) {
		double reach = exact ? 1.5 : 5;
		Burrow best = null;
		double bestSq = reach * reach;
		for (int i = 0; i < all.size(); i++) {
			Burrow b = all.get(i);
			double d = b.flatDistSq(x + 0.5, z + 0.5);
			if (b.confirmed() && Math.abs(b.y - y) <= 4 && d <= bestSq) {
				best = b;
				bestSq = d;
			}
		}
		int dx = x;
		int dy = y;
		int dz = z;
		if (best != null) {
			all.remove(best);
			dx = best.x;
			dy = best.y;
			dz = best.z;
			version++;
		}
		dug[dugNext * 3] = dx;
		dug[dugNext * 3 + 1] = dy;
		dug[dugNext * 3 + 2] = dz;
		dugAt[dugNext] = now;
		dugNext = (dugNext + 1) % dugAt.length;
		if (hasGuess && sq(gx - dx) + sq(gz - dz) <= GUESS_DUG * GUESS_DUG) {
			hasGuess = false;
			version++;
		}
	}

	/**
	 * Call a few times a second. {@code looking} = the spade is in your hand, so the game shows
	 * burrow particles: places right next to you without any are gone. Returns true if the guess
	 * was dropped because you're standing on it and nothing is there.
	 */
	public boolean tick(double px, double py, double pz, boolean looking, long now) {
		for (int i = all.size() - 1; i >= 0; i--) {
			Burrow b = all.get(i);
			if (!b.confirmed()) {
				if (now - b.lastSeen > TOGETHER_MS) {
					all.remove(i);
				}
				continue;
			}
			boolean check = looking && b.flatDistSq(px, pz) <= CHECK_RANGE * CHECK_RANGE
					&& Math.abs(b.y - py) <= CHECK_RANGE && now - b.lastSeen > 1_000;
			if (!check) {
				b.missingSince = 0;
			} else if (b.missingSince == 0) {
				b.missingSince = now;
			} else if (now - b.missingSince >= GONE_MS) {
				all.remove(i);
				version++;
			}
		}
		if (!hasGuess) {
			return false;
		}
		if (now - guessAt > GUESS_MS) {
			hasGuess = false;
			version++;
			return false;
		}
		if (!looking || sq(gx + 0.5 - px) + sq(gz + 0.5 - pz) > 4 * 4) {
			guessMissingSince = 0;
		} else if (guessMissingSince == 0) {
			guessMissingSince = now;
		} else if (now - guessMissingSince >= GONE_MS) {
			hasGuess = false;
			version++;
			return true;
		}
		return false;
	}

	/** New lobby, new island, or turned off. */
	public void clear() {
		if (hasGuess || !all.isEmpty()) {
			version++;
		}
		all.clear();
		hasGuess = false;
		java.util.Arrays.fill(dugAt, 0);
	}

	// ------------------------------------------------------------------ guess

	public enum GuessResult {
		/** A guess somewhere else than before (or the first one). */
		NEW,
		/** The same guess, a little more exact. */
		MOVED,
		/** A burrow we already know is there, so no guess is needed. */
		KNOWN
	}

	public GuessResult guess(int x, int y, int z, long now) {
		for (int i = 0; i < all.size(); i++) {
			Burrow b = all.get(i);
			if (b.confirmed() && b.flatDistSq(x + 0.5, z + 0.5) <= GUESS_SAME * GUESS_SAME) {
				if (hasGuess) {
					hasGuess = false;
					version++;
				}
				return GuessResult.KNOWN;
			}
		}
		boolean same = hasGuess && sq(gx - x) + sq(gz - z) <= GUESS_SAME * GUESS_SAME;
		if (!same || gx != x || gy != y || gz != z) {
			version++;
		}
		hasGuess = true;
		gx = x;
		gy = y;
		gz = z;
		guessAt = now;
		if (!same) {
			guessMissingSince = 0;
		}
		return same ? GuessResult.MOVED : GuessResult.NEW;
	}

	/** Puts the guess on another block (the grass near it, once that part of the map is loaded). */
	public void moveGuess(int x, int y, int z) {
		if (hasGuess && (gx != x || gy != y || gz != z)) {
			gx = x;
			gy = y;
			gz = z;
			version++;
		}
	}

	public boolean hasGuess() {
		return hasGuess;
	}

	public int guessX() {
		return gx;
	}

	public int guessY() {
		return gy;
	}

	public int guessZ() {
		return gz;
	}

	/** The nearest confirmed burrow (by ground distance), or null. If null, go to the guess. */
	public Burrow nearest(double px, double pz) {
		Burrow best = null;
		double bestSq = Double.MAX_VALUE;
		for (int i = 0; i < all.size(); i++) {
			Burrow b = all.get(i);
			double d = b.flatDistSq(px, pz);
			if (b.confirmed() && d < bestSq) {
				best = b;
				bestSq = d;
			}
		}
		return best;
	}

	private static double sq(double v) {
		return v * v;
	}
}
