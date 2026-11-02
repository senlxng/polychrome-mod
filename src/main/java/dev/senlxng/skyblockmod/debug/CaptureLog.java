package dev.senlxng.skyblockmod.debug;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the last game messages (not player chat) and the last action bar, for
 * {@code /polychrome capture}. Just keeps references: nothing is converted until a capture is
 * made. Game thread only.
 */
public final class CaptureLog {
	public static final int MAX_CHAT = 60;

	private static final Component[] CHAT = new Component[MAX_CHAT];
	private static int next;
	private static int count;
	private static Component actionBar;

	private CaptureLog() {
	}

	public static void record(Component message, boolean isActionBar) {
		if (isActionBar) {
			actionBar = message;
			return;
		}
		CHAT[next] = message;
		next = (next + 1) % MAX_CHAT;
		count = Math.min(count + 1, MAX_CHAT);
	}

	/** Oldest first. */
	public static List<Component> chat() {
		List<Component> out = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			out.add(CHAT[(next - count + i + MAX_CHAT) % MAX_CHAT]);
		}
		return out;
	}

	public static Component actionBar() {
		return actionBar;
	}
}
