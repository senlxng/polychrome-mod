package dev.senlxng.skyblockmod.ui;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Cuts a tooltip that is taller than the screen down to a window of lines, keeping the item's
 * name on top, with "▲ N more" / "▼ N more" lines where some are hidden. The wheel moves the
 * window ({@link #scroll}). The position is kept while the same item stays hovered (same
 * name and number of lines), so Hypixel re-sending a menu item doesn't jump back to the top.
 */
public final class TooltipWindow {
	/** A tooltip line is 10 px; the name line and the box border take a little more. */
	private static final int LINE = 10;
	private static final int EXTRA = 14;
	private static final int STEP = 3;

	private static int offset;
	private static int keyHash;
	private static int keySize = -1;
	private static int maxOffset;
	/** When a cut tooltip was last built: the wheel only scrolls it while it's on screen. */
	private static long cutAt;

	private TooltipWindow() {
	}

	/** How many lines fit in a screen {@code guiHeight} pixels tall. */
	public static int fits(int guiHeight) {
		return Math.max(6, (guiHeight - EXTRA) / LINE);
	}

	/** Cuts {@code lines} in place if they don't fit. */
	public static void apply(List<Component> lines, int guiHeight, long now) {
		int fit = fits(guiHeight);
		int n = lines.size();
		if (n == 0) {
			return;
		}
		int hash = lines.get(0).getString().hashCode();
		// Same item, more lines (Shift added its lines at the bottom): show the bottom at once
		boolean grew = hash == keyHash && keySize > 0 && n > keySize;
		if (n <= fit) {
			keyHash = hash; // remembered, so pressing Shift on it can jump to the new lines
			keySize = n;
			return;
		}
		if (hash != keyHash || n != keySize) {
			keyHash = hash;
			keySize = n;
			offset = 0;
		}
		int body = n - 1;              // everything under the name
		int window = fit - 3;          // name + "▲" + "▼" lines take three
		maxOffset = Math.max(0, body - window);
		if (grew) {
			offset = maxOffset;
		}
		offset = Math.max(0, Math.min(offset, maxOffset));
		Component name = lines.get(0);
		List<Component> keep = new java.util.ArrayList<>(lines.subList(1 + offset, 1 + offset + window));
		int above = offset;
		int below = body - offset - window;
		lines.clear();
		lines.add(name);
		lines.add(Component.literal(above > 0 ? "▲ " + above + " more" : "").withStyle(ChatFormatting.DARK_GRAY));
		lines.addAll(keep);
		lines.add(Component.literal(below > 0 ? "▼ " + below + " more  (scroll)" : "  (end)").withStyle(ChatFormatting.DARK_GRAY));
		cutAt = now;
	}

	/** Mouse wheel: moves the window if a cut tooltip is showing. True = the scroll was used. */
	public static boolean scroll(double amount, long now) {
		if (now - cutAt > 150 || maxOffset == 0) {
			return false;
		}
		offset = Math.max(0, Math.min(maxOffset, offset - (int) Math.signum(amount) * STEP));
		return true;
	}

	/** True while a cut tooltip is on screen (the item list then lets Shift+wheel scroll it). */
	public static boolean active(long now) {
		return now - cutAt <= 150 && maxOffset > 0;
	}

	public static void reset() {
		offset = 0;
		keySize = -1;
		maxOffset = 0;
		cutAt = 0;
	}

	/** Lines skipped at the top right now (smoke test). */
	public static int offset() {
		return offset;
	}
}
