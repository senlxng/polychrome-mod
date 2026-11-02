package dev.senlxng.skyblockmod.bossbar;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

/**
 * Finds your slayer boss: the boss name tag with "Spawned by: &lt;you&gt;" right under it, else
 * the nearest boss tag when no tag names an owner. Someone else's boss is never picked.
 * Used by the Boss Bar and Boss Fight modules.
 */
public final class SlayerBoss {
	public static final double SCAN_RANGE_SQ = 40 * 40;

	private static long cachedAt = Long.MIN_VALUE;
	private static int cachedId = -1;

	private SlayerBoss() {
	}

	/**
	 * Your boss's tag id, searched at most every half second however many features ask (the Boss
	 * Bar and Boss Fight share one search).
	 */
	public static int current(Minecraft mc) {
		long t = System.nanoTime() / 1_000_000;
		if (cachedAt == Long.MIN_VALUE || t - cachedAt >= 500) {
			cachedAt = t;
			cachedId = find(mc);
		}
		return cachedId;
	}

	/** Entity id of your boss's name tag, or -1. Scans entities: call every few ticks, not every frame. */
	public static int find(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			return -1;
		}
		String me = mc.player.getName().getString();
		Entity mine = null;
		Entity nearest = null;
		double nearestSq = Double.MAX_VALUE;
		boolean anyOwner = false;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand) || !e.hasCustomName() || e.distanceToSqr(mc.player) > SCAN_RANGE_SQ) {
				continue;
			}
			if (BossTag.parse(e.getCustomName().getString()) == null) {
				continue;
			}
			double d = e.distanceToSqr(mc.player);
			if (d < nearestSq) {
				nearestSq = d;
				nearest = e;
			}
			// Hypixel puts "Spawned by: Name" a little below the boss's name tag
			for (Entity o : mc.level.getEntities(e, e.getBoundingBox().inflate(1, 3, 1))) {
				if (o instanceof ArmorStand && o.hasCustomName()) {
					String owner = BossTag.spawnedBy(o.getCustomName().getString());
					if (owner != null) {
						anyOwner = true;
						if (owner.equalsIgnoreCase(me)) {
							mine = e;
						}
					}
				}
			}
		}
		Entity pick = mine != null ? mine : anyOwner ? null : nearest;
		return pick == null ? -1 : pick.getId();
	}
}
