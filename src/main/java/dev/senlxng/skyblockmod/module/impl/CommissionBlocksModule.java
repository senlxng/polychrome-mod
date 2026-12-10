package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.mining.MiningTab;
import dev.senlxng.skyblockmod.mining.OreBlocks;
import dev.senlxng.skyblockmod.mining.OreKind;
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
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Commission Blocks: outlines the blocks your unfinished commissions need (an Umber commission ->
 * Umber blocks, Onyx -> Onyx gemstones, ...), in the ore's colour. The commissions come from the
 * tab list, or from the Commissions menu (Emissary or Royal Pigeon) when the tab list doesn't show
 * them. Only blocks that touch air (the ones you can mine) are outlined.
 *
 * <p>Walls hide the outlines, unless the setting "Through walls [Use at Own Risk — Hypixel
 * Disallowed]" is on (off by default; asked for by the user, 0.5.5-alpha). The area around you is
 * swept a couple of slices per tick into a fixed-size list; drawing only reads that list.
 */
public final class CommissionBlocksModule extends Module implements TickListener, WorldRenderListener {
	private static final int MAX = 2000;
	private static final int SLICES_PER_TICK = 4;

	private final NumberSetting range = add(new NumberSetting(
			"range", "Range", "How far around you to look", 16, 6, 32, 2, " blocks"));
	private final ChoiceSetting style = add(new ChoiceSetting(
			"style", "Style", "One outline around each patch with a light tint inside, or a box on every block",
			0, "Area outline + tint", "Every block"));
	private final NumberSetting tint = add(new NumberSetting(
			"tint", "Tint", "How strong the colour on the blocks is (0 = none)", 22, 0, 60, 2, "%"));
	private final BooleanSetting throughWalls = add(new BooleanSetting(
			"through_walls", "Through walls [Use at Own Risk — Hypixel Disallowed]",
			"Show the outlines through other blocks. Seeing ores through walls counts as x-ray on Hypixel: you could be banned", false));

	/** What the commissions need right now (rebuilt when they change). */
	private final Set<OreKind> wanted = EnumSet.noneOf(OreKind.class);
	/** Read from the last Commissions menu, used while the tab list has no Commissions widget. */
	private final Set<OreKind> fromMenu = EnumSet.noneOf(OreKind.class);
	private boolean menuSeen;
	private String menuIsland = "";
	private int seenTab = -1;
	private final List<String> lore = new ArrayList<>();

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
	private RegionMesh drawMesh = new RegionMesh();
	private final RegionDraw region = new RegionDraw();
	private double camX;
	private double camY;
	private double camZ;
	private int ticks;
	private boolean testMode;
	private final net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer boxes = this::drawBoxes;
	private ClientLevel scanLevel;
	private final java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> isWanted = s -> {
		OreKind o = OreBlocks.of(s.getBlock());
		return o != null && wanted.contains(o);
	};
	private final dev.senlxng.skyblockmod.render.BlockScan.Visitor found = (x, y, z, s) -> {
		if (scanCount >= MAX) {
			return false;
		}
		int mask = RegionDraw.airMask(scanLevel, near, x, y, z);
		if (mask != 0) {
			int c = OreBlocks.of(s.getBlock()).color;
			scanMesh.add(x, y, z, c, mask);
			scanPos[scanCount] = BlockPos.asLong(x, y, z);
			scanColor[scanCount] = c;
			scanCount++;
		}
		return true;
	};
	private final java.util.function.ToIntFunction<net.minecraft.world.level.block.Block> oreColor = b -> {
		OreKind o = OreBlocks.of(b);
		return o == null ? 0 : o.color;
	};

	public CommissionBlocksModule() {
		super("commission_blocks", "Commission Blocks",
				"Outlines the ore or gemstone your commissions need (Umber, Tungsten, Onyx, ...)", Category.MINING);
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
		sliceX = 0;
		seenTab = -1;
	}

	@Override
	public void onTick(Minecraft mc) {
		MiningState.tick();
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || !(MiningState.onMiningIsland() || testMode)) {
			drawCount = 0;
			return;
		}
		if (++ticks % 10 == 0) {
			readMenu(mc);
		}
		updateWanted();
		if (wanted.isEmpty()) {
			drawCount = 0;
			scanCount = 0;
			sliceX = 0;
			scanMesh.clear();
			return;
		}
		if (sliceX == 0 && scanCount == 0) {
			BlockPos p = mc.player.blockPosition();
			cx = p.getX();
			cy = p.getY();
			cz = p.getZ();
			r = (int) Math.round(range.get());
		}
		int left = RegionDraw.prune(level, mc.player.blockPosition(), pos, near, drawPos, drawColor, drawCount, drawMesh, oreColor);
		if (left >= 0) {
			drawCount = left;
		}
		int side = r * 2 + 1;
		for (int k = 0; k < SLICES_PER_TICK && sliceX < side; k++, sliceX++) {
			int x = cx - r + sliceX;
			scanLevel = level;
			dev.senlxng.skyblockmod.render.BlockScan.slice(level, x, cy - r, cy + r, cz - r, cz + r, isWanted, found);
		}
		if (sliceX >= side) {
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

	/** From the tab list when it shows commissions, else from the last Commissions menu on this island. */
	private void updateWanted() {
		MiningTab tab = MiningState.tab();
		if (tab.commissionsSeen && !testMode) { // the smoke test checks the menu path
			if (MiningState.version() == seenTab) {
				return;
			}
			seenTab = MiningState.version();
			wanted.clear();
			for (MiningTab.Commission c : tab.commissions) {
				if (!c.done()) {
					OreKind.forCommission(c.name(), wanted);
				}
			}
			return;
		}
		seenTab = -1;
		if (menuSeen && !menuIsland.equals(SkyblockContext.islandName())) {
			menuSeen = false; // another island (or lobby): the old menu doesn't count
			fromMenu.clear();
		}
		wanted.clear();
		wanted.addAll(fromMenu);
	}

	/** In the Commissions menu (Emissary or Royal Pigeon): what each unfinished commission needs. */
	private void readMenu(Minecraft mc) {
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> scr)
				|| !scr.getTitle().getString().toLowerCase(java.util.Locale.ROOT).contains("commission")) {
			return;
		}
		Set<OreKind> found = EnumSet.noneOf(OreKind.class);
		boolean any = false;
		for (Slot slot : scr.getMenu().slots) {
			if (slot.container instanceof Inventory) {
				continue;
			}
			ItemStack st = slot.getItem();
			ItemLore l = st.isEmpty() ? null : st.get(DataComponents.LORE);
			if (l == null) {
				continue;
			}
			lore.clear();
			for (Component c : l.lines()) {
				lore.add(TextUtil.clean(c.getString()));
			}
			any |= OreKind.fromMenuItem(TextUtil.clean(st.getHoverName().getString()), lore, found);
		}
		if (any) {
			fromMenu.clear();
			fromMenu.addAll(found);
			menuSeen = true;
			menuIsland = SkyblockContext.islandName();
		}
	}


	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (drawCount == 0) {
			return;
		}
		if (style.index() == 0) {
			region.submit(ctx, drawMesh, throughWalls.get(), (int) Math.round(tint.get()));
			return;
		}
		Vec3 cp = ctx.levelState().cameraRenderState.pos;
		camX = cp.x;
		camY = cp.y;
		camZ = cp.z;
		PoseStack ps = ctx.poseStack();
		ps.pushPose();
		// Depth-tested unless the user turned on the risky through-walls setting
		ctx.submitNodeCollector().submitCustomGeometry(ps, WorldShapes.lines(throughWalls.get()), boxes);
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

	/** Blocks outlined after the last sweep (smoke test). */
	public int shownCount() {
		return drawCount;
	}

	/** What's outlined right now (smoke test). */
	public Set<OreKind> wantedForTest() {
		return wanted;
	}

	public void setTestMode(boolean v) {
		testMode = v;
		seenTab = -1;
	}
}
