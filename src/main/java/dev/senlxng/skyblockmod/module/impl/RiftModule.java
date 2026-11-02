package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.alchemy.EffectText;
import dev.senlxng.skyblockmod.events.EventText;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.skyblock.XpRate;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

/**
 * Rift box: time left in the Rift (sidebar), counted down between sidebar updates, a warning
 * when it gets low, and motes per hour (motes going up on the sidebar; paused when idle).
 */
public final class RiftModule extends Module implements TickListener {
	private final NumberSetting warnAt = add(new NumberSetting(
			"warn", "Warn at", "Warn when this little Rift time is left", 2, 0, 10, 0.5, " min"));

	private final TextBoxElement hud = addHud(new TextBoxElement("rift", "Rift", 0f, 0.25f,
			"Rift · 12m 34s left", "Motes 45.2k/h · +3,210"));
	private final String[] lines = new String[2];
	private final XpRate motes = new XpRate();
	private double lastMotes = Double.NaN;
	private double left = Double.NaN;
	private long leftAt;
	private boolean warned;
	private int seenSidebar = -1;
	private int ticks;

	public RiftModule() {
		super("rift", "Rift Timer", "Rift time left with a warning, and motes per hour", Category.EVENTS);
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
		if (++ticks % 10 != 0) {
			return;
		}
		if (SkyblockContext.island() != Island.RIFT && !testMode) {
			hud.clear();
			lastMotes = Double.NaN;
			left = Double.NaN;
			warned = false;
			return;
		}
		long now = System.currentTimeMillis();
		if (SkyblockContext.sidebarVersion() != seenSidebar) {
			seenSidebar = SkyblockContext.sidebarVersion();
			for (int i = 0; i < SkyblockContext.sidebarCount(); i++) {
				double sec = EventText.riftLeft(TextUtil.clean(SkyblockContext.sidebarLine(i)));
				if (!Double.isNaN(sec)) {
					left = sec;
					leftAt = now;
					break;
				}
			}
			double m = SkyblockContext.motes();
			long t = System.nanoTime() / 1_000_000;
			if (!Double.isNaN(lastMotes) && m > lastMotes) {
				motes.add(t, m - lastMotes, 60_000);
			}
			lastMotes = m;
		}
		double remaining = Double.isNaN(left) ? Double.NaN : Math.max(0, left - (now - leftAt) / 1000.0);
		boolean low = !Double.isNaN(remaining) && remaining <= warnAt.get() * 60;
		if (low && !warned && warnAt.get() > 0) {
			warned = true;
			Alerts.alert("Rift time low: " + EffectText.format(remaining) + " left!", ChatFormatting.LIGHT_PURPLE, true, true);
		} else if (!low) {
			warned = false;
		}
		double ph = motes.perHour(10 * 60_000);
		lines[0] = "Rift · " + (Double.isNaN(remaining) ? "time ?" : EffectText.format(remaining) + " left");
		lines[1] = "Motes " + (Double.isNaN(ph) ? "..." : TextUtil.formatCompact(ph) + "/h") + " · +"
				+ TextUtil.formatCompact(motes.sessionXp());
		hud.accent = low ? 0xFFFF5050 : Theme.ACCENT;
		hud.setLines(lines, 2, mc.font);
	}

	/** A sidebar reading (smoke test): time left and motes. */
	public void feedForTest(double secondsLeft, double motesNow, long tMs) {
		left = secondsLeft;
		leftAt = System.currentTimeMillis();
		if (!Double.isNaN(lastMotes) && motesNow > lastMotes) {
			motes.add(tMs, motesNow - lastMotes, 60_000);
		}
		lastMotes = motesNow;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			motes.reset();
			lastMotes = Double.NaN;
			left = Double.NaN;
			hud.clear();
		}
	}

	public TextBoxElement hudForTest() {
		return hud;
	}
}
