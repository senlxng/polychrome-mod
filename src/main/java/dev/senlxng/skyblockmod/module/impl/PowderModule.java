package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.mining.MiningTab;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.skyblock.XpRate;
import net.minecraft.client.Minecraft;

/**
 * Powder per hour (Mithril, Gemstone, Glacite) from the tab list's Powders widget: the
 * amounts going up are counted, spending powder is ignored, and the clock pauses when none
 * comes in.
 */
public final class PowderModule extends Module implements TickListener {
	private final NumberSetting idle = add(new NumberSetting(
			"idle", "Pause after", "Stop the clock when no powder comes in for this long", 60, 10, 600, 10, " s"));
	private final KeySetting resetKey = add(new KeySetting(
			"reset_key", "Reset key", "Key that starts a new powder session", KeySetting.NONE));

	private final TextBoxElement hud = addHud(new TextBoxElement("powder", "Powder", 0f, 0.86f,
			"Powder per hour", "Mithril 45.2k/h · +12.3k", "Gemstone 120k/h · +40.1k"));
	private final XpRate[] rates = {new XpRate(), new XpRate(), new XpRate()};
	private final double[] last = {Double.NaN, Double.NaN, Double.NaN};
	private final String[] lines = new String[4];
	private int seenVersion = -1;
	private int ticks;
	private boolean keyWasDown;

	public PowderModule() {
		super("powder", "Powder Tracker", "Mithril, Gemstone and Glacite powder per hour", Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
	}

	public void reset() {
		for (XpRate r : rates) {
			r.reset();
		}
		java.util.Arrays.fill(last, Double.NaN);
	}

	@Override
	public void onTick(Minecraft mc) {
		MiningState.tick();
		boolean down = resetKey.isBound() && mc.gui.screen() == null && InputConstants.isKeyDown(mc.getWindow(), resetKey.get());
		if (down && !keyWasDown) {
			reset();
		}
		keyWasDown = down;
		long now = System.nanoTime() / 1_000_000;
		long idleMs = Math.round(idle.get() * 1000);
		if (MiningState.version() != seenVersion) {
			seenVersion = MiningState.version();
			MiningTab tab = MiningState.tab();
			for (int p = 0; p < 3; p++) {
				double v = tab.powder[p];
				if (!Double.isNaN(v) && !Double.isNaN(last[p]) && v > last[p] && v - last[p] < 100_000) {
					rates[p].add(now, v - last[p], idleMs);
				}
				if (!Double.isNaN(v)) {
					last[p] = v;
				}
			}
		}
		if (++ticks % 10 != 0) {
			return;
		}
		if (!MiningState.onMiningIsland()) {
			hud.clear();
			return;
		}
		int n = 0;
		lines[n++] = "Powder per hour";
		for (int p = 0; p < 3; p++) {
			if (rates[p].sessionXp() <= 0) {
				continue;
			}
			double ph = rates[p].perHour(10 * 60_000L);
			boolean paused = rates[p].idle(now, idleMs);
			lines[n++] = MiningTab.POWDERS[p] + " " + (paused ? "paused" : Double.isNaN(ph) ? "..." : TextUtil.formatCompact(ph) + "/h")
					+ " · +" + TextUtil.formatCompact(rates[p].sessionXp());
		}
		if (n == 1) {
			hud.clear();
		} else {
			hud.setLines(lines, n, mc.font);
		}
	}

	/** Box (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}
