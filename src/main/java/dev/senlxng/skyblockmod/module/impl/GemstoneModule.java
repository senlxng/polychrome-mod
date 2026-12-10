package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.render.RegionDraw;
import dev.senlxng.skyblockmod.render.RegionMesh;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Outlines gemstone blocks near you in their gem's colour, only the ones you can see: a block
 * counts only if it touches air, and the outline is depth-tested (walls hide it). Nothing
 * through walls, no x-ray.
 *
 * <p>The area around you is scanned a couple of slices per tick (a full sweep about every
 * second) into a fixed-size list; drawing only reads that list.
 */
public final class GemstoneModule extends Module implements TickListener, WorldRenderListener {
	private static final int MAX = 1500;
	private static final int SLICES_PER_TICK = 4;

	private enum Gem {
		RUBY("Ruby", 0xFFFF3030, Blocks.STAINED_GLASS.red(), Blocks.STAINED_GLASS_PANE.red(), true),
		AMBER("Amber", 0xFFFF9A1A, Blocks.STAINED_GLASS.orange(), Blocks.STAINED_GLASS_PANE.orange(), true),
		SAPPHIRE("Sapphire", 0xFF40C8FF, Blocks.STAINED_GLASS.lightBlue(), Blocks.STAINED_GLASS_PANE.lightBlue(), true),
		JADE("Jade", 0xFF7CFF40, Blocks.STAINED_GLASS.lime(), Blocks.STAINED_GLASS_PANE.lime(), true),
		AMETHYST("Amethyst", 0xFFB050FF, Blocks.STAINED_GLASS.purple(), Blocks.STAINED_GLASS_PANE.purple(), true),
		TOPAZ("Topaz", 0xFFFFF040, Blocks.STAINED_GLASS.yellow(), Blocks.STAINED_GLASS_PANE.yellow(), true),
		JASPER("Jasper", 0xFFFF50D0, Blocks.STAINED_GLASS.magenta(), Blocks.STAINED_GLASS_PANE.magenta(), true),
		OPAL("Opal", 0xFFFFFFFF, Blocks.STAINED_GLASS.white(), Blocks.STAINED_GLASS_PANE.white(), false),
		ONYX("Onyx", 0xFF505050, Blocks.STAINED_GLASS.black(), Blocks.STAINED_GLASS_PANE.black(), true),
		AQUAMARINE("Aquamarine", 0xFF3060FF, Blocks.STAINED_GLASS.blue(), Blocks.STAINED_GLASS_PANE.blue(), true),
		CITRINE("Citrine", 0xFFC08040, Blocks.STAINED_GLASS.brown(), Blocks.STAINED_GLASS_PANE.brown(), true),
		PERIDOT("Peridot", 0xFF30A030, Blocks.STAINED_GLASS.green(), Blocks.STAINED_GLASS_PANE.green(), true);

		final String label;
		final int color;
		final Block block;
		final Block pane;
		final boolean onByDefault;

		Gem(String label, int color, Block block, Block pane, boolean onByDefault) {
			this.label = label;
			this.color = color;
			this.block = block;
			this.pane = pane;
			this.onByDefault = onByDefault;
		}
	}

	private final NumberSetting range = add(new NumberSetting(
			"range", "Range", "How far around you to look", 16, 6, 32, 2, " blocks"));
	private final ChoiceSetting style = add(new ChoiceSetting(
			"style", "Style", "One outline around each patch with a light tint inside, or a box on every block",
			0, "Area outline + tint", "Every block"));
	private final NumberSetting tint = add(new NumberSetting(
			"tint", "Tint", "How strong the colour on the blocks is (0 = none)", 22, 0, 60, 2, "%"));
	private final BooleanSetting[] gemOn = new BooleanSetting[Gem.values().length];

	private final Map<Block, Gem> byBlock = new IdentityHashMap<>();
	// Being filled by the sweep / being drawn
	private long[] scanPos = new long[MAX];
	private int[] scanColor = new int[MAX];
	private int scanCount;
	private long[] drawPos = new long[MAX];
	private int[] drawColor = new int[MAX];
	private volatile int drawCount;
	private int sliceX;
	private int cx;
	private int cy;
	private int cz;
	private int r;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private final BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
	private RegionMesh scanMesh = new RegionMesh();
	private ClientLevel scanLevel;
	private final java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> isGem = s -> {
		Gem g = byBlock.get(s.getBlock());
		return g != null && gemOn[g.ordinal()].get();
	};
	private final dev.senlxng.skyblockmod.render.BlockScan.Visitor found = (x, y, z, s) -> {
		if (scanCount >= MAX) {
			return false;
		}
		int mask = RegionDraw.airMask(scanLevel, near, x, y, z);
		if (mask != 0) {
			int c = byBlock.get(s.getBlock()).color;
			scanMesh.add(x, y, z, c, mask);
			scanPos[scanCount] = BlockPos.asLong(x, y, z);
			scanColor[scanCount] = c;
			scanCount++;
		}
		return true;
	};
	private final java.util.function.ToIntFunction<net.minecraft.world.level.block.Block> gemColor = b -> {
		Gem g = byBlock.get(b);
		return g == null || !gemOn[g.ordinal()].get() ? 0 : g.color;
	};
	private RegionMesh drawMesh = new RegionMesh();
	private final RegionDraw region = new RegionDraw();
	private double camX;
	private double camY;
	private double camZ;
	private boolean testMode;
	private final SubmitNodeCollector.CustomGeometryRenderer boxes = this::drawBoxes;

	public GemstoneModule() {
		super("gemstones", "Gemstone Highlight", "Outlines gemstone blocks you can see, in their colour (no x-ray)",
				Category.MINING);
		for (Gem g : Gem.values()) {
			gemOn[g.ordinal()] = add(new BooleanSetting("gem_" + g.name().toLowerCase(java.util.Locale.ROOT), g.label,
					"Outline " + g.label + " blocks", g.onByDefault));
			byBlock.put(g.block, g);
			byBlock.put(g.pane, g);
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		drawMesh.clear();
		scanMesh.clear();
		drawCount = 0;
		scanCount = 0;
	}

	private boolean active() {
		if (testMode) {
			return true;
		}
		Island i = SkyblockContext.island();
		return i == Island.CRYSTAL_HOLLOWS || i == Island.MINESHAFT
				|| (i == Island.DWARVEN_MINES && SkyblockContext.zone().contains("Glacite"));
	}

	@Override
	public void onTick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || !active()) {
			drawCount = 0;
			return;
		}
		if (sliceX == 0 && scanCount == 0) {
			BlockPos p = mc.player.blockPosition();
			cx = p.getX();
			cy = p.getY();
			cz = p.getZ();
			r = (int) Math.round(range.get());
		}
		int left = RegionDraw.prune(level, mc.player.blockPosition(), pos, near, drawPos, drawColor, drawCount, drawMesh, gemColor);
		if (left >= 0) {
			drawCount = left;
		}
		int side = r * 2 + 1;
		for (int k = 0; k < SLICES_PER_TICK && sliceX < side; k++, sliceX++) {
			int x = cx - r + sliceX;
			scanLevel = level;
			dev.senlxng.skyblockmod.render.BlockScan.slice(level, x, cy - r, cy + r, cz - r, cz + r, isGem, found);
		}
		if (sliceX >= side) {
			// Sweep done: swap it in for drawing and start the next one
			long[] tp = drawPos;
			int[] tc = drawColor;
			drawPos = scanPos;
			drawColor = scanColor;
			drawCount = scanCount;
			scanPos = tp;
			scanColor = tc;
			scanCount = 0;
			sliceX = 0;
			scanMesh.build();
			RegionMesh tm = drawMesh;
			drawMesh = scanMesh;
			scanMesh = tm;
			scanMesh.clear();
		}
	}


	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (drawCount == 0) {
			return;
		}
		if (style.index() == 0) {
			region.submit(ctx, drawMesh, false, (int) Math.round(tint.get()));
			return;
		}
		Vec3 cp = ctx.levelState().cameraRenderState.pos;
		camX = cp.x;
		camY = cp.y;
		camZ = cp.z;
		PoseStack ps = ctx.poseStack();
		ps.pushPose();
		ctx.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.lines(), boxes); // depth-tested
		ps.popPose();
	}

	private void drawBoxes(PoseStack.Pose pose, VertexConsumer vc) {
		int n = drawCount;
		for (int i = 0; i < n; i++) {
			long p = drawPos[i];
			float x = (float) (BlockPos.getX(p) - camX);
			float y = (float) (BlockPos.getY(p) - camY);
			float z = (float) (BlockPos.getZ(p) - camZ);
			WorldShapes.box(pose, vc, drawColor[i], 2f, x + 0.003f, y + 0.003f, z + 0.003f, x + 0.997f, y + 0.997f, z + 0.997f);
		}
	}

	/** Blocks outlined after the last full sweep (smoke test). */
	public int shownCount() {
		return drawCount;
	}

	public void setTestMode(boolean v) {
		testMode = v;
	}
}
