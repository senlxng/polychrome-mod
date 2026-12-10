package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.Mineshafts;
import dev.senlxng.skyblockmod.mining.MiningRoute;
import dev.senlxng.skyblockmod.mining.RouteImport;
import dev.senlxng.skyblockmod.mining.RouteLibrary;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Direction;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Mining Routes: mark the blocks you Etherwarp / AOTV to, in order, and save them by name.
 * Look at a block and press the mark key (N): it gets a number; press it on a marked block to
 * unmark it. Each point is outlined with its number above it, lines join them in order (and the
 * last back to the first), and the point after the one you're standing on is green with its
 * distance. Only draws; it never teleports or clicks for you.
 *
 * <p>Route points are fixed <i>places</i>, so like waypoints they may show through blocks
 * (setting, on by default). The route you're working on is kept between restarts; {@code
 * /polychrome route save <name>} keeps it under a name ({@code load}, {@code list}, {@code
 * delete}, {@code new}, {@code undo}, {@code export} / {@code import} through the clipboard in the
 * ColeWeight / Skyblocker format).
 */
public final class MiningRoutesModule extends Module implements TickListener, WorldRenderListener {
	private static final int KEY_N = 78;
	private static final double MARK_RANGE = 61; // the longest Etherwarp (57 + 4 tuned)
	private static final double AT_POINT = 2.5;
	private static final double LABEL_DIST = 64;
	private static final int REFRESH_TICKS = 4;

	private final KeySetting markKey = add(new KeySetting(
			"mark_key", "Mark key", "Look at a block and press it: adds the block to the route (or removes it)", KEY_N));
	private final BooleanSetting throughWalls = add(new BooleanSetting(
			"through_walls", "Show through blocks", "Route points stay visible behind blocks (places only, never mobs)", true));
	private final BooleanSetting lines = add(new BooleanSetting(
			"lines", "Lines between points", "Join the points in order, and the last back to the first", true));
	private final BooleanSetting numbers = add(new BooleanSetting(
			"numbers", "Numbers", "Each point's number above it", true));
	private final BooleanSetting autoShaft = add(new BooleanSetting(
			"auto_mineshaft", "Load Mineshaft routes by themselves",
			"In a Glacite Mineshaft, show the route for that shaft type (yours first, else the library's)", true));
	private final ChoiceSetting showMode = add(new ChoiceSetting(
			"show", "Points shown", "Ordered routes: only the points around you, or the whole route at once",
			0, "Next few points", "Whole route"));
	private final BooleanSetting tracer = add(new BooleanSetting(
			"tracer", "Line to next point", "A line from you to the point to teleport to next", true));
	private final KeySetting menuKey = add(new KeySetting(
			"menu_key", "Routes menu key", "Opens the Routes menu (also /polychrome routes)", -1));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Route colour", "Colour of the points and lines", 0xFF55E0FF));
	private final ColorSetting nextColor = add(new ColorSetting(
			"next_color", "Next point colour", "Colour of the point to teleport to next", 0xFF55FF55));

	private final TextBoxElement hud = addHud(new TextBoxElement("mining_route", "Mining Route", 0f, 0.42f,
			"Route: Onyx loop (24 points)", "Next: 5  · 18m ↗"));

	/** Saved routes by name. */
	private final Map<String, MiningRoute> saved = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
	/** The route shown and edited (one of {@link #saved}, or an unsaved one). */
	private MiningRoute current = new MiningRoute();
	private int nextIndex = -1;
	/** Built-in routes (loaded once, on first use). */
	private RouteLibrary library;
	/** Mineshaft type you're in ("JADE_1"), or null. */
	private String shaft;
	private int shaftSidebarVersion = -1;
	/** The route you had before one was loaded for a Mineshaft; back when you leave. */
	private MiningRoute beforeShaft;
	private boolean shaftLoaded;
	private boolean menuWasDown;
	private boolean keyWasDown;
	private int ticks;

	// What's drawn (rebuilt every few ticks; drawing only reads these)
	private int[] px = new int[0];
	private int[] py = new int[0];
	private int[] pz = new int[0];
	private FormattedCharSequence[] label = new FormattedCharSequence[0];
	private int shown;
	private boolean[] on = new boolean[0];
	private boolean shownOrdered = true;
	private int shownNext = -1;
	private double camX;
	private double camY;
	private double camZ;
	private final String[] hudLines = new String[2];
	private final SubmitNodeCollector.CustomGeometryRenderer geo = this::drawShapes;

	public MiningRoutesModule() {
		super("mining_routes", "Mining Routes",
				"Mark blocks to Etherwarp/AOTV to in order, numbered with lines; save routes by name", Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		shown = 0;
		hud.clear();
	}

	// ------------------------------------------------------------------ saving

	@Override
	public void saveData(JsonObject out) {
		JsonObject all = new JsonObject();
		for (MiningRoute r : saved.values()) {
			all.add(r.name, r.toJson());
		}
		out.add("routes", all);
		out.add("current", current.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		saved.clear();
		if (in.has("routes") && in.get("routes").isJsonObject()) {
			for (Map.Entry<String, JsonElement> e : in.getAsJsonObject("routes").entrySet()) {
				if (e.getValue().isJsonObject()) {
					MiningRoute r = MiningRoute.fromJson(e.getValue().getAsJsonObject());
					r.name = e.getKey();
					saved.put(r.name, r);
				}
			}
		}
		MiningRoute cur = in.has("current") && in.get("current").isJsonObject()
				? MiningRoute.fromJson(in.getAsJsonObject("current")) : new MiningRoute();
		// A saved route that was open: keep editing the saved one itself
		current = !cur.name.isEmpty() && saved.containsKey(cur.name) ? saved.get(cur.name) : cur;
		nextIndex = -1;
	}

	private void changed() {
		nextIndex = -1;
		ticks = REFRESH_TICKS - 1;
		ConfigManager.markDirty();
	}

	// ------------------------------------------------------------------ marking

	@Override
	public void onTick(Minecraft mc) {
		boolean down = markKey.isBound() && mc.gui.screen() == null && mc.player != null
				&& markKey.isDown(mc.getWindow());
		if (down && !keyWasDown) {
			markLookedAt(mc);
		}
		keyWasDown = down;
		boolean menuDown = menuKey.isBound() && mc.gui.screen() == null && mc.player != null
				&& menuKey.isDown(mc.getWindow());
		if (menuDown && !menuWasDown) {
			mc.gui.setScreen(new dev.senlxng.skyblockmod.ui.RoutesScreen(this));
		}
		menuWasDown = menuDown;
		updateShaft(mc);
		if (++ticks < REFRESH_TICKS) {
			return;
		}
		ticks = 0;
		rebuild(mc);
	}

	/** Marks (or unmarks) the block you're looking at. Only on a key press. */
	public void markLookedAt(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		HitResult hit = mc.player.pick(MARK_RANGE, 1f, false);
		if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK) {
			mc.player.sendOverlayMessage(Component.literal("Look at a block to mark it").withStyle(ChatFormatting.GRAY));
			return;
		}
		BlockPos p = bh.getBlockPos();
		mark(p.getX(), p.getY(), p.getZ(), mc);
	}

	/** Adds or removes a block (smoke test calls this directly). */
	public void mark(int x, int y, int z, Minecraft mc) {
		if (current.fromLibrary()) {
			// Library routes stay as they are: edit your own copy
			current = current.copy("");
			current.libraryId = "";
			shaftLoaded = false;
		}
		if (current.size() == 0) {
			current.island = SkyblockContext.islandName();
		}
		if (current.indexOf(x, y, z) < 0 && current.size() >= MiningRoute.MAX_POINTS) {
			say(mc, "This route is full (" + MiningRoute.MAX_POINTS + " points)");
			return;
		}
		boolean added = current.toggle(x, y, z);
		changed();
		String what = added ? "Point " + current.size() + " marked" : "Point removed";
		say(mc, what + (current.name.isEmpty() ? " (unsaved: /polychrome route save <name>)" : " · " + current.name));
	}

	private static void say(Minecraft mc, String text) {
		if (mc != null && mc.player != null) {
			mc.player.sendOverlayMessage(Component.literal(text).withStyle(ChatFormatting.AQUA));
		}
	}

	private boolean visibleHere() {
		if (current.size() == 0) {
			return false;
		}
		if (!current.area.isEmpty()) {
			return Mineshafts.fits(current.area, shaft);
		}
		return current.island.isEmpty() || current.island.equals(SkyblockContext.islandName());
	}

	// ------------------------------------------------------------------ Mineshafts + library

	/** The built-in route library (read from the mod jar the first time it's needed). */
	public RouteLibrary library() {
		if (library == null) {
			String json = "";
			try (InputStream in = MiningRoutesModule.class.getResourceAsStream("/assets/polychrome/routes/library.json")) {
				if (in != null) {
					json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
				}
			} catch (Exception e) {
				dev.senlxng.skyblockmod.QuietLog.warnOnce("route_library", "Couldn't read the route library", e);
			}
			library = json.isEmpty() ? RouteLibrary.empty() : RouteLibrary.parse(json);
		}
		return library;
	}

	/** Mineshaft type you're in, or null. */
	public String shaft() {
		return shaft;
	}

	private void updateShaft(Minecraft mc) {
		String now = null;
		if (testShaftOn) {
			now = testShaft;
		} else if (SkyblockContext.island() == Island.MINESHAFT) {
			int v = SkyblockContext.sidebarVersion();
			if (v == shaftSidebarVersion && shaft != null) {
				now = shaft;
			} else {
				shaftSidebarVersion = v;
				for (int i = 0; i < SkyblockContext.sidebarCount() && now == null; i++) {
					now = Mineshafts.code(TextUtil.clean(SkyblockContext.sidebarLine(i)));
				}
			}
		} else {
			shaftSidebarVersion = -1;
		}
		if (java.util.Objects.equals(now, shaft)) {
			return;
		}
		shaft = now;
		if (now == null) {
			if (shaftLoaded && beforeShaft != null) { // left the shaft: back to your route
				current = beforeShaft;
				changed();
			}
			shaftLoaded = false;
			beforeShaft = null;
			return;
		}
		if (!autoShaft.get()) {
			return;
		}
		MiningRoute pick = routeForShaft(now);
		if (pick == null) {
			say(mc, Mineshafts.displayName(now) + ": no route yet · /polychrome routes");
			return;
		}
		if (!shaftLoaded) {
			beforeShaft = current;
		}
		current = pick;
		shaftLoaded = true;
		changed();
		say(mc, Mineshafts.displayName(now) + " route loaded (" + pick.size() + " points)"
				+ (pick.fromLibrary() ? " · by " + pick.by : ""));
	}

	/** Your own route for that shaft first, else the library's. */
	private MiningRoute routeForShaft(String code) {
		MiningRoute best = null;
		int bestScore = 0;
		for (MiningRoute r : saved.values()) {
			int sc = Mineshafts.fitScore(r.area, code);
			if (sc > bestScore) {
				bestScore = sc;
				best = r;
			}
		}
		return best != null && bestScore == 2 ? best : java.util.Objects.requireNonNullElse(
				library().forShaft(code), best);
	}

	/** Shows a library route now (Routes menu). */
	public String showLibrary(String id) {
		RouteLibrary.Entry e = library().byId(id);
		if (e == null) {
			return "That route isn't in the library.";
		}
		if (!shaftLoaded) {
			beforeShaft = null;
		}
		current = e.route();
		shaftLoaded = false;
		changed();
		return "Showing \"" + e.route().name + "\" (" + e.route().size() + " points)" + whereNote(e.route());
	}

	/** Saves a copy of a library route as one of yours (so you can change it). */
	public String keepLibrary(String id) {
		RouteLibrary.Entry e = library().byId(id);
		if (e == null) {
			return "That route isn't in the library.";
		}
		String name = e.route().name;
		String base = name;
		for (int n = 2; saved.containsKey(name); n++) {
			name = base + " (" + n + ")";
		}
		MiningRoute copy = e.route().copy(name);
		copy.libraryId = "";
		saved.put(name, copy);
		current = copy;
		shaftLoaded = false;
		changed();
		return "Saved as your route \"" + name + "\". Mark/unmark points with " + keyName() + ".";
	}

	/** Shows one of your saved routes (Routes menu). */
	public String showSaved(String name) {
		shaftLoaded = false;
		return load(name);
	}

	/** Where a route shows, if not here ("" if here). */
	public String whereNote(MiningRoute r) {
		if (!r.area.isEmpty()) {
			return Mineshafts.fits(r.area, shaft) ? "" : ". It shows in " + Mineshafts.displayName(r.area) + " Mineshafts.";
		}
		return r.island.isEmpty() || r.island.equals(SkyblockContext.islandName()) ? "" : ". It shows on " + r.island + ".";
	}

	/** Changes whether a saved route is ordered or static. */
	public void setOrdered(MiningRoute r, boolean ordered) {
		r.ordered = ordered;
		changed();
	}

	/** Links a saved route to the Mineshaft you're in (so it loads by itself there). */
	public String linkToShaft(MiningRoute r) {
		if (shaft == null) {
			return "Go into a Mineshaft first.";
		}
		r.area = shaft;
		r.island = "Mineshaft";
		changed();
		return "\"" + r.name + "\" now loads by itself in " + Mineshafts.displayName(shaft) + " Mineshafts.";
	}

	private void rebuild(Minecraft mc) {
		if (mc.player == null || !visibleHere()) {
			shown = 0;
			hud.clear();
			return;
		}
		int n = current.size();
		if (px.length < n) {
			px = new int[n];
			py = new int[n];
			pz = new int[n];
			label = new FormattedCharSequence[n];
			on = new boolean[n];
		}
		Vec3 me = mc.player.position();
		int at = current.nearest(me.x, me.y, me.z, AT_POINT);
		if (at >= 0) {
			nextIndex = current.next(at);
		} else if (nextIndex < 0 || nextIndex >= n) {
			nextIndex = current.nearest(me.x, me.y, me.z, 1e9); // not on the route yet: the closest point
		}
		boolean ordered = current.ordered;
		boolean window = ordered && showMode.index() == 0 && n > 8;
		for (int i = 0; i < n; i++) {
			// Next few: the point you're at, two before it and four ahead
			int ahead = nextIndex < 0 ? 0 : Math.floorMod(i - nextIndex, n);
			on[i] = !window || ahead <= 4 || ahead >= n - 3;
			px[i] = current.x(i);
			py[i] = current.y(i);
			pz[i] = current.z(i);
			double dx = px[i] + 0.5 - me.x;
			double dy = py[i] + 1 - me.y;
			double dz = pz[i] + 0.5 - me.z;
			double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
			String note = current.label(i);
			if (!on[i]) {
				label[i] = null;
			} else if (ordered && i == nextIndex) {
				label[i] = Component.literal("▶ " + (note != null ? note : Integer.toString(i + 1)) + "  " + Math.round(d) + "m")
						.getVisualOrderText();
			} else if (numbers.get() && d < LABEL_DIST) {
				label[i] = Component.literal(note != null ? note : Integer.toString(i + 1)).getVisualOrderText();
			} else {
				label[i] = null;
			}
		}
		shown = n;
		shownOrdered = ordered;
		shownNext = ordered ? nextIndex : -1;
		hudLines[0] = "Route: " + (current.name.isEmpty() ? "unsaved" : current.name) + " (" + n + (n == 1 ? " point)" : " points)");
		if (ordered && nextIndex >= 0) {
			double dx = px[nextIndex] + 0.5 - me.x;
			double dz = pz[nextIndex] + 0.5 - me.z;
			double d = Math.sqrt(dx * dx + (py[nextIndex] + 1 - me.y) * (py[nextIndex] + 1 - me.y) + dz * dz);
			hudLines[1] = "Next: " + (nextIndex + 1) + "  · " + Math.round(d) + "m " + Direction.arrow(dx, dz, mc.player.getYRot());
			hud.setLines(hudLines, 2, mc.font);
		} else {
			hud.setLines(hudLines, 1, mc.font);
		}
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (shown == 0) {
			return;
		}
		CameraRenderState cam = ctx.levelState().cameraRenderState;
		camX = cam.pos.x;
		camY = cam.pos.y;
		camZ = cam.pos.z;
		PoseStack ps = ctx.poseStack();
		SubmitNodeCollector out = ctx.submitNodeCollector();
		boolean through = throughWalls.get();
		ps.pushPose();
		out.submitCustomGeometry(ps, WorldShapes.lines(through), geo);
		ps.popPose();
		Minecraft mc = Minecraft.getInstance();
		for (int i = 0; i < shown; i++) {
			if (label[i] == null) {
				continue;
			}
			double lx = px[i] + 0.5 - camX;
			double ly = py[i] + 1.6 - camY;
			double lz = pz[i] + 0.5 - camZ;
			double dist = Math.sqrt(lx * lx + ly * ly + lz * lz);
			if (dist > 24) { // far labels pulled closer so they stay readable
				double f = 24 / dist;
				lx *= f;
				ly *= f;
				lz *= f;
				dist = 24;
			}
			float scale = (float) Math.max(1, dist / 8);
			WorldShapes.label(ps, out, cam, mc.font, label[i], lx, ly, lz,
					i == shownNext ? nextColor.get() | 0xFF000000 : 0xFFFFFFFF, through, scale);
		}
	}

	private void drawShapes(PoseStack.Pose pose, VertexConsumer vc) {
		int n = shown;
		int c = color.get() | 0xFF000000;
		int lineC = (color.get() & 0x00FFFFFF) | 0xB0000000;
		if (tracer.get() && shownNext >= 0 && shownNext < n) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				Vec3 look = mc.player.getViewVector(1f);
				WorldShapes.line(pose, vc, nextColor.get() | 0xFF000000, 2f,
						(float) look.x, (float) look.y, (float) look.z,
						(float) (px[shownNext] + 0.5 - camX), (float) (py[shownNext] + 1.02 - camY), (float) (pz[shownNext] + 0.5 - camZ));
			}
		}
		for (int i = 0; i < n; i++) {
			if (!on[i]) {
				continue;
			}
			float x = (float) (px[i] - camX);
			float y = (float) (py[i] - camY);
			float z = (float) (pz[i] - camZ);
			boolean next = i == shownNext;
			WorldShapes.box(pose, vc, next ? nextColor.get() | 0xFF000000 : c, next ? 3.5f : 2.5f,
					x - 0.002f, y - 0.002f, z - 0.002f, x + 1.002f, y + 1.002f, z + 1.002f);
			int j = (i + 1) % n;
			if (shownOrdered && lines.get() && on[j] && n > 1 && (i + 1 < n || n > 2)) {
				WorldShapes.line(pose, vc, lineC, 2f, x + 0.5f, y + 1.02f, z + 0.5f,
						(float) (px[j] + 0.5 - camX), (float) (py[j] + 1.02 - camY), (float) (pz[j] + 0.5 - camZ));
			}
		}
	}

	// ------------------------------------------------------------------ commands

	/** /polychrome route save <name>: keeps the current route under a name. */
	public String save(String name) {
		name = name.trim();
		if (name.isEmpty()) {
			return "Give the route a name: /polychrome route save <name>";
		}
		if (current.size() == 0) {
			return "Nothing to save yet: look at a block and press " + keyName() + " to mark it.";
		}
		boolean replaced = saved.containsKey(name) && saved.get(name) != current;
		if (!current.name.isEmpty() && !current.name.equalsIgnoreCase(name)) {
			current = current.copy(name); // "save as": the old one stays as it was
		}
		current.name = name;
		saved.put(name, current);
		changed();
		return (replaced ? "Replaced" : "Saved") + " route \"" + name + "\" (" + current.size() + " points). Changes to it are saved as you go.";
	}

	public String load(String name) {
		MiningRoute r = saved.get(name.trim());
		if (r == null) {
			return "No route called \"" + name.trim() + "\". /polychrome route list shows them.";
		}
		current = r;
		changed();
		String where = r.island.isEmpty() || r.island.equals(SkyblockContext.islandName()) ? "" : " It shows on " + r.island + ".";
		return "Loaded route \"" + r.name + "\" (" + r.size() + " points)." + where;
	}

	public String delete(String name) {
		MiningRoute r = saved.remove(name.trim());
		if (r == null) {
			return "No route called \"" + name.trim() + "\".";
		}
		if (current == r) {
			current = new MiningRoute();
		}
		changed();
		return "Deleted route \"" + r.name + "\".";
	}

	/** Starts an empty unsaved route (saved routes are kept). */
	public String newRoute() {
		current = new MiningRoute();
		changed();
		return "New route: look at a block and press " + keyName() + " to mark points.";
	}

	public String undo() {
		if (!current.removeLast()) {
			return "The route has no points.";
		}
		changed();
		return "Removed the last point (" + current.size() + " left).";
	}

	/** Saved route names (sorted). */
	public List<String> names() {
		return new ArrayList<>(saved.keySet());
	}

	public MiningRoute current() {
		return current;
	}

	public MiningRoute savedRoute(String name) {
		return saved.get(name);
	}

	/** Copies the current route to the clipboard (ColeWeight / Skyblocker format). */
	public String export(Minecraft mc) {
		if (current.size() == 0) {
			return "The route has no points to copy.";
		}
		mc.keyboardHandler.setClipboard(current.export());
		return "Copied " + current.size() + " points to the clipboard.";
	}

	/** Reads a route from the clipboard as a new unsaved route (or saved under {@code name}). */
	public String importClipboard(Minecraft mc, String name) {
		return importText(mc.keyboardHandler.getClipboard(), name);
	}

	/**
	 * Reads routes from any supported format (Skyblocker, Skytils, ColeWeight, x y z). One route
	 * becomes the current one (saved if named); several are all saved under their own names.
	 */
	public String importText(String text, String name) {
		RouteImport.Result res = RouteImport.read(text);
		if (!res.ok()) {
			return res.problem();
		}
		shaftLoaded = false;
		if (res.routes().size() == 1) {
			MiningRoute r = res.routes().get(0);
			fillWhere(r);
			String given = name != null && !name.isBlank() ? name : r.name;
			r.name = "";
			current = r;
			changed();
			if (given != null && !given.isBlank()) {
				return "Imported " + r.size() + " points. " + save(given);
			}
			return "Imported " + r.size() + " points (unsaved: /polychrome route save <name>).";
		}
		int points = 0;
		MiningRoute first = null;
		for (MiningRoute r : res.routes()) {
			fillWhere(r);
			String base = r.name.isBlank() ? "Imported" : r.name;
			String nm = base;
			for (int k = 2; saved.containsKey(nm); k++) {
				nm = base + " (" + k + ")";
			}
			r.name = nm;
			saved.put(nm, r);
			points += r.size();
			if (first == null) {
				first = r;
			}
		}
		current = first;
		changed();
		return "Imported " + res.routes().size() + " routes (" + points + " points). They're in /polychrome routes.";
	}

	/** An imported route with no island shows where you imported it. */
	private void fillWhere(MiningRoute r) {
		if (r.island.isEmpty()) {
			r.island = SkyblockContext.islandName();
		}
		if (r.area.isEmpty() && shaft != null && "Mineshaft".equals(r.island)) {
			r.area = shaft;
		}
	}

	private String keyName() {
		return markKey.isBound() ? InputConstants.Type.KEYSYM.getOrCreate(markKey.get()).getDisplayName().getString() : "the mark key";
	}

	// ------------------------------------------------------------------ smoke test

	/** Smoke test: pretend to be in a Mineshaft type (null = left it). */
	public void setShaftForTest(String code, Minecraft mc) {
		testShaftOn = code != null;
		testShaft = code;
		updateShaft(mc);
	}

	private String testShaft;
	private boolean testShaftOn;

	public int shownCount() {
		return shown;
	}

	public int nextForTest() {
		return shownNext;
	}

	public TextBoxElement hudForTest() {
		return hud;
	}
}
