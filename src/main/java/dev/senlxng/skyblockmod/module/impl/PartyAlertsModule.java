package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.party.PartyActivity;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.waypoint.SharedCoords;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Party Alerts (0.5.1-alpha): party chat about a Diana mob with coordinates -> on-screen alert,
 * sound and a gold beacon there; party chat about an RNG / rare drop -> alert and sound. After
 * you dig out a Diana mob yourself, one key press (or a click on the chat line) sends its spot
 * to party chat: 1 press = 1 message, and only for 60 s after the dig. Only reads chat otherwise.
 */
public final class PartyAlertsModule extends Module implements MessageListener, TickListener {
	public static final String SOURCE = "party_alert";
	private static final long SHARE_WINDOW_MS = 60_000;

	private final BooleanSetting diana = add(new BooleanSetting("diana", "Diana mob alerts",
			"A party member shares a Minos Inquisitor / Champion / Gaia Construct... with coordinates:"
					+ " alert, sound and a beacon there", true));
	private final BooleanSetting drops = add(new BooleanSetting("drops", "Drop alerts",
			"A party member posts an RNG / rare drop: alert and sound", true));
	private final BooleanSetting sound = add(new BooleanSetting("sound", "Sound", "Play a ping with each alert", true));
	private final NumberSetting beaconTime = add(new NumberSetting("beacon_time", "Beacon time",
			"How long a Diana mob beacon stays", 90, 15, 600, 15, " s"));
	private final ColorSetting beaconColor = add(new ColorSetting("beacon_color", "Beacon colour",
			"Colour of Diana mob beacons", 0xFFFFC21A));
	private final KeySetting shareKey = add(new KeySetting("share_key", "Share my Diana mob",
			"After you dig out a Diana mob: sends its spot to party chat once (only when you press it, for 60 s)",
			KeySetting.NONE));

	private final PartyActivity.Result result = new PartyActivity.Result();
	private String dugMob;
	private long dugAt;
	private boolean wasDown = true;
	private int alerts;
	private boolean testMode;
	private final List<String> sentForTest = new ArrayList<>();

	public PartyAlertsModule() {
		super("party_alerts", "Party Alerts",
				"Alerts + beacons when your party shares a Diana mob or an RNG drop; one-key share of your own Diana mob",
				Category.PARTY);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		wasDown = true;
	}

	@Override
	protected void onDisable() {
		WaypointService.removeSource(SOURCE);
		dugMob = null;
	}

	/** True if this line is a Diana mob share we turn into a beacon (Waypoints then skips it). */
	public static boolean handlesLine(String cleanLine) {
		if (!(ModuleManager.byId("party_alerts") instanceof PartyAlertsModule m) || !m.isEnabled() || !m.diana.get()) {
			return false;
		}
		PartyActivity.Result r = new PartyActivity.Result(); // chat rate, not per frame
		return PartyActivity.parse(cleanLine, r) && r.kind == PartyActivity.Kind.DIANA_MOB;
	}

	/** True while this module offers the Diana share (Waypoints' own Inquisitor offer then stays quiet). */
	public static boolean offersDianaShare() {
		return ModuleManager.byId("party_alerts") instanceof PartyAlertsModule m && m.isEnabled();
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return;
		}
		String line = TextUtil.clean(message.getString());
		Minecraft mc = Minecraft.getInstance();
		String mob = PartyActivity.dugOut(line);
		if (mob != null && !line.startsWith("Party >")) {
			dugMob = mob;
			dugAt = System.currentTimeMillis();
			offerShare(mc, mob);
			return;
		}
		if (!PartyActivity.parse(line, result) || mc.player == null
				|| result.sender.equalsIgnoreCase(PartyModule.myName(mc))) {
			return; // nothing for us, or our own message
		}
		// Copy out first: our own alert line comes back through this reader and refills `result`
		PartyActivity.Kind kind = result.kind;
		String sender = result.sender;
		String what = result.what;
		double x = result.x;
		double y = result.y;
		double z = result.z;
		if (kind == PartyActivity.Kind.DIANA_MOB && diana.get()) {
			long dist = Math.round(Math.sqrt(mc.player.distanceToSqr(x, y, z)));
			alerts++;
			WaypointService.add(new Waypoint(sender + "'s " + what, SOURCE, x, y, z,
					beaconColor.get(), System.currentTimeMillis() + Math.round(beaconTime.get() * 1000)));
			Alerts.alert(sender + ": " + what + "! " + dist + " blocks", ChatFormatting.GOLD, true, sound.get());
		} else if (kind == PartyActivity.Kind.DROP && drops.get()) {
			alerts++;
			Alerts.alert(sender + ": " + what, ChatFormatting.LIGHT_PURPLE, true, sound.get());
		}
	}

	private void offerShare(Minecraft mc, String mob) {
		if (mc.player == null) {
			return;
		}
		String how = shareKey.isBound()
				? "Press " + InputConstants.Type.KEYSYM.getOrCreate(shareKey.get()).getDisplayName().getString() + " or click here"
				: "Click here";
		Component click = Component.literal(how + " to send its spot to your party.")
				.withStyle(s -> s.withColor(ChatFormatting.YELLOW).withUnderlined(true)
						.withClickEvent(new ClickEvent.SuggestCommand("/polychrome share " + mob)));
		mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.append(Component.literal(mob + "! ").withStyle(ChatFormatting.GOLD)).append(click));
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean down = shareKey.isBound() && mc.player != null && mc.gui.screen() == null
				&& InputConstants.isKeyDown(mc.getWindow(), shareKey.get());
		if (down && !wasDown) {
			shareDug(mc);
		}
		wasDown = down;
	}

	/** One press: sends the dug mob's spot once, if it was dug in the last 60 s. Returns the command or null. */
	public String shareDug(Minecraft mc) {
		if (dugMob == null || mc.player == null || System.currentTimeMillis() - dugAt > SHARE_WINDOW_MS) {
			return null;
		}
		String cmd = "pc " + SharedCoords.format(mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ(), dugMob);
		dugMob = null; // one share per mob
		if (testMode) {
			sentForTest.add(cmd);
		} else {
			mc.player.connection.sendCommand(cmd);
		}
		return cmd;
	}

	public int alertCount() {
		return alerts;
	}

	public void setTestMode(boolean v) {
		testMode = v;
		sentForTest.clear();
	}

	public List<String> sentForTest() {
		return sentForTest;
	}
}
