package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.mining.Pickobulus;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.utilities.Etherwarp;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Pickobulus Preview (0.5.2): while you sneak holding a pickaxe or drill with Pickobulus, and the
 * ability is ready, the blocks the blast would reach glow where you're looking (one clean shape:
 * only the outside faces are drawn). Depth-tested, so walls hide it. Only works out the area every
 * other tick while those conditions hold; otherwise it costs one boolean check.
 */
public final class PickobulusModule extends Module implements TickListener, WorldRenderListener {
	private final NumberSetting radius = add(new NumberSetting("radius", "Blast radius",
			"How far the blast reaches from where it lands", 2, 1, Pickobulus.MAX_RADIUS, 1, " blocks"));
	private final NumberSetting range = add(new NumberSetting("range", "Throw range",
			"How far away the throw can land", 30, 5, 60, 5, " blocks"));
	private final ColorSetting color = add(new ColorSetting("color", "Colour", "Colour of the blast area", 0xFFFF7A2E));

	private final int[] ox = new int[Pickobulus.MAX_BLOCKS];
	private final int[] oy = new int[Pickobulus.MAX_BLOCKS];
	private final int[] oz = new int[Pickobulus.MAX_BLOCKS];
	private final int[] faces = new int[Pickobulus.MAX_BLOCKS];
	private int count;
	private int hx;
	private int hy;
	private int hz;
	private boolean show;
	private boolean testMode;
	private int ticks;

	private ClientLevel level;
	private final BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
	private final Etherwarp.World pass = (x, y, z) -> {
		BlockState s = level.getBlockState(mpos.set(x, y, z));
		return s.isAir() || s.is(BlockTags.WOOL_CARPETS) || s.getCollisionShape(level, mpos).isEmpty();
	};
	private final Pickobulus.World solid = (x, y, z) -> !pass.passable(x, y, z);
	private final Etherwarp.Hit hit = new Etherwarp.Hit();

	private float camX;
	private float camY;
	private float camZ;
	private int fillColor;
	private int lineColor;
	private final SubmitNodeCollector.CustomGeometryRenderer fillRenderer = this::drawFill;
	private final SubmitNodeCollector.CustomGeometryRenderer lineRenderer = this::drawLines;
	private PickaxeModule pickaxe;

	public PickobulusModule() {
		super("pickobulus", "Pickobulus Preview",
				"While sneaking with Pickobulus ready, shows the area the blast would mine", Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		show = false;
		count = 0;
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) {
			show = false;
			return;
		}
		if (pickaxe == null) {
			pickaxe = ModuleManager.byId("pickaxe") instanceof PickaxeModule pm ? pm : null;
		}
		boolean ready = testMode || (pickaxe != null && pickaxe.isEnabled() && pickaxe.holdingPickobulus()
				&& pickaxe.ability().remaining(System.nanoTime() / 1_000_000) <= 0);
		show = ready && (testMode || (p.isShiftKeyDown() && MiningState.onMiningIsland()));
		if (!show || (++ticks & 1) != 0) {
			return;
		}
		level = mc.level;
		float yaw = p.getYRot() * Mth.DEG_TO_RAD;
		float pitch = p.getXRot() * Mth.DEG_TO_RAD;
		double cosP = Mth.cos(pitch);
		Etherwarp.cast(p.getX(), p.getEyeY(), p.getZ(), -Mth.sin(yaw) * cosP, -Mth.sin(pitch), Mth.cos(yaw) * cosP,
				range.get(), pass, hit);
		if (hit.status == Etherwarp.Status.NONE) {
			count = 0;
			return;
		}
		hx = hit.x;
		hy = hit.y;
		hz = hit.z;
		count = Pickobulus.collect(hx, hy, hz, (int) Math.round(radius.get()), solid, ox, oy, oz, faces);
	}

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (!show || count == 0) {
			return;
		}
		Vec3 cp = ctx.levelState().cameraRenderState.pos;
		camX = (float) (hx - cp.x);
		camY = (float) (hy - cp.y);
		camZ = (float) (hz - cp.z);
		int rgb = color.get() & 0xFFFFFF;
		fillColor = 0x40000000 | rgb;
		lineColor = 0xD0000000 | rgb;
		PoseStack ps = ctx.poseStack();
		SubmitNodeCollector out = ctx.submitNodeCollector();
		out.submitCustomGeometry(ps, RenderTypes.debugQuads(), fillRenderer); // depth-tested
		out.submitCustomGeometry(ps, RenderTypes.lines(), lineRenderer);
		framesDrawn++;
	}

	private void drawFill(PoseStack.Pose pose, VertexConsumer vc) {
		float e = 0.003f;
		for (int i = 0; i < count; i++) {
			float x0 = camX + ox[i] - e;
			float y0 = camY + oy[i] - e;
			float z0 = camZ + oz[i] - e;
			float x1 = x0 + 1 + 2 * e;
			float y1 = y0 + 1 + 2 * e;
			float z1 = z0 + 1 + 2 * e;
			int f = faces[i];
			int c = fillColor;
			if ((f & Pickobulus.DOWN) != 0) {
				EtherwarpModule.quad(pose, vc, c, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
			}
			if ((f & Pickobulus.UP) != 0) {
				EtherwarpModule.quad(pose, vc, c, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
			}
			if ((f & Pickobulus.NORTH) != 0) {
				EtherwarpModule.quad(pose, vc, c, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
			}
			if ((f & Pickobulus.SOUTH) != 0) {
				EtherwarpModule.quad(pose, vc, c, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
			}
			if ((f & Pickobulus.WEST) != 0) {
				EtherwarpModule.quad(pose, vc, c, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
			}
			if ((f & Pickobulus.EAST) != 0) {
				EtherwarpModule.quad(pose, vc, c, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
			}
		}
	}

	/** Outline of the block it lands on (the centre of the blast). */
	private void drawLines(PoseStack.Pose pose, VertexConsumer vc) {
		float x0 = camX;
		float y0 = camY;
		float z0 = camZ;
		float x1 = x0 + 1;
		float y1 = y0 + 1;
		float z1 = z0 + 1;
		int c = lineColor;
		WorldShapes.line(pose, vc, c, 2f, x0, y0, z0, x1, y0, z0);
		WorldShapes.line(pose, vc, c, 2f, x1, y0, z0, x1, y0, z1);
		WorldShapes.line(pose, vc, c, 2f, x1, y0, z1, x0, y0, z1);
		WorldShapes.line(pose, vc, c, 2f, x0, y0, z1, x0, y0, z0);
		WorldShapes.line(pose, vc, c, 2f, x0, y1, z0, x1, y1, z0);
		WorldShapes.line(pose, vc, c, 2f, x1, y1, z0, x1, y1, z1);
		WorldShapes.line(pose, vc, c, 2f, x1, y1, z1, x0, y1, z1);
		WorldShapes.line(pose, vc, c, 2f, x0, y1, z1, x0, y1, z0);
		WorldShapes.line(pose, vc, c, 2f, x0, y0, z0, x0, y1, z0);
		WorldShapes.line(pose, vc, c, 2f, x1, y0, z0, x1, y1, z0);
		WorldShapes.line(pose, vc, c, 2f, x1, y0, z1, x1, y1, z1);
		WorldShapes.line(pose, vc, c, 2f, x0, y0, z1, x0, y1, z1);
	}

	// ------------------------------------------------------------------ smoke test
	private int framesDrawn;

	public void setTestMode(boolean v) {
		testMode = v;
		framesDrawn = 0;
	}

	public int blocksForTest() {
		return count;
	}

	public int framesDrawnForTest() {
		return framesDrawn;
	}
}
