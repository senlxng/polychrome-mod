package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.garden.GardenState;
import dev.senlxng.skyblockmod.garden.GardenTab;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

/**
 * Composter: time left, organic matter, fuel and stored compost (from the tab list's
 * Composter widget), counting the time down between tab updates, and a warning when it runs
 * dry. The last values are kept, so the box still shows them away from the Garden.
 */
public final class ComposterModule extends Module implements TickListener {
	private final BooleanSetting warn = add(new BooleanSetting(
			"warn", "Empty warning", "Warn when the composter stops (no organic matter or fuel)", true));
	private final NumberSetting lowFuel = add(new NumberSetting(
			"low", "Warn when low", "Also warn when organic matter or fuel drops below this many thousand", 0, 0, 100, 5, "k"));
	private final BooleanSetting everywhere = add(new BooleanSetting(
			"everywhere", "Show everywhere", "Keep the box on screen outside the Garden too", false));

	private final TextBoxElement hud = addHud(new TextBoxElement("composter", "Composter", 0f, 1f,
			"Composter · 3m 04s", "Organic 12.5k · Fuel 20k", "Stored 4"));
	private final String[] lines = new String[3];
	private boolean known;
	private double timeLeft = Double.NaN;
	private long timeAt;
	private double organic = Double.NaN;
	private double fuel = Double.NaN;
	private int stored = -1;
	private boolean inactive;
	private boolean warned;
	private int seenVersion = -1;
	private int ticks;

	public ComposterModule() {
		super("composter", "Composter", "Composter time left, matter and fuel, and an empty warning", Category.GARDEN);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		GardenState.tick();
		if (GardenState.inGarden() && GardenState.version() != seenVersion) {
			seenVersion = GardenState.version();
			read(GardenState.tab());
		}
		if (++ticks % 10 != 0) {
			return;
		}
		boolean show = known && SkyblockContext.onSkyblock() && (everywhere.get() || GardenState.inGarden());
		if (!show) {
			hud.clear();
			return;
		}
		double left = Double.isNaN(timeLeft) ? Double.NaN : Math.max(0, timeLeft - (System.currentTimeMillis() - timeAt) / 1000.0);
		lines[0] = "Composter · " + (inactive ? "stopped" : Double.isNaN(left) ? "?" : TextUtil.formatDuration(left));
		lines[1] = "Organic " + num(organic) + " · Fuel " + num(fuel);
		lines[2] = "Stored " + (stored < 0 ? "?" : stored);
		hud.accent = inactive ? 0xFFFF5050 : dev.senlxng.skyblockmod.ui.Theme.ACCENT;
		hud.setLines(lines, 3, mc.font);
	}

	private static String num(double v) {
		return Double.isNaN(v) ? "?" : TextUtil.formatCompact(v);
	}

	/** Takes new values from the tab widget (also used by the smoke test). */
	public void read(GardenTab.Data tab) {
		if (!tab.composterSeen) {
			return;
		}
		known = true;
		timeLeft = tab.composterTimeLeft;
		timeAt = System.currentTimeMillis();
		organic = tab.organicMatter;
		fuel = tab.fuel;
		stored = tab.storedCompost;
		inactive = tab.composterInactive;
		double low = lowFuel.get() * 1000;
		boolean empty = inactive || organic == 0 || fuel == 0
				|| (low > 0 && (organic < low || fuel < low));
		if (empty && !warned && warn.get()) {
			warned = true;
			String what = organic == 0 || (low > 0 && organic < low) ? "organic matter"
					: fuel == 0 || (low > 0 && fuel < low) ? "fuel" : "matter or fuel";
			Alerts.alert("Composter is " + (inactive ? "empty" : "low") + ": add " + what + "!", ChatFormatting.YELLOW, true, true);
		} else if (!empty) {
			warned = false;
		}
	}

	/** Box lines (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}
