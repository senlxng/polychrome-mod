package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.MiningEvent;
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
			"alert", "Start alert", "Title and ping when an event starts in your lobby", true));
	private final KeySetting shareKey = add(new KeySetting(
			"share_key", "Tell party key", "Sends the event and its time left to party chat", KeySetting.NONE));

	private final TextBoxElement hud = addHud(new TextBoxElement("mining_event", "Mining Event", 0.5f, 0.1f,
			"2x Powder · 12m 03s left"));
	private final String[] lines = new String[1];
	private final String[] buf = new String[120];
	private String event;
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
			return;
		}
		lines[0] = event + (endsAt > 0 ? " · " + TextUtil.formatDuration(left / 1000.0) + " left" : "");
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
			return;
		}
		if (!e.name.equals(event) && alert.get()) {
			Alerts.alert(e.name + " started!", ChatFormatting.AQUA, true, true);
		}
		event = e.name;
		endsAt = Double.isNaN(e.secondsLeft) ? 0 : System.currentTimeMillis() + Math.round(e.secondsLeft * 1000);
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
