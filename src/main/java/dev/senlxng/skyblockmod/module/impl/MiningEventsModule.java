package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.CommissionPlaces;
import dev.senlxng.skyblockmod.mining.MiningEvent;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

/**
 * Mining events (2x Powder, Gone with the Wind, Goblin Raid, Better Together, Raffle,
 * Mithril Gourmand): which one is on in your lobby and how long it has left, read from the
 * scoreboard / tab list. A key sends "2x Powder ends in 12m (mini45CD)" to party chat, only
 * when you press it.
 */
public final class MiningEventsModule extends Module implements TickListener {
	private final BooleanSetting alert = add(new BooleanSetting(
			"alert", "Start alert", "A small note when an event starts, once per lobby, and only if you're not already in its area", true));
	private final BooleanSetting marker = add(new BooleanSetting(
			"marker", "Area name marker", "The event's area name floats where it is (text only, no beam) while you're elsewhere", true));
	private final KeySetting shareKey = add(new KeySetting(
			"share_key", "Tell party key", "Sends the event and its time left to party chat", KeySetting.NONE));

	private final TextBoxElement hud = addHud(new TextBoxElement("mining_event", "Mining Event", 0.5f, 0.1f,
			"2x Powder · 12m 03s left"));
	private final String[] lines = new String[1];
	private final String[] buf = new String[120];
	private String event;
	private String area;
	private String alerted = "";
	private String markerKey;
	private long endsAt;
	private int seenSidebar = -1;
	private int seenTab = -1;
	private boolean keyWasDown;
	private int ticks;

	public MiningEventsModule() {
		super("mining_events", "Mining Events", "Which mining event is on and its time left; tell your party with a key",
				Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		event = null;
		clearMarker();
	}

	private void clearMarker() {
		if (markerKey != null) {
			WaypointService.removeSource("mining_event");
			markerKey = null;
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean down = shareKey.isBound() && mc.gui.screen() == null && InputConstants.isKeyDown(mc.getWindow(), shareKey.get());
		if (down && !keyWasDown) {
			share(mc);
		}
		keyWasDown = down;
		if (++ticks % 10 != 0) {
			return;
		}
		if (!MiningState.onMiningIsland()) {
			event = null;
			hud.clear();
			clearMarker();
			return;
		}
		if (SkyblockContext.sidebarVersion() != seenSidebar || SkyblockContext.tabVersion() != seenTab) {
			seenSidebar = SkyblockContext.sidebarVersion();
			seenTab = SkyblockContext.tabVersion();
			read();
		}
		long left = endsAt - System.currentTimeMillis();
		if (event == null || (endsAt > 0 && left <= 0)) {
			hud.clear();
			clearMarker();
			return;
		}
		updateMarker(mc);
		lines[0] = event + (area != null ? " · " + area : "")
				+ (endsAt > 0 ? " · " + TextUtil.formatDuration(left / 1000.0) + " left" : "");
		hud.setLines(lines, 1, mc.font);
	}

	private void read() {
		int n = 0;
		for (int i = 0; i < SkyblockContext.sidebarCount() && n < buf.length; i++) {
			buf[n++] = TextUtil.clean(SkyblockContext.sidebarLine(i));
		}
		for (int i = 0; i < SkyblockContext.tabCount() && n < buf.length; i++) {
			buf[n++] = SkyblockContext.tabLine(i);
		}
		MiningEvent e = MiningEvent.read(buf, n);
		if (e.name == null) {
			event = null;
			area = null;
			return;
		}
		event = e.name;
		area = e.area;
		// Once per event per lobby (rejoining the same lobby doesn't repeat it), and never when
		// you're already standing in the event's area
		String key = e.name + "@" + SkyblockContext.server();
		if (alert.get() && !key.equals(alerted) && !inArea()) {
			alerted = key;
			Alerts.alert(e.name + (area != null ? " in " + area : "") + " started", ChatFormatting.AQUA, false, false);
			Alerts.titleOnly(e.name + (area != null ? " · " + area : ""), ChatFormatting.AQUA, false);
		}
		endsAt = Double.isNaN(e.secondsLeft) ? 0 : System.currentTimeMillis() + Math.round(e.secondsLeft * 1000);
	}

	/** True if the event has an area and the scoreboard says you're in it. */
	private boolean inArea() {
		return area != null && SkyblockContext.zone().toLowerCase(java.util.Locale.ROOT)
				.contains(area.toLowerCase(java.util.Locale.ROOT));
	}

	/** A text-only marker (name + distance) at the event's area while you're somewhere else. */
	private void updateMarker(Minecraft mc) {
		double[] p = area == null ? null : CommissionPlaces.dwarvenSpot(area);
		if (p == null && area != null && ModuleManager.byId("commissions") instanceof CommissionsModule c) {
			p = c.zones().find(SkyblockContext.islandName(), area);
		}
		boolean want = marker.get() && p != null && !inArea();
		String key = want ? event + " · " + area : null;
		if (key != null && key.equals(markerKey) && !present()) {
			markerKey = null; // cleared by a lobby change: put it back
		}
		if (key != null && !key.equals(markerKey)) {
			WaypointService.removeSource("mining_event");
			WaypointService.add(new Waypoint(key, "mining_event", p[0], p[1], p[2], 0xFF55E0FF, 0, true));
		} else if (key == null && markerKey != null) {
			WaypointService.removeSource("mining_event");
		}
		markerKey = key;
	}

	private static boolean present() {
		java.util.List<Waypoint> all = WaypointService.all();
		for (int i = 0; i < all.size(); i++) {
			if (all.get(i).source.equals("mining_event")) {
				return true;
			}
		}
		return false;
	}

	private void share(Minecraft mc) {
		if (event == null || mc.player == null) {
			return;
		}
		long left = endsAt - System.currentTimeMillis();
		String text = event + (endsAt > 0 ? " ends in " + TextUtil.formatDuration(left / 1000.0) : " is on")
				+ " (" + SkyblockContext.islandName() + ", " + SkyblockContext.server() + ")";
		mc.player.connection.sendCommand("pc " + text);
	}

	/** Current event (smoke test). */
	public String eventForTest() {
		return event;
	}
}
