package dev.senlxng.skyblockmod.module;

import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.hud.HudElement;
import dev.senlxng.skyblockmod.module.listener.ChatFilterListener;
import dev.senlxng.skyblockmod.module.listener.HudListener;
import dev.senlxng.skyblockmod.module.listener.LocationListener;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.skyblock.Island;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Holds every module and calls the enabled ones.
 *
 * <p>Fabric events can't be unregistered, so Polychrome registers ONE listener per event
 * and forwards it to plain arrays of enabled modules. The arrays are rebuilt only when a
 * module is toggled, so the per-frame cost is a simple loop with no allocations.
 */
public final class ModuleManager {
	private static final List<Module> MODULES = new ArrayList<>();
	private static final List<Module> MODULES_VIEW = Collections.unmodifiableList(MODULES);

	// Enabled listeners, rebuilt on toggle. Parallel arrays hold the module behind each listener.
	private static TickListener[] tickListeners = new TickListener[0];
	private static Module[] tickModules = new Module[0];
	private static HudListener[] hudListeners = new HudListener[0];
	private static Module[] hudModules = new Module[0];
	private static LocationListener[] locationListeners = new LocationListener[0];
	private static Module[] locationModules = new Module[0];
	private static MessageListener[] messageListeners = new MessageListener[0];
	private static Module[] messageModules = new Module[0];
	private static TooltipListener[] tooltipListeners = new TooltipListener[0];
	private static Module[] tooltipModules = new Module[0];
	private static WorldRenderListener[] worldListeners = new WorldRenderListener[0];
	private static Module[] worldModules = new Module[0];
	private static ChatFilterListener[] filterListeners = new ChatFilterListener[0];
	private static Module[] filterModules = new Module[0];
	private static ScreenListener[] screenListeners = new ScreenListener[0];
	private static Module[] screenModules = new Module[0];
	private static HudElement[] hudElements = new HudElement[0];
	/** Enabled modules that draw anything (listener or element); used to finish render timings. */
	private static Module[] renderModules = new Module[0];

	// Per-module timings in nanoseconds (smoothed). Only measured while profiling is on.
	private static double[] tickNanos = new double[0];
	private static double[] renderNanos = new double[0];
	private static long[] frameNanos = new long[0];
	private static boolean profiling;

	private static boolean started;
	private static boolean rebuildPending;
	private static boolean hudSuppressed;

	private ModuleManager() {
	}

	public static <M extends Module> M register(M module) {
		for (Module m : MODULES) {
			if (m.id.equals(module.id)) {
				throw new IllegalStateException("Duplicate module id: " + module.id);
			}
		}
		module.index = MODULES.size();
		MODULES.add(module);
		tickNanos = new double[MODULES.size()];
		renderNanos = new double[MODULES.size()];
		frameNanos = new long[MODULES.size()];
		return module;
	}

	public static List<Module> all() {
		return MODULES_VIEW;
	}

	public static Module byId(String id) {
		for (Module m : MODULES) {
			if (m.id.equals(id)) {
				return m;
			}
		}
		return null;
	}

	/** Runs onEnable for modules the config turned on. Call once after loading the config. */
	public static void start() {
		started = true;
		for (Module m : MODULES) {
			if (m.isEnabled()) {
				try {
					m.onEnable();
				} catch (Throwable t) {
					reportFailure(m, t);
				}
			}
		}
		rebuildActive();
	}

	static void rebuildActive() {
		if (!started) {
			return;
		}
		List<TickListener> ticks = new ArrayList<>();
		List<Module> tickOwners = new ArrayList<>();
		List<HudListener> huds = new ArrayList<>();
		List<Module> hudOwners = new ArrayList<>();
		List<LocationListener> locs = new ArrayList<>();
		List<Module> locOwners = new ArrayList<>();
		List<MessageListener> msgs = new ArrayList<>();
		List<Module> msgOwners = new ArrayList<>();
		List<TooltipListener> tips = new ArrayList<>();
		List<Module> tipOwners = new ArrayList<>();
		List<WorldRenderListener> worlds = new ArrayList<>();
		List<Module> worldOwners = new ArrayList<>();
		List<ChatFilterListener> filters = new ArrayList<>();
		List<Module> filterOwners = new ArrayList<>();
		List<ScreenListener> scrs = new ArrayList<>();
		List<Module> scrOwners = new ArrayList<>();
		List<HudElement> elements = new ArrayList<>();
		List<Module> renderers = new ArrayList<>();
		for (Module m : MODULES) {
			if (!m.isEnabled()) {
				continue;
			}
			if (m instanceof TickListener t) {
				ticks.add(t);
				tickOwners.add(m);
			}
			if (m instanceof HudListener h) {
				huds.add(h);
				hudOwners.add(m);
			}
			if (m instanceof LocationListener l) {
				locs.add(l);
				locOwners.add(m);
			}
			if (m instanceof MessageListener ml) {
				msgs.add(ml);
				msgOwners.add(m);
			}
			if (m instanceof TooltipListener tl) {
				tips.add(tl);
				tipOwners.add(m);
			}
			if (m instanceof WorldRenderListener wl) {
				worlds.add(wl);
				worldOwners.add(m);
			}
			if (m instanceof ChatFilterListener cf) {
				filters.add(cf);
				filterOwners.add(m);
			}
			if (m instanceof ScreenListener sl) {
				scrs.add(sl);
				scrOwners.add(m);
			}
			elements.addAll(m.huds());
			if (m instanceof HudListener || m instanceof TooltipListener || m instanceof WorldRenderListener
					|| !m.huds().isEmpty()) {
				renderers.add(m);
			}
		}
		tickListeners = ticks.toArray(new TickListener[0]);
		tickModules = tickOwners.toArray(new Module[0]);
		hudListeners = huds.toArray(new HudListener[0]);
		hudModules = hudOwners.toArray(new Module[0]);
		locationListeners = locs.toArray(new LocationListener[0]);
		locationModules = locOwners.toArray(new Module[0]);
		messageListeners = msgs.toArray(new MessageListener[0]);
		messageModules = msgOwners.toArray(new Module[0]);
		tooltipListeners = tips.toArray(new TooltipListener[0]);
		tooltipModules = tipOwners.toArray(new Module[0]);
		worldListeners = worlds.toArray(new WorldRenderListener[0]);
		worldModules = worldOwners.toArray(new Module[0]);
		filterListeners = filters.toArray(new ChatFilterListener[0]);
		filterModules = filterOwners.toArray(new Module[0]);
		screenListeners = scrs.toArray(new ScreenListener[0]);
		screenModules = scrOwners.toArray(new Module[0]);
		hudElements = elements.toArray(new HudElement[0]);
		renderModules = renderers.toArray(new Module[0]);
	}

	public static void tick(Minecraft mc) {
		TickListener[] listeners = tickListeners;
		Module[] owners = tickModules;
		for (int i = 0; i < listeners.length; i++) {
			long start = profiling ? System.nanoTime() : 0L;
			try {
				listeners[i].onTick(mc);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
			if (profiling) {
				int idx = owners[i].index;
				tickNanos[idx] = smooth(tickNanos[idx], System.nanoTime() - start);
			}
		}
		applyPendingDisables();
	}

	public static void renderHud(GuiGraphicsExtractor g, DeltaTracker delta) {
		HudListener[] listeners = hudListeners;
		Module[] owners = hudModules;
		for (int i = 0; i < listeners.length; i++) {
			long start = profiling ? System.nanoTime() : 0L;
			try {
				listeners[i].onHud(g, delta);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
			if (profiling) {
				frameNanos[owners[i].index] += System.nanoTime() - start;
			}
		}

		if (!hudSuppressed) {
			HudElement[] elements = hudElements;
			var font = Minecraft.getInstance().font;
			for (HudElement e : elements) {
				long start = profiling ? System.nanoTime() : 0L;
				try {
					if (e.hasContent()) {
						e.renderPlaced(g, font, false);
					}
				} catch (Throwable t) {
					reportFailure(e.owner(), t);
				}
				if (profiling) {
					frameNanos[e.owner().index] += System.nanoTime() - start;
				}
			}
		}

		if (profiling) {
			for (Module m : renderModules) {
				renderNanos[m.index] = smooth(renderNanos[m.index], frameNanos[m.index]);
				frameNanos[m.index] = 0;
			}
		}
		applyPendingDisables();
	}

	/** Called by {@code SkyblockContext} when the island changes. */
	public static void fireLocationChange(Island from, Island to) {
		LocationListener[] listeners = locationListeners;
		Module[] owners = locationModules;
		for (int i = 0; i < listeners.length; i++) {
			try {
				listeners[i].onLocationChange(from, to);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
		}
		applyPendingDisables();
	}

	/** Called for every chat line and action bar message. */
	public static void fireGameMessage(Component message, boolean actionBar) {
		dev.senlxng.skyblockmod.debug.CaptureLog.record(message, actionBar);
		MessageListener[] listeners = messageListeners;
		Module[] owners = messageModules;
		for (int i = 0; i < listeners.length; i++) {
			long start = profiling ? System.nanoTime() : 0L;
			try {
				listeners[i].onGameMessage(message, actionBar);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
			if (profiling) {
				// counted as tick time: messages arrive on the main thread between ticks
				int idx = owners[i].index;
				tickNanos[idx] = smooth(tickNanos[idx], System.nanoTime() - start);
			}
		}
		applyPendingDisables();
	}

	/** Called while an item tooltip is built (every frame while hovering). */
	public static void fireTooltip(ItemStack stack, List<Component> lines) {
		TooltipListener[] listeners = tooltipListeners;
		if (listeners.length == 0) {
			return;
		}
		Module[] owners = tooltipModules;
		for (int i = 0; i < listeners.length; i++) {
			long start = profiling ? System.nanoTime() : 0L;
			try {
				listeners[i].onTooltip(stack, lines);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
			if (profiling) {
				frameNanos[owners[i].index] += System.nanoTime() - start;
			}
		}
		applyPendingDisables();
	}

	/** Called once per frame while the world is drawn. */
	public static void fireWorldRender(LevelRenderContext context) {
		WorldRenderListener[] listeners = worldListeners;
		Module[] owners = worldModules;
		for (int i = 0; i < listeners.length; i++) {
			long start = profiling ? System.nanoTime() : 0L;
			try {
				listeners[i].onWorldRender(context);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
			if (profiling) {
				frameNanos[owners[i].index] += System.nanoTime() - start;
			}
		}
		applyPendingDisables();
	}

	/**
	 * Fabric's "allow game message" step: every reader sees the message first, then chat
	 * filters may hide it. Returns false to hide.
	 */
	public static boolean allowGameMessage(Component message, boolean actionBar) {
		fireGameMessage(message, actionBar);
		ChatFilterListener[] listeners = filterListeners;
		Module[] owners = filterModules;
		boolean hide = false;
		for (int i = 0; i < listeners.length && !hide; i++) {
			try {
				hide = listeners[i].hideMessage(message, actionBar);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
		}
		applyPendingDisables();
		return !hide;
	}

	/** Fabric's "modify game message" step (e.g. timestamps). Runs after {@link #allowGameMessage}. */
	public static Component formatGameMessage(Component message, boolean actionBar) {
		ChatFilterListener[] listeners = filterListeners;
		Module[] owners = filterModules;
		Component out = message;
		for (int i = 0; i < listeners.length; i++) {
			try {
				out = listeners[i].formatMessage(out, actionBar);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
		}
		return out == null ? message : out;
	}

	/** Called after a screen is opened or resized. */
	public static void fireScreenInit(Minecraft mc, Screen screen, int width, int height) {
		ScreenListener[] listeners = screenListeners;
		Module[] owners = screenModules;
		for (int i = 0; i < listeners.length; i++) {
			try {
				listeners[i].onScreenInit(mc, screen, width, height);
			} catch (Throwable t) {
				reportFailure(owners[i], t);
			}
		}
		applyPendingDisables();
	}

	// ---- HUD elements (used by HUD edit mode) ----

	/** HUD elements of enabled modules. Do not modify the array. */
	public static HudElement[] activeHudElements() {
		return hudElements;
	}

	/** Edit mode draws the elements itself, so it hides the normal HUD copy while open. */
	public static void setHudSuppressed(boolean suppressed) {
		hudSuppressed = suppressed;
	}

	// ---- Profiling (used by the Debug Overlay) ----

	public static void setProfiling(boolean on) {
		profiling = on;
		if (!on) {
			Arrays.fill(tickNanos, 0);
			Arrays.fill(renderNanos, 0);
			Arrays.fill(frameNanos, 0);
		}
	}

	public static double tickNanos(Module m) {
		return tickNanos[m.index];
	}

	public static double renderNanos(Module m) {
		return renderNanos[m.index];
	}

	private static double smooth(double old, long sample) {
		return old == 0 ? sample : old * 0.9 + sample * 0.1;
	}

	// ---- Failure handling: a broken module is turned off instead of crashing the game ----

	private static final List<Module> PENDING_DISABLE = new ArrayList<>();

	static void reportFailure(Module m, Throwable t) {
		Polychrome.LOGGER.error("Module '{}' failed and was turned off", m.id, t);
		if (!PENDING_DISABLE.contains(m)) {
			PENDING_DISABLE.add(m);
		}
		rebuildPending = true;
	}

	private static void applyPendingDisables() {
		if (!rebuildPending) {
			return;
		}
		rebuildPending = false;
		for (int i = 0; i < PENDING_DISABLE.size(); i++) {
			Module m = PENDING_DISABLE.get(i);
			if (m.isEnabled()) {
				m.setEnabledSilently(false);
				try {
					m.onDisable();
				} catch (Throwable ignored) {
					// already logged once
				}
				tellPlayer(m);
			}
		}
		PENDING_DISABLE.clear();
		rebuildActive();
	}

	/** Names of modules turned off after an error this session (shown by /polychrome status). */
	private static final java.util.Set<String> FAILED = new java.util.LinkedHashSet<>();

	/** Smoke test: treat a module as if it had thrown (it gets turned off next tick). */
	public static void failForTest(Module m) {
		reportFailure(m, new RuntimeException("smoke test: pretend failure"));
	}

		public static java.util.Set<String> failedModules() {
		return java.util.Collections.unmodifiableSet(FAILED);
	}

	/** Once per module and session: say in chat that it was turned off, so it isn't a mystery. */
	private static void tellPlayer(Module m) {
		if (!FAILED.add(m.name)) {
			return;
		}
		var player = Minecraft.getInstance().player;
		if (player != null) {
			player.sendSystemMessage(net.minecraft.network.chat.Component.literal("[Polychrome] ")
					.withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)
					.append(net.minecraft.network.chat.Component.literal(m.name + " hit an error and was turned off."
							+ " You can turn it back on in the menu; if it happens again, please send"
							+ " logs/latest.log and a /polychrome capture.").withStyle(net.minecraft.ChatFormatting.GRAY)));
		}
	}
}
