package dev.senlxng.skyblockmod.ui;

/** Tiny animation helper: move a float toward a target each frame. No objects, no allocations. */
public final class Anim {
	/** Reduce Motion: every animation jumps straight to its end. */
	public static volatile boolean reduced;

	private Anim() {
	}

	/**
	 * @param dt    seconds since last frame
	 * @param speed higher = faster; ~25 settles in about 120 ms
	 */
	public static float approach(float current, float target, float dt, float speed) {
		float k = dt * speed;
		if (k >= 1 || reduced) {
			return target;
		}
		float next = current + (target - current) * k;
		return Math.abs(target - next) < 0.001f ? target : next;
	}
}
