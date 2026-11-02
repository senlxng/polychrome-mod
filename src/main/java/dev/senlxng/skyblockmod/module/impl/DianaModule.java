package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.events.DianaGuess;
import dev.senlxng.skyblockmod.events.DianaState;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Diana burrow guess: each time you use the Ancestral Spade, its particle trail gives a
 * direction. Use it again from a spot 8+ blocks to the side and the two directions cross at
 * the burrow: a waypoint (a place, so it may show through blocks) marks the guess. Only reads
 * particles; you still walk and dig yourself.
 */
public final class DianaModule extends Module implements TickListener, MessageListener {
	private static final long LISTEN_MS = 3_000;

	private final BooleanSetting hints = add(new BooleanSetting(
			"hints", "Hints", "Tell you to use the spade again from another spot when one trail isn't enough", true));

	private final DianaGuess guess = DianaGuess.create();
	private boolean useWasDown;
	private long listenUntil;
	private boolean hinted;
	private double[] lastGuess;

	public DianaModule() {
		super("diana", "Diana Burrows", "Guesses the burrow from two Ancestral Spade trails and marks it", Category.EVENTS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		DianaState.listening = false;
		guess.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		boolean useDown = mc.options.keyUse.isDown();
		boolean pressed = useDown && !useWasDown;
		useWasDown = useDown;
		boolean here = SkyblockContext.island() == Island.HUB || testMode;
		if (pressed && here && mc.gui.screen() == null
				&& TextUtil.clean(mc.player.getMainHandItem().getHoverName().getString()).contains("Ancestral Spade")) {
			start(mc.player.getX(), mc.player.getY(), mc.player.getZ());
		}
		if (listenUntil > 0 && System.currentTimeMillis() >= listenUntil) {
			finish(mc);
		}
	}

	/** Starts listening for the trail from this spot (also the smoke test's way in). */
	public void start(double x, double y, double z) {
		DianaState.start(x, y, z);
		listenUntil = System.currentTimeMillis() + LISTEN_MS;
	}

	/** Stops listening, adds the trail and updates the guess (also the smoke test's way in). */
	public void finish(Minecraft mc) {
		listenUntil = 0;
		List<double[]> pts = DianaState.stop();
		DianaGuess.Line line = DianaGuess.fit(pts, DianaState.originX(), DianaState.originZ());
		if (line == null) {
			return;
		}
		guess.add(line);
		double[] g = guess.guess();
		if (g == null) {
			if (hints.get() && !hinted) {
				hinted = true;
				Alerts.chat("Diana: got the direction. Use the spade again from about 10 blocks to the side for a guess.",
						ChatFormatting.GRAY);
			}
			return;
		}
		lastGuess = g;
		int x = (int) Math.floor(g[0]);
		int z = (int) Math.floor(g[1]);
		double y = mc.player.getY();
		if (mc.level != null && mc.level.hasChunk(x >> 4, z >> 4)) {
			y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		}
		WaypointService.removeSource("diana");
		WaypointService.add(new Waypoint("Burrow guess", "diana", x + 0.5, y, z + 0.5, 0xFFFFAA00,
				System.currentTimeMillis() + 180_000));
		double dist = Math.hypot(x - mc.player.getX(), z - mc.player.getZ());
		Alerts.chat("Diana: burrow guess at " + x + ", " + (int) y + ", " + z + " (" + Math.round(dist) + " blocks)",
				ChatFormatting.GOLD);
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return;
		}
		String s = message.getString();
		if (s.contains("Griffin Burrow") || s.contains("Griffin burrow")) {
			// Dug one out: the next burrow is somewhere else
			guess.clear();
			WaypointService.removeSource("diana");
		}
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			guess.clear();
			lastGuess = null;
			WaypointService.removeSource("diana");
		}
	}

	public double[] lastGuessForTest() {
		return lastGuess;
	}
}
