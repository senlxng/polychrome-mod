package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.dungeon.DungeonMap;
import dev.senlxng.skyblockmod.dungeon.DungeonRun;
import dev.senlxng.skyblockmod.dungeon.DungeonState;
import dev.senlxng.skyblockmod.dungeon.RoomPrint;
import dev.senlxng.skyblockmod.dungeon.SecretStore;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;


/**
 * M16: secret spots in dungeon rooms, learned while you play, shown as small depth-tested
 * markers (never through walls). The per-room counts on the map come from Hypixel's
 * "3/7 Secrets" action bar ({@link DungeonState#actionBar}), with or without this module.
 *
 * <p>Learning: when the room's secret count goes up, the spot is saved: the chest, lever or
 * head you used in the last 3 seconds, or where you stand (items, bats). Rooms are recognised
 * by their blocks ({@link RoomPrint}), so spots land right in later runs however the room is
 * turned. Nothing is copied from other mods, and the module never clicks anything.
 *
 * <p>Off by default: Hypixel's view on secret helpers has changed before. Check the current
 * allowed-mods list before turning it on.
 */
public final class DungeonSecretsModule extends Module implements TickListener, MessageListener, WorldRenderListener {
	private static final int FULL_BRIGHT = 0xF000F0;
	private static final int GRID = DungeonMap.MAX_CELLS;
	private static final long PENDING_MS = 3_000;
	private static DungeonSecretsModule instance;

	private final BooleanSetting markers = add(new BooleanSetting(
			"markers", "Markers", "Small markers on learned secret spots you haven't collected this run (only when in view)", true));
	private final BooleanSetting labels = add(new BooleanSetting(
			"labels", "Labels", "Say what the secret is (Chest, Lever, Essence, Item / bat)", true));
	private final BooleanSetting learn = add(new BooleanSetting(
			"learn", "Learn new spots", "Save secret spots as you find them, for the next runs", true));
	private final NumberSetting range = add(new NumberSetting(
			"range", "Range", "Markers further away than this aren't drawn", 32, 8, 64, 1, " blocks"));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Marker colour", "Colour of the markers", 0xFFFF6EC7));

	private final SecretStore store = new SecretStore();
	/** Cells recognised this run (index cz * 6 + cx), null = not yet. */
	private final SecretStore.Match[] runCells = new SecretStore.Match[GRID * GRID];
	private int runSeen = -1;

	// The block used last (a secret candidate until the count goes up)
	private BlockPos pendingPos;
	private SecretStore.Kind pendingKind;
	private long pendingAt;

	private int tickCounter;
	private int argb;

	private final SubmitNodeCollector.CustomGeometryRenderer box = this::drawBox;
	private final FormattedCharSequence[] labelText = new FormattedCharSequence[SecretStore.Kind.values().length];

	public DungeonSecretsModule() {
		super("dungeon_secrets", "Dungeon Secrets",
				"Learns secret spots as you play and marks them (only in view, never through walls)", Category.DUNGEONS);
		for (SecretStore.Kind k : SecretStore.Kind.values()) {
			labelText[k.ordinal()] = Component.literal(k.label).getVisualOrderText();
		}
		if (instance == null) {
			instance = this;
			// Remember which block was used; never changes what happens (always PASS)
			UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
				if (instance != null && instance.isEnabled() && level.isClientSide() && DungeonState.inDungeon()) {
					instance.onUseBlock(hit.getBlockPos(), level.getBlockState(hit.getBlockPos()).getBlock());
				}
				return InteractionResult.PASS;
			});
		}
	}

	@Override
	protected void onEnable() {
		runSeen = -1;
	}

	// ------------------------------------------------------------------ world access

	/** The client world as {@link RoomPrint.Blocks}. */
	private static final class LevelBlocks implements RoomPrint.Blocks {
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		private final Minecraft mc;

		LevelBlocks(Minecraft mc) {
			this.mc = mc;
		}

		@Override
		public int id(int x, int y, int z) {
			return BuiltInRegistries.BLOCK.getId(mc.level.getBlockState(pos.set(x, y, z)).getBlock());
		}

		@Override
		public boolean loaded(int x, int z) {
			return mc.level.hasChunk(x >> 4, z >> 4);
		}
	}

	private static boolean inGrid(int cx, int cz) {
		return cx >= 0 && cz >= 0 && cx < GRID && cz < GRID;
	}

	/** The recognised cell at (cx, cz) for this run, recognising (or learning) it now if needed. */
	private SecretStore.Match cell(Minecraft mc, int cx, int cz) {
		if (!inGrid(cx, cz)) {
			return null;
		}
		int i = cz * GRID + cx;
		if (runCells[i] == null) {
			LevelBlocks b = new LevelBlocks(mc);
			runCells[i] = learn.get() ? store.findOrLearn(b, cx, cz) : store.find(b, cx, cz);
			if (runCells[i] != null && learn.get()) {
				ConfigManager.markDirty();
			}
		}
		return runCells[i];
	}

	// ------------------------------------------------------------------ events

	private void onUseBlock(BlockPos pos, Block block) {
		SecretStore.Kind kind = null;
		if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST) {
			kind = SecretStore.Kind.CHEST;
		} else if (block == Blocks.LEVER) {
			kind = SecretStore.Kind.LEVER;
		} else if (block == Blocks.PLAYER_HEAD || block == Blocks.PLAYER_WALL_HEAD) {
			kind = SecretStore.Kind.ESSENCE;
		}
		if (kind != null) {
			pendingPos = pos.immutable();
			pendingKind = kind;
			pendingAt = System.currentTimeMillis();
		}
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (!actionBar) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		int[] r = DungeonState.actionBar(mc, message); // shared: the map reads the same count
		if (r == null) {
			return;
		}
		SecretStore.Match here = cell(mc, RoomPrint.cellOf(mc.player.getX()), RoomPrint.cellOf(mc.player.getZ()));
		if (here != null) {
			store.setTotal(here, r[3]);
		}
		if (r[0] > 0) {
			secretFound(mc);
		}
	}

	/** The room's count went up: the last used block (if recent), else where the player stands. */
	private void secretFound(Minecraft mc) {
		BlockPos pos;
		SecretStore.Kind kind;
		if (pendingPos != null && System.currentTimeMillis() - pendingAt <= PENDING_MS) {
			pos = pendingPos;
			kind = pendingKind;
		} else {
			pos = mc.player.blockPosition();
			kind = SecretStore.Kind.ITEM;
		}
		pendingPos = null;
		DungeonRun.CURRENT.collect(pos.getX(), pos.getY(), pos.getZ());
		int cx = RoomPrint.cellOf(pos.getX());
		int cz = RoomPrint.cellOf(pos.getZ());
		SecretStore.Match m = cell(mc, cx, cz);
		if (learn.get() && m != null && store.addSecret(m, cx, cz, kind, pos.getX(), pos.getY(), pos.getZ())) {
			ConfigManager.markDirty();
		}
	}

	// ------------------------------------------------------------------ tick

	@Override
	public void onTick(Minecraft mc) {
		DungeonState.tick(mc);
		if (!DungeonState.inDungeon() || mc.player == null) {
			return;
		}
		if (runSeen != DungeonState.runNumber()) {
			runSeen = DungeonState.runNumber();
			java.util.Arrays.fill(runCells, null); // a new run: rooms are placed differently
		}
		if (++tickCounter < 10) {
			return;
		}
		tickCounter = 0;
		// Recognise the cells around the player while their blocks are loaded
		int pcx = RoomPrint.cellOf(mc.player.getX());
		int pcz = RoomPrint.cellOf(mc.player.getZ());
		for (int dz = -1; dz <= 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				cell(mc, pcx + dx, pcz + dz);
			}
		}
	}

	// ------------------------------------------------------------------ markers

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (!markers.get() || !DungeonState.inDungeon()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		PoseStack ps = ctx.poseStack();
		SubmitNodeCollector out = ctx.submitNodeCollector();
		CameraRenderState cam = ctx.levelState().cameraRenderState;
		Vec3 cp = cam.pos;
		double maxSq = range.get() * range.get();
		argb = color.get() | 0xFF000000;
		Font font = mc.font;
		DungeonRun run = DungeonRun.CURRENT;
		int drawn = 0;
		for (int i = 0; i < runCells.length; i++) {
			SecretStore.Match m = runCells[i];
			if (m == null || m.cell().secrets.isEmpty()) {
				continue;
			}
			int cx = i % GRID;
			int cz = i / GRID;
			for (SecretStore.Secret s : m.cell().secrets) {
				int[] w = SecretStore.worldPos(s, cx, cz, m.rotation());
				double rx = w[0] - cp.x;
				double ry = w[1] - cp.y;
				double rz = w[2] - cp.z;
				if (rx * rx + ry * ry + rz * rz > maxSq || run.isCollected(w[0], w[1], w[2])) {
					continue;
				}
				// Depth-tested lines and normal text only: walls hide them
				ps.pushPose();
				ps.translate(rx, ry, rz);
				out.submitCustomGeometry(ps, RenderTypes.lines(), box);
				ps.popPose();
				drawn++;
				if (labels.get()) {
					FormattedCharSequence text = labelText[s.kind().ordinal()];
					ps.pushPose();
					ps.translate(rx + 0.5, ry + 1.3, rz + 0.5);
					ps.mulPose(cam.orientation);
					ps.scale(0.02f, -0.02f, 0.02f);
					out.submitText(ps, -font.width(text) / 2f, 0, text, false, Font.DisplayMode.NORMAL, FULL_BRIGHT,
							argb, 0x40000000, 0);
					ps.popPose();
				}
			}
		}
		lastDrawn = drawn;
	}

	/** Markers drawn in the last frame (smoke test). */
	public int lastDrawn;

	/** An outline just outside the block (inside it, a chest's own model would hide it). */
	private void drawBox(PoseStack.Pose pose, VertexConsumer vc) {
		float a = -0.02f;
		float b = 1.02f;
		float[][] c = {{a, a, a}, {b, a, a}, {b, a, b}, {a, a, b}, {a, b, a}, {b, b, a}, {b, b, b}, {a, b, b}};
		int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
		for (int[] e : edges) {
			float[] p = c[e[0]];
			float[] q = c[e[1]];
			float nx = q[0] - p[0];
			float ny = q[1] - p[1];
			float nz = q[2] - p[2];
			float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
			vc.addVertex(pose, p[0], p[1], p[2]).setColor(argb).setNormal(pose, nx / len, ny / len, nz / len).setLineWidth(2f);
			vc.addVertex(pose, q[0], q[1], q[2]).setColor(argb).setNormal(pose, nx / len, ny / len, nz / len).setLineWidth(2f);
		}
	}

	// ------------------------------------------------------------------ saving

	@Override
	public void saveData(JsonObject out) {
		out.add("cells", store.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		store.fromJson(in.get("cells"));
	}

	// ------------------------------------------------------------------ smoke test

	public SecretStore storeForTest() {
		return store;
	}

	/** As if the player had used this block. */
	public void useBlockForTest(BlockPos pos) {
		Minecraft mc = Minecraft.getInstance();
		onUseBlock(pos, mc.level.getBlockState(pos).getBlock());
	}

	/** Forget this run's recognised cells (a new run). */
	public void newRunForTest() {
		java.util.Arrays.fill(runCells, null);
		DungeonRun.CURRENT.reset();
	}

	/** World positions of the markers that would be drawn now: {x, y, z} each. */
	public java.util.List<int[]> markerPositionsForTest() {
		java.util.List<int[]> out = new java.util.ArrayList<>();
		for (int i = 0; i < runCells.length; i++) {
			SecretStore.Match m = runCells[i];
			if (m == null) {
				continue;
			}
			for (SecretStore.Secret s : m.cell().secrets) {
				int[] w = SecretStore.worldPos(s, i % GRID, i / GRID, m.rotation());
				if (!DungeonRun.CURRENT.isCollected(w[0], w[1], w[2])) {
					out.add(w);
				}
			}
		}
		return out;
	}

	public SecretStore.Match cellForTest(int cx, int cz) {
		return cell(Minecraft.getInstance(), cx, cz);
	}

	public void clearForTest() {
		store.clear();
		java.util.Arrays.fill(runCells, null);
		ConfigManager.markDirty();
	}
}
