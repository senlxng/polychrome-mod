package dev.senlxng.skyblockmod.utilities;

/**
 * Hide Snow: state the mixins read. {@link #weather}: no falling snow (the weather columns;
 * rain stays). {@link #particles}: snow-type particles the server sends (snowflake, snowball
 * poof, white ash) are dropped before they're made. One boolean check each when off.
 */
public final class HideSnow {
	public static volatile boolean weather;
	public static volatile boolean particles;
	/** Particles dropped since the game started (smoke test, /polychrome status). */
	public static volatile int dropped;

	private HideSnow() {
	}
}
