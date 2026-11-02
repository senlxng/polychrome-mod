package dev.senlxng.skyblockmod.dungeon.puzzle;

import java.util.ArrayList;
import java.util.List;

/**
 * Teleport Maze puzzle: a room of teleport pads. This remembers which pads you already used,
 * and, because each teleport turns you to face the exit pad, guesses the exit from the
 * directions you faced after your teleports (the pad closest to all those lines wins).
 * Pure Java; positions are pad centres {x, z} (height doesn't matter).
 */
public final class TeleportMaze {
	private final List<double[]> pads = new ArrayList<>();
	private final List<Boolean> used = new ArrayList<>();
	/** Rays: x, z, direction x, direction z (unit length). */
	private final List<double[]> rays = new ArrayList<>();

	public void clear() {
		pads.clear();
		used.clear();
		rays.clear();
	}

	public boolean hasPads() {
		return !pads.isEmpty();
	}

	public int padCount() {
		return pads.size();
	}

	public double[] pad(int i) {
		return pads.get(i);
	}

	public boolean used(int i) {
		return used.get(i);
	}

	/** Adds a pad unless one is already there. */
	public void addPad(double x, double z) {
		if (nearest(x, z, 0.5) < 0) {
			pads.add(new double[] {x, z});
			used.add(false);
		}
	}

	/** Index of the pad within {@code range} blocks of (x, z), or -1. */
	public int nearest(double x, double z, double range) {
		int best = -1;
		double bestSq = range * range;
		for (int i = 0; i < pads.size(); i++) {
			double dx = pads.get(i)[0] - x;
			double dz = pads.get(i)[1] - z;
			double d = dx * dx + dz * dz;
			if (d <= bestSq) {
				bestSq = d;
				best = i;
			}
		}
		return best;
	}

	/**
	 * A teleport happened: you left from (fromX, fromZ), landed at (x, z) and now face
	 * {@code yawDeg} (Minecraft yaw: 0 = +Z, 90 = -X).
	 */
	public void teleported(double fromX, double fromZ, double x, double z, float yawDeg) {
		markUsed(nearest(fromX, fromZ, 1.5));
		markUsed(nearest(x, z, 1.5));
		double r = Math.toRadians(yawDeg);
		rays.add(new double[] {x, z, -Math.sin(r), Math.cos(r)});
		if (rays.size() > 8) {
			rays.remove(0);
		}
	}

	private void markUsed(int i) {
		if (i >= 0) {
			used.set(i, true);
		}
	}

	/** The pad most likely to be the exit (not used yet, lies ahead on the rays), or -1. */
	public int likelyExit() {
		if (rays.isEmpty()) {
			return -1;
		}
		int best = -1;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0; i < pads.size(); i++) {
			if (used.get(i)) {
				continue;
			}
			double score = 0;
			for (double[] ray : rays) {
				double dx = pads.get(i)[0] - ray[0];
				double dz = pads.get(i)[1] - ray[1];
				double len = Math.sqrt(dx * dx + dz * dz);
				if (len < 0.5) {
					score += Math.PI;
					continue;
				}
				double cos = (dx * ray[2] + dz * ray[3]) / len;
				score += Math.acos(Math.max(-1, Math.min(1, cos))); // angle off the line you face
			}
			if (score < bestScore) {
				bestScore = score;
				best = i;
			}
		}
		// Only trust it if the pad is within ~20° per ray on average
		return best >= 0 && bestScore / rays.size() < Math.toRadians(20) ? best : -1;
	}
}
