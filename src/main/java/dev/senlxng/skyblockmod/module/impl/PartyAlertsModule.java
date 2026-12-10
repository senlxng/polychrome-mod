package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.events.DianaState;
import dev.senlxng.skyblockmod.events.ElectionService;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.party.DianaShare;
import dev.senlxng.skyblockmod.party.PartyActivity;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Party Alerts (0.5.1-alpha): party chat about a Diana mob with coordinates -> on-screen alert,
 * sound and a gold beacon there; party chat about an RNG / rare drop -> alert and sound. After
 * you dig out a Diana mob yourself, one key press (or a click on the chat line) sends its spot
 * to party chat: 1 press = 1 message, and only for 60 s after the dig.
 *
 * <p>Auto-share (0.5.11-alpha, OFF by default, asked for by the user) is the one thing in
 * Polychrome that sends a message without a press: one party message for a rare Diana mob you
 * dug out yourself (or, with its own switch, a rare Diana drop). {@link DianaShare} decides.
 * Without it this only reads chat.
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

	private final BooleanSetting autoShare = add(new BooleanSetting("auto_share",
			"Auto-share rare finds [Use at Own Risk — Not Clearly Allowed by Hypixel]",
			"Sends your rare Diana finds to party chat by itself: one message per find, only in the Hub during"
					+ " Diana's event and in a party. Hypixel forbids automating player actions and has no clear"
					+ " exception for chat messages, so this could get your account punished. Off by default.",
			false));
	private final BooleanSetting shareInquisitor = add(new BooleanSetting("share_inquisitor", "Auto-share: Minos Inquisitor",
			"Only used while auto-share is on", true));
	private final BooleanSetting shareSphinx = add(new BooleanSetting("share_sphinx", "Auto-share: Sphinx",
			"Only used while auto-share is on", true));
	private final BooleanSetting shareManticore = add(new BooleanSetting("share_manticore", "Auto-share: Manticore",
			"Only used while auto-share is on", true));
	private final BooleanSetting shareKing = add(new BooleanSetting("share_king_minos", "Auto-share: King Minos",
			"Only used while auto-share is on", true));
	private final BooleanSetting shareDrops = add(new BooleanSetting("share_drops", "Auto-share: rare drops",
			"Also sends your rare Diana drops (Chimera, Daedalus Stick, Minos Relic...), without coordinates."
					+ " Only used while auto-share is on", false));

	private final DianaShare share = new DianaShare();
	private final PartyActivity.Result result = new PartyActivity.Result();
	private String dugMob;
	private long dugAt;
	private int dugX;
	private int dugY;
	private int dugZ;
	/** Only compared, to notice a new lobby: a spot from the old one must never be sent. */
	private Level level;
	private boolean wasDown = true;
	private int ticks;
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
		level = null;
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
		long now = System.currentTimeMillis();
		DianaState.EVENT.onChat(line, now); // also when Diana Burrows is off; twice is fine
		String mob = PartyActivity.dugOut(line);
		if (mob != null) {
			if (mc.player != null && share.newFind(mob, now)) {
				foundMob(mc, mob, now);
			}
			return;
		}
		String drop = DianaShare.rareDrop(line);
		if (drop != null) {
			if (mc.player != null && decide(mc, DianaShare.Find.DROP, shareDrops.get(), now) == DianaShare.Decision.SEND) {
				share.sent(DianaShare.Find.DROP, now);
				send(mc, DianaShare.dropCommand(drop));
			}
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

	/** You dug out a Diana mob: remember where, then share it (if you turned that on) or offer to. */
	private void foundMob(Minecraft mc, String mob, long now) {
		dugMob = mob;
		dugAt = now;
		level = mc.level;
		dugX = mc.player.getBlockX();
		dugY = mc.player.getBlockY();
		dugZ = mc.player.getBlockZ();
		if (DianaState.dugJustNow(now) && mc.player.distanceToSqr(DianaState.digX() + 0.5, DianaState.digY() + 1,
				DianaState.digZ() + 0.5) < 8 * 8) {
			dugX = DianaState.digX(); // the burrow itself, not where you stood
			dugY = DianaState.digY() + 1;
			dugZ = DianaState.digZ();
		}
		DianaShare.Decision d = decide(mc, DianaShare.Find.MOB, picked(mob), now);
		if (d == DianaShare.Decision.SEND) {
			share.sent(DianaShare.Find.MOB, now);
			dugMob = null; // one message per find: the key doesn't send it a second time
			send(mc, DianaShare.mobCommand(dugX, dugY, dugZ, mob));
			Alerts.chat("Shared your " + mob + " with your party.", ChatFormatting.GREEN);
			return;
		}
		if (d == DianaShare.Decision.NOT_IN_PARTY) {
			Alerts.chat("Not auto-shared: Polychrome doesn't know of a party. If you're in one, press Refresh list"
					+ " in the Party Menu.", ChatFormatting.GRAY);
		} else if (d == DianaShare.Decision.TOO_SOON || d == DianaShare.Decision.EVENT_OFF) {
			Alerts.chat("Not auto-shared: " + (d == DianaShare.Decision.TOO_SOON ? "too soon after the last message."
					: "not sure Diana's event is on."), ChatFormatting.GRAY);
		}
		offerShare(mc, mob);
	}

	private DianaShare.Decision decide(Minecraft mc, DianaShare.Find kind, boolean picked, long now) {
		boolean inParty = ModuleManager.byId("party") instanceof PartyModule p && p.isEnabled()
				&& DianaShare.inParty(p.party(), PartyModule.myName(mc));
		return share.decide(kind, autoShare.get(), picked, SkyblockContext.island() == Island.HUB || testMode,
				DianaState.EVENT.active(ElectionService.current(), now), inParty, now);
	}

	private boolean picked(String mob) {
		return switch (mob) {
			case "Minos Inquisitor" -> shareInquisitor.get();
			case "Sphinx" -> shareSphinx.get();
			case "Manticore" -> shareManticore.get();
			case "King Minos" -> shareKing.get();
			default -> false; // the common ones are never shared on their own
		};
	}

	private void offerShare(Minecraft mc, String mob) {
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
		if (level != null && mc.level != level) {
			level = null;
			dugMob = null;
		}
		if (autoShare.get() && ++ticks % 100 == 0 && SkyblockContext.island() == Island.HUB) {
			ElectionService.tick(System.currentTimeMillis()); // is it Diana's event? Every 20 minutes at most
		}
		boolean down = shareKey.isBound() && mc.player != null && mc.gui.screen() == null
				&& shareKey.isDown(mc.getWindow());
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
		String cmd = DianaShare.mobCommand(dugX, dugY, dugZ, dugMob);
		dugMob = null; // one share per mob
		send(mc, cmd);
		return cmd;
	}

	/** The only place here that sends anything; the smoke test only records it. */
	private void send(Minecraft mc, String cmd) {
		if (testMode) {
			sentForTest.add(cmd);
		} else {
			mc.player.connection.sendCommand(cmd);
		}
	}

	public int alertCount() {
		return alerts;
	}

	public void setTestMode(boolean v) {
		testMode = v;
		sentForTest.clear();
		share.reset();
		dugMob = null;
	}

	/** Smoke test; only works in test mode, where nothing is really sent. */
	public void setAutoShareForTest(boolean v) {
		if (testMode) {
			autoShare.set(v);
		}
	}

	public boolean autoShareForTest() {
		return autoShare.get();
	}

	public List<String> sentForTest() {
		return sentForTest;
	}
}
