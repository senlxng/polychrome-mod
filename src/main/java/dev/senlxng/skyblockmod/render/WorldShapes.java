package dev.senlxng.skyblockmod.render;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.Polychrome;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Shared 3D drawing for markers: line boxes, beams and floating labels.
 *
 * <p>Two styles. <b>Normal</b> is depth-tested: walls hide it (used for anything attached to
 * a mob or player). <b>Through walls</b> ignores the depth buffer; it is only used for
 * fixed <i>places</i> (waypoints you saved, coordinates a party member sent), never to show
 * mobs or players behind blocks.
 *
 * <p>Shapes are drawn later than they are submitted, so each one must keep its own colour:
 * use a {@link Marker} per thing on screen (modules keep a small pool and reuse them).
 */
public final class WorldShapes {
	public static final int FULL_BRIGHT = 0xF000F0;

	private static RenderType throughLines;

	private WorldShapes() {
	}

	/** Lines that ignore walls (vanilla lines pipeline with the depth test turned off). */
	public static RenderType throughWallLines() {
		if (throughLines == null) {
			try {
				RenderPipeline pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
						.withLocation(Identifier.fromNamespaceAndPath(Polychrome.MOD_ID, "pipeline/lines_through_walls"))
						.withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
						.build());
				throughLines = RenderType.create("polychrome_lines_through_walls", RenderSetup.builder(pipeline)
						.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
						.setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
						.createRenderSetup());
			} catch (Throwable t) {
				Polychrome.LOGGER.warn("Couldn't create the through-walls line style; waypoints will be depth-tested", t);
				throughLines = RenderTypes.lines();
			}
		}
		return throughLines;
	}

	public static RenderType lines(boolean throughWalls) {
		return throughWalls ? throughWallLines() : RenderTypes.lines();
	}

	/** One line segment with the given colour. */
	public static void line(PoseStack.Pose pose, VertexConsumer vc, int argb, float width,
			float x1, float y1, float z1, float x2, float y2, float z2) {
		float nx = x2 - x1;
		float ny = y2 - y1;
		float nz = z2 - z1;
		float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (len > 0) {
			nx /= len;
			ny /= len;
			nz /= len;
		}
		vc.addVertex(pose, x1, y1, z1).setColor(argb).setNormal(pose, nx, ny, nz).setLineWidth(width);
		vc.addVertex(pose, x2, y2, z2).setColor(argb).setNormal(pose, nx, ny, nz).setLineWidth(width);
	}

	/** The 12 edges of a box from (x1,y1,z1) to (x2,y2,z2). */
	public static void box(PoseStack.Pose p, VertexConsumer vc, int c, float w,
			float x1, float y1, float z1, float x2, float y2, float z2) {
		line(p, vc, c, w, x1, y1, z1, x2, y1, z1);
		line(p, vc, c, w, x2, y1, z1, x2, y1, z2);
		line(p, vc, c, w, x2, y1, z2, x1, y1, z2);
		line(p, vc, c, w, x1, y1, z2, x1, y1, z1);
		line(p, vc, c, w, x1, y2, z1, x2, y2, z1);
		line(p, vc, c, w, x2, y2, z1, x2, y2, z2);
		line(p, vc, c, w, x2, y2, z2, x1, y2, z2);
		line(p, vc, c, w, x1, y2, z2, x1, y2, z1);
		line(p, vc, c, w, x1, y1, z1, x1, y2, z1);
		line(p, vc, c, w, x2, y1, z1, x2, y2, z1);
		line(p, vc, c, w, x2, y1, z2, x2, y2, z2);
		line(p, vc, c, w, x1, y1, z2, x1, y2, z2);
	}

	/** Camera-facing text at (x, y, z) relative to the camera. */
	public static void label(PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, Font font,
			FormattedCharSequence text, double x, double y, double z, int color, boolean throughWalls, float scale) {
		ps.pushPose();
		ps.translate(x, y, z);
		ps.mulPose(cam.orientation);
		ps.scale(0.025f * scale, -0.025f * scale, 0.025f * scale);
		float w = font.width(text);
		out.submitText(ps, -w / 2f, 0, text, false,
				throughWalls ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL,
				FULL_BRIGHT, color, 0x40000000, 0);
		ps.popPose();
	}

	/**
	 * A waypoint marker: outline of the block it stands on plus a beam going up. Holds its own
	 * colour so several markers with different colours can be drawn in one frame.
	 */
	public static final class Marker implements SubmitNodeCollector.CustomGeometryRenderer {
		public int color = 0xFFFFFFFF;
		public float beamHeight = 40f;
		public boolean box = true;
		/** "Around here": a flat 3x3 outline on the ground instead of the block's outline. */
		public boolean area;

		@Override
		public void render(PoseStack.Pose pose, VertexConsumer vc) {
			if (box && area) {
				box(pose, vc, color, 2.5f, -1, 1, -1, 2, 1.1f, 2);
			} else if (box) {
				box(pose, vc, color, 2.5f, 0, 0, 0, 1, 1, 1);
			}
			if (beamHeight > 0) {
				// Four lines a little apart read as one thick beam from far away
				float a = 0.42f;
				float b = 0.58f;
				float top = 1 + beamHeight;
				line(pose, vc, color, 3f, 0.5f, 1, 0.5f, 0.5f, top, 0.5f);
				line(pose, vc, color, 2f, a, 1, a, a, top, a);
				line(pose, vc, color, 2f, b, 1, b, b, top, b);
				line(pose, vc, color, 2f, a, 1, b, a, top, b);
				line(pose, vc, color, 2f, b, 1, a, b, top, a);
			}
		}
	}
}
