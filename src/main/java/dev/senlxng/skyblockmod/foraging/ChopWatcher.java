package dev.senlxng.skyblockmod.foraging;

import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Notices logs you chop: the log under your crosshair stops being a log shortly after you
 * looked at it. Keeps those spots and learns how long trees take to grow back when a spot is
 * a log again. Shared by the Foraging modules; calling {@link #tick} more than once per tick
 * does nothing extra. Main thread.
 */
public final class ChopWatcher {
	public static final int MAX_SPOTS = 64;
	private static final long SPOT_LIFE_MS = 10 * 60_000;

	public static final RegrowTimes REGROW = new RegrowTimes();
	/** Chopped spots waiting to grow back: packed pos and when it was chopped (wall clock ms). */
	public static final long[] SPOT_POS = new long[MAX_SPOTS];
	public static final long[] SPOT_AT = new long[MAX_SPOTS];
	public static int spots;

	private static long lastTickAt;
	private static long target = Long.MIN_VALUE;
	private static long targetSeenAt;
	private static long lastChopAt;
	private static int chops;
	private static int ticks;
	private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();

	private ChopWatcher() {
	}

	/** When the last chop was seen (wall clock ms), 0 if never. */
	public static long lastChopAt() {
		return lastChopAt;
	}

	public static int chops() {
		return chops;
	}

	public static void tick(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (now - lastTickAt < 25 || mc.level == null || mc.player == null) {
			return;
		}
		lastTickAt = now;
		ticks++;
		// Was the log we were looking at chopped?
		if (target != Long.MIN_VALUE && now - targetSeenAt < 600
				&& !mc.level.getBlockState(POS.set(BlockPos.getX(target), BlockPos.getY(target), BlockPos.getZ(target))).is(BlockTags.LOGS)) {
			chopped(target, now);
			target = Long.MIN_VALUE;
		}
		HitResult hit = mc.hitResult;
		if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK
				&& mc.level.getBlockState(bh.getBlockPos()).is(BlockTags.LOGS)) {
			target = bh.getBlockPos().asLong();
			targetSeenAt = now;
		}
		// Spots that grew back teach us the regrow time
		if (ticks % 20 == 0) {
			String island = SkyblockContext.islandName();
			for (int i = spots - 1; i >= 0; i--) {
				long p = SPOT_POS[i];
				boolean grown = mc.level.getBlockState(POS.set(BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p))).is(BlockTags.LOGS);
				if (grown) {
					REGROW.learn(island, now - SPOT_AT[i]);
				}
				if (grown || now - SPOT_AT[i] > SPOT_LIFE_MS) {
					remove(i);
				}
			}
		}
	}

	private static void chopped(long pos, long now) {
		chops++;
		lastChopAt = now;
		if (spots >= MAX_SPOTS) {
			remove(0);
		}
		SPOT_POS[spots] = pos;
		SPOT_AT[spots] = now;
		spots++;
	}

	private static void remove(int i) {
		System.arraycopy(SPOT_POS, i + 1, SPOT_POS, i, spots - i - 1);
		System.arraycopy(SPOT_AT, i + 1, SPOT_AT, i, spots - i - 1);
		spots--;
	}

	public static void clear() {
		spots = 0;
		target = Long.MIN_VALUE;
	}
}
