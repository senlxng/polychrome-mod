package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.ui.Anim;
import dev.senlxng.skyblockmod.utilities.Etherwarp;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Etherwarp Preview (0.5.2-alpha): while you hold an Ether Transmission item (AOTV / AOTE with
 * Etherwarp merged, or the Etherwarp Conduit) and sneak, the block you would land on glows:
 * a translucent box with a brighter top face and a crisp outline, pink when you can land, red
 * when the two blocks above it are in the way. Only draws; never clicks or teleports.
 * Depth-tested like any block outline, so walls hide it.
 */
public final class EtherwarpModule extends Module implements TickListener, WorldRenderListener {
	private final BooleanSetting sneakOnly = add(new BooleanSetting("sneak_only", "Only while sneaking",
			"Show the landing block only while you sneak (Ether Transmission needs sneak)", true));
	private final ColorSetting validColor = add(new ColorSetting("valid_color", "Valid colour",
			"Colour when you can land there", 0xFFE85CC8));
	private final BooleanSetting showBlocked = add(new BooleanSetting("show_blocked", "Show when blocked",
			"Also show the block when there isn't room to stand on it", true));
	private final ColorSetting blockedColor = add(new ColorSetting("blocked_color", "Blocked colour",
			"Colour when the two blocks above it are in the way", 0xFFFF4040));
	private final NumberSetting fillOpacity = add(new NumberSetting("fill_opacity", "Fill opacity",
			"How strong the glowing fill is", 35, 10, 80, 5, "%"));
	private final BooleanSetting pulse = add(new BooleanSetting("pulse", "Pulse glow",
			"The glow breathes softly (steady with Reduce Motion)", true));

	private final BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
	private ClientLevel level;
	/** Passable = the ray and the player can go through it (air, liquids, plants, carpets...). */
	private final Etherwarp.World world = (x, y, z) -> {
		BlockState s = level.getBlockState(mpos.set(x, y, z));
		if (s.isAir() || s.is(BlockTags.WOOL_CARPETS)) {
			return true;
		}
		return s.getCollisionShape(level, mpos).isEmpty();
	};
	private final Etherwarp.Hit hit = new Etherwarp.Hit();

	private ItemStack lastStack;
	private int range; // 0 = not an Ether Transmission item
	private boolean show;
	private boolean testMode;

	// What the renderers draw this frame (relative to the camera)
	private float bx;
	private float by;
	private float bz;
	private int fillColor;
	private int topColor;
	private int lineColor;
	private final SubmitNodeCollector.CustomGeometryRenderer fillRenderer = this::drawFill;
	private final SubmitNodeCollector.CustomGeometryRenderer lineRenderer = this::drawLines;
	private int framesDrawn;

	public EtherwarpModule() {
		super("etherwarp", "Etherwarp Preview",
				"Highlights the block an AOTV / AOTE Ether Transmission would land you on (pink) or not (red)",
				Category.UTILITIES);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		lastStack = null;
		range = 0;
		show = false;
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) {
			show = false;
			return;
		}
		ItemStack held = p.getMainHandItem();
		if (held != lastStack) {
			lastStack = held; // read the item only when the stack object changes
			range = readRange(held);
		}
		show = range > 0 && (!sneakOnly.get() || p.isShiftKeyDown() || testMode);
	}

	/** Etherwarp range of an item, or 0 if it can't etherwarp. Runs only when the held stack changes. */
	static int readRange(ItemStack st) {
		if (st == null || st.isEmpty()) {
			return 0;
		}
		CustomData data = st.get(DataComponents.CUSTOM_DATA);
		CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
		List<String> lore = null;
		ItemLore il = st.get(DataComponents.LORE);
		if (il != null && !il.lines().isEmpty()) {
			lore = new ArrayList<>(il.lines().size());
			for (Component c : il.lines()) {
				lore.add(c.getString());
			}
		}
		String id = tag.getStringOr("id", "");
		if (!Etherwarp.isEtherItem(id, tag.getIntOr("ethermerge", 0), lore)) {
			return 0;
		}
		return Etherwarp.range(tag.contains("tuned_transmission"), tag.getIntOr("tuned_transmission", 0), lore);
	}

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (!show || p == null || mc.level == null) {
			hit.status = Etherwarp.Status.NONE;
			return;
		}
		level = mc.level;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double ex = Mth.lerp(pt, p.xo, p.getX());
		double ey = Mth.lerp(pt, p.yo, p.getY()) + p.getEyeHeight();
		double ez = Mth.lerp(pt, p.zo, p.getZ());
		float yaw = p.getViewYRot(pt) * Mth.DEG_TO_RAD;
		float pitch = p.getViewXRot(pt) * Mth.DEG_TO_RAD;
		double cosP = Mth.cos(pitch);
		Etherwarp.cast(ex, ey, ez, -Mth.sin(yaw) * cosP, -Mth.sin(pitch), Mth.cos(yaw) * cosP, range, world, hit);
		if (hit.status == Etherwarp.Status.NONE || (hit.status == Etherwarp.Status.BLOCKED && !showBlocked.get())) {
			return;
		}
		int base = (hit.status == Etherwarp.Status.VALID ? validColor.get() : blockedColor.get()) & 0xFFFFFF;
		float glow = 1f;
		if (pulse.get() && !Anim.reduced) {
			glow = 0.78f + 0.22f * Mth.sin((System.currentTimeMillis() % 1400L) / 1400f * Mth.TWO_PI);
		}
		float fill = (float) (fillOpacity.get() / 100.0) * glow;
		fillColor = alpha(fill) | base;
		topColor = alpha(Math.min(1f, fill * 1.6f)) | lighten(base, 0.35f);
		lineColor = alpha(Math.min(1f, 0.75f + 0.25f * glow)) | lighten(base, 0.2f);
		Vec3 cp = ctx.levelState().cameraRenderState.pos;
		bx = (float) (hit.x - cp.x);
		by = (float) (hit.y - cp.y);
		bz = (float) (hit.z - cp.z);
		PoseStack ps = ctx.poseStack();
		SubmitNodeCollector out = ctx.submitNodeCollector();
		// Both depth-tested: walls in front of the block hide it
		out.submitCustomGeometry(ps, RenderTypes.debugQuads(), fillRenderer);
		out.submitCustomGeometry(ps, RenderTypes.lines(), lineRenderer);
		framesDrawn++;
	}

	private static int alpha(float a) {
		return Math.round(Math.max(0f, Math.min(1f, a)) * 255) << 24;
	}

	private static int lighten(int rgb, float k) {
		int r = (rgb >> 16) & 0xFF;
		int g = (rgb >> 8) & 0xFF;
		int b = rgb & 0xFF;
		r += Math.round((255 - r) * k);
		g += Math.round((255 - g) * k);
		b += Math.round((255 - b) * k);
		return r << 16 | g << 8 | b;
	}

	private void drawFill(PoseStack.Pose pose, VertexConsumer vc) {
		float e = 0.004f;
		float x0 = bx - e;
		float y0 = by - e;
		float z0 = bz - e;
		float x1 = bx + 1 + e;
		float y1 = by + 1 + e;
		float z1 = bz + 1 + e;
		quad(pose, vc, fillColor, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1); // bottom
		quad(pose, vc, topColor, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0); // top: brighter
		quad(pose, vc, fillColor, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0); // north
		quad(pose, vc, fillColor, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1); // south
		quad(pose, vc, fillColor, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0); // west
		quad(pose, vc, fillColor, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1); // east
	}

	/** A quad drawn from both sides (the quad pipeline culls back faces). */
	static void quad(PoseStack.Pose pose, VertexConsumer vc, int c, float ax, float ay, float az, float bx, float by,
			float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
		vc.addVertex(pose, ax, ay, az).setColor(c);
		vc.addVertex(pose, bx, by, bz).setColor(c);
		vc.addVertex(pose, cx, cy, cz).setColor(c);
		vc.addVertex(pose, dx, dy, dz).setColor(c);
		vc.addVertex(pose, dx, dy, dz).setColor(c);
		vc.addVertex(pose, cx, cy, cz).setColor(c);
		vc.addVertex(pose, bx, by, bz).setColor(c);
		vc.addVertex(pose, ax, ay, az).setColor(c);
	}

	private void drawLines(PoseStack.Pose pose, VertexConsumer vc) {
		float e = 0.005f;
		WorldShapes.box(pose, vc, lineColor, 2.5f, bx - e, by - e, bz - e, bx + 1 + e, by + 1 + e, bz + 1 + e);
	}

	// ------------------------------------------------------------------ smoke test

	public void setTestMode(boolean v) {
		testMode = v;
		lastStack = null;
	}

	public Etherwarp.Status statusForTest() {
		return hit.status;
	}

	public int rangeForTest() {
		return range;
	}

	public int[] hitForTest() {
		return new int[] {hit.x, hit.y, hit.z};
	}

	public int framesDrawnForTest() {
		return framesDrawn;
	}
}
