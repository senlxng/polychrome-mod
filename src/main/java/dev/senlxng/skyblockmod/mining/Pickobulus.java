package dev.senlxng.skyblockmod.mining;

import java.util.List;

/**
 * Pickobulus preview maths (0.5.2): which blocks around the impact point the blast reaches, and
 * which of their faces are on the outside (so the area is drawn as one clean shape, not 30
 * overlapping cubes). Pure Java, writes into caller arrays, allocates nothing.
 */
public final class Pickobulus {
	/** Largest radius the arrays are sized for. */
	public static final int MAX_RADIUS = 4;
	public static final int MAX_BLOCKS = (2 * MAX_RADIUS + 1) * (2 * MAX_RADIUS + 1) * (2 * MAX_RADIUS + 1);

	// Face bits for {@link #collect}'s mask
	public static final int DOWN = 1;
	public static final int UP = 2;
	public static final int NORTH = 4;
	public static final int SOUTH = 8;
	public static final int WEST = 16;
	public static final int EAST = 32;

	/** True if the block at x, y, z would be hit (not air / not passable). */
	public interface World {
		boolean solid(int x, int y, int z);
	}

	private Pickobulus() {
	}

	/** True when the blast reaches a block {@code dx, dy, dz} away from the centre (a round ball). */
	public static boolean inside(int dx, int dy, int dz, int radius) {
		return dx * dx + dy * dy + dz * dz <= radius * radius + radius; // a little rounder than r², like a real ball of blocks
	}

	/**
	 * Fills {@code ox, oy, oz} (offsets from the centre) and {@code faces} (outside faces) for every
	 * solid block in the blast. Returns how many.
	 */
	public static int collect(int cx, int cy, int cz, int radius, World w, int[] ox, int[] oy, int[] oz, int[] faces) {
		int r = Math.max(0, Math.min(MAX_RADIUS, radius));
		int n = 0;
		for (int dx = -r; dx <= r; dx++) {
			for (int dy = -r; dy <= r; dy++) {
				for (int dz = -r; dz <= r; dz++) {
					if (!inside(dx, dy, dz, r) || !w.solid(cx + dx, cy + dy, cz + dz)) {
						continue;
					}
					ox[n] = dx;
					oy[n] = dy;
					oz[n] = dz;
					n++;
				}
			}
		}
		for (int i = 0; i < n; i++) {
			int f = 0;
			if (!has(ox, oy, oz, n, ox[i], oy[i] - 1, oz[i])) {
				f |= DOWN;
			}
			if (!has(ox, oy, oz, n, ox[i], oy[i] + 1, oz[i])) {
				f |= UP;
			}
			if (!has(ox, oy, oz, n, ox[i], oy[i], oz[i] - 1)) {
				f |= NORTH;
			}
			if (!has(ox, oy, oz, n, ox[i], oy[i], oz[i] + 1)) {
				f |= SOUTH;
			}
			if (!has(ox, oy, oz, n, ox[i] - 1, oy[i], oz[i])) {
				f |= WEST;
			}
			if (!has(ox, oy, oz, n, ox[i] + 1, oy[i], oz[i])) {
				f |= EAST;
			}
			faces[i] = f;
		}
		return n;
	}

	private static boolean has(int[] ox, int[] oy, int[] oz, int n, int x, int y, int z) {
		for (int i = 0; i < n; i++) {
			if (ox[i] == x && oy[i] == y && oz[i] == z) {
				return true;
			}
		}
		return false;
	}

	/** True if a pickaxe / drill's lore says its ability is Pickobulus. */
	public static boolean inLore(List<String> lore) {
		if (lore != null) {
			for (String l : lore) {
				if (l.contains("Pickobulus")) {
					return true;
				}
			}
		}
		return false;
	}

	/** True if the lore looks like a mining tool (pickaxe or drill: they all list Breaking Power). */
	public static boolean isMiningTool(List<String> lore) {
		if (lore != null) {
			for (String l : lore) {
				if (l.contains("Breaking Power")) {
					return true;
				}
			}
		}
		return false;
	}
}
