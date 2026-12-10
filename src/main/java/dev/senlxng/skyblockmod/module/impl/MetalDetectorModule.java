package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.mining.MetalDetector;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Metal Detector solver (0.5.25-alpha): in the Mines of Divan, holding the Metal Detector, each
 * "TREASURE: 12.3m" reading taken while you stand still is used to find the hidden treasure
 * ({@link MetalDetector}). The answer is a waypoint; it only reads the action bar, it never digs,
 * moves or aims for you.
 */
public final class MetalDetectorModule extends Module implements MessageListener, TickListener {
	public static final String SOURCE = "metal_detector";

	private final ColorSetting color = add(new ColorSetting("color", "Colour", "Colour of the treasure waypoint", 0xFFFFD45A));

	private final MetalDetector solver = new MetalDetector();
	private Object level;
	private double px;
	private double py;
	private double pz;
	private int stillTicks;
	/** Last tick's movement: sideways and up/down. */
	private double stepXZ;
	private double stepY;
	private boolean hinted;
	private int shownVersion = -1;
	private MetalDetector.Status lastStatus = MetalDetector.Status.MORE;

	public MetalDetectorModule() {
		super("metal_detector", "Metal Detector", "Mines of Divan: finds the hidden treasure from the Metal Detector's "
				+ "distances (walk a few blocks in an L shape)", Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		reset();
	}

	private void reset() {
		solver.clear();
		WaypointService.removeSource(SOURCE);
		shownVersion = solver.version();
		lastStatus = MetalDetector.Status.MORE;
		hinted = false;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.level != level) { // a new lobby: a new treasure
			level = mc.level;
			reset();
		}
		if (mc.player == null) {
			return;
		}
		double x = mc.player.getX();
		double y = mc.player.getY();
		double z = mc.player.getZ();
		double moved = Math.abs(x - px) + Math.abs(y - py) + Math.abs(z - pz);
		stillTicks = moved < 0.01 ? stillTicks + 1 : 0;
		stepXZ = Math.hypot(x - px, z - pz);
		stepY = Math.abs(y - py);
		px = x;
		py = y;
		pz = z;
	}

	private static boolean inDivan() {
		return SkyblockContext.island() == Island.CRYSTAL_HOLLOWS && SkyblockContext.zone().contains("Mines of Divan");
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (!actionBar || !inDivan()) {
			return;
		}
		double d = MetalDetector.parse(TextUtil.clean(message.getString()));
		if (Double.isNaN(d)) {
			return;
		}
		// Standing still, or walking on the ground (not sprinting, falling or flying): the number
		// matches where you are closely enough. Walking gives a new spot every update, so the
		// answer comes after a few steps instead of after stopping in 3 places.
		boolean still = stillTicks >= 2;
		boolean walking = stepXZ < 0.24 && stepY < 0.05;
		if (still || walking) {
			reading(px, py, pz, d);
			if (!hinted && solver.result().status() == MetalDetector.Status.MORE) {
				hinted = true;
				say("Metal Detector: walk a few blocks one way, then turn (an L shape) for a guess");
			}
		}
	}

	/** One reading (also the smoke test's way in). */
	public void reading(double x, double y, double z, double d) {
		if (solver.add(x, y, z, d) && solver.version() != shownVersion) {
			show();
		}
	}

	private void show() {
		shownVersion = solver.version();
		MetalDetector.Result r = solver.result();
		List<Waypoint> wps = new ArrayList<>(2);
		if (r.status() != MetalDetector.Status.MORE) {
			int bx = (int) Math.floor(r.x());
			int bz = (int) Math.floor(r.z());
			wps.add(new Waypoint("Treasure", SOURCE, bx, Math.floor(r.y()), bz, color.get(), 0));
			if (r.status() == MetalDetector.Status.TWO_HEIGHTS) {
				wps.add(new Waypoint("Treasure? (or here)", SOURCE, bx, Math.floor(r.y2()), bz, color.get() & 0x80FFFFFF, 0));
			}
		}
		WaypointService.replaceSource(SOURCE, wps);
		if (r.status() == MetalDetector.Status.FOUND && lastStatus != MetalDetector.Status.FOUND) {
			say("Treasure at " + (int) Math.floor(r.x()) + " " + (int) Math.floor(r.y()) + " " + (int) Math.floor(r.z()));
		} else if (r.status() == MetalDetector.Status.TWO_HEIGHTS && lastStatus == MetalDetector.Status.MORE) {
			say("Treasure is at one of two heights: jump or step up a block and stand still to pick one");
		}
		lastStatus = r.status();
	}

	private static void say(String text) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
					.append(Component.literal(text).withStyle(ChatFormatting.YELLOW)));
		}
	}

	public MetalDetector solverForTest() {
		return solver;
	}
}
