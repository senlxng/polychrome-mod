package dev.senlxng.skyblockmod.events;

import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Collects particles for a few seconds after you use the Ancestral Spade (the particle mixin
 * calls {@link #particle} only while {@link #listening}). Main thread only.
 */
public final class DianaState {
	/** Read by the mixin first, so nothing happens when the spade wasn't just used. */
	public static volatile boolean listening;
	private static final Map<Object, List<double[]>> BY_TYPE = new HashMap<>();
	private static double ox;
	private static double oy;
	private static double oz;
	private static int total;

	private DianaState() {
	}

	/** Starts collecting around where the player stands. */
	public static void start(double x, double y, double z) {
		BY_TYPE.clear();
		total = 0;
		ox = x;
		oy = y;
		oz = z;
		listening = true;
	}

	/** One particle packet: kept if it's 1-80 blocks away sideways and within 15 up/down. */
	public static void particle(ClientboundLevelParticlesPacket p) {
		if (total >= 600) {
			return;
		}
		double dx = p.getX() - ox;
		double dz = p.getZ() - oz;
		double h = dx * dx + dz * dz;
		if (h < 1 || h > 80 * 80 || Math.abs(p.getY() - oy) > 15) {
			return;
		}
		BY_TYPE.computeIfAbsent(p.getParticle().getType(), k -> new ArrayList<>()).add(new double[] {p.getX(), p.getY(), p.getZ()});
		total++;
	}

	/** Stops; returns the points of the most common particle type (the trail), maybe empty. */
	public static List<double[]> stop() {
		listening = false;
		List<double[]> best = List.of();
		for (List<double[]> l : BY_TYPE.values()) {
			if (l.size() > best.size()) {
				best = l;
			}
		}
		BY_TYPE.clear();
		return best;
	}

	public static double originX() {
		return ox;
	}

	public static double originZ() {
		return oz;
	}
}
