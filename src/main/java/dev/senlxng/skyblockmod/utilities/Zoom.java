package dev.senlxng.skyblockmod.utilities;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Zoom state shared by the Zoom module and two small mixins (camera FOV, mouse). The module
 * sets the settings; the mixins ask {@link #fov} and {@link #mouseScale} every frame.
 *
 * <p>Zoom only works with no screen open, so the key can't trigger while typing in chat.
 */
public final class Zoom {
	public static final double MIN_ZOOM = 1.5;
	public static final double MAX_ZOOM = 50;

	// ---- Settings (set by the module) ----
	public static volatile boolean enabled;
	public static int key = -1;
	public static double defaultZoom = 4;
	public static boolean smooth = true;
	public static boolean scrollToChange = true;
	public static boolean lowerSensitivity = true;

	// ---- State (render thread) ----
	/** Zoom the player wants while the key is held (scroll changes it; reset on each press). */
	private static double target = 4;
	/** Zoom shown right now; eases toward target (or 1 when released). */
	private static double current = 1;
	private static boolean wasHeld;
	private static long lastNanos;
	private static boolean testHeld;

	private Zoom() {
	}

	/** True while the zoom key is held, the module is on and no screen is open. */
	public static boolean held() {
		if (!enabled) {
			return false;
		}
		if (testHeld) {
			return true;
		}
		Minecraft mc = Minecraft.getInstance();
		return key >= 0 && mc.gui.screen() == null && InputConstants.isKeyDown(mc.getWindow(), key);
	}

	/** Called from the camera's FOV calculation every frame: the zoomed FOV. */
	public static float fov(float fov) {
		boolean held = held();
		if (held && !wasHeld) {
			target = defaultZoom; // each press starts at the default zoom
		}
		wasHeld = held;
		long now = System.nanoTime();
		double dt = lastNanos == 0 ? 0 : Math.min(0.1, (now - lastNanos) / 1e9);
		lastNanos = now;
		current = step(current, held ? target : 1, dt, smooth);
		return current <= 1.0001 ? fov : (float) (fov / current);
	}

	/**
	 * One frame of easing from {@code from} toward {@code to}. Smooth: closes ~99% of the gap
	 * in a quarter second, independent of frame rate. Not smooth: jumps.
	 */
	static double step(double from, double to, double dt, boolean smooth) {
		if (!smooth) {
			return to;
		}
		double k = 1 - Math.exp(-dt * 18);
		double v = from + (to - from) * k;
		return Math.abs(v - to) < 0.001 ? to : v;
	}

	/** Mouse wheel while zoomed: change the zoom instead of the hotbar slot. True = we used it. */
	public static boolean scroll(double amount) {
		if (!scrollToChange || amount == 0 || !held()) {
			return false;
		}
		target = clampZoom(target * (amount > 0 ? 1.25 : 0.8));
		return true;
	}

	static double clampZoom(double z) {
		return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, z));
	}

	/** Multiplier for mouse turning: slower while zoomed in, so aiming stays steady. */
	public static double mouseScale() {
		return lowerSensitivity && current > 1.0001 ? 1 / current : 1;
	}

	/** The zoom shown right now (1 = none). */
	public static double current() {
		return current;
	}

	/** Smoke test: pretend the key is held (no real key presses possible there). */
	public static void holdForTest(boolean held) {
		testHeld = held;
	}

	public static void reset() {
		current = 1;
		wasHeld = false;
		testHeld = false;
		lastNanos = 0;
	}
}
