package dev.senlxng.skyblockmod.events;

import java.util.List;

/**
 * Diana burrow guess, pure Java. Using the Ancestral Spade shows a trail of particles from
 * you towards the burrow. Each trail gives a line (where you stood + its direction). Two
 * lines from spots some blocks apart cross near the burrow: that crossing (on the ground
 * plane) is the guess. No magic numbers, only geometry.
 */
public final class DianaGuess {
	/** A trail: start (x, z) and unit direction (dx, dz) on the ground plane. */
	public record Line(double x, double z, double dx, double dz) {
	}

	/** The last few trails, oldest first. */
	private final java.util.ArrayDeque<Line> lines = new java.util.ArrayDeque<>();

	private DianaGuess() {
	}

	public static DianaGuess create() {
		return new DianaGuess();
	}

	/**
	 * Best-fit line through trail particle points {x, y, z} on the ground plane (principal
	 * axis), pointing away from {@code fromX, fromZ} (where the player stood). Needs 3+ points
	 * spread at least 1.5 blocks; null otherwise.
	 */
	public static Line fit(List<double[]> points, double fromX, double fromZ) {
		int n = points.size();
		if (n < 3) {
			return null;
		}
		double mx = 0;
		double mz = 0;
		for (double[] p : points) {
			mx += p[0];
			mz += p[2];
		}
		mx /= n;
		mz /= n;
		double sxx = 0;
		double szz = 0;
		double sxz = 0;
		for (double[] p : points) {
			double x = p[0] - mx;
			double z = p[2] - mz;
			sxx += x * x;
			szz += z * z;
			sxz += x * z;
		}
		// Direction of the largest spread
		double angle = 0.5 * Math.atan2(2 * sxz, sxx - szz);
		double dx = Math.cos(angle);
		double dz = Math.sin(angle);
		// Spread along that direction must be big enough
		double min = Double.MAX_VALUE;
		double max = -Double.MAX_VALUE;
		for (double[] p : points) {
			double t = (p[0] - mx) * dx + (p[2] - mz) * dz;
			min = Math.min(min, t);
			max = Math.max(max, t);
		}
		if (max - min < 1.5) {
			return null;
		}
		// Point it away from the player
		if ((mx - fromX) * dx + (mz - fromZ) * dz < 0) {
			dx = -dx;
			dz = -dz;
		}
		return new Line(mx, mz, dx, dz);
	}

	/** Records a trail (the last 4 are kept). */
	public void add(Line l) {
		lines.addLast(l);
		if (lines.size() > 4) {
			lines.removeFirst();
		}
	}

	private static boolean far(Line a, Line b) {
		double dx = a.x() - b.x();
		double dz = a.z() - b.z();
		return dx * dx + dz * dz >= 64;
	}

	/**
	 * The guessed burrow {x, z}: the newest trail crossed with the latest earlier one taken at
	 * least 8 blocks away. Null if there's no such pair or they don't cross ahead.
	 */
	public double[] guess() {
		if (lines.size() < 2) {
			return null;
		}
		Line newest = lines.peekLast();
		var it = lines.descendingIterator();
		it.next();
		while (it.hasNext()) {
			Line o = it.next();
			if (far(o, newest)) {
				return cross(o, newest);
			}
		}
		return null;
	}

	/**
	 * Where two lines cross ahead of both starts; null if nearly parallel (under 5 degrees),
	 * behind either start, or more than 400 blocks away.
	 */
	public static double[] cross(Line a, Line b) {
		double det = a.dx() * b.dz() - a.dz() * b.dx();
		if (Math.abs(det) < Math.sin(Math.toRadians(5))) {
			return null;
		}
		double ex = b.x() - a.x();
		double ez = b.z() - a.z();
		double t = (ex * b.dz() - ez * b.dx()) / det;
		double u = (ex * a.dz() - ez * a.dx()) / det;
		if (t < 0 || u < 0 || t > 400 || u > 400) {
			return null;
		}
		return new double[] {a.x() + a.dx() * t, a.z() + a.dz() * t};
	}

	public void clear() {
		lines.clear();
	}

	public int lineCount() {
		return lines.size();
	}
}
