package dev.senlxng.skyblockmod.utilities;

/**
 * Half-step GUI scale (0.5.17): Minecraft only allows whole GUI scales (1, 2, 3, ...). With the
 * GUI Scale module on, the window uses {@link #applied} (e.g. 2.5) for its GUI size, the GUI
 * projection and scissor boxes ({@code WindowMixin}, {@code GuiRendererMixin}); items and
 * pictures are still drawn at the next whole scale ({@link #appliedInt}) so they stay sharp.
 * The pure maths is here so it can be tested.
 */
public final class GuiScale {
	/** Scale the player picked (0 = off, vanilla). Set by GuiScaleModule. */
	public static volatile double wanted;
	/** Scale in use after the last resize (0 = vanilla). */
	public static double applied;
	/** The whole scale Minecraft's int-based parts use while {@link #applied} is on. */
	public static int appliedInt;

	private GuiScale() {
	}

	public static boolean active() {
		return applied > 0;
	}

	/**
	 * The scale to use for a window: {@code wanted} snapped to 0.5, at least 1, and small enough
	 * that the GUI is still 320 x 240 (Minecraft's smallest).
	 */
	public static double fit(double wanted, int framebufferWidth, int framebufferHeight) {
		double max = Math.min(framebufferWidth / 320.0, framebufferHeight / 240.0);
		double s = Math.min(wanted, max);
		s = Math.floor(s * 2) / 2;
		return Math.max(1, s);
	}

	/** GUI size for a window side at scale {@code s}, rounded up like vanilla. */
	public static int scaledSize(int framebuffer, double s) {
		return (int) Math.ceil(framebuffer / s - 1e-9);
	}
}
