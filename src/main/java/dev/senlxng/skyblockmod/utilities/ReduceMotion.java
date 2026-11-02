package dev.senlxng.skyblockmod.utilities;

/** Reduce Motion state the swing mixin reads. Main thread only. */
public final class ReduceMotion {
	/** Swing slower (read first by the mixin, so it costs one check when off). */
	public static volatile boolean slowSwing;
	/** 1 = normal speed, 0.5 = half speed. */
	public static volatile float swingSpeed = 0.5f;
	/** Also other players and mobs, not just you. */
	public static volatile boolean everyone;

	private ReduceMotion() {
	}

	/** How many ticks a swing lasts at the chosen speed (6 at normal speed). */
	public static int duration(int normal) {
		float s = Math.max(0.1f, Math.min(1f, swingSpeed));
		return Math.max(normal, Math.round(normal / s));
	}
}
