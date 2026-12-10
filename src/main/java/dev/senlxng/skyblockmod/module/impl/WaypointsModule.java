package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.LocationListener;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.npc.NpcLocations;
import dev.senlxng.skyblockmod.party.PartyActivity;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Theme;
import dev.senlxng.skyblockmod.waypoint.SharedCoords;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

/**
 * Draws every waypoint: the ones you saved ({@code /polychrome waypoint add}, NPC spots
 * marked as waypoints) and temporary ones other features add to {@link WaypointService}
 * (coordinates a party member sends, Inquisitors...).
 *
 * <p>Waypoints mark <i>places</i>, so they may show through blocks (setting, on by
 * default). Mobs and players are never shown through blocks.
 *
 * <p>Party sharing: a chat line like "Party > Name: x: 1, y: 2, z: 3 note" becomes a
 * waypoint for a minute. The share key (or {@code /polychrome share [note]}) sends your
 * own spot in that format; it only ever sends when you press it.
 */
public final class WaypointsModule extends Module implements TickListener, WorldRenderListener, MessageListener,
		LocationListener {
	private static final int MAX_SHOWN = 96;
	private static final int REFRESH_TICKS = 5;
	private static final double LABEL_MAX_DIST = 24;
	private static final double REACHED_SQ = 4 * 4;

	private final BooleanSetting throughWalls = add(new BooleanSetting(
			"through_walls", "Show through blocks", "Waypoints stay visible behind blocks (places only, never mobs)", true));
	private final BooleanSetting beam = add(new BooleanSetting(
			"beam", "Beam", "A line going up from each waypoint, easy to spot from far away", true));
	private final NumberSetting beamHeight = add(new NumberSetting(
			"beam_height", "Beam height", "How tall the beam is", 40, 5, 120, 5, " blocks"));
	private final BooleanSetting labels = add(new BooleanSetting(
			"labels", "Name and distance", "Show the name and how far away it is", true));
	private final NumberSetting range = add(new NumberSetting(
			"range", "Range", "Hide waypoints farther than this", 512, 32, 2048, 32, " blocks"));
	private final ColorSetting savedColor = add(new ColorSetting(
			"saved_color", "Saved colour", "Colour of the waypoints you saved", Theme.ACCENT));
	private final BooleanSetting shared = add(new BooleanSetting(
			"shared", "Party waypoints", "Turn coordinates sent in party chat (x: y: z:) into waypoints", true));
	private final BooleanSetting sharedAnyChat = add(new BooleanSetting(
			"shared_any", "From any chat", "Also read coordinates from guild, private and public chat", false));
	private final NumberSetting sharedTime = add(new NumberSetting(
			"shared_time", "Party waypoint time", "How long a shared waypoint stays", 60, 10, 600, 10, " s"));
	private final ColorSetting sharedColor = add(new ColorSetting(
			"shared_color", "Party colour", "Colour of shared waypoints", 0xFF55E0FF));
	private final BooleanSetting removeReached = add(new BooleanSetting(
			"remove_reached", "Remove when reached", "Shared waypoints disappear when you get there", true));
	private final KeySetting shareKey = add(new KeySetting(
			"share_key", "Share my spot", "Sends your coordinates to party chat (only when you press it)", KeySetting.NONE));
	private final BooleanSetting inquisitor = add(new BooleanSetting(
			"inquisitor", "Inquisitor helper", "After you dig up a Minos Inquisitor, offer to share it; shared ones show in gold", true));

	private final SharedCoords.Result parsed = new SharedCoords.Result();

	// What is drawn (rebuilt every REFRESH_TICKS; drawing only reads these)
	private final WorldShapes.Marker[] markers = new WorldShapes.Marker[MAX_SHOWN];
	private final double[] wx = new double[MAX_SHOWN];
	private final double[] wy = new double[MAX_SHOWN];
	private final double[] wz = new double[MAX_SHOWN];
	private final FormattedCharSequence[] text = new FormattedCharSequence[MAX_SHOWN];
	private final boolean[] textOnly = new boolean[MAX_SHOWN];
	private final int[] textColor = new int[MAX_SHOWN];
	private int shown;
	private int ticks;
	private boolean keyWasDown;

	public WaypointsModule() {
		super("waypoints", "Waypoints",
				"Beams for saved spots and party-shared coordinates; can show through blocks", Category.UTILITIES);
		for (int i = 0; i < MAX_SHOWN; i++) {
			markers[i] = new WorldShapes.Marker();
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		shown = 0;
		java.util.Arrays.fill(text, null);
	}

	@Override
	public void onLocationChange(Island from, Island to) {
		WaypointService.clear(); // coordinates mean nothing on another server
	}

	// ------------------------------------------------------------------ chat

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return;
		}
		String line = TextUtil.clean(message.getString());
		if (inquisitor.get() && "Minos Inquisitor".equals(PartyActivity.dugOut(line)) && !PartyAlertsModule.offersDianaShare()) {
			offerInquisitorShare(); // Party Alerts (0.5.1) offers it for every Diana mob when it's on
		}
		if (!shared.get() || !SharedCoords.parse(line, !sharedAnyChat.get(), parsed)) {
			return;
		}
		if (PartyAlertsModule.handlesLine(line)) {
			return; // a Diana mob share: Party Alerts puts its own beacon there
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && parsed.sender.equalsIgnoreCase(mc.player.getName().getString())) {
			return; // your own message: you know where you are
		}
		boolean inq = inquisitor.get() && parsed.note.toLowerCase(java.util.Locale.ROOT).contains("inquis");
		String who = parsed.sender.isEmpty() ? "Shared" : parsed.sender;
		String name = parsed.note.isEmpty() ? who : who + ": " + parsed.note;
		long time = Math.round(sharedTime.get() * 1000) * (inq ? 2 : 1);
		// In the Crystal Hollows a shared spot (a structure, a vein) stays until you leave the lobby
		boolean hollows = dev.senlxng.skyblockmod.skyblock.SkyblockContext.island()
				== dev.senlxng.skyblockmod.skyblock.Island.CRYSTAL_HOLLOWS;
		WaypointService.add(new Waypoint(name, inq ? "inquisitor" : hollows ? "ch" : "party", parsed.x, parsed.y, parsed.z,
				inq ? 0xFFFFC21A : sharedColor.get(), hollows ? 0 : System.currentTimeMillis() + time));
		ticks = REFRESH_TICKS - 1; // show it on the next tick
	}

	private void offerInquisitorShare() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		String how = shareKey.isBound()
				? "Press " + InputConstants.Type.KEYSYM.getOrCreate(shareKey.get()).getDisplayName().getString() + " or click here"
				: "Click here";
		Component click = Component.literal(how + " to send its spot to your party.")
				.withStyle(s -> s.withColor(ChatFormatting.YELLOW)
						.withClickEvent(new ClickEvent.SuggestCommand("/polychrome share Inquisitor"))
						.withHoverEvent(new HoverEvent.ShowText(Component.literal("Puts the command in the chat box; press Enter to send"))));
		mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.append(Component.literal("Inquisitor! ").withStyle(ChatFormatting.GOLD)).append(click));
	}

	/** Sends your position to party chat. Only called for a key press or a typed command. */
	public static void shareMySpot(Minecraft mc, String note) {
		if (mc.player == null || mc.getConnection() == null) {
			return;
		}
		var p = mc.player.blockPosition();
		mc.player.connection.sendCommand("pc " + SharedCoords.format(p.getX(), p.getY(), p.getZ(), note));
	}

	// ------------------------------------------------------------------ tick

	@Override
	public void onTick(Minecraft mc) {
		boolean down = shareKey.isBound() && mc.gui.screen() == null
				&& shareKey.isDown(mc.getWindow());
		if (down && !keyWasDown) {
			shareMySpot(mc, "");
		}
		keyWasDown = down;

		if (++ticks < REFRESH_TICKS) {
			return;
		}
		ticks = 0;
		long now = System.currentTimeMillis();
		WaypointService.tick(now);
		if (mc.player == null || mc.level == null) {
			shown = 0;
			return;
		}
		Vec3 me = mc.player.position();
		if (removeReached.get()) {
			for (Waypoint w : WaypointService.all()) {
				boolean shared = w.source.equals("party") || w.source.equals("inquisitor");
				if (shared && me.distanceToSqr(w.x, w.y, w.z) < REACHED_SQ) {
					WaypointService.remove(w.name);
					break; // the list changed; the rest waits for the next refresh
				}
			}
		}
		rebuild(me, now);
	}

	private void rebuild(Vec3 me, long now) {
		double maxSq = range.get() * range.get();
		int n = 0;
		String island = NpcHighlightModule.islandKey();
		if (ModuleManager.byId("npc_highlight") instanceof NpcHighlightModule npc) {
			for (NpcLocations.Entry e : npc.locations().all()) {
				if (n >= MAX_SHOWN) {
					break;
				}
				if (e.waypoint && e.island.equalsIgnoreCase(island)) {
					n = put(n, me, maxSq, e.name, e.x, e.y, e.z, savedColor.get(), 0, now, false, false);
				}
			}
		}
		for (Waypoint w : WaypointService.all()) {
			if (n >= MAX_SHOWN) {
				break;
			}
			n = put(n, me, maxSq, w.name, w.x, w.y, w.z, w.color, w.expiresAt, now, w.textOnly, w.area);
		}
		for (int i = n; i < shown; i++) {
			text[i] = null;
		}
		shown = n;
	}

	private int put(int n, Vec3 me, double maxSq, String name, double x, double y, double z, int color,
			long expiresAt, long now, boolean onlyText, boolean area) {
		// Saved spots are where you stood (feet); mark the block under them
		double bx = Math.floor(x);
		double by = Math.floor(y) - 1;
		double bz = Math.floor(z);
		double d = me.distanceToSqr(bx + 0.5, by + 1, bz + 0.5);
		if (d > maxSq) {
			return n;
		}
		textOnly[n] = onlyText;
		textColor[n] = onlyText ? color | 0xFF000000 : 0xFFFFFFFF;
		WorldShapes.Marker m = markers[n];
		m.color = color | 0xFF000000;
		m.area = area;
		m.beamHeight = beam.get() ? (float) beamHeight.get() : 0;
		wx[n] = bx;
		wy[n] = by;
		wz[n] = bz;
		if (labels.get() || onlyText) {
			String label = name + "  " + Math.round(Math.sqrt(d)) + "m";
			if (expiresAt > 0) {
				label += "  " + Math.max(0, (expiresAt - now) / 1000) + "s";
			}
			text[n] = Component.literal(label).getVisualOrderText();
		} else {
			text[n] = null;
		}
		return n + 1;
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (shown == 0) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		PoseStack ps = ctx.poseStack();
		SubmitNodeCollector out = ctx.submitNodeCollector();
		CameraRenderState cam = ctx.levelState().cameraRenderState;
		Vec3 cp = cam.pos;
		boolean through = throughWalls.get();
		var type = WorldShapes.lines(through);
		for (int i = 0; i < shown; i++) {
			double rx = wx[i] - cp.x;
			double ry = wy[i] - cp.y;
			double rz = wz[i] - cp.z;
			if (!textOnly[i]) {
				ps.pushPose();
				ps.translate(rx, ry, rz);
				out.submitCustomGeometry(ps, type, markers[i]);
				ps.popPose();
			}
			if (text[i] != null) {
				// Far labels are pulled closer along the line of sight so they stay readable
				double lx = rx + 0.5;
				double ly = ry + 2.2;
				double lz = rz + 0.5;
				double dist = Math.sqrt(lx * lx + ly * ly + lz * lz);
				if (dist > LABEL_MAX_DIST) {
					double f = LABEL_MAX_DIST / dist;
					lx *= f;
					ly *= f;
					lz *= f;
					dist = LABEL_MAX_DIST;
				}
				float scale = (float) Math.max(1, dist / 8); // about the same size on screen at any distance
				WorldShapes.label(ps, out, cam, mc.font, text[i], lx, ly, lz, textColor[i], through, scale);
			}
		}
	}

	// ------------------------------------------------------------------ smoke test helpers

	public int shownCount() {
		return shown;
	}

	public void refreshNowForTest() {
		ticks = REFRESH_TICKS - 1;
	}
}
