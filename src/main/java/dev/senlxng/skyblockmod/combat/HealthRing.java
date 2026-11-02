package dev.senlxng.skyblockmod.combat;

/**
 * Maths for the slayer health ring, pure Java: a gauge-style arc around the boss that leaves
 * a gap at the back (away from you), filled clockwise by the boss's health. Angles are in
 * radians on the ground plane, measured like Math.atan2(z, x).
 */
public final class HealthRing {
	/** How much of the circle the gauge covers (the rest is the gap at the back). */
	public static final double SWEEP = Math.toRadians(300);

	private HealthRing() {
	}

	/**
	 * Where the gauge starts: the gap is centred on the direction from the camera through the
	 * boss (behind it), so the filled part wraps around the side facing you.
	 */
	public static double start(double camX, double camZ, double bossX, double bossZ) {
		double away = Math.atan2(bossZ - camZ, bossX - camX);
		return away + (Math.PI * 2 - SWEEP) / 2;
	}

	/** Health fraction 0..1 from current and the highest health seen; NaN-safe. */
	public static double fraction(double health, double maxSeen) {
		if (!(health >= 0) || !(maxSeen > 0)) {
			return 0;
		}
		return Math.max(0, Math.min(1, health / maxSeen));
	}

	/** Moves the shown fraction towards the real one smoothly (about 0.25 s to settle). */
	public static double ease(double shown, double target, double dtSeconds) {
		double k = 1 - Math.exp(-dtSeconds * 12);
		double v = shown + (target - shown) * k;
		return Math.abs(v - target) < 0.001 ? target : v;
	}

	/** Colour for a fraction: green when full, yellow at half, red when low (ARGB, opaque). */
	public static int color(double f) {
		f = Math.max(0, Math.min(1, f));
		int r;
		int g;
		if (f >= 0.5) {
			double t = (f - 0.5) * 2; // 1 at full, 0 at half
			r = (int) Math.round(255 - t * (255 - 85));
			g = 255;
		} else {
			double t = f * 2; // 1 at half, 0 at empty
			r = 255;
			g = (int) Math.round(85 + t * (255 - 85));
		}
		return 0xFF000000 | r << 16 | g << 8 | 85;
	}
}
