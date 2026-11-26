package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.mining.ChestParticles;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * Powder mining helpers. Treasure chest particles (where to click when opening a chest) get a
 * small box around them so they're easy to see; depth-tested, walls hide them. Worm alert: a
 * title and ping when "You hear the sound of something approaching..." (a Worm or Scatha
 * spawned) in the Crystal Hollows.
 */
public final class PowderMiningModule extends Module implements TickListener, WorldRenderListener, MessageListener {
	/** How long a particle stays boxed after it was last seen. */
	private static final long SHOW_MS = 1200;
	static final String WORM_LINE = "You hear the sound of something approaching...";

	private final BooleanSetting chestBoxes = add(new BooleanSetting(
			"chest_boxes", "Box chest particles", "A box around the particles on treasure chests, so you see where to click", true));
	private final ColorSetting boxColor = add(new ColorSetting(
			"box_color", "Box colour", "Colour of the chest particle boxes", 0xFF5CFFE8));
	private final BooleanSetting wormAlert = add(new BooleanSetting(
			"worm_alert", "Worm alert", "Title and ping when a Worm (or Scatha) spawns in the Crystal Hollows", true));

	private final float[] rx = new float[ChestParticles.MAX];
	private final float[] ry = new float[ChestParticles.MAX];
	private final float[] rz = new float[ChestParticles.MAX];
	private int count;
	private int color;
	private int worms;
	private int framesWithBoxes;
	private final net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer drawer = this::draw;

	public PowderMiningModule() {
		super("powder_mining", "Powder Mining", "Boxes on treasure chest particles and a Worm spawn alert",
				Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		ChestParticles.listening = false;
		ChestParticles.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean listen = chestBoxes.get() && (MiningState.onMiningIsland() || testMode);
		if (ChestParticles.listening != listen) {
			ChestParticles.listening = listen;
			ChestParticles.clear();
		}
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || !wormAlert.get()) {
			return;
		}
		if (SkyblockContext.island() != Island.CRYSTAL_HOLLOWS && !testMode) {
			return;
		}
		if (TextUtil.clean(message.getString()).strip().equals(WORM_LINE)) {
			worms++;
			Alerts.alert("Worm spawned! (" + worms + " this session)", ChatFormatting.RED, true, true);
		}
	}

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (!ChestParticles.listening) {
			return;
		}
		long now = System.currentTimeMillis();
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		int n = 0;
		for (int i = 0; i < ChestParticles.MAX; i++) {
			if (ChestParticles.AT[i] != 0 && now - ChestParticles.AT[i] < (testMode ? 6000 : SHOW_MS)) {
				rx[n] = (float) (ChestParticles.X[i] - cam.x);
				ry[n] = (float) (ChestParticles.Y[i] - cam.y);
				rz[n] = (float) (ChestParticles.Z[i] - cam.z);
				n++;
			}
		}
		count = n;
		if (n == 0) {
			return;
		}
		framesWithBoxes++;
		color = boxColor.get() | 0xFF000000;
		PoseStack ps = ctx.poseStack();
		ctx.submitNodeCollector().submitCustomGeometry(ps, WorldShapes.lines(false), drawer);
	}

	private void draw(PoseStack.Pose pose, VertexConsumer vc) {
		float h = 0.18f;
		for (int i = 0; i < count; i++) {
			WorldShapes.box(pose, vc, color, 3f, rx[i] - h, ry[i] - h, rz[i] - h, rx[i] + h, ry[i] + h, rz[i] + h);
		}
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}

	/** Boxes drawn in the last frame, and frames that had any (smoke test). */
	public int boxesForTest() {
		return count;
	}

	public int framesWithBoxesForTest() {
		return framesWithBoxes;
	}

	public int wormsForTest() {
		return worms;
	}
}
