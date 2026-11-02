package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.util.List;

/**
 * Two movable boxes for checking that things work:
 * <ul>
 *   <li><b>Timings</b>: FPS and how long each enabled module takes per tick and per frame.</li>
 *   <li><b>SkyBlock data</b>: what Polychrome reads from the scoreboard and tab list.</li>
 * </ul>
 * Text is rebuilt twice a second, not every frame.
 */
public final class DebugOverlayModule extends Module implements TickListener {
	private static final int REFRESH_TICKS = 10;
	private static final int MAX_LINES = 32;

	private final BooleanSetting showTimings = add(new BooleanSetting(
			"show_timings", "Module timings", "Show tick and render time per module", true));
	private final BooleanSetting showContext = add(new BooleanSetting(
			"show_context", "SkyBlock data", "Island, purse and more, as Polychrome reads them", true));
	private final NumberSetting opacity = add(new NumberSetting(
			"opacity", "Background", "Background opacity", 63, 0, 100, 1, "%"));
	private final ColorSetting accent = add(new ColorSetting(
			"accent", "Accent colour", "Colour of the bar on the left", Theme.ACCENT));
	private final KeySetting resetKey = add(new KeySetting(
			"reset_key", "Reset timings", "Key that clears the measured timings", KeySetting.NONE));

	private final TextBoxElement timings = addHud(new TextBoxElement("timings", "Timings", 1f, 0f,
			"Polychrome  60 FPS", "Debug Overlay  tick 1.2µs  render 3.4µs"));
	private final TextBoxElement context = addHud(new TextBoxElement("skyblock", "SkyBlock data", 0f, 0f,
			"SkyBlock data", "Island: Hub (Village)", "Purse: 1,234,567  Bits: 1,234"));

	private boolean resetKeyWasDown;
	private final String[] buf = new String[MAX_LINES];
	private int tickCounter;

	public DebugOverlayModule() {
		super("debug_overlay", "Debug Overlay",
				"FPS, module timings and the SkyBlock data Polychrome reads", Category.GENERAL);
	}

	@Override
	protected void onEnable() {
		ModuleManager.setProfiling(true);
		tickCounter = REFRESH_TICKS; // fill on the next tick
	}

	@Override
	protected void onDisable() {
		ModuleManager.setProfiling(false);
		timings.clear();
		context.clear();
		java.util.Arrays.fill(buf, null);
	}

	@Override
	public void onTick(Minecraft mc) {
		// Key works only in-world (no screen open), and fires once per press
		boolean down = resetKey.isBound() && mc.gui.screen() == null
				&& InputConstants.isKeyDown(mc.getWindow(), resetKey.get());
		if (down && !resetKeyWasDown) {
			ModuleManager.setProfiling(false);
			ModuleManager.setProfiling(true);
		}
		resetKeyWasDown = down;

		if (++tickCounter < REFRESH_TICKS) {
			return;
		}
		tickCounter = 0;
		int alpha = (int) Math.round(opacity.get() * 2.55);
		timings.backgroundAlpha = alpha;
		context.backgroundAlpha = alpha;
		timings.accent = accent.get();
		context.accent = accent.get();

		Font font = mc.font;
		buildTimings(mc, font);
		if (showContext.get()) {
			buildContext(font);
		} else {
			context.clear();
		}
	}

	private void buildTimings(Minecraft mc, Font font) {
		int n = 0;
		buf[n++] = "Polychrome  " + mc.getFps() + " FPS";
		if (showTimings.get()) {
			List<Module> all = ModuleManager.all();
			for (int i = 0; i < all.size() && n < MAX_LINES; i++) {
				Module m = all.get(i);
				if (!m.isEnabled()) {
					continue;
				}
				buf[n++] = m.name + "  tick " + micros(ModuleManager.tickNanos(m))
						+ "  render " + micros(ModuleManager.renderNanos(m));
			}
		}
		timings.setLines(buf, n, font);
	}

	private void buildContext(Font font) {
		int n = 0;
		buf[n++] = "SkyBlock data";
		if (!SkyblockContext.onSkyblock()) {
			buf[n++] = SkyblockContext.onHypixel() ? "On Hypixel, not in SkyBlock" : "Not on SkyBlock";
		} else {
			Island island = SkyblockContext.island();
			String islandText = island == Island.UNKNOWN && !SkyblockContext.islandName().isEmpty()
					? "? (" + SkyblockContext.islandName() + ")" : island.displayName;
			String zone = SkyblockContext.zone();
			buf[n++] = "Island: " + islandText + (zone.isEmpty() ? "" : " (" + zone + ")");
			String profile = SkyblockContext.profile();
			String server = SkyblockContext.server();
			buf[n++] = "Profile: " + (profile.isEmpty() ? "?" : profile)
					+ (SkyblockContext.coop() ? " (co-op)" : "")
					+ "  Server: " + (server.isEmpty() ? "?" : server);
			double purse = SkyblockContext.purse();
			double bits = SkyblockContext.bits();
			double motes = SkyblockContext.motes();
			if (!Double.isNaN(motes)) {
				buf[n++] = "Motes: " + TextUtil.formatNumber(motes);
			} else {
				buf[n++] = "Purse: " + TextUtil.formatNumber(purse) + "  Bits: " + TextUtil.formatNumber(bits);
			}
			if (SkyblockContext.sbLevel() >= 0) {
				buf[n++] = "SkyBlock level: " + SkyblockContext.sbLevel();
			}
			if (!SkyblockContext.date().isEmpty()) {
				buf[n++] = SkyblockContext.date() + "  " + SkyblockContext.time();
			}
			if (!SkyblockContext.objective().isEmpty()) {
				buf[n++] = "Objective: " + SkyblockContext.objective();
			}
		}
		if (PriceService.running()) {
			buf[n++] = "Prices: " + PriceService.describe();
		}
		if (SkyblockContext.failures() > 0) {
			buf[n++] = "Read errors: " + SkyblockContext.failures() + " (see log)";
		}
		context.setLines(buf, n, font);
	}

	private static String micros(double nanos) {
		// one decimal, e.g. "12.3µs"
		long tenths = Math.round(nanos / 100.0);
		return (tenths / 10) + "." + (tenths % 10) + "µs";
	}
}
