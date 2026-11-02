package dev.senlxng.skyblockmod.dungeon.puzzle;

import java.util.ArrayList;
import java.util.List;

/**
 * Creeper Beams puzzle: sea lanterns on the room's walls must be joined in pairs by beams
 * that go through the creeper in the middle. Given the lanterns and the creeper, this finds
 * the pairs whose straight line passes closest to the creeper. Pure Java.
 */
public final class CreeperBeams {
	/** How close (blocks) a pair's line must pass by the creeper's centre. */
	public static final double MAX_MISS = 0.9;

	public record Pair(int a, int b, double miss) {
	}

	private CreeperBeams() {
	}

	/**
	 * @param lanterns block centres as {x, y, z} per lantern
	 * @return pairs of lantern indexes, best first; each lantern is used at most once
	 */
	public static List<Pair> pairs(List<double[]> lanterns, double cx, double cy, double cz) {
		List<Pair> all = new ArrayList<>();
		int n = lanterns.size();
		for (int i = 0; i < n; i++) {
			for (int j = i + 1; j < n; j++) {
				double[] a = lanterns.get(i);
				double[] b = lanterns.get(j);
				double miss = distToSegment(a, b, cx, cy, cz);
				if (miss <= MAX_MISS) {
					all.add(new Pair(i, j, miss));
				}
			}
		}
		all.sort((p, q) -> Double.compare(p.miss, q.miss));
		boolean[] used = new boolean[n];
		List<Pair> out = new ArrayList<>();
		for (Pair p : all) {
			if (!used[p.a] && !used[p.b]) {
				used[p.a] = true;
				used[p.b] = true;
				out.add(p);
			}
		}
		return out;
	}

	/** Distance from point (px, py, pz) to the segment a-b; points beyond the ends don't count. */
	static double distToSegment(double[] a, double[] b, double px, double py, double pz) {
		double dx = b[0] - a[0];
		double dy = b[1] - a[1];
		double dz = b[2] - a[2];
		double len2 = dx * dx + dy * dy + dz * dz;
		if (len2 == 0) {
			return Double.MAX_VALUE;
		}
		double t = ((px - a[0]) * dx + (py - a[1]) * dy + (pz - a[2]) * dz) / len2;
		if (t <= 0.05 || t >= 0.95) {
			return Double.MAX_VALUE; // the creeper must be between the two lanterns
		}
		double qx = a[0] + t * dx - px;
		double qy = a[1] + t * dy - py;
		double qz = a[2] + t * dz - pz;
		return Math.sqrt(qx * qx + qy * qy + qz * qz);
	}
}
