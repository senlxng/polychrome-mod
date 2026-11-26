package dev.senlxng.skyblockmod.utilities;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ether Transmission (AOTV / AOTE with Etherwarp merged, or the Etherwarp Conduit): where you
 * would land. Pure Java, nothing allocated per cast, so it runs every frame and is unit-tested
 * against a fake world.
 *
 * <p>Rules (from how Hypixel's Ether Transmission behaves): the ray passes through air,
 * liquids and blocks you can walk through (grass, flowers, torches, signs, carpets, buttons,
 * plates, snow layer 1, cobwebs, rails, banners...) and stops at the first solid block. You can
 * land there only if the two blocks above it are passable too.
 */
public final class Etherwarp {
	public static final int BASE_RANGE = 57;
	public static final int MAX_TUNED = 4;

	private Etherwarp() {
	}

	public enum Status {
		NONE, VALID, BLOCKED
	}

	/** The world, as the cast sees it. */
	public interface World {
		/** True if the ray (and the player) can pass through the block at x, y, z. */
		boolean passable(int x, int y, int z);
	}

	/** Result of a cast (reused). */
	public static final class Hit {
		public Status status = Status.NONE;
		public int x;
		public int y;
		public int z;
	}

	private static final Pattern UP_TO = Pattern.compile("(?i)up to (\\d{1,3}) blocks");

	/**
	 * Whether a held item does Ether Transmission.
	 *
	 * @param id         SkyBlock id from custom_data ("" if none)
	 * @param ethermerge custom_data "ethermerge" (0 if missing)
	 * @param lore       plain lore lines (may be null), the fallback
	 */
	public static boolean isEtherItem(String id, int ethermerge, List<String> lore) {
		if ("ETHERWARP_CONDUIT".equals(id)) {
			return true;
		}
		if (ethermerge == 1 && ("ASPECT_OF_THE_VOID".equals(id) || "ASPECT_OF_THE_END".equals(id))) {
			return true;
		}
		if (lore != null) {
			for (String l : lore) {
				if (l.contains("Ether Transmission")) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Range in blocks: 57 + tuned_transmission (0..4); without that key, "up to N blocks" from the
	 * lore; else 57.
	 */
	public static int range(boolean hasTuned, int tuned, List<String> lore) {
		if (hasTuned) {
			return BASE_RANGE + Math.max(0, Math.min(MAX_TUNED, tuned));
		}
		if (lore != null) {
			for (String l : lore) {
				Matcher m = UP_TO.matcher(l);
				if (m.find()) {
					int n = Integer.parseInt(m.group(1));
					if (n >= BASE_RANGE && n <= BASE_RANGE + MAX_TUNED) {
						return n;
					}
				}
			}
		}
		return BASE_RANGE;
	}

	/**
	 * Walks the voxels along the ray (Amanatides & Woo) from the eye (ox, oy, oz) in direction
	 * (dx, dy, dz), up to {@code range} blocks, and fills {@code out}.
	 */
	public static void cast(double ox, double oy, double oz, double dx, double dy, double dz, double range,
			World world, Hit out) {
		out.status = Status.NONE;
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 1e-9) {
			return;
		}
		dx /= len;
		dy /= len;
		dz /= len;
		int x = (int) Math.floor(ox);
		int y = (int) Math.floor(oy);
		int z = (int) Math.floor(oz);
		int sx = dx > 0 ? 1 : dx < 0 ? -1 : 0;
		int sy = dy > 0 ? 1 : dy < 0 ? -1 : 0;
		int sz = dz > 0 ? 1 : dz < 0 ? -1 : 0;
		double tDx = sx == 0 ? Double.MAX_VALUE : Math.abs(1 / dx);
		double tDy = sy == 0 ? Double.MAX_VALUE : Math.abs(1 / dy);
		double tDz = sz == 0 ? Double.MAX_VALUE : Math.abs(1 / dz);
		double tx = sx == 0 ? Double.MAX_VALUE : (sx > 0 ? x + 1 - ox : ox - x) * tDx;
		double ty = sy == 0 ? Double.MAX_VALUE : (sy > 0 ? y + 1 - oy : oy - y) * tDy;
		double tz = sz == 0 ? Double.MAX_VALUE : (sz > 0 ? z + 1 - oz : oz - z) * tDz;
		for (int guard = 0; guard < 1024; guard++) {
			double t;
			if (tx < ty && tx < tz) {
				t = tx;
				x += sx;
				tx += tDx;
			} else if (ty < tz) {
				t = ty;
				y += sy;
				ty += tDy;
			} else {
				t = tz;
				z += sz;
				tz += tDz;
			}
			if (t > range) {
				return;
			}
			if (!world.passable(x, y, z)) {
				out.x = x;
				out.y = y;
				out.z = z;
				out.status = world.passable(x, y + 1, z) && world.passable(x, y + 2, z) ? Status.VALID : Status.BLOCKED;
				return;
			}
		}
	}
}
