package dev.senlxng.skyblockmod.combat;

/**
 * Decides whether a damage number that just popped up is most likely <b>yours</b>.
 *
 * <p>Hypixel shows everyone's damage numbers, so counting every number near you also counts
 * other players' hits. This remembers what you did in the last moment and only accepts a
 * number that appears close to it, shortly after:
 * <ul>
 * <li><b>Melee hit</b>: where the mob you hit was, accepted within {@link #HIT_RADIUS} blocks
 * for {@link #HIT_WINDOW_MS} (a tag sits a little above / beside the mob, cleave hits mobs next
 * to it).</li>
 * <li><b>Ability</b> (right-click with an item, e.g. Hyperion): where you stood, within
 * {@link #ABILITY_RADIUS} blocks for {@link #ABILITY_WINDOW_MS}.</li>
 * <li><b>Projectile</b> (your arrows): the last place each of your projectiles was seen,
 * within {@link #PROJECTILE_RADIUS} blocks for {@link #PROJECTILE_WINDOW_MS} after it was last
 * seen (so an arrow that hit and vanished still counts).</li>
 * </ul>
 * Another player hitting the very mob you hit in the same second can still slip in; that's
 * the best the client can know. Pure Java, fixed arrays, nothing allocated per call.
 */
public final class DamageOwnership {
	public static final double HIT_RADIUS = 5;
	public static final long HIT_WINDOW_MS = 1000;
	public static final double ABILITY_RADIUS = 12;
	public static final long ABILITY_WINDOW_MS = 2000;
	public static final double PROJECTILE_RADIUS = 4;
	public static final long PROJECTILE_WINDOW_MS = 1000;
	/** A tag can be read a moment before the hit is recorded (same tick, other order). */
	private static final long EARLY_MS = 100;

	private static final int EVENTS = 32;
	private final long[] evAt = new long[EVENTS];
	private final double[] evX = new double[EVENTS];
	private final double[] evY = new double[EVENTS];
	private final double[] evZ = new double[EVENTS];
	private final double[] evR2 = new double[EVENTS];
	private final long[] evWindow = new long[EVENTS];
	private int evHead;
	private int evSize;

	private static final int PROJECTILES = 32;
	private final int[] prId = new int[PROJECTILES];
	private final long[] prAt = new long[PROJECTILES];
	private final double[] prX = new double[PROJECTILES];
	private final double[] prY = new double[PROJECTILES];
	private final double[] prZ = new double[PROJECTILES];
	private int prSize;

	/** You hit a mob standing at (x, y, z). */
	public void recordHit(long now, double x, double y, double z) {
		event(now, x, y, z, HIT_RADIUS, HIT_WINDOW_MS);
	}

	/** You used an item's ability while standing at (x, y, z). */
	public void recordAbility(long now, double x, double y, double z) {
		event(now, x, y, z, ABILITY_RADIUS, ABILITY_WINDOW_MS);
	}

	private void event(long now, double x, double y, double z, double radius, long window) {
		evAt[evHead] = now;
		evX[evHead] = x;
		evY[evHead] = y;
		evZ[evHead] = z;
		evR2[evHead] = radius * radius;
		evWindow[evHead] = window;
		evHead = (evHead + 1) % EVENTS;
		evSize = Math.min(EVENTS, evSize + 1);
	}

	/** One of your projectiles (entity id) is at (x, y, z) right now. */
	public void trackProjectile(int id, long now, double x, double y, double z) {
		int slot = -1;
		int oldest = 0;
		for (int i = 0; i < prSize; i++) {
			if (prId[i] == id) {
				slot = i;
				break;
			}
			if (prAt[i] < prAt[oldest]) {
				oldest = i;
			}
		}
		if (slot < 0) {
			slot = prSize < PROJECTILES ? prSize++ : oldest;
			prId[slot] = id;
		}
		prAt[slot] = now;
		prX[slot] = x;
		prY[slot] = y;
		prZ[slot] = z;
	}

	/** Whether a damage number that appeared at (x, y, z) at time {@code now} is yours. */
	public boolean isMine(long now, double x, double y, double z) {
		for (int i = 0; i < evSize; i++) {
			long age = now - evAt[i];
			if (age >= -EARLY_MS && age <= evWindow[i] && dist2(x, y, z, evX[i], evY[i], evZ[i]) <= evR2[i]) {
				return true;
			}
		}
		double pr2 = PROJECTILE_RADIUS * PROJECTILE_RADIUS;
		for (int i = 0; i < prSize; i++) {
			long age = now - prAt[i];
			if (age >= -EARLY_MS && age <= PROJECTILE_WINDOW_MS && dist2(x, y, z, prX[i], prY[i], prZ[i]) <= pr2) {
				return true;
			}
		}
		return false;
	}

	/** Forget everything (module turned off, world change). */
	public void clear() {
		evSize = 0;
		evHead = 0;
		prSize = 0;
	}

	private static double dist2(double ax, double ay, double az, double bx, double by, double bz) {
		double dx = ax - bx;
		double dy = ay - by;
		double dz = az - bz;
		return dx * dx + dy * dy + dz * dz;
	}
}
