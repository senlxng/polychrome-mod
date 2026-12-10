package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.mining.ChestParticles;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.mining.WormWatch;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.HudListener;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.ui.CrosshairBar;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * Powder mining helpers. Treasure chest particles (where to click when opening a chest) get a
 * small box around them so they're easy to see; depth-tested, walls hide them. Worm alert: a
 * big "Worm" title and a ping when "You hear the sound of something approaching..." in the Crystal
 * Hollows, with "Scatha!" under it when the name tag shows it's a Scatha. Scatha mining (0.5.22): a box
 * with the worm spawn cooldown and the last worm, and a faint bar left of the crosshair.
 */
public final class PowderMiningModule extends Module implements TickListener, WorldRenderListener, MessageListener, HudListener {
	/** How long a particle stays boxed after it was last seen. */
	private static final long SHOW_MS = 1200;
	static final String WORM_LINE = WormWatch.SPAWN_LINE;

	private final BooleanSetting chestBoxes = add(new BooleanSetting(
			"chest_boxes", "Box chest particles", "A box around the particles on treasure chests, so you see where to click", true));
	private final ColorSetting boxColor = add(new ColorSetting(
			"box_color", "Box colour", "Colour of the chest particle boxes", 0xFF5CFFE8));
	private final BooleanSetting wormAlert = add(new BooleanSetting(
			"worm_alert", "Worm alert", "A big \"Worm\" title and a ping when a Worm spawns in the Crystal Hollows, with \"Scatha!\" under it for a Scatha", true));
	private final BooleanSetting wormBox = add(new BooleanSetting(
			"worm_box", "Worm cooldown box", "In the Crystal Hollows: how long until a worm can spawn again, and the last worm", true));
	private final BooleanSetting wormBar = add(new BooleanSetting(
			"worm_bar", "Worm crosshair bar", "A thin, faint bar left of the crosshair that fills up during the worm spawn cooldown", true));
	private final NumberSetting wormCooldown = add(new NumberSetting(
			"worm_cooldown", "Worm spawn cooldown", "Time after a worm spawns before the next one can", 30, 10, 60, 1, "s"));

	private final TextBoxElement wormHud = addHud(new TextBoxElement("worm_cooldown", "Worm Cooldown", 1f, 0.86f,
			"Worm spawn · 18s", "Last worm: Scatha · 12s ago", "Worms 27 · Scathas 1"));
	private final WormWatch watch = new WormWatch();
	private final String[] wormLines = new String[3];
	private final int[] oldTags = new int[16];
	private int oldTagCount;
	private ClientLevel level;
	private boolean inHollows;
	private int ticks;
	/** Frames the worm bar was drawn (smoke test). */
	public int wormBarFramesForTest;

	private final float[] rx = new float[ChestParticles.MAX];
	private final float[] ry = new float[ChestParticles.MAX];
	private final float[] rz = new float[ChestParticles.MAX];
	private int count;
	private int color;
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
		wormHud.clear();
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
		if (mc.level != level) {
			level = mc.level;
			watch.newLobby(); // a new lobby has its own worms
		}
		inHollows = SkyblockContext.island() == Island.CRYSTAL_HOLLOWS || testMode;
		watch.setCooldownSeconds(wormCooldown.get());
		long now = System.currentTimeMillis();
		if (mc.level != null && mc.player != null && ticks % 2 == 0 && watch.pending(now)) {
			findTag(mc, now);
		}
		if (++ticks % 4 == 0) {
			wormBox(mc, now);
		}
	}

	/** The new worm's name tag: Worm or Scatha. Tags that were already there at the spawn line don't count. */
	private void findTag(Minecraft mc, long now) {
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!e.hasCustomName() || e.distanceToSqr(mc.player) > 24 * 24 || known(e.getId())) {
				continue;
			}
			WormWatch.Kind k = WormWatch.kind(TextUtil.clean(e.getCustomName().getString()));
			if (k != null && watch.identified(k)) {
				if (wormAlert.get()) {
					announce(mc, k);
				}
				return;
			}
		}
	}

	private boolean known(int id) {
		for (int i = 0; i < oldTagCount; i++) {
			if (oldTags[i] == id) {
				return true;
			}
		}
		return false;
	}

	/** Remembers the worm name tags already around when a new worm spawns. */
	private void rememberTags(Minecraft mc) {
		oldTagCount = 0;
		if (mc.level == null) {
			return;
		}
		for (Entity e : mc.level.entitiesForRendering()) {
			if (oldTagCount < oldTags.length && e.hasCustomName()
					&& WormWatch.kind(TextUtil.clean(e.getCustomName().getString())) != null) {
				oldTags[oldTagCount++] = e.getId();
			}
		}
	}

	private void announce(Minecraft mc, WormWatch.Kind k) {
		if (k == WormWatch.Kind.SCATHA) {
			bigTitle(mc, "Scatha!");
			Alerts.chat("It's a Scatha! (" + watch.scathas() + " this session)", ChatFormatting.GOLD);
			if (mc.player != null) {
				mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 2f);
			}
		}
	}

	/** Big red "Worm", with {@code sub} under it (empty = nothing). */
	private static void bigTitle(Minecraft mc, String sub) {
		mc.gui.hud.setTimes(3, 40, 10);
		mc.gui.hud.setTitle(Component.literal("Worm").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
		mc.gui.hud.setSubtitle(sub.isEmpty() ? Component.empty() : Component.literal(sub).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		titleShown = "Worm" + (sub.isEmpty() ? "" : " / " + sub);
	}

	/** Last title shown (smoke test). */
	public static String titleShown = "";

	private void wormBox(Minecraft mc, long now) {
		long left = watch.remaining(now);
		if (!wormBox.get() || !inHollows || left < 0) {
			wormHud.clear();
			return;
		}
		wormLines[0] = "Worm spawn · " + (left == 0 ? "ready" : TextUtil.formatDuration(left / 1000.0));
		long since = watch.cooldownMs() - left + Math.max(0, watch.readyFor(now));
		String what = watch.last() == WormWatch.Kind.SCATHA ? "Scatha" : watch.last() == WormWatch.Kind.WORM ? "Worm" : "?";
		wormLines[1] = "Last worm: " + what + " · " + TextUtil.formatDuration(since / 1000.0) + " ago";
		wormLines[2] = "Worms " + watch.worms() + " · Scathas " + watch.scathas();
		wormHud.accent = left == 0 ? 0xFF50FF78 : dev.senlxng.skyblockmod.ui.Theme.ACCENT;
		wormHud.setLines(wormLines, 3, mc.font);
	}

	@Override
	public void onHud(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (!wormBar.get() || !inHollows) {
			return;
		}
		long now = System.currentTimeMillis();
		long left = watch.remaining(now);
		if (left < 0 || CrosshairBar.hidden(Minecraft.getInstance())) {
			return;
		}
		long readyMs = left > 0 ? -1 : watch.readyFor(now);
		if (readyMs >= CrosshairBar.READY_SHOW_MS) {
			return;
		}
		CrosshairBar.draw(g, false, watch.progress(now), readyMs, 0x80FF6464);
		wormBarFramesForTest++;
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return;
		}
		if (SkyblockContext.island() != Island.CRYSTAL_HOLLOWS && !testMode) {
			return;
		}
		if (WormWatch.isSpawnLine(TextUtil.clean(message.getString()))) {
			Minecraft mc = Minecraft.getInstance();
			rememberTags(mc);
			watch.spawned(System.currentTimeMillis());
			if (!wormAlert.get()) {
				return;
			}
			Alerts.chat("Worm spawned! (" + watch.worms() + " this session)", ChatFormatting.RED);
			bigTitle(mc, "");
			if (mc.player != null) {
				mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.5f);
			}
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
		return watch.worms();
	}

	public WormWatch watchForTest() {
		return watch;
	}

	public TextBoxElement wormHudForTest() {
		return wormHud;
	}
}
