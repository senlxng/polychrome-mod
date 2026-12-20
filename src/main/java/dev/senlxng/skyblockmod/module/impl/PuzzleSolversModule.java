package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.dungeon.puzzle.Boulder;
import dev.senlxng.skyblockmod.dungeon.puzzle.CreeperBeams;
import dev.senlxng.skyblockmod.dungeon.puzzle.IcePath;
import dev.senlxng.skyblockmod.dungeon.puzzle.IceFill;
import dev.senlxng.skyblockmod.dungeon.puzzle.Quiz;
import dev.senlxng.skyblockmod.dungeon.puzzle.TeleportMaze;
import dev.senlxng.skyblockmod.dungeon.puzzle.TicTacToe;
import dev.senlxng.skyblockmod.dungeon.puzzle.WaterBoard;
import dev.senlxng.skyblockmod.events.SkyblockCalendar;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * More dungeon puzzles, answers only (you still do every click and step yourself):
 * <ul>
 *   <li><b>Quiz</b>: the right option from a built-in answer list, in chat and the box.</li>
 *   <li><b>Tic-Tac-Toe</b>: the board is read from the map frames; the best square gets a
 *       green outline.</li>
 *   <li><b>Ice Fill</b>: a line over the ice that covers every block once.</li>
 *   <li><b>Creeper Beams</b>: the sea lantern pairs whose beam goes through the creeper,
 *       one colour per pair.</li>
 *   <li><b>Teleport Maze</b>: pads you used turn red; the likely exit pad turns green.</li>
 *   <li><b>Ice Path</b> (0.5.32): the silverfish's fewest-hits route to the gate, and which way
 *       to face for the next hit.</li>
 *   <li><b>Boulder</b> (0.5.32): the next button to press (searched, not a fixed table).</li>
 *   <li><b>Water Board</b> (0.5.32): the levers to flip for the next door colour.</li>
 * </ul>
 * Everything drawn is a fixed block (pads, lanterns, ice, the board) and is depth-tested:
 * nothing shows through walls, and no mob is highlighted.
 *
 * <p>The three 0.5.32 rooms are found from a chest with fixed blocks around it; the room
 * shapes, gate cell and Water Board lever table are facts published by other mods' solvers
 * (CREDITS.md), not checked by us on Hypixel yet.
 */
public final class PuzzleSolversModule extends Module implements MessageListener, TickListener, WorldRenderListener {
	private static final int MAX_BOXES = 96;
	private static final int MAX_LINES = 160;
	private static final int[] PAIR_COLORS = {0xFF40FF60, 0xFF40C8FF, 0xFFFF60D0, 0xFFFFE040, 0xFFFF8030, 0xFFB070FF};

	private final BooleanSetting quiz = add(new BooleanSetting("quiz", "Quiz", "Say which quiz answer is right", true));
	private final BooleanSetting ticTacToe = add(new BooleanSetting(
			"tic_tac_toe", "Tic-Tac-Toe", "Outline the best square", true));
	private final ChoiceSetting tttMark = add(new ChoiceSetting(
			"ttt_mark", "Your mark", "Which mark is yours (Auto: the side with fewer marks)", 0, "Auto", "X", "O"));
	private final BooleanSetting iceFill = add(new BooleanSetting(
			"ice_fill", "Ice Fill", "Draw a path over every ice block", true));
	private final BooleanSetting creeperBeams = add(new BooleanSetting(
			"creeper_beams", "Creeper Beams", "Show which sea lanterns go together", true));
	private final BooleanSetting teleportMaze = add(new BooleanSetting(
			"teleport_maze", "Teleport Maze", "Mark used pads and the likely exit", true));
	private final BooleanSetting icePathOn = add(new BooleanSetting(
			"ice_path", "Ice Path", "Show the silverfish's route to the gate", true));
	private final BooleanSetting boulderOn = add(new BooleanSetting(
			"boulder", "Boulder", "Show the next box button to press", true));
	private final BooleanSetting waterOn = add(new BooleanSetting(
			"water_board", "Water Board", "Show which levers to flip for the next door", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("puzzle_solvers", "Puzzle Solvers", 0.5f, 0.26f,
			"Quiz: ⓑ Pat", "Ice Fill: follow the line (24 blocks)"));
	private final String[] lines = new String[8];

	// What to draw (filled on ticks, drawn every frame)
	private final float[] boxPos = new float[MAX_BOXES * 6];
	private final int[] boxColor = new int[MAX_BOXES];
	private int boxCount;
	private final float[] linePos = new float[MAX_LINES * 6];
	private final int[] lineColor = new int[MAX_LINES];
	private int lineCount;
	private double camX;
	private double camY;
	private double camZ;
	private final SubmitNodeCollector.CustomGeometryRenderer shapes = this::drawShapes;

	// Quiz
	private String question;
	private String quizAnswer;
	// Tic-Tac-Toe
	private int tttBest = -1;
	private final BlockPos[] tttCells = new BlockPos[9];
	private final char[] board = new char[9];
	// Ice Fill
	private long iceKey;
	private List<int[]> icePath; // world x, z
	private int iceY;
	private boolean iceNoPath;
	// Creeper Beams
	private final List<BlockPos> lanterns = new ArrayList<>();
	private final List<double[]> lanternCentres = new ArrayList<>();
	private List<CreeperBeams.Pair> beamPairs = List.of();
	// Teleport Maze
	private final TeleportMaze maze = new TeleportMaze();
	private int padY;
	private double lastX = Double.NaN;
	private double lastZ;

	// Ice Path / Boulder / Water Board: the room's chest and which way the room faces
	private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
	private BlockPos iceChest;
	private Direction iceFacing;
	private List<int[]> iceRoute; // grid cells, silverfish first
	private boolean iceNoRoute;
	private BlockPos boulderChest;
	private Direction boulderFacing;
	private long boulderState = -1;
	private List<Boulder.Push> boulderPushes;
	private BlockPos waterChest;
	private Direction waterFacing;
	private int waterLayout = -1;
	private final BlockPos[] levers = new BlockPos[6];
	private int waterColor = -1;
	private int waterFlip;

	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private int ticks;
	private boolean testMode;

	public PuzzleSolversModule() {
		super("puzzle_solvers", "Puzzle Solvers",
				"Quiz, Tic-Tac-Toe, Ice Fill, Creeper Beams, Teleport Maze, Ice Path, Boulder and Water Board answers (you solve it)", Category.DUNGEONS);
	}

	@Override
	protected void onDisable() {
		reset();
	}

	private void reset() {
		hud.clear();
		question = null;
		quizAnswer = null;
		tttBest = -1;
		icePath = null;
		iceKey = 0;
		iceNoPath = false;
		beamPairs = List.of();
		lanterns.clear();
		maze.clear();
		lastX = Double.NaN;
		iceChest = null;
		iceRoute = null;
		iceNoRoute = false;
		boulderChest = null;
		boulderState = -1;
		boulderPushes = null;
		waterChest = null;
		waterLayout = -1;
		java.util.Arrays.fill(levers, null);
		waterColor = -1;
		boxCount = 0;
		lineCount = 0;
	}

	private boolean active() {
		return testMode || SkyblockContext.inDungeon();
	}

	// ---- Quiz ----

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || !quiz.get() || !active()) {
			return;
		}
		String line = TextUtil.clean(message.getString());
		if (Quiz.isQuestion(line)) {
			question = line.trim();
			quizAnswer = null;
			return;
		}
		if (question == null || Quiz.optionIndex(line) < 0) {
			return;
		}
		int year = SkyblockCalendar.at(System.currentTimeMillis()).year();
		if (Quiz.isRight(question, Quiz.optionText(line), year)) {
			quizAnswer = line.trim();
			Alerts.chat("Quiz: " + quizAnswer, ChatFormatting.GREEN);
		}
	}

	// ---- every tick ----

	@Override
	public void onTick(Minecraft mc) {
		ClientLevel level = mc.level;
		Player player = mc.player;
		if (level == null || player == null) {
			return;
		}
		if (!active()) {
			if (question != null || boxCount > 0 || lineCount > 0 || maze.hasPads() || hud.hasContent()) {
				reset();
			}
			return;
		}
		if (teleportMaze.get()) {
			trackTeleports(level, player); // every tick: a teleport is a one-tick jump
		}
		if (++ticks % 10 != 0) {
			return;
		}
		boxCount = 0;
		lineCount = 0;
		if (ticTacToe.get()) {
			ticTacToe(level, player);
		} else {
			tttBest = -1;
		}
		if (iceFill.get()) {
			iceFill(level, player);
		} else {
			icePath = null;
		}
		if (creeperBeams.get()) {
			creeperBeams(level, player, ticks % 40 == 0);
		} else {
			beamPairs = List.of();
		}
		if (teleportMaze.get()) {
			drawMaze();
		}
		if (icePathOn.get() || boulderOn.get() || waterOn.get()) {
			if (ticks % 40 == 0) {
				findRooms(level, player);
			}
			if (icePathOn.get() && iceChest != null) {
				icePath(level, player);
			}
			if (boulderOn.get() && boulderChest != null) {
				boulder(level);
			}
			if (waterOn.get() && waterChest != null) {
				waterBoard(level);
			}
		}
		updateHud(mc);
	}

	private void updateHud(Minecraft mc) {
		int n = 0;
		if (quizAnswer != null) {
			lines[n++] = "Quiz: " + quizAnswer;
		}
		if (tttBest >= 0) {
			lines[n++] = "Tic-Tac-Toe: click the green square";
		}
		if (icePath != null) {
			lines[n++] = "Ice Fill: follow the line (" + (icePath.size() - 1) + " blocks)";
		} else if (iceNoPath) {
			lines[n++] = "Ice Fill: no full path from here";
		}
		if (!beamPairs.isEmpty()) {
			lines[n++] = "Creeper Beams: " + beamPairs.size() + " pairs left";
		}
		if (maze.hasPads() && maze.likelyExit() >= 0) {
			lines[n++] = "Teleport Maze: green pad is the likely exit";
		}
		if (iceChest != null && icePathOn.get()) {
			if (iceRoute != null && iceRoute.size() > 1) {
				int d = IcePath.direction(iceRoute.get(0), iceRoute.get(1));
				lines[n++] = "Ice Path: " + (iceRoute.size() - 1) + (iceRoute.size() == 2 ? " hit" : " hits")
						+ ", face " + worldDir(iceFacing, d).getName() + " and hit it";
			} else if (iceRoute != null) {
				lines[n++] = "Ice Path: done";
			} else if (iceNoRoute) {
				lines[n++] = "Ice Path: no route to the gate from here";
			}
		}
		if (boulderChest != null && boulderOn.get() && boulderPushes != null) {
			lines[n++] = boulderPushes.isEmpty() ? "Boulder: the way is open"
					: "Boulder: " + boulderPushes.size() + (boulderPushes.size() == 1 ? " push" : " pushes")
							+ " left, press the green button";
		} else if (boulderChest != null && boulderOn.get() && boulderState >= 0) {
			lines[n++] = "Boulder: no solution found";
		}
		if (waterChest != null && waterOn.get()) {
			if (waterLayout < 0) {
				lines[n++] = "Water Board: layout not recognised";
			} else if (waterColor >= 0) {
				int flips = Integer.bitCount(waterFlip);
				lines[n++] = "Water Board: " + WaterBoard.COLORS[waterColor] + " door, "
						+ (flips == 0 ? "levers set, let the water run" : "flip the " + flips + " yellow lever" + (flips == 1 ? "" : "s"));
			}
		}
		if (n == 0) {
			hud.clear();
		} else {
			hud.setLines(lines, n, mc.font);
		}
	}

	// ---- Tic-Tac-Toe ----

	private void ticTacToe(ClientLevel level, Player player) {
		tttBest = -1;
		// The board: map frames on one wall; empty squares are buttons on that wall
		Direction facing = null;
		int minA = Integer.MAX_VALUE;
		int maxA = Integer.MIN_VALUE;
		int minY = Integer.MAX_VALUE;
		int maxY = Integer.MIN_VALUE;
		int plane = 0;
		for (Entity e : level.entitiesForRendering()) {
			if (!(e instanceof ItemFrame f) || e.distanceToSqr(player) > 16 * 16
					|| !(f.getItem().getItem() instanceof MapItem)) {
				continue;
			}
			BlockPos p = f.getPos();
			if (facing == null) {
				facing = f.getDirection();
				plane = planeOf(p, facing);
			} else if (f.getDirection() != facing || planeOf(p, facing) != plane) {
				continue;
			}
			minA = Math.min(minA, along(p, facing));
			maxA = Math.max(maxA, along(p, facing));
			minY = Math.min(minY, p.getY());
			maxY = Math.max(maxY, p.getY());
		}
		if (facing == null || facing.getAxis() == Direction.Axis.Y || maxA - minA > 2 || maxY - minY > 2) {
			return;
		}
		// Every cell in the 5x5 area around the frames that's a frame or a button
		int cells = 0;
		int[] cellA = new int[25];
		int[] cellY = new int[25];
		for (int a = maxA - 2; a <= minA + 2; a++) {
			for (int y = maxY - 2; y <= minY + 2; y++) {
				setPlane(pos, facing, plane, a, y);
				if (level.getBlockState(pos).getBlock() instanceof ButtonBlock || frameAt(level, pos, facing) != null) {
					cellA[cells] = a;
					cellY[cells] = y;
					cells++;
				}
			}
		}
		if (cells != 9) {
			return;
		}
		int a0 = Integer.MAX_VALUE;
		int yTop = Integer.MIN_VALUE;
		for (int i = 0; i < 9; i++) {
			a0 = Math.min(a0, cellA[i]);
			yTop = Math.max(yTop, cellY[i]);
		}
		for (int i = 0; i < 9; i++) {
			int col = cellA[i] - a0;
			int row = yTop - cellY[i];
			if (col > 2 || row > 2) {
				return; // not a 3x3 square
			}
			BlockPos p = setPlane(new BlockPos.MutableBlockPos(), facing, plane, cellA[i], cellY[i]).immutable();
			ItemFrame f = frameAt(level, p, facing);
			char mark = f == null ? ' ' : readMark(level, f.getItem());
			if (mark == '?') {
				return; // a map we can't read yet
			}
			board[row * 3 + col] = mark;
			tttCells[row * 3 + col] = p;
		}
		char me = switch (tttMark.index()) {
			case 1 -> 'X';
			case 2 -> 'O';
			default -> TicTacToe.toMove(board, 'X');
		};
		if (tttMark.index() == 0 || TicTacToe.toMove(board, me) == me) {
			tttBest = TicTacToe.bestMove(board, me);
		}
		if (tttBest >= 0) {
			BlockPos p = tttCells[tttBest];
			addBox(p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 1, p.getZ() + 1, 0xFF40FF60);
		}
	}

	/** X has ink in the middle of the map; O is a ring with an empty middle. '?' = can't read. */
	private char readMark(ClientLevel level, ItemStack map) {
		MapItemSavedData data = MapItem.getSavedData(map, level);
		if (data == null || data.colors == null || data.colors.length < 128 * 128) {
			return testMode ? 'O' : '?';
		}
		if (data.colors[64 * 128 + 64] != 0) {
			return 'X';
		}
		for (int i = 0; i < data.colors.length; i += 7) {
			if (data.colors[i] != 0) {
				return 'O';
			}
		}
		return '?';
	}

	private static ItemFrame frameAt(ClientLevel level, BlockPos p, Direction facing) {
		for (Entity e : level.getEntities((Entity) null, new net.minecraft.world.phys.AABB(p))) {
			if (e instanceof ItemFrame f && f.getDirection() == facing && f.getPos().equals(p)
					&& f.getItem().getItem() instanceof MapItem) {
				return f;
			}
		}
		return null;
	}

	private static int planeOf(BlockPos p, Direction d) {
		return d.getAxis() == Direction.Axis.X ? p.getX() : p.getZ();
	}

	private static int along(BlockPos p, Direction d) {
		return d.getAxis() == Direction.Axis.X ? p.getZ() : p.getX();
	}

	private static BlockPos.MutableBlockPos setPlane(BlockPos.MutableBlockPos m, Direction d, int plane, int a, int y) {
		return d.getAxis() == Direction.Axis.X ? m.set(plane, y, a) : m.set(a, y, plane);
	}

	// ---- Ice Fill ----

	private void iceFill(ClientLevel level, Player player) {
		BlockPos feet = player.blockPosition();
		int y = feet.getY() - 1;
		Block under = level.getBlockState(pos.set(feet.getX(), y, feet.getZ())).getBlock();
		int sx = feet.getX();
		int sz = feet.getZ();
		if (under != Blocks.ICE && under != Blocks.PACKED_ICE) {
			// Standing next to the puzzle: start on the nearest ice block
			double best = 99;
			boolean found = false;
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (level.getBlockState(pos.set(feet.getX() + dx, y, feet.getZ() + dz)).getBlock() == Blocks.ICE
							&& dx * dx + dz * dz < best) {
						best = dx * dx + dz * dz;
						sx = feet.getX() + dx;
						sz = feet.getZ() + dz;
						found = true;
					}
				}
			}
			if (!found) {
				icePath = null;
				iceNoPath = false;
				return;
			}
		}
		// Ice still to walk, joined to the start (at most 15 blocks away)
		final int r = 15;
		boolean[][] free = new boolean[r * 2 + 1][r * 2 + 1];
		int[] queue = new int[(r * 2 + 1) * (r * 2 + 1)];
		boolean[][] seen = new boolean[r * 2 + 1][r * 2 + 1];
		int head = 0;
		int tail = 0;
		queue[tail++] = r * (r * 2 + 1) + r;
		seen[r][r] = true;
		long key = (long) sx * 31 + sz * 17L + y;
		int count = 0;
		int[] dx = {1, -1, 0, 0};
		int[] dz = {0, 0, 1, -1};
		while (head < tail) {
			int c = queue[head++];
			int gx = c / (r * 2 + 1);
			int gz = c % (r * 2 + 1);
			for (int d = 0; d < 4; d++) {
				int nx = gx + dx[d];
				int nz = gz + dz[d];
				if (nx < 0 || nz < 0 || nx > r * 2 || nz > r * 2 || seen[nx][nz]) {
					continue;
				}
				seen[nx][nz] = true;
				if (level.getBlockState(pos.set(sx - r + nx, y, sz - r + nz)).getBlock() == Blocks.ICE) {
					free[nx][nz] = true;
					count++;
					key = key * 1_000_003L + nx * 64L + nz;
					queue[tail++] = nx * (r * 2 + 1) + nz;
				}
			}
		}
		if (count == 0) {
			icePath = null;
			iceNoPath = false;
			return;
		}
		if (key != iceKey) {
			iceKey = key;
			List<int[]> grid = IceFill.solve(free, r, r);
			iceNoPath = grid == null;
			if (grid == null) {
				icePath = null;
			} else {
				List<int[]> world = new ArrayList<>(grid.size());
				for (int[] g : grid) {
					world.add(new int[] {sx - r + g[0], sz - r + g[1]});
				}
				icePath = world;
				iceY = y;
			}
		}
		if (icePath != null) {
			float top = iceY + 1.06f;
			for (int i = 1; i < icePath.size(); i++) {
				int[] a = icePath.get(i - 1);
				int[] b = icePath.get(i);
				addLine(a[0] + 0.5f, top, a[1] + 0.5f, b[0] + 0.5f, top, b[1] + 0.5f, 0xFF60E0FF);
			}
			int[] end = icePath.get(icePath.size() - 1);
			addBox(end[0] + 0.2f, top - 0.05f, end[1] + 0.2f, end[0] + 0.8f, top + 0.05f, end[1] + 0.8f, 0xFF40FF60);
		}
	}

	// ---- Creeper Beams ----

	private void creeperBeams(ClientLevel level, Player player, boolean rescan) {
		Creeper creeper = null;
		for (Entity e : level.entitiesForRendering()) {
			if (e instanceof Creeper c && e.distanceToSqr(player) < 24 * 24) {
				creeper = c;
				break;
			}
		}
		if (creeper == null) {
			beamPairs = List.of();
			lanterns.clear();
			return;
		}
		Vec3 c = creeper.getBoundingBox().getCenter();
		if (rescan || lanterns.isEmpty()) {
			lanterns.clear();
			lanternCentres.clear();
			BlockPos cp = creeper.blockPosition();
			for (int x = -15; x <= 15; x++) {
				for (int z = -15; z <= 15; z++) {
					for (int y = -6; y <= 12 && lanterns.size() < 64; y++) {
						if (level.getBlockState(pos.set(cp.getX() + x, cp.getY() + y, cp.getZ() + z)).getBlock() == Blocks.SEA_LANTERN) {
							lanterns.add(pos.immutable());
							lanternCentres.add(new double[] {pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5});
						}
					}
				}
			}
			beamPairs = CreeperBeams.pairs(lanternCentres, c.x, c.y, c.z);
		}
		for (int i = 0; i < beamPairs.size(); i++) {
			int color = PAIR_COLORS[i % PAIR_COLORS.length];
			BlockPos a = lanterns.get(beamPairs.get(i).a());
			BlockPos b = lanterns.get(beamPairs.get(i).b());
			addBox(a.getX() - 0.02f, a.getY() - 0.02f, a.getZ() - 0.02f, a.getX() + 1.02f, a.getY() + 1.02f, a.getZ() + 1.02f, color);
			addBox(b.getX() - 0.02f, b.getY() - 0.02f, b.getZ() - 0.02f, b.getX() + 1.02f, b.getY() + 1.02f, b.getZ() + 1.02f, color);
			addLine(a.getX() + 0.5f, a.getY() + 0.5f, a.getZ() + 0.5f, b.getX() + 0.5f, b.getY() + 0.5f, b.getZ() + 0.5f, color);
		}
	}

	// ---- Teleport Maze ----

	private void trackTeleports(ClientLevel level, Player player) {
		double x = player.getX();
		double z = player.getZ();
		if (!maze.hasPads()) {
			if (ticks % 20 == 0 && onPad(level, player.blockPosition())) {
				BlockPos f = player.blockPosition();
				padY = level.getBlockState(f).getBlock() == Blocks.END_PORTAL_FRAME ? f.getY() : f.getY() - 1;
				for (int dx = -20; dx <= 20; dx++) {
					for (int dz = -20; dz <= 20; dz++) {
						if (level.getBlockState(pos.set(f.getX() + dx, padY, f.getZ() + dz)).getBlock() == Blocks.END_PORTAL_FRAME) {
							maze.addPad(f.getX() + dx + 0.5, f.getZ() + dz + 0.5);
						}
					}
				}
				if (maze.padCount() < 4) {
					maze.clear(); // a few portal frames aren't the maze
				}
			}
		} else if (!Double.isNaN(lastX)) {
			double moved = (x - lastX) * (x - lastX) + (z - lastZ) * (z - lastZ);
			if (moved > 3 * 3 && maze.nearest(x, z, 1.5) >= 0) {
				maze.teleported(lastX, lastZ, x, z, player.getYRot());
			} else if (maze.nearest(x, z, 40) < 0) {
				maze.clear(); // left the room
			}
		}
		lastX = x;
		lastZ = z;
	}

	private boolean onPad(ClientLevel level, BlockPos feet) {
		return level.getBlockState(feet).getBlock() == Blocks.END_PORTAL_FRAME
				|| level.getBlockState(pos.set(feet.getX(), feet.getY() - 1, feet.getZ())).getBlock() == Blocks.END_PORTAL_FRAME;
	}

	private void drawMaze() {
		if (!maze.hasPads()) {
			return;
		}
		int exit = maze.likelyExit();
		for (int i = 0; i < maze.padCount(); i++) {
			if (i != exit && !maze.used(i)) {
				continue;
			}
			double[] p = maze.pad(i);
			float x = (float) p[0];
			float z = (float) p[1];
			addBox(x - 0.5f, padY, z - 0.5f, x + 0.5f, padY + 0.82f, z + 0.5f, i == exit ? 0xFF40FF60 : 0xFFFF4040);
		}
	}

	// ---- 0.5.32: finding the Ice Path, Boulder and Water Board rooms ----

	/** Looks at chests near you for the fixed blocks each puzzle room has around its chest. */
	private void findRooms(ClientLevel level, Player player) {
		BlockPos me = player.blockPosition();
		if (iceChest != null && iceChest.distSqr(me) > 40 * 40) {
			iceChest = null;
			iceRoute = null;
			iceNoRoute = false;
		}
		if (boulderChest != null && boulderChest.distSqr(me) > 40 * 40) {
			boulderChest = null;
			boulderPushes = null;
			boulderState = -1;
		}
		if (waterChest != null && waterChest.distSqr(me) > 40 * 40) {
			waterChest = null;
			waterLayout = -1;
			java.util.Arrays.fill(levers, null);
			waterColor = -1;
		}
		if (iceChest != null && boulderChest != null && waterChest != null) {
			return;
		}
		int cx = me.getX() >> 4;
		int cz = me.getZ() >> 4;
		for (int x = cx - 2; x <= cx + 2; x++) {
			for (int z = cz - 2; z <= cz + 2; z++) {
				LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (!(be instanceof ChestBlockEntity) || be.getBlockPos().distSqr(me) > 25 * 25) {
						continue;
					}
					BlockPos c = be.getBlockPos();
					Direction d;
					if (iceChest == null && (d = iceFacingAt(level, c)) != null) {
						iceChest = c;
						iceFacing = d;
					} else if (boulderChest == null && (d = boulderFacingAt(level, c)) != null) {
						boulderChest = c;
						boulderFacing = d;
						boulderState = -1;
					} else if (waterChest == null && (d = waterFacingAt(level, c)) != null) {
						waterChest = c;
						waterFacing = d;
						waterLayout = -1;
					}
				}
			}
		}
	}

	/** Ice Path: packed ice under the chest, a hopper two above; the stone bricks beside it = facing. */
	private static Direction iceFacingAt(ClientLevel level, BlockPos c) {
		if (level.getBlockState(c.below()).getBlock() != Blocks.PACKED_ICE || level.getBlockState(c.above(2)).getBlock() != Blocks.HOPPER) {
			return null;
		}
		for (Direction d : SIDES) {
			if (level.getBlockState(c.relative(d)).is(BlockTags.STONE_BRICKS)) {
				return d;
			}
		}
		return null;
	}

	/** Boulder: stone bricks under the chest, a barrier three above; the terracotta beside it = facing. */
	private static Direction boulderFacingAt(ClientLevel level, BlockPos c) {
		if (!level.getBlockState(c.below()).is(BlockTags.STONE_BRICKS) || level.getBlockState(c.above(3)).getBlock() != Blocks.BARRIER) {
			return null;
		}
		for (Direction d : SIDES) {
			if (level.getBlockState(c.relative(d)).is(BlockTags.TERRACOTTA)) {
				return d;
			}
		}
		return null;
	}

	/** Water Board: stone under the chest, stained glass two above, a sticky piston behind and stone in front. */
	private static Direction waterFacingAt(ClientLevel level, BlockPos c) {
		if (level.getBlockState(c.below()).getBlock() != Blocks.STONE
				|| !(level.getBlockState(c.above(2)).getBlock() instanceof StainedGlassBlock)) {
			return null;
		}
		for (Direction d : SIDES) {
			if (level.getBlockState(c.relative(d.getOpposite(), 3).below(2)).getBlock() == Blocks.STICKY_PISTON
					&& level.getBlockState(c.relative(d, 2)).getBlock() == Blocks.STONE) {
				return d;
			}
		}
		return null;
	}

	/** base + back blocks away from facing + right blocks clockwise of facing + up. */
	private static BlockPos.MutableBlockPos roomPos(BlockPos.MutableBlockPos m, BlockPos base, Direction facing, int back, int right, int up) {
		Direction b = facing.getOpposite();
		Direction r = facing.getClockWise();
		return m.set(base.getX() + b.getStepX() * back + r.getStepX() * right, base.getY() + up,
				base.getZ() + b.getStepZ() * back + r.getStepZ() * right);
	}

	/** The world direction of a grid step: columns run clockwise of facing, rows away from it. */
	private static Direction worldDir(Direction facing, int d) {
		return switch (d) {
			case 0 -> facing.getClockWise();
			case 1 -> facing.getCounterClockWise();
			case 2 -> facing.getOpposite();
			default -> facing;
		};
	}

	// ---- Ice Path ----

	private static final int ICE = 17;
	private static final int ICE_GOAL_COL = 9;

	private void icePath(ClientLevel level, Player player) {
		Silverfish fish = null;
		for (Entity e : level.entitiesForRendering()) {
			if (e instanceof Silverfish s && !s.isInvisible() && s.distanceToSqr(player) < 20 * 20) {
				fish = s;
				break;
			}
		}
		if (fish == null) {
			iceRoute = null;
			iceNoRoute = false;
			return;
		}
		// The silverfish's cell: undo roomPos (back = 4 + row, right = col - 8)
		Direction b = iceFacing.getOpposite();
		Direction r = iceFacing.getClockWise();
		BlockPos f = fish.blockPosition();
		int dx = f.getX() - iceChest.getX();
		int dz = f.getZ() - iceChest.getZ();
		int col = dx * r.getStepX() + dz * r.getStepZ() + 8;
		int row = dx * b.getStepX() + dz * b.getStepZ() - 4;
		if (col < 0 || row < 0 || col >= ICE || row >= ICE) {
			iceRoute = null;
			iceNoRoute = false;
			return;
		}
		boolean[][] open = new boolean[ICE][ICE];
		for (int c = 0; c < ICE; c++) {
			for (int w = 0; w < ICE; w++) {
				open[c][w] = level.getBlockState(roomPos(pos, iceChest, iceFacing, 4 + w, c - 8, 0)).isAir();
			}
		}
		open[col][row] = true; // the silverfish's own cell
		iceRoute = IcePath.solve(open, col, row, ICE_GOAL_COL, 0);
		iceNoRoute = iceRoute == null;
		if (iceRoute == null) {
			return;
		}
		float y = iceChest.getY() + 0.1f;
		for (int i = 1; i < iceRoute.size(); i++) {
			int[] a = iceRoute.get(i - 1);
			int[] z = iceRoute.get(i);
			roomPos(pos, iceChest, iceFacing, 4 + a[1], a[0] - 8, 0);
			float ax = pos.getX() + 0.5f;
			float az = pos.getZ() + 0.5f;
			roomPos(pos, iceChest, iceFacing, 4 + z[1], z[0] - 8, 0);
			addLine(ax, y, az, pos.getX() + 0.5f, y, pos.getZ() + 0.5f, i == 1 ? 0xFF40FF60 : 0xFF60E0FF);
		}
		roomPos(pos, iceChest, iceFacing, 4, ICE_GOAL_COL - 8, 0);
		addBox(pos.getX() + 0.1f, pos.getY(), pos.getZ() + 0.1f, pos.getX() + 0.9f, pos.getY() + 0.2f, pos.getZ() + 0.9f, 0xFF40FF60);
	}

	// ---- Boulder ----

	private void boulder(ClientLevel level) {
		boolean[][] filled = new boolean[Boulder.COLS][Boulder.ROWS];
		for (int c = 0; c < Boulder.COLS; c++) {
			for (int r = 0; r < Boulder.ROWS; r++) {
				filled[c][r] = !boulderCell(level, c, r).isAir();
			}
		}
		long state = Boulder.state(filled);
		if (state != boulderState) {
			boulderState = state;
			boulderPushes = Boulder.solve(filled); // only when a box moved
		}
		if (boulderPushes == null || boulderPushes.isEmpty()) {
			return;
		}
		Boulder.Push next = boulderPushes.get(0);
		int back = 5 + next.row() * 3;
		int right = -9 + next.col() * 3;
		// The box: a 3x3 outline around the cell, one below to one above
		roomPos(pos, boulderChest, boulderFacing, back, right, 0);
		int bx = pos.getX();
		int by = pos.getY();
		int bz = pos.getZ();
		addBox(bx - 1.02f, by - 1.02f, bz - 1.02f, bx + 2.02f, by + 2.02f, bz + 2.02f, 0xFFFFE040);
		// The button: two blocks out on the side opposite the push, one down
		int step = next.dir();
		int bBack = back - Boulder.DR[step] * 2;
		int bRight = right - Boulder.DC[step] * 2;
		roomPos(pos, boulderChest, boulderFacing, bBack, bRight, -1);
		addBox(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1, 0xFF40FF60);
	}

	private BlockState boulderCell(ClientLevel level, int c, int r) {
		return level.getBlockState(roomPos(pos, boulderChest, boulderFacing, 5 + r * 3, -9 + c * 3, 0));
	}

	// ---- Water Board ----

	private void waterBoard(ClientLevel level) {
		if (waterLayout < 0 && ticks % 40 == 0) {
			waterLayout = waterLayoutAt(level);
		}
		// Doors still to do: wool in front of the chest, one per colour
		boolean[] doors = new boolean[WaterBoard.COLORS.length];
		for (int i = 0; i < doors.length; i++) {
			doors[i] = level.getBlockState(roomPos(pos, waterChest, waterFacing, 3 + i, 0, 0)).is(BlockTags.WOOL);
		}
		waterColor = WaterBoard.nextColor(doors);
		if (waterLayout < 0 || waterColor < 0) {
			waterFlip = 0;
			return;
		}
		int on = 0;
		for (int i = 0; i < 6; i++) {
			BlockPos l = lever(level, i);
			if (l != null && level.getBlockState(l).getValue(LeverBlock.POWERED)) {
				on |= 1 << i;
			}
		}
		waterFlip = WaterBoard.toFlip(waterLayout, waterColor, on);
		for (int i = 0; i < 6; i++) {
			BlockPos l = levers[i];
			if ((waterFlip >> i & 1) != 0 && l != null) {
				addBox(l.getX() + 0.15f, l.getY(), l.getZ() + 0.15f, l.getX() + 0.85f, l.getY() + 0.7f, l.getZ() + 0.85f, 0xFFFFE040);
			}
		}
	}

	/** Lever i: 5 up, 2 / 7 / 12 back, 5 to the right (0-2) or left (3-5); looked for within a block. */
	private BlockPos lever(ClientLevel level, int i) {
		BlockPos known = levers[i];
		if (known != null && level.getBlockState(known).getBlock() instanceof LeverBlock) {
			return known;
		}
		BlockPos centre = roomPos(new BlockPos.MutableBlockPos(), waterChest, waterFacing, 2 + 5 * (i % 3), i < 3 ? 5 : -5, 5).immutable();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (level.getBlockState(pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz)).getBlock() instanceof LeverBlock) {
						levers[i] = pos.immutable();
						return levers[i];
					}
				}
			}
		}
		levers[i] = null;
		return null;
	}

	/** The layout: which gate blocks sit around the water spout (a piston head 26 above the chest). */
	private int waterLayoutAt(ClientLevel level) {
		int y = waterChest.getY() + 26;
		for (int dx = -24; dx <= 24; dx++) {
			for (int dz = -24; dz <= 24; dz++) {
				Block b = level.getBlockState(pos.set(waterChest.getX() + dx, y, waterChest.getZ() + dz)).getBlock();
				if (b != Blocks.PISTON_HEAD) {
					continue;
				}
				int hx = pos.getX();
				int hz = pos.getZ();
				int found = 0;
				for (int ox = -1; ox <= 1; ox++) {
					for (int oz = -1; oz <= 1; oz++) {
						for (int oy = 21; oy <= 22; oy++) {
							Block g = level.getBlockState(pos.set(hx + ox, waterChest.getY() + oy, hz + oz)).getBlock();
							if (g == Blocks.GOLD_BLOCK) {
								found |= WaterBoard.GOLD;
							} else if (g == Blocks.TERRACOTTA) {
								found |= WaterBoard.CLAY;
							} else if (g == Blocks.EMERALD_BLOCK) {
								found |= WaterBoard.EMERALD;
							} else if (g == Blocks.QUARTZ_BLOCK) {
								found |= WaterBoard.QUARTZ;
							} else if (g == Blocks.DIAMOND_BLOCK) {
								found |= WaterBoard.DIAMOND;
							}
						}
					}
				}
				int layout = WaterBoard.layout(found);
				if (layout >= 0) {
					return layout;
				}
			}
		}
		return -1;
	}

	// ---- drawing ----

	private void addBox(float x1, float y1, float z1, float x2, float y2, float z2, int color) {
		if (boxCount >= MAX_BOXES) {
			return;
		}
		int o = boxCount * 6;
		boxPos[o] = x1;
		boxPos[o + 1] = y1;
		boxPos[o + 2] = z1;
		boxPos[o + 3] = x2;
		boxPos[o + 4] = y2;
		boxPos[o + 5] = z2;
		boxColor[boxCount++] = color;
	}

	private void addLine(float x1, float y1, float z1, float x2, float y2, float z2, int color) {
		if (lineCount >= MAX_LINES) {
			return;
		}
		int o = lineCount * 6;
		linePos[o] = x1;
		linePos[o + 1] = y1;
		linePos[o + 2] = z1;
		linePos[o + 3] = x2;
		linePos[o + 4] = y2;
		linePos[o + 5] = z2;
		lineColor[lineCount++] = color;
	}

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (boxCount == 0 && lineCount == 0) {
			return;
		}
		Vec3 cp = ctx.levelState().cameraRenderState.pos;
		camX = cp.x;
		camY = cp.y;
		camZ = cp.z;
		PoseStack ps = ctx.poseStack();
		ps.pushPose();
		ctx.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.lines(), shapes); // depth-tested
		ps.popPose();
	}

	private void drawShapes(PoseStack.Pose pose, VertexConsumer vc) {
		float cx = (float) camX;
		float cy = (float) camY;
		float cz = (float) camZ;
		for (int i = 0; i < boxCount; i++) {
			int o = i * 6;
			WorldShapes.box(pose, vc, boxColor[i], 2.5f, boxPos[o] - cx, boxPos[o + 1] - cy, boxPos[o + 2] - cz,
					boxPos[o + 3] - cx, boxPos[o + 4] - cy, boxPos[o + 5] - cz);
		}
		for (int i = 0; i < lineCount; i++) {
			int o = i * 6;
			WorldShapes.line(pose, vc, lineColor[i], 3f, linePos[o] - cx, linePos[o + 1] - cy, linePos[o + 2] - cz,
					linePos[o + 3] - cx, linePos[o + 4] - cy, linePos[o + 5] - cz);
		}
	}

	// ---- smoke test ----

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			reset();
		}
	}

	public String quizForTest() {
		return quizAnswer;
	}

	public BlockPos tttBestForTest() {
		return tttBest < 0 ? null : tttCells[tttBest];
	}

	public int icePathForTest() {
		return icePath == null ? -1 : icePath.size();
	}

	public int beamPairsForTest() {
		return beamPairs.size();
	}

	public int mazeExitForTest() {
		return maze.hasPads() ? maze.likelyExit() : -2;
	}

	public double[] mazePadForTest(int i) {
		return maze.pad(i);
	}

	public String roomsForTest() {
		return "ice=" + (iceChest == null ? "none" : iceRoute == null ? "noroute" : String.valueOf(iceRoute.size() - 1))
				+ " boulder=" + (boulderChest == null ? "none" : boulderPushes == null ? "nosolution" : boulderPushes.toString())
				+ " water=" + (waterChest == null ? "none" : waterLayout + "/" + waterColor + "/" + waterFlip);
	}

	public List<int[]> iceRouteForTest() {
		return iceRoute;
	}

	public List<Boulder.Push> boulderForTest() {
		return boulderPushes;
	}

	public int waterLayoutForTest() {
		return waterLayout;
	}

	public int waterColorForTest() {
		return waterColor;
	}

	public int waterFlipForTest() {
		return waterFlip;
	}

	public int mazeUsedForTest() {
		int n = 0;
		for (int i = 0; i < maze.padCount(); i++) {
			if (maze.used(i)) {
				n++;
			}
		}
		return n;
	}
}
