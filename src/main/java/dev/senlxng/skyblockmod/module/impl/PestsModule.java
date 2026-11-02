package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.garden.GardenPlots;
import dev.senlxng.skyblockmod.garden.GardenState;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.LocationListener;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Garden pests: an alert when they spawn, a box with pests per plot, and a beam over every
 * infested plot (through the shared Waypoints system, source "pest").
 *
 * <p>Counts come from the spawn messages, the tab list's Pests widget (which plots have
 * pests) and the scoreboard ("Plot - 5 ൠ x2" is exact for the plot you stand in).
 */
public final class PestsModule extends Module implements TickListener, MessageListener, LocationListener {
	private static final int MAX_LINES = 8;

	private final BooleanSetting alert = add(new BooleanSetting(
			"alert", "Spawn alert", "Title and a ping when pests spawn", true));
	private final BooleanSetting box = add(new BooleanSetting(
			"box", "Pests box", "Show pests per plot on screen", true));
	private final BooleanSetting beams = add(new BooleanSetting(
			"beams", "Plot beams", "A beam over the middle of every plot with pests", true));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Beam colour", "Colour of the pest beams", 0xFFFF5050));

	private final TextBoxElement hud = addHud(new TextBoxElement("pests", "Pests", 0.66f, 0.26f,
			"Pests: 3", "Plot 5: 2", "Plot 12: 1"));
	private final String[] lines = new String[MAX_LINES];
	private int seenVersion = -1;
	private int seenSettings;
	private int ticks;

	public PestsModule() {
		super("pests", "Pests", "Pest alert, pests per plot and beams over infested plots", Category.GARDEN);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		WaypointService.removeSource("pest");
	}

	@Override
	public void onLocationChange(Island from, Island to) {
		GardenState.clearPests();
		WaypointService.removeSource("pest");
		hud.clear();
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || !GardenState.inGarden()) {
			return;
		}
		String line = TextUtil.clean(message.getString());
		int plot = GardenState.onChat(message, line, System.nanoTime() / 1_000_000);
		if (plot > 0 && alert.get()) {
			Alerts.alert("ൠ Pest in Plot " + plot + "!", ChatFormatting.RED, true, true);
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		GardenState.tick();
		if (++ticks % 10 != 0) {
			return;
		}
		if (!GardenState.inGarden()) {
			if (hud.hasContent()) {
				hud.clear();
			}
			seenVersion = -1;
			return;
		}
		int v = GardenState.version();
		int settings = (box.get() ? 1 : 0) | (beams.get() ? 2 : 0) | color.get() << 2;
		if (v == seenVersion && settings == seenSettings) {
			return;
		}
		seenVersion = v;
		seenSettings = settings;
		rebuild(mc);
	}

	private void rebuild(Minecraft mc) {
		WaypointService.removeSource("pest");
		int total = GardenState.pestsTotal();
		int n = 0;
		lines[n++] = "Pests: " + total;
		for (int p = 1; p < 25; p++) {
			int c = GardenState.pests(p);
			if (c <= 0) {
				continue;
			}
			if (n < MAX_LINES) {
				lines[n++] = "Plot " + p + ": " + c;
			}
			int[] centre = GardenPlots.center(p);
			if (beams.get() && centre != null) {
				WaypointService.add(new Waypoint("Plot " + p + " ൠ" + c, "pest", centre[0], 72, centre[1], color.get(), 0));
			}
		}
		if (box.get() && total > 0) {
			hud.setLines(lines, n, mc.font);
		} else {
			hud.clear();
		}
	}

	/** Box lines (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}
