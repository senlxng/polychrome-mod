package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Anim;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Dwarven Carpets (0.5.2-alpha): carpets in the Dwarven Mines that lie near Mithril or ores
 * glow red on all sides (a translucent box a little bigger than the carpet, with bright edges). The area around you is swept a few slices per tick
 * into a fixed array (swapped in when a sweep is done, like Gemstone Highlight), so no tick
 * scans everything and nothing is allocated. Drawn depth-tested: walls hide it.
 */
public final class DwarvenCarpetsModule extends Module implements TickListener, WorldRenderListener {
	private static final int MAX = 2048;
	private static final int SLICES_PER_TICK = 1; // ~2.5 s per sweep at range 24: carpets never move
	/** Carpets are on floors: look this far up and down (less than the sideways range). */
	private static final int MAX_DY = 8;

	private final ChoiceSetting which = add(new ChoiceSetting("which", "Which carpets",
			"Every carpet, or only red ones", 0, "All carpets", "Red carpets only"));
	private final ColorSetting color = add(new ColorSetting("color", "Glow colour", "Colour of the glow", 0xFFFF2436));
	private final NumberSetting range = add(new NumberSetting("range", "Range", "How far around you", 24, 8, 48, 4, " blocks"));
	private final NumberSetting strength = add(new NumberSetting("strength", "Glow strength",
			"How strong the glow is", 55, 15, 100, 5, "%"));
	private final BooleanSetting pulse = add(new BooleanSetting("pulse", "Pulse",
			"The glow breathes softly (steady with Reduce Motion)", true));
	private final BooleanSetting nearOres = add(new BooleanSetting("near_ores", "Near Mithril / ores only",
			"Only carpets within 3 blocks of Mithril, Titanium, ores, ore blocks or gemstone glass", true));

	/** Mithril (all its looks), Titanium, every vanilla ore and ore block. Built once. */
	private static final java.util.Set<Block> NEAR_BLOCKS = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

	static {
		java.util.Collections.addAll(NEAR_BLOCKS,
				Blocks.DYED_TERRACOTTA.cyan(), Blocks.WOOL.gray(), Blocks.WOOL.lightBlue(),
				Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.POLISHED_DIORITE,
				Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
				Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
				Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
				Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
				Blocks.NETHER_QUARTZ_ORE, Blocks.COAL_BLOCK, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.LAPIS_BLOCK,
				Blocks.REDSTONE_BLOCK, Blocks.EMERALD_BLOCK, Blocks.DIAMOND_BLOCK);
	}

	private final BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();

	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private long[] scanPos = new long[MAX];
	private int scanCount;
	private long[] drawPos = new long[MAX];
	private int drawCount;
	private int sliceX;
	private int cx;
	private int cy;
	private int cz;
	private int r;
	private boolean testMode;

	private double camX;
	private double camY;
	private double camZ;
	private int baseColor;
	private int rimColor;
	private final SubmitNodeCollector.CustomGeometryRenderer quads = this::drawQuads;
	private final SubmitNodeCollector.CustomGeometryRenderer rims = this::drawRims;

	public DwarvenCarpetsModule() {
		super("dwarven_carpets", "Dwarven Carpets",
				"Carpets near Mithril / ores in the Dwarven Mines glow red on all sides (walls hide it)", Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		drawCount = 0;
		scanCount = 0;
		sliceX = 0;
	}

	private boolean active() {
		return testMode || SkyblockContext.island() == Island.DWARVEN_MINES;
	}

	private boolean redOnly;
	private Block red;
	private ClientLevel scanLevel;
	private final java.util.function.Predicate<BlockState> isCarpet = s -> redOnly ? s.getBlock() == red : s.is(BlockTags.WOOL_CARPETS);
	private final dev.senlxng.skyblockmod.render.BlockScan.Visitor found = (x, y, z, s) -> {
		if (scanCount >= MAX) {
			return false;
		}
		if (!nearOres.get() || nearMithrilOrOre(scanLevel, x, y, z)) {
			scanPos[scanCount++] = BlockPos.asLong(x, y, z);
		}
		return true;
	};

	@Override
	public void onTick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || !active()) {
			drawCount = 0;
			scanCount = 0;
			sliceX = 0;
			return;
		}
		if (sliceX == 0 && scanCount == 0) {
			BlockPos p = mc.player.blockPosition();
			cx = p.getX();
			cy = p.getY();
			cz = p.getZ();
			r = (int) Math.round(range.get());
		}
		redOnly = which.index() == 1;
		red = Blocks.CARPET.red();
		scanLevel = level;
		int side = r * 2 + 1;
		int dy = Math.min(r, MAX_DY);
		for (int k = 0; k < SLICES_PER_TICK && sliceX < side; k++, sliceX++) {
			int x = cx - r + sliceX;
			dev.senlxng.skyblockmod.render.BlockScan.slice(level, x, cy - dy, cy + dy, cz - r, cz + r, isCarpet, found);
		}
		if (sliceX >= side) {
			long[] t = drawPos; // sweep done: draw it, reuse the old array for the next sweep
			drawPos = scanPos;
			drawCount = scanCount;
			scanPos = t;
			scanCount = 0;
			sliceX = 0;
		}
	}

	/**
	 * True if Mithril, Titanium, an ore, an ore block or gemstone glass is within 3 blocks sideways
	 * and 2 up / down. Only runs for carpets; one reused position, stops at the first match.
	 */
	private boolean nearMithrilOrOre(ClientLevel level, int x, int y, int z) {
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -3; dx <= 3; dx++) {
				for (int dz = -3; dz <= 3; dz++) {
					Block b = level.getBlockState(near.set(x + dx, y + dy, z + dz)).getBlock();
					if (NEAR_BLOCKS.contains(b) || b instanceof net.minecraft.world.level.block.StainedGlassBlock
							|| b instanceof net.minecraft.world.level.block.StainedGlassPaneBlock) {
						return true;
					}
				}
			}
		}
		return false;
	}

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (drawCount == 0) {
			return;
		}
		Vec3 cp = ctx.levelState().cameraRenderState.pos;
		camX = cp.x;
		camY = cp.y;
		camZ = cp.z;
		float glow = 1f;
		if (pulse.get() && !Anim.reduced) {
			glow = 0.8f + 0.2f * Mth.sin((System.currentTimeMillis() % 2200L) / 2200f * Mth.TWO_PI);
		}
		float s = (float) (strength.get() / 100.0) * glow;
		int rgb = color.get() & 0xFFFFFF;
		baseColor = alpha(0.42f * s) | rgb; // translucent red glow on every side
		rimColor = alpha(Math.min(1f, 0.45f + 0.4f * s)) | rgb; // brighter edges
		PoseStack ps = ctx.poseStack();
		SubmitNodeCollector out = ctx.submitNodeCollector();
		out.submitCustomGeometry(ps, RenderTypes.debugQuads(), quads); // depth-tested
		out.submitCustomGeometry(ps, RenderTypes.lines(), rims); // depth-tested
	}

	private static int alpha(float a) {
		return Math.round(Math.max(0f, Math.min(1f, a)) * 255) << 24;
	}

	/** Glow box around a carpet: a little bigger than the 1/16 carpet so every side shows. */
	private static final float PAD = 0.02f;
	private static final float HEIGHT = 0.16f;

	private void drawQuads(PoseStack.Pose pose, VertexConsumer vc) {
		int n = drawCount;
		int c = baseColor;
		for (int i = 0; i < n; i++) {
			long p = drawPos[i];
			float x0 = (float) (BlockPos.getX(p) - camX) - PAD;
			float y0 = (float) (BlockPos.getY(p) - camY) - 0.002f;
			float z0 = (float) (BlockPos.getZ(p) - camZ) - PAD;
			float x1 = x0 + 1 + 2 * PAD;
			float y1 = y0 + HEIGHT;
			float z1 = z0 + 1 + 2 * PAD;
			EtherwarpModule.quad(pose, vc, c, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0); // top
			EtherwarpModule.quad(pose, vc, c, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1); // bottom
			EtherwarpModule.quad(pose, vc, c, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0); // north
			EtherwarpModule.quad(pose, vc, c, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1); // south
			EtherwarpModule.quad(pose, vc, c, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0); // west
			EtherwarpModule.quad(pose, vc, c, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1); // east
		}
	}

	private void drawRims(PoseStack.Pose pose, VertexConsumer vc) {
		int n = drawCount;
		int c = rimColor;
		for (int i = 0; i < n; i++) {
			long p = drawPos[i];
			float x0 = (float) (BlockPos.getX(p) - camX) - PAD;
			float y0 = (float) (BlockPos.getY(p) - camY) - 0.002f;
			float z0 = (float) (BlockPos.getZ(p) - camZ) - PAD;
			float x1 = x0 + 1 + 2 * PAD;
			float y1 = y0 + HEIGHT;
			float z1 = z0 + 1 + 2 * PAD;
			for (int k = 0; k < 2; k++) {
				float y = k == 0 ? y0 : y1;
				WorldShapes.line(pose, vc, c, 1.5f, x0, y, z0, x1, y, z0);
				WorldShapes.line(pose, vc, c, 1.5f, x1, y, z0, x1, y, z1);
				WorldShapes.line(pose, vc, c, 1.5f, x1, y, z1, x0, y, z1);
				WorldShapes.line(pose, vc, c, 1.5f, x0, y, z1, x0, y, z0);
			}
			WorldShapes.line(pose, vc, c, 1.5f, x0, y0, z0, x0, y1, z0);
			WorldShapes.line(pose, vc, c, 1.5f, x1, y0, z0, x1, y1, z0);
			WorldShapes.line(pose, vc, c, 1.5f, x1, y0, z1, x1, y1, z1);
			WorldShapes.line(pose, vc, c, 1.5f, x0, y0, z1, x0, y1, z1);
		}
	}

	// ------------------------------------------------------------------ smoke test

	public void setTestMode(boolean v) {
		testMode = v;
		drawCount = 0;
		scanCount = 0;
		sliceX = 0;
	}

	/** Carpets found by the last full sweep. */
	public int shownCount() {
		return drawCount;
	}
}
