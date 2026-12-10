package dev.senlxng.skyblockmod.utilities;

/**
 * No Fire Overlay (0.5.21): state the mixin reads. While {@link #on}, the flames that cover the screen when you
 * burn are not drawn (you still burn and take damage; other players still see you on fire).
 */
public final class NoFire {
	public static volatile boolean on;
	/** Fire overlays skipped since the game started (smoke test). */
	public static volatile int skipped;

	private NoFire() {
	}
}
