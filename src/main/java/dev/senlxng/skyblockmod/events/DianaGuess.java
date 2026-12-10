package dev.senlxng.skyblockmod.events;

/**
 * Where the Ancestral Spade's trail ends, worked out from the part of it we were sent. Pure
 * Java, no Minecraft.
 *
 * <p>The trail is one smooth cubic curve (a Bezier curve) from you to the burrow, with the
 * particles at equal steps along it. A cubic through the particles gives its shape; what's
 * missing is how many steps the whole curve has. That follows from how Hypixel builds it: the
 * curve's first control point is 4 blocks along your view plus 3 blocks up from its start. If
 * {@code u} is how steeply the trail starts (-1 down .. 1 up), the control point is
 * {@code d = 3u + sqrt(9u² + 7)} blocks away. A cubic curve starts with speed 3d per whole
 * curve, so the whole curve has 3d / (starting speed per particle) steps.
 *
 * <p>The shape of the trail is publicly known (e.g. SkyHanni's open source uses the same curve);
 * the code and the formula for d here are our own.
 */
public final class DianaGuess {
	public static final int MAX_POINTS = 128;
	/** A cubic needs 4 points; the extra ones show whether the points really are one curve. */
	public static final int MIN_POINTS = 6;
	/** Particles of one trail are never further apart than this. */
	static final double MAX_STEP = 3.0;
	/** Hypixel repeats positions; a repeat isn't a step along the curve. */
	static final double SAME = 0.01;
	/** The first particle must be this close to you (so it's your own trail). */
	static final double MAX_START = 8.0;
	/** Average distance (blocks) between the particles and the curve we still trust. */
	static final double MAX_ERROR = 0.05;
	/** Two ends this close (blocks) count as the same one. */
	static final double STEADY = 2;
	static final double MAX_DISTANCE = 600;
	static final double MIN_Y = 0;
	static final double MAX_Y = 256;
	/** How many recent points are compared to skip repeats (they come as A A or A B A B). */
	private static final int REPEAT_WINDOW = 4;

	private final double[] px = new double[MAX_POINTS];
	private final double[] py = new double[MAX_POINTS];
	private final double[] pz = new double[MAX_POINTS];
	private int count;

	public int count() {
		return count;
	}

	public void clear() {
		count = 0;
	}

	/**
	 * Adds one trail particle. {@code fromX..Z} is where you stood when you used the spade.
	 * Returns false if it isn't part of this trail (repeat, too far from the last one, or the
	 * first one isn't near you).
	 */
	public boolean add(double x, double y, double z, double fromX, double fromY, double fromZ) {
		if (count >= MAX_POINTS || !Double.isFinite(x + y + z)) {
			return false;
		}
		if (count == 0) {
			if (distSq(x, y, z, fromX, fromY, fromZ) > MAX_START * MAX_START) {
				return false;
			}
		} else {
			for (int i = count - 1; i >= 0 && i >= count - REPEAT_WINDOW; i--) {
				if (distSq(x, y, z, px[i], py[i], pz[i]) < SAME * SAME) {
					return false;
				}
			}
			if (distSq(x, y, z, px[count - 1], py[count - 1], pz[count - 1]) > MAX_STEP * MAX_STEP) {
				return false;
			}
		}
		px[count] = x;
		py[count] = y;
		pz[count] = z;
		count++;
		return true;
	}

	/**
	 * The end of the trail {x, y, z}, or null when there are too few particles, they aren't one
	 * smooth curve, or the end is somewhere impossible. No guess is better than a wrong one. If
	 * the points don't fit, it tries once more leaving out each single point (a stray particle).
	 */
	public double[] solve() {
		if (count < MIN_POINTS) {
			return null;
		}
		Fit f = fit(-1);
		if (f == null || f.error > MAX_ERROR) {
			f = null;
			if (count > MIN_POINTS) {
				for (int skip = 0; skip < count; skip++) {
					Fit t = fit(skip);
					if (t != null && t.error <= MAX_ERROR && (f == null || t.error < f.error)) {
						f = t;
					}
				}
			}
		}
		return f == null ? null : f.end();
	}

	/**
	 * Like {@link #solve}, but only when leaving out the newest particle gives nearly the same
	 * end: while the trail is still too short to be sure, the guess doesn't jump around.
	 */
	public double[] steady() {
		if (count <= MIN_POINTS) {
			return null;
		}
		double[] end = solve();
		if (end == null) {
			return null;
		}
		count--;
		double[] before = solve();
		count++;
		return before != null && distSq(end[0], end[1], end[2], before[0], before[1], before[2]) <= STEADY * STEADY
				? end : null;
	}

	/** Distance from the trail's start to its first control point; {@code u} = start steepness (-1..1). */
	static double controlDistance(double u) {
		return 3 * u + Math.sqrt(9 * u * u + 7);
	}

	/** x(s) = c0 + c1 s + c2 s² + c3 s³ per axis, with s = step / (points - 1). */
	private record Fit(double[] x, double[] y, double[] z, double error, int steps) {
		double[] end() {
			// Speed at the start, per particle step
			double vx = x[1] / steps;
			double vy = y[1] / steps;
			double vz = z[1] / steps;
			double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
			if (!(v > 1e-4)) {
				return null;
			}
			double s = 3 * controlDistance(vy / v) / v / steps;
			if (s < 0.9) {
				return null; // it would end before the particles we already have
			}
			double[] e = {at(x, s), at(y, s), at(z, s)};
			double far = Math.hypot(e[0] - x[0], e[2] - z[0]);
			if (!Double.isFinite(far) || far > MAX_DISTANCE || !(e[1] >= MIN_Y && e[1] <= MAX_Y)) {
				return null;
			}
			return e;
		}
	}

	/** Best cubic through the points (least squares), without point {@code skip} (-1 = all). */
	private Fit fit(int skip) {
		int n = skip >= 0 ? count - 1 : count;
		double[][] a = new double[4][7]; // normal equations, then the x / y / z right-hand sides
		for (int i = 0, k = 0; i < count; i++) {
			if (i == skip) {
				continue;
			}
			double s = k++ / (double) (n - 1);
			double pr = 1;
			for (int r = 0; r < 4; r++) {
				double pc = pr;
				for (int c = 0; c < 4; c++) {
					a[r][c] += pc;
					pc *= s;
				}
				// Relative to the first point, so big coordinates don't cost precision
				a[r][4] += pr * (px[i] - px[0]);
				a[r][5] += pr * (py[i] - py[0]);
				a[r][6] += pr * (pz[i] - pz[0]);
				pr *= s;
			}
		}
		if (!solve(a)) {
			return null;
		}
		double[] cx = {a[0][4], a[1][4], a[2][4], a[3][4]};
		double[] cy = {a[0][5], a[1][5], a[2][5], a[3][5]};
		double[] cz = {a[0][6], a[1][6], a[2][6], a[3][6]};
		double sum = 0;
		for (int i = 0, k = 0; i < count; i++) {
			if (i == skip) {
				continue;
			}
			double s = k++ / (double) (n - 1);
			sum += distSq(at(cx, s), at(cy, s), at(cz, s), px[i] - px[0], py[i] - py[0], pz[i] - pz[0]);
		}
		cx[0] += px[0];
		cy[0] += py[0];
		cz[0] += pz[0];
		return new Fit(cx, cy, cz, Math.sqrt(sum / n), n - 1);
	}

	/** Gauss-Jordan with row swaps on a 4x(4+3) table; false if it can't be solved. */
	private static boolean solve(double[][] a) {
		for (int col = 0; col < 4; col++) {
			int best = col;
			for (int r = col + 1; r < 4; r++) {
				if (Math.abs(a[r][col]) > Math.abs(a[best][col])) {
					best = r;
				}
			}
			if (Math.abs(a[best][col]) < 1e-12) {
				return false;
			}
			double[] t = a[col];
			a[col] = a[best];
			a[best] = t;
			double p = a[col][col];
			for (int c = col; c < 7; c++) {
				a[col][c] /= p;
			}
			for (int r = 0; r < 4; r++) {
				if (r != col) {
					double m = a[r][col];
					for (int c = col; c < 7; c++) {
						a[r][c] -= m * a[col][c];
					}
				}
			}
		}
		return true;
	}

	private static double at(double[] c, double s) {
		return c[0] + s * (c[1] + s * (c[2] + s * c[3]));
	}

	private static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
		double dx = x1 - x2;
		double dy = y1 - y2;
		double dz = z1 - z2;
		return dx * dx + dy * dy + dz * dz;
	}
}
