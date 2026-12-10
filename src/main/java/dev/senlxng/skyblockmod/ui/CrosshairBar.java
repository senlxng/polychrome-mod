package dev.senlxng.skyblockmod.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A thin, faint bar beside the crosshair (0.5.22) that fills up while something is on cooldown and turns green
 * for a moment when it's done. Right side = pickaxe ability, left side = worm spawn.
 */
public final class CrosshairBar {
	public static final int W = 2;
	public static final int H = 14;
	/** Gap between the crosshair's centre and the bar. */
	public static final int GAP = 9;
	/** How long the green "done" bar stays after the cooldown ends. */
	public static final long READY_SHOW_MS = 2500;
	private static final int TRACK = 0x30000000;
	private static final int READY = 0xA050FF78;

	private CrosshairBar() {
	}

	/** True when a menu is open: no bars then (F1 already hides the whole HUD). */
	public static boolean hidden(Minecraft mc) {
		return mc.gui.screen() != null;
	}

	/**
	 * Draws one bar. {@code progress} 0..1 fills from the bottom while it runs; {@code readyMs} >= 0 = done that
	 * long ago (green, fading out over {@link #READY_SHOW_MS}); -1 = still running. {@code fill} is the running colour.
	 */
	public static void draw(GuiGraphicsExtractor g, boolean right, float progress, long readyMs, int fill) {
		if (readyMs >= READY_SHOW_MS) {
			return;
		}
		int cx = g.guiWidth() / 2;
		int cy = g.guiHeight() / 2;
		int x = right ? cx + GAP : cx - GAP - W;
		int top = cy - H / 2;
		g.fill(x, top, x + W, top + H, TRACK);
		if (readyMs >= 0) {
			float fade = 1f - (float) readyMs / READY_SHOW_MS;
			int a = Math.round(((READY >>> 24) & 0xFF) * fade);
			g.fill(x, top, x + W, top + H, (a << 24) | (READY & 0xFFFFFF));
			return;
		}
		int h = Math.round(H * Math.max(0f, Math.min(1f, progress)));
		if (h > 0) {
			g.fill(x, top + H - h, x + W, top + H, fill);
		}
	}
}
