package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.LocationListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.npc.NpcLocations;
import dev.senlxng.skyblockmod.npc.NpcNames;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Spec 4.4: marks NPCs you can see, remembers where NPCs are, and points at waypoints.
 *
 * <p><b>Line of sight only.</b> Every marker is drawn with depth-tested lines/text, so walls
 * hide it, and on top of that an NPC is only marked after a raycast from your eyes reaches
 * it (glass counts as see-through, walls and leaves don't). Nothing is ever drawn through
 * blocks.
 *
 * <p>Cheap: entities are scanned every 10 ticks and line of sight is checked every 5,
 * into fixed-size arrays; drawing only reads them.
 */
public final class NpcHighlightModule extends Module implements TickListener, WorldRenderListener, LocationListener {
	private static final int MAX_NPCS = 64;
	private static final int SCAN_TICKS = 10;
	private static final int SIGHT_TICKS = 5;
	private static final int FULL_BRIGHT = 0xF000F0;

	private final ChoiceSetting which = add(new ChoiceSetting(
			"which", "Which NPCs", "Mark every named NPC, or only the ones set as waypoints", 0,
			"All named NPCs", "Only waypoints"));
	private final ChoiceSetting style = add(new ChoiceSetting(
			"style", "Marker", "How NPCs are marked", 0, "Ring", "Diamond", "Both"));
	private final BooleanSetting labels = add(new BooleanSetting(
			"labels", "Floating label", "Show the NPC's name above the marker", false));
	private final NumberSetting range = add(new NumberSetting(
			"range", "Range", "Only mark NPCs this close", 32, 8, 64, 4, " blocks"));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Colour", "Marker colour", Theme.ACCENT));
	private final BooleanSetting learn = add(new BooleanSetting(
			"learn", "Remember NPC spots", "Save where you've seen NPCs, for /polychrome waypoint", true));
	private final BooleanSetting skyblockOnly = add(new BooleanSetting(
			"skyblock_only", "Only on SkyBlock", "Do nothing outside SkyBlock", true));

	private final TextBoxElement nav = addHud(new TextBoxElement("waypoint", "Waypoint", 0.5f, 0.16f,
			"Banker  42m ↗"));

	private final NpcLocations locations = new NpcLocations();

	// Tracked NPCs (rebuilt every SCAN_TICKS)
	private final Entity[] npcs = new Entity[MAX_NPCS];
	private final String[] names = new String[MAX_NPCS];
	private final FormattedCharSequence[] nameText = new FormattedCharSequence[MAX_NPCS];
	private final boolean[] visible = new boolean[MAX_NPCS];
	/** Height above the NPC's feet of its top name hologram (0 if it has none). */
	private final float[] holoTop = new float[MAX_NPCS];
	private int count;
	private float lastHoloTop;
	private int ticks;
	private final List<Entity> stands = new ArrayList<>();
	private final List<Entity> candidates = new ArrayList<>();

	private final String[] navBuf = new String[1];

	// Shapes are created once and read the current colour when drawn
	private int argb = Theme.ACCENT;
	private final SubmitNodeCollector.CustomGeometryRenderer ring = this::drawRing;
	private final SubmitNodeCollector.CustomGeometryRenderer diamond = this::drawDiamond;

	public NpcHighlightModule() {
		super("npc_highlight", "NPC Highlights",
				"Marks NPCs you can see (never through walls); the HUD arrow points at your nearest waypoint", Category.QUESTS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		clearTracked();
		nav.clear();
	}

	@Override
	public void onLocationChange(Island from, Island to) {
		clearTracked();
	}

	private void clearTracked() {
		java.util.Arrays.fill(npcs, null);
		java.util.Arrays.fill(names, null);
		java.util.Arrays.fill(nameText, null);
		count = 0;
	}

	// ------------------------------------------------------------------ data

	public NpcLocations locations() {
		return locations;
	}

	/** Island key for saved spots: the island name, or "" outside SkyBlock. */
	public static String islandKey() {
		if (!SkyblockContext.onSkyblock()) {
			return "";
		}
		Island i = SkyblockContext.island();
		return i == Island.UNKNOWN ? SkyblockContext.islandName() : i.displayName;
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("npcs", locations.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		locations.fromJson(in.get("npcs"));
	}

	private boolean active() {
		return !skyblockOnly.get() || SkyblockContext.onSkyblock();
	}

	// ------------------------------------------------------------------ tick

	@Override
	public void onTick(Minecraft mc) {
		ticks++;
		if (mc.level == null || mc.player == null || !active()) {
			if (count > 0) {
				clearTracked();
			}
			nav.clear();
			return;
		}
		if (ticks % SCAN_TICKS == 0) {
			scan(mc);
			updateWaypoints(mc);
		}
		if (ticks % SIGHT_TICKS == 0) {
			Vec3 eye = mc.gameRenderer.mainCamera().position();
			for (int i = 0; i < count; i++) {
				Entity e = npcs[i];
				visible[i] = e != null && !e.isRemoved() && inSight(mc, eye, e);
			}
		}
		if (locations.takeDirty()) {
			ConfigManager.markDirty(); // debounced, written off the main thread
		}
	}

	private void scan(Minecraft mc) {
		stands.clear();
		candidates.clear();
		double maxSq = range.get() * range.get();
		Vec3 me = mc.player.position();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof ArmorStand) {
				if (e.hasCustomName() && e.isCustomNameVisible() && e.distanceToSqr(me) < maxSq + 64) {
					stands.add(e);
				}
			} else if (e != mc.player && e.distanceToSqr(me) < maxSq && isNpcEntity(e)) {
				candidates.add(e);
			}
		}
		String island = islandKey();
		boolean onlyWaypoints = which.index() == 1;
		int n = 0;
		for (int c = 0; c < candidates.size() && n < MAX_NPCS; c++) {
			Entity e = candidates.get(c);
			String label = labelFor(e);
			if (label == null) {
				continue;
			}
			if (learn.get() && SkyblockContext.onSkyblock()) {
				locations.learn(label, island, e.getX(), e.getY(), e.getZ());
			}
			if (onlyWaypoints) {
				NpcLocations.Entry spot = locations.find(label, island);
				if (spot == null || !spot.waypoint) {
					continue;
				}
			}
			if (npcs[n] != e || !label.equals(names[n])) {
				visible[n] = false; // new entry: wait for its line-of-sight check
				nameText[n] = Component.literal(label).getVisualOrderText();
			}
			npcs[n] = e;
			names[n] = label;
			holoTop[n] = lastHoloTop;
			n++;
		}
		for (int i = n; i < count; i++) {
			npcs[i] = null;
			names[i] = null;
			nameText[i] = null;
		}
		count = n;
	}

	/** Hypixel NPCs are fake players (UUID version 2); villagers with a name tag count too. */
	private static boolean isNpcEntity(Entity e) {
		if (e instanceof Player p) {
			return NpcNames.isNpcUuid(p.getUUID());
		}
		return e instanceof AbstractVillager;
	}

	/**
	 * The NPC's name: the top-most name stand just above it, or its own visible name.
	 * Also remembers how high the highest hologram line is (in lastHoloTop).
	 */
	private String labelFor(Entity npc) {
		String best = null;
		double bestY = Double.NEGATIVE_INFINITY;
		double h = npc.getBbHeight();
		lastHoloTop = 0;
		for (Entity s : stands) {
			double dx = s.getX() - npc.getX();
			double dz = s.getZ() - npc.getZ();
			double dy = s.getY() - npc.getY();
			if (dx * dx + dz * dz > 0.6 * 0.6 || dy < h - 1.0 || dy > h + 2.5) {
				continue;
			}
			lastHoloTop = (float) Math.max(lastHoloTop, dy);
			String label = NpcNames.npcLabel(s.getCustomName().getString());
			if (label != null && s.getY() > bestY) {
				best = label;
				bestY = s.getY();
			}
		}
		if (best == null && npc.hasCustomName() && npc.isCustomNameVisible()) {
			best = NpcNames.npcLabel(npc.getCustomName().getString());
		}
		return best;
	}

	/** True if nothing solid is between the eye and the NPC's head or middle. */
	private static boolean inSight(Minecraft mc, Vec3 eye, Entity e) {
		return clear(mc, eye, e.getEyePosition())
				|| clear(mc, eye, e.position().add(0, e.getBbHeight() * 0.5, 0));
	}

	private static boolean clear(Minecraft mc, Vec3 from, Vec3 to) {
		HitResult hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
		return hit.getType() == HitResult.Type.MISS;
	}

	/** The HUD arrow to the nearest saved waypoint (the Waypoints module draws them in the world). */
	private void updateWaypoints(Minecraft mc) {
		String island = islandKey();
		Vec3 me = mc.player.position();
		NpcLocations.Entry nearest = null;
		double nearestSq = Double.MAX_VALUE;
		for (NpcLocations.Entry e : locations.all()) {
			if (!e.waypoint || !e.island.equalsIgnoreCase(island)) {
				continue;
			}
			double d = me.distanceToSqr(e.x, e.y, e.z);
			if (d < nearestSq) {
				nearestSq = d;
				nearest = e;
			}
		}
		if (nearest == null) {
			nav.clear();
			return;
		}
		// Arrow relative to where you look: ↑ ahead, → to your right...
		double dx = nearest.x - me.x;
		double dz = nearest.z - me.z;
		String arrow = dev.senlxng.skyblockmod.ui.Direction.arrow(dx, dz, mc.player.getYRot());
		navBuf[0] = nearest.name + "  " + Math.round(Math.sqrt(nearestSq)) + "m " + arrow;
		nav.accent = color.get();
		nav.setLines(navBuf, 1, mc.font);
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (count == 0 || !active()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		PoseStack ps = ctx.poseStack();
		SubmitNodeCollector out = ctx.submitNodeCollector();
		CameraRenderState cam = ctx.levelState().cameraRenderState;
		Vec3 cp = cam.pos;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		argb = color.get() | 0xFF000000;
		int st = style.index();
		Font font = mc.font;
		// Small bob so markers feel alive (one sine per frame)
		float bob = (float) Math.sin((System.nanoTime() / 1_000_000L % 2000L) / 2000.0 * Math.PI * 2) * 0.06f;

		for (int i = 0; i < count; i++) {
			Entity e = npcs[i];
			if (!visible[i] || e == null || e.isRemoved()) {
				continue; // not in line of sight: draw nothing at all
			}
			Vec3 p = e.getPosition(pt);
			double rx = p.x - cp.x;
			double ry = p.y - cp.y;
			double rz = p.z - cp.z;
			if (st == 0 || st == 2) {
				ps.pushPose();
				ps.translate(rx, ry + 0.05, rz);
				out.submitCustomGeometry(ps, RenderTypes.lines(), ring);
				ps.popPose();
			}
			double top = e.getBbHeight() + (st == 0 ? 0.6 : 1.0);
			if (st == 1 || st == 2) {
				ps.pushPose();
				ps.translate(rx, ry + top + bob, rz);
				ps.mulPose(cam.orientation);
				out.submitCustomGeometry(ps, RenderTypes.lines(), diamond);
				ps.popPose();
			}
			if (labels.get() && nameText[i] != null) {
				// Above the NPC's own name hologram (its tag floats ~0.5 above the stand), never on it
				double labelY = Math.max(top + 0.35, holoTop[i] + 0.9);
				drawLabel(ps, out, cam, font, nameText[i], rx, ry + labelY, rz, argb);
			}
		}
	}

	/** Depth-tested text facing the camera (DisplayMode.NORMAL: walls hide it). */
	private void drawLabel(PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, Font font,
			FormattedCharSequence text, double x, double y, double z, int textColor) {
		ps.pushPose();
		ps.translate(x, y, z);
		ps.mulPose(cam.orientation);
		ps.scale(0.025f, -0.025f, 0.025f);
		float w = font.width(text);
		out.submitText(ps, -w / 2f, 0, text, false, Font.DisplayMode.NORMAL, FULL_BRIGHT, textColor, 0x40000000, 0);
		ps.popPose();
	}

	private void line(PoseStack.Pose pose, VertexConsumer vc, float x1, float y1, float z1, float x2, float y2, float z2) {
		float nx = x2 - x1;
		float ny = y2 - y1;
		float nz = z2 - z1;
		float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (len > 0) {
			nx /= len;
			ny /= len;
			nz /= len;
		}
		vc.addVertex(pose, x1, y1, z1).setColor(argb).setNormal(pose, nx, ny, nz).setLineWidth(2f);
		vc.addVertex(pose, x2, y2, z2).setColor(argb).setNormal(pose, nx, ny, nz).setLineWidth(2f);
	}

	/** A flat circle around the NPC's feet. */
	private void drawRing(PoseStack.Pose pose, VertexConsumer vc) {
		int segments = 20;
		float r = 0.55f;
		for (int i = 0; i < segments; i++) {
			double a1 = Math.PI * 2 * i / segments;
			double a2 = Math.PI * 2 * (i + 1) / segments;
			line(pose, vc, (float) (Math.cos(a1) * r), 0, (float) (Math.sin(a1) * r),
					(float) (Math.cos(a2) * r), 0, (float) (Math.sin(a2) * r));
		}
	}

	/** A small diamond facing the camera, with a tick pointing down at the NPC. */
	private void drawDiamond(PoseStack.Pose pose, VertexConsumer vc) {
		float w = 0.16f;
		float h = 0.24f;
		line(pose, vc, 0, h, 0, w, 0, 0);
		line(pose, vc, w, 0, 0, 0, -h, 0);
		line(pose, vc, 0, -h, 0, -w, 0, 0);
		line(pose, vc, -w, 0, 0, 0, h, 0);
	}

	// ------------------------------------------------------------------ smoke test helpers

	/** How many NPCs are tracked and how many are in sight (smoke test). */
	public int trackedCount() {
		return count;
	}

	public int visibleCount() {
		int v = 0;
		for (int i = 0; i < count; i++) {
			if (visible[i]) {
				v++;
			}
		}
		return v;
	}

	public String trackedName(int i) {
		return names[i];
	}

	public boolean trackedVisible(int i) {
		return visible[i];
	}

	/** Lets the smoke test run outside SkyBlock. */
	public void setSkyblockOnly(boolean value) {
		skyblockOnly.set(value);
	}

	public void setLabels(boolean value) {
		labels.set(value);
	}
}
