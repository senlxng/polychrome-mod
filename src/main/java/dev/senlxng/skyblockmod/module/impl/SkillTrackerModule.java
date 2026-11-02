package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.hud.SkillHudElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.ActionBarParser;
import dev.senlxng.skyblockmod.skyblock.SkillTracker;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Spec 4.1: shows the skill you're training, its level, a progress bar, XP/hour and the
 * time to the next level.
 *
 * <p>XP comes from the action bar ("+12.5 Farming (1,234/2M)"), the level from the XP
 * needed (or the tab list "Skills" widget). XP/hour uses a rolling window of active time
 * and pauses when you stop gaining XP.
 */
public final class SkillTrackerModule extends Module implements TickListener, MessageListener {
	private static final int REFRESH_TICKS = 10;

	private final NumberSetting window = add(new NumberSetting(
			"window", "XP/hour window", "How much recent play the XP/hour is based on", 5, 1, 30, 1, " min"));
	private final NumberSetting idle = add(new NumberSetting(
			"idle", "Pause after", "Stop the clock when no XP comes in for this long", 60, 10, 600, 10, " s"));
	private final KeySetting resetKey = add(new KeySetting(
			"reset_key", "Reset key", "Key that resets XP/hour", KeySetting.NONE));
	private final NumberSetting hideAfter = add(new NumberSetting(
			"hide_after", "Hide when idle", "Hide the box after this long without XP (0 = never)", 0, 0, 30, 1, " min"));
	private final BooleanSetting showBar = add(new BooleanSetting(
			"show_bar", "Progress bar", "Show the bar to the next level", true));
	private final BooleanSetting milestone = add(new BooleanSetting(
			"milestone", "Time to next 10", "While XP comes in, also show the time to the next multiple of 10 (e.g. 37 -> 40)", true));
	private final BooleanSetting skyblockOnly = add(new BooleanSetting(
			"skyblock_only", "Only on SkyBlock", "Ignore action bars outside SkyBlock", true));
	private final NumberSetting opacity = add(new NumberSetting(
			"opacity", "Background", "Background opacity", 63, 0, 100, 1, "%"));
	private final ColorSetting accent = add(new ColorSetting(
			"accent", "Accent colour", "Colour of the bar and the left edge", Theme.ACCENT));

	private final SkillHudElement hud = addHud(new SkillHudElement("skill", "Skill Tracker", 1f, 0f));

	private final SkillTracker tracker = new SkillTracker();
	private final ActionBarParser.Result parsed = new ActionBarParser.Result();
	private boolean resetKeyWasDown;
	private int tickCounter;
	private String lastProfile = "";

	/** The skill states (session XP per skill), for the session summary. */
	public SkillTracker tracker() {
		return tracker;
	}

	public SkillTrackerModule() {
		super("skill_tracker", "Skill Tracker",
				"Skill level, progress bar, XP/hour and time to next level", Category.HUD);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		tracker.clear();
		tickCounter = REFRESH_TICKS;
	}

	@Override
	protected void onDisable() {
		tracker.clear();
		hud.clear();
	}

	/** Resets XP/hour (reset key, or the smoke test). */
	public void resetRates() {
		tracker.resetRates();
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (!actionBar || (skyblockOnly.get() && !SkyblockContext.onSkyblock())) {
			return;
		}
		if (ActionBarParser.parse(message.getString(), parsed)) {
			dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.SKILL_XP);
			tracker.setIdleMs(Math.round(idle.get() * 1000));
			tracker.onActionBar(parsed, now());
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean down = resetKey.isBound() && mc.gui.screen() == null
				&& InputConstants.isKeyDown(mc.getWindow(), resetKey.get());
		if (down && !resetKeyWasDown) {
			tracker.resetRates();
		}
		resetKeyWasDown = down;

		if (++tickCounter < REFRESH_TICKS) {
			return;
		}
		tickCounter = 0;

		// A different profile has different levels: start fresh
		String profile = SkyblockContext.profile();
		if (!profile.isEmpty() && !lastProfile.isEmpty() && !profile.equals(lastProfile)) {
			tracker.clear();
		}
		if (!profile.isEmpty()) {
			lastProfile = profile;
		}
		rebuild(mc);
	}

	private int lastKey;

	private void rebuild(Minecraft mc) {
		hud.backgroundAlpha = (int) Math.round(opacity.get() * 2.55);
		hud.accent = accent.get();
		hud.showBar = showBar.get();

		SkillTracker.State st = tracker.active();
		if (st == null) {
			hud.clear();
			hud.update(mc.font);
			return;
		}
		tracker.onTab(st.skill, SkyblockContext.skillLevel(st.skill),
				SkyblockContext.skillPercent(st.skill), SkyblockContext.skillMaxed(st.skill));

		long now = now();
		long idleMs = Math.round(idle.get() * 1000);
		long since = st.rate.sinceLastGain(now);
		boolean paused = st.rate.idle(now, idleMs);
		long hideMs = Math.round(hideAfter.get() * 60_000);
		hud.visible = (!skyblockOnly.get() || SkyblockContext.onSkyblock())
				&& !(hideMs > 0 && (since < 0 || since > hideMs));

		// Skip rebuilding the text when nothing that's shown has changed (most refreshes)
		double perHourNow = st.rate.perHour(Math.round(window.get() * 60_000));
		int key = java.util.Objects.hash(st.skill, st.level, (long) st.current, (long) st.needed, st.maxed,
				(long) st.rate.sessionXp(), paused, Double.isNaN(perHourNow), Math.round(perHourNow / 10), hud.visible,
				hud.showBar, hud.backgroundAlpha, hud.accent, milestone.get());
		if (key == lastKey && hud.hasText()) {
			return;
		}
		lastKey = key;
		hud.title = st.skill.displayName + (st.level >= 0 ? " " + st.level : "");
		double fraction = st.fraction();
		hud.fraction = (float) fraction;
		hud.right = st.maxed ? "MAX" : Double.isNaN(fraction) ? "" : TextUtil.formatNumber(fraction * 100) + "%";

		if (st.maxed) {
			hud.line2 = Double.isNaN(st.total) ? "Maxed" : "Total " + TextUtil.formatNumber(st.total) + " XP";
		} else if (st.current >= 0 && st.needed > 0) {
			hud.line2 = TextUtil.formatNumber(st.current) + " / " + TextUtil.formatCompact(st.needed) + " XP";
		} else {
			hud.line2 = "Level unknown: open the tab list once";
		}

		double perHour = st.rate.perHour(Math.round(window.get() * 60_000));
		hud.line4 = milestone.get() && !paused ? milestoneText(st, perHour) : "";
		String session = "+" + TextUtil.formatCompact(st.rate.sessionXp()) + " XP";
		if (paused) {
			hud.line3 = "Paused  ·  " + session;
		} else if (Double.isNaN(perHour)) {
			hud.line3 = "Measuring XP/h...  ·  " + session;
		} else {
			String eta = "";
			if (!st.maxed && st.current >= 0 && st.needed > 0 && perHour > 0) {
				double seconds = (st.needed - st.current) / perHour * 3600;
				eta = "  ·  " + TextUtil.formatDuration(seconds) + (st.level >= 0 ? " to " + (st.level + 1) : "");
			}
			hud.line3 = TextUtil.formatCompact(perHour) + " XP/h" + eta;
		}
		hud.update(mc.font);
	}

	/**
	 * "3h 05m to 50": time to the next multiple of 10 at the current XP/hour. Empty when the
	 * rate or level isn't known, or when the next level already is that milestone (the line
	 * above shows it).
	 */
	static String milestoneText(SkillTracker.State st, double perHour) {
		if (st.maxed || st.level < 0 || !(perHour > 0)) {
			return "";
		}
		int target = st.skill.nextMilestone(st.level);
		if (target <= st.level + 1) {
			return "";
		}
		double xp = st.skill.xpToReach(st.level, st.current, target);
		if (Double.isNaN(xp)) {
			return "";
		}
		return TextUtil.formatDuration(xp / perHour * 3600) + " to " + target;
	}
}
