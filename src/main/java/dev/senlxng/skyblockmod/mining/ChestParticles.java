package dev.senlxng.skyblockmod.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Treasure chest particles (powder mining): the particle mixin hands over every particle
 * packet while {@link #listening}; the ones right next to a chest are kept for a moment so
 * Powder Mining can box them. Main thread only, no allocations per packet.
 */
public final class ChestParticles {
	public static final int MAX = 16;
	/** Set by Powder Mining while it's on and you're on a mining island. */
	public static volatile boolean listening;

	public static final double[] X = new double[MAX];
	public static final double[] Y = new double[MAX];
	public static final double[] Z = new double[MAX];
	public static final long[] AT = new long[MAX];
	private static int next;
	private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();

	private ChestParticles() {
	}

	public static void particle(ClientboundLevelParticlesPacket p) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || mc.player.distanceToSqr(p.getX(), p.getY(), p.getZ()) > 12 * 12) {
			return;
		}
		if (!nextToChest(mc, p.getX(), p.getY(), p.getZ())) {
			return;
		}
		add(p.getX(), p.getY(), p.getZ(), System.currentTimeMillis());
	}

	/** Keeps a spot (smoke test calls this directly). Spots closer than 0.2 to one kept are merged. */
	public static void add(double x, double y, double z, long now) {
		for (int i = 0; i < MAX; i++) {
			double dx = X[i] - x;
			double dy = Y[i] - y;
			double dz = Z[i] - z;
			if (AT[i] != 0 && dx * dx + dy * dy + dz * dz < 0.04) {
				AT[i] = now;
				return;
			}
		}
		X[next] = x;
		Y[next] = y;
		Z[next] = z;
		AT[next] = now;
		next = (next + 1) % MAX;
	}

	private static boolean nextToChest(Minecraft mc, double x, double y, double z) {
		int bx = (int) Math.floor(x);
		int by = (int) Math.floor(y);
		int bz = (int) Math.floor(z);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 1) {
						continue; // the block itself and the 6 around it
					}
					BlockState s = mc.level.getBlockState(POS.set(bx + dx, by + dy, bz + dz));
					if (s.is(Blocks.CHEST) || s.is(Blocks.TRAPPED_CHEST)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	public static void clear() {
		java.util.Arrays.fill(AT, 0);
	}
}
