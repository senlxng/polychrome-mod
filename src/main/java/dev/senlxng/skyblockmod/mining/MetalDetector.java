package dev.senlxng.skyblockmod.mining;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Metal Detector solver for the Mines of Divan (0.5.25-alpha). Holding the Metal Detector, the
 * action bar says how far the hidden treasure is ("TREASURE: 12.3m"). Each reading taken while
 * standing still is a sphere around you; this finds the point where they meet. Pure Java.
 *
 * <p>Sideways (x, z) comes from a least-squares fit of the circles (needs 3 spots that are not on
 * one line). Height then follows from each reading's distance; standing on one floor gives two
 * mirror answers (above / below), so it stays {@link Status#TWO_HEIGHTS} until a reading from
 * another height (jump, step up) picks one. A reading that doesn't fit (a new treasure) starts over.
 */
public final class MetalDetector {
	public enum Status {
		/** Not enough readings yet. */
		MORE,
		/** x/z known, height is one of two. */
		TWO_HEIGHTS,
		/** One answer. */
		FOUND
	}

	public record Reading(double x, double y, double z, double d) {
	}

	/** Where the treasure is; {@code y2} = the other possible height (NaN when FOUND). */
	public record Result(Status status, double x, double y, double z, double y2, double error) {
	}

	private static final Pattern TREASURE = Pattern.compile("TREASURE:\\s*([0-9]+(?:\\.[0-9]+)?)\\s*m");
	private static final int MAX = 40;
	/** Distances are shown to 0.1 m; allow more for position rounding and timing. */
	private static final double FIT = 1.2;
	private static final double SAME_SPOT = 0.8;

	private final List<Reading> readings = new ArrayList<>();
	private Result result = new Result(Status.MORE, 0, 0, 0, Double.NaN, Double.NaN);
	private int version;

	/** "TREASURE: 12.3m" (colour codes already removed) -> 12.3; NaN if not a reading. */
	public static double parse(String actionBar) {
		if (actionBar == null) {
			return Double.NaN;
		}
		Matcher m = TREASURE.matcher(actionBar);
		return m.find() ? Double.parseDouble(m.group(1)) : Double.NaN;
	}

	public Result result() {
		return result;
	}

	public int size() {
		return readings.size();
	}

	/** Changes whenever the result may have changed. */
	public int version() {
		return version;
	}

	public void clear() {
		readings.clear();
		result = new Result(Status.MORE, 0, 0, 0, Double.NaN, Double.NaN);
		version++;
	}

	/** Adds a reading taken standing at (x, y, z). Returns true if it changed anything. */
	public boolean add(double x, double y, double z, double d) {
		if (!(d >= 0)) {
			return false;
		}
		for (int i = readings.size() - 1; i >= 0; i--) {
			Reading r = readings.get(i);
			if (dist(r.x, r.y, r.z, x, y, z) < SAME_SPOT) {
				if (Math.abs(r.d - d) < 0.05) {
					return false; // same place, same number
				}
				readings.remove(i); // same place, new number: keep the newest
			}
		}
		Reading nr = new Reading(x, y, z, d);
		// Doesn't fit a solid answer: the treasure moved (someone dug it), start over
		if (result.status != Status.MORE && misfit(nr) > FIT * 2) {
			readings.clear();
		}
		readings.add(nr);
		if (readings.size() > MAX) {
			readings.remove(0);
		}
		result = solve(readings);
		version++;
		return true;
	}

	private double misfit(Reading r) {
		double e = Math.abs(dist(result.x, result.y, result.z, r.x, r.y, r.z) - r.d);
		if (result.status == Status.TWO_HEIGHTS) {
			e = Math.min(e, Math.abs(dist(result.x, result.y2, result.z, r.x, r.y, r.z) - r.d));
		}
		return e;
	}

	static Result solve(List<Reading> rs) {
		if (rs.size() < 3) {
			return new Result(Status.MORE, 0, 0, 0, Double.NaN, Double.NaN);
		}
		// Sideways circle radius at each reading isn't known (height unknown), so fit x, z, and
		// k = (y_t^2 - 2 y_t * y_i) terms away by using differences: with height h_i = y_i - y_t,
		// d_i^2 = (x-x_i)^2 + (z-z_i)^2 + (y_t - y_i)^2. Unknowns x, z, y_t, and c = x^2+z^2+y_t^2:
		// d_i^2 - x_i^2 - y_i^2 - z_i^2 = -2 x_i x - 2 y_i y_t - 2 z_i z + c  (linear in x, y_t, z, c)
		// Work around the readings' middle: raw coordinates (~500) make the sums lose precision
		double mx = 0;
		double my = 0;
		double mz = 0;
		for (Reading r : rs) {
			mx += r.x;
			my += r.y;
			mz += r.z;
		}
		mx /= rs.size();
		my /= rs.size();
		mz /= rs.size();
		List<Reading> c = new ArrayList<>(rs.size());
		for (Reading r : rs) {
			c.add(new Reading(r.x - mx, r.y - my, r.z - mz, r.d));
		}
		// The spots must spread sideways in two directions (not all on one line)
		double sxx = 0;
		double szz = 0;
		double sxz = 0;
		for (Reading r : c) {
			sxx += r.x * r.x;
			szz += r.z * r.z;
			sxz += r.x * r.z;
		}
		sxx /= c.size();
		szz /= c.size();
		sxz /= c.size();
		double tr = sxx + szz;
		double minEig = tr / 2 - Math.sqrt(Math.max(0, tr * tr / 4 - (sxx * szz - sxz * sxz)));
		if (minEig < 0.5) {
			return new Result(Status.MORE, 0, 0, 0, Double.NaN, Double.NaN);
		}
		Result local = solveCentred(c);
		return local.status == Status.MORE ? local
				: new Result(local.status, local.x + mx, local.y + my, local.z + mz, local.y2 + my, local.error);
	}

	private static Result solveCentred(List<Reading> rs) {
		Result none = new Result(Status.MORE, 0, 0, 0, Double.NaN, Double.NaN);
		boolean heights = spread(rs, 1) > 0.9;
		int n = heights ? 4 : 3;
		double[][] ata = new double[n][n];
		double[] atb = new double[n];
		for (Reading r : rs) {
			double[] row = heights ? new double[] {-2 * r.x, -2 * r.z, -2 * r.y, 1} : new double[] {-2 * r.x, -2 * r.z, 1};
			double b = r.d * r.d - r.x * r.x - r.z * r.z - (heights ? r.y * r.y : 0);
			for (int i = 0; i < n; i++) {
				atb[i] += row[i] * b;
				for (int j = 0; j < n; j++) {
					ata[i][j] += row[i] * row[j];
				}
			}
		}
		if (heights && rs.size() < 4) {
			return none;
		}
		double[] s = solveLinear(ata, atb);
		if (s == null) {
			return none;
		}
		double tx = s[0];
		double tz = s[1];
		if (heights) {
			double ty = s[2];
			double err = rms(rs, tx, ty, tz);
			if (err <= FIT) {
				return new Result(Status.FOUND, tx, ty, tz, Double.NaN, err);
			}
			// Bad height fit (e.g. small jumps): fall back to the flat fit below
		}
		// Flat: all readings at one height y0 (or the 3D fit failed). Height from the distances.
		double sumH2 = 0;
		double y0 = 0;
		for (Reading r : rs) {
			double h2 = r.d * r.d - sq(tx - r.x) - sq(tz - r.z);
			sumH2 += Math.max(0, h2);
			y0 += r.y;
		}
		y0 /= rs.size();
		double h = Math.sqrt(sumH2 / rs.size());
		double below = y0 - h;
		double above = y0 + h;
		double eb = rms(rs, tx, below, tz);
		double ea = rms(rs, tx, above, tz);
		double best = Math.min(eb, ea);
		if (best > FIT) {
			return none;
		}
		if (h < 0.5 || Math.abs(eb - ea) > 0.3) {
			return eb <= ea ? new Result(Status.FOUND, tx, below, tz, Double.NaN, eb)
					: new Result(Status.FOUND, tx, above, tz, Double.NaN, ea);
		}
		// Treasure is buried more often than above you: show below first
		return new Result(Status.TWO_HEIGHTS, tx, below, tz, above, best);
	}

	/** Max - min of x (axis 0), y (1) or z (2). */
	private static double spread(List<Reading> rs, int axis) {
		double lo = Double.MAX_VALUE;
		double hi = -Double.MAX_VALUE;
		for (Reading r : rs) {
			double v = axis == 0 ? r.x : axis == 1 ? r.y : r.z;
			lo = Math.min(lo, v);
			hi = Math.max(hi, v);
		}
		return hi - lo;
	}

	private static double rms(List<Reading> rs, double x, double y, double z) {
		double s = 0;
		for (Reading r : rs) {
			s += sq(dist(r.x, r.y, r.z, x, y, z) - r.d);
		}
		return Math.sqrt(s / rs.size());
	}

	/** Gaussian elimination with pivoting; null if the readings don't pin it down (all on a line). */
	static double[] solveLinear(double[][] a0, double[] b0) {
		int n = b0.length;
		double[][] a = new double[n][];
		for (int i = 0; i < n; i++) {
			a[i] = a0[i].clone();
		}
		double[] b = b0.clone();
		double scale = 0;
		for (double[] row : a) {
			for (double v : row) {
				scale = Math.max(scale, Math.abs(v));
			}
		}
		for (int c = 0; c < n; c++) {
			int p = c;
			for (int r = c + 1; r < n; r++) {
				if (Math.abs(a[r][c]) > Math.abs(a[p][c])) {
					p = r;
				}
			}
			if (Math.abs(a[p][c]) < scale * 1e-9) {
				return null;
			}
			double[] t = a[c];
			a[c] = a[p];
			a[p] = t;
			double tb = b[c];
			b[c] = b[p];
			b[p] = tb;
			for (int r = c + 1; r < n; r++) {
				double f = a[r][c] / a[c][c];
				for (int k = c; k < n; k++) {
					a[r][k] -= f * a[c][k];
				}
				b[r] -= f * b[c];
			}
		}
		double[] x = new double[n];
		for (int r = n - 1; r >= 0; r--) {
			double s = b[r];
			for (int k = r + 1; k < n; k++) {
				s -= a[r][k] * x[k];
			}
			x[r] = s / a[r][r];
		}
		return x;
	}

	private static double dist(double ax, double ay, double az, double bx, double by, double bz) {
		return Math.sqrt(sq(ax - bx) + sq(ay - by) + sq(az - bz));
	}

	private static double sq(double v) {
		return v * v;
	}
}
