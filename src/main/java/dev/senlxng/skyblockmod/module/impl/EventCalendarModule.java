package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.events.Election;
import dev.senlxng.skyblockmod.events.ElectionService;
import dev.senlxng.skyblockmod.events.SkyblockCalendar;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Event calendar: a box with the next SkyBlock events (Dark Auction, Jacob's contest, Spooky
 * Festival, Traveling Zoo, ...) counting down, and the current mayor and minister (Hypixel's
 * public election data). By default it appears when something starts within a few minutes.
 * /polychrome events lists more; /polychrome mayor shows every perk.
 */
public final class EventCalendarModule extends Module implements TickListener {
	private final BooleanSetting always = add(new BooleanSetting(
			"always", "Always show", "Keep the box on screen, not only when an event is about to start", false));
	private final NumberSetting soon = add(new NumberSetting(
			"soon", "Show before", "Show the box (and remind you) this many minutes before an event", 5, 1, 30, 1, " min"));
	private final BooleanSetting remind = add(new BooleanSetting(
			"remind", "Chat reminder", "Also say in chat when an event is about to start", false));

	private final TextBoxElement hud = addHud(new TextBoxElement("calendar", "Event Calendar", 0.62f, 0.25f,
			"Late Summer 24th", "Dark Auction in 12m", "Jacob's Contest in 32m", "Spooky Festival in 3h 10m", "Mayor Marina · Minister Finnegan"));
	private final String[] lines = new String[7];
	private final Set<String> reminded = new HashSet<>();
	private int ticks;

	public EventCalendarModule() {
		super("calendar", "Event Calendar", "Next SkyBlock events with countdowns, and the mayor's perks", Category.EVENTS);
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
		if (++ticks % 20 != 0) {
			return;
		}
		long now = System.currentTimeMillis();
		if (SkyblockContext.onSkyblock() || testMode) {
			ElectionService.tick(now);
		} else {
			hud.clear();
			return;
		}
		long soonMs = Math.round(soon.get() * 60_000);
		List<SkyblockCalendar.Upcoming> next = SkyblockCalendar.upcoming(now, 4);
		boolean anySoon = false;
		for (SkyblockCalendar.Upcoming u : next) {
			if (u.startsIn() > 0 && u.startsIn() <= soonMs) {
				anySoon = true;
				String key = u.name() + "@" + (now + u.startsIn()) / 60_000;
				if (remind.get() && reminded.add(key)) {
					Alerts.chat(u.name() + " starts in " + TextUtil.formatDuration(u.startsIn() / 1000.0), ChatFormatting.AQUA);
				}
			}
		}
		if (reminded.size() > 50) {
			reminded.clear();
		}
		if (!always.get() && !anySoon && !testMode) {
			hud.clear();
			return;
		}
		int n = 0;
		lines[n++] = SkyblockCalendar.at(now).toString();
		for (SkyblockCalendar.Upcoming u : next) {
			lines[n++] = line(u);
		}
		Election e = ElectionService.current();
		if (e != null) {
			lines[n++] = "Mayor " + e.mayor + (e.minister == null ? "" : " · Minister " + e.minister);
		}
		hud.setLines(lines, n, mc.font);
	}

	private static String line(SkyblockCalendar.Upcoming u) {
		return u.running() ? u.name() + ": now (" + TextUtil.formatDuration(u.endsIn() / 1000.0) + " left)"
				: u.name() + " in " + TextUtil.formatDuration(u.startsIn() / 1000.0);
	}

	/** Chat lines for /polychrome events. */
	public static List<String> report() {
		long now = System.currentTimeMillis();
		List<String> out = new ArrayList<>();
		out.add("It's " + SkyblockCalendar.at(now) + ". Next events:");
		for (SkyblockCalendar.Upcoming u : SkyblockCalendar.upcoming(now, 10)) {
			out.add("  " + line(u));
		}
		return out;
	}

	/** Chat lines for /polychrome mayor. */
	public static List<String> mayorReport() {
		List<String> out = new ArrayList<>();
		Election e = ElectionService.current();
		if (e == null) {
			ElectionService.tick(System.currentTimeMillis());
			out.add("Mayor data isn't loaded yet; try again in a few seconds.");
			return out;
		}
		out.add("Mayor " + e.mayor + ":");
		for (Election.Perk p : e.perks) {
			out.add("  " + p.name() + ": " + p.description());
		}
		if (e.minister != null) {
			out.add("Minister " + e.minister + (e.ministerPerk == null ? "" : ": " + e.ministerPerk.name() + " - "
					+ e.ministerPerk.description()));
		}
		return out;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			hud.clear();
		}
	}

	public TextBoxElement hudForTest() {
		return hud;
	}
}
