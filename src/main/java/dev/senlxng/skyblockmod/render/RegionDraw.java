package dev.senlxng.skyblockmod.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a {@link RegionMesh}: the outside edges as lines and the faces touching air as a light
 * tint. The tint is always depth-tested; the lines can ignore walls only when the caller says so
 * (Commission Blocks' opt-in setting). Drawing only reads the mesh: no allocations.
 */
public final class RegionDraw {
	private static final float LIFT = 0.004f; // just off the block, so it isn't hidden in its face

	private RegionMesh mesh;
	private double camX;
	private double camY;
	private double camZ;
	private int tintAlpha;
	private float width = 2.5f;
	private final SubmitNodeCollector.CustomGeometryRenderer lines = this::lines;
	private final SubmitNodeCollector.CustomGeometryRenderer tint = this::tint;

	/** Which sides of the block touch air, as {@link RegionMesh} side bits (0 = none: buried). */
	public static int airMask(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.core.BlockPos.MutableBlockPos near,
			int x, int y, int z) {
		int m = 0;
		for (int s = 0; s < 6; s++) {
			if (level.getBlockState(near.set(x + RegionMesh.dx(s), y + RegionMesh.dy(s), z + RegionMesh.dz(s))).isAir()) {
				m |= 1 << s;
			}
		}
		return m;
	}

	/**
	 * Drops blocks near {@code me} that no longer have their colour (mined, or turned to bedrock) and
	 * rebuilds the mesh, so a broken block loses its outline the same tick instead of at the next sweep.
	 * Returns the new count, or -1 if nothing changed.
	 */
	public static int prune(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.core.BlockPos me,
			net.minecraft.core.BlockPos.MutableBlockPos pos, net.minecraft.core.BlockPos.MutableBlockPos near,
			long[] at, int[] color, int n, RegionMesh mesh, java.util.function.ToIntFunction<net.minecraft.world.level.block.Block> colorOf) {
		int kept = 0;
		for (int i = 0; i < n; i++) {
			long p = at[i];
			int dx = net.minecraft.core.BlockPos.getX(p) - me.getX();
			int dy = net.minecraft.core.BlockPos.getY(p) - me.getY();
			int dz = net.minecraft.core.BlockPos.getZ(p) - me.getZ();
			if (dx * dx + dy * dy + dz * dz <= 64 && colorOf.applyAsInt(level.getBlockState(pos.set(p)).getBlock()) != color[i]) {
				continue;
			}
			at[kept] = p;
			color[kept] = color[i];
			kept++;
		}
		if (kept == n) {
			return -1;
		}
		mesh.clear();
		for (int i = 0; i < kept; i++) {
			long p = at[i];
			int x = net.minecraft.core.BlockPos.getX(p), y = net.minecraft.core.BlockPos.getY(p), z = net.minecraft.core.BlockPos.getZ(p);
			int mask = airMask(level, near, x, y, z);
			if (mask != 0) {
				mesh.add(x, y, z, color[i], mask);
			}
		}
		mesh.build();
		return kept;
	}

	/** Queues the mesh for this frame. {@code tintPercent} 0 = no tint. */
	public void submit(LevelRenderContext ctx, RegionMesh m, boolean throughWalls, int tintPercent) {
		if (m == null || m.edges == 0) {
			return;
		}
		mesh = m;
		Vec3 cp = ctx.levelState().cameraRenderState.pos;
		camX = cp.x;
		camY = cp.y;
		camZ = cp.z;
		tintAlpha = Math.max(0, Math.min(255, Math.round(tintPercent * 2.55f)));
		PoseStack ps = ctx.poseStack();
		ps.pushPose();
		if (tintAlpha > 0) {
			ctx.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.debugQuads(), tint);
		}
		ctx.submitNodeCollector().submitCustomGeometry(ps, WorldShapes.lines(throughWalls), lines);
		ps.popPose();
	}

	private void lines(PoseStack.Pose pose, VertexConsumer vc) {
		RegionMesh m = mesh;
		int n = m.edges;
		for (int i = 0; i < n; i++) {
			int o = i * 6;
			int s = m.eSide[i];
			float ox = RegionMesh.dx(s) * LIFT;
			float oy = RegionMesh.dy(s) * LIFT;
			float oz = RegionMesh.dz(s) * LIFT;
			WorldShapes.line(pose, vc, m.eColor[i] | 0xFF000000, width,
					(float) (m.e[o] - camX) + ox, (float) (m.e[o + 1] - camY) + oy, (float) (m.e[o + 2] - camZ) + oz,
					(float) (m.e[o + 3] - camX) + ox, (float) (m.e[o + 4] - camY) + oy, (float) (m.e[o + 5] - camZ) + oz);
		}
	}

	private void tint(PoseStack.Pose pose, VertexConsumer vc) {
		RegionMesh m = mesh;
		int n = m.faces;
		for (int i = 0; i < n; i++) {
			int c = (m.fColor[i] & 0x00FFFFFF) | (tintAlpha << 24);
			int s = m.fSide[i];
			float x0 = (float) (m.fx[i] - camX);
			float y0 = (float) (m.fy[i] - camY);
			float z0 = (float) (m.fz[i] - camZ);
			float x1 = x0 + 1;
			float y1 = y0 + 1;
			float z1 = z0 + 1;
			float l = LIFT;
			switch (s) {
				case 0 -> quad(pose, vc, c, x0, y0 - l, z0, x1, y0 - l, z0, x1, y0 - l, z1, x0, y0 - l, z1);
				case 1 -> quad(pose, vc, c, x0, y1 + l, z0, x0, y1 + l, z1, x1, y1 + l, z1, x1, y1 + l, z0);
				case 2 -> quad(pose, vc, c, x0, y0, z0 - l, x0, y1, z0 - l, x1, y1, z0 - l, x1, y0, z0 - l);
				case 3 -> quad(pose, vc, c, x0, y0, z1 + l, x1, y0, z1 + l, x1, y1, z1 + l, x0, y1, z1 + l);
				case 4 -> quad(pose, vc, c, x0 - l, y0, z0, x0 - l, y0, z1, x0 - l, y1, z1, x0 - l, y1, z0);
				default -> quad(pose, vc, c, x1 + l, y0, z0, x1 + l, y1, z0, x1 + l, y1, z1, x1 + l, y0, z1);
			}
		}
	}

	/** A quad seen from both sides (the quad pipeline culls back faces). */
	private static void quad(PoseStack.Pose p, VertexConsumer vc, int c, float ax, float ay, float az, float bx, float by,
			float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
		vc.addVertex(p, ax, ay, az).setColor(c);
		vc.addVertex(p, bx, by, bz).setColor(c);
		vc.addVertex(p, cx, cy, cz).setColor(c);
		vc.addVertex(p, dx, dy, dz).setColor(c);
		vc.addVertex(p, dx, dy, dz).setColor(c);
		vc.addVertex(p, cx, cy, cz).setColor(c);
		vc.addVertex(p, bx, by, bz).setColor(c);
		vc.addVertex(p, ax, ay, az).setColor(c);
	}
}
