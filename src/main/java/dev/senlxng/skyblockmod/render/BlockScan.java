package dev.senlxng.skyblockmod.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.function.Predicate;

/**
 * Fast block sweeps for the highlight modules. Reads blocks straight from chunk sections and skips
 * a whole 16×16×16 section when its palette can't hold a wanted block, which is most of them. That
 * avoids a chunk lookup per block (what {@code level.getBlockState} does).
 */
public final class BlockScan {
	public interface Visitor {
		/** Return false to stop the sweep (list full). */
		boolean visit(int x, int y, int z, BlockState s);
	}

	private BlockScan() {
	}

	/** Visits the wanted blocks in the column x, y0..y1, z0..z1. */
	public static void slice(ClientLevel level, int x, int y0, int y1, int z0, int z1, Predicate<BlockState> want,
			Visitor v) {
		for (int zs = z0; zs <= z1; zs = (zs & ~15) + 16) {
			int ze = Math.min(z1, (zs & ~15) + 15);
			LevelChunk chunk = level.getChunk(x >> 4, zs >> 4);
			LevelChunkSection[] sections = chunk.getSections();
			int minSection = chunk.getMinY() >> 4;
			for (int ys = y0; ys <= y1; ys = (ys & ~15) + 16) {
				int ye = Math.min(y1, (ys & ~15) + 15);
				int i = (ys >> 4) - minSection;
				if (i < 0 || i >= sections.length) {
					continue;
				}
				LevelChunkSection sec = sections[i];
				if (sec.hasOnlyAir() || !sec.maybeHas(want)) {
					continue;
				}
				for (int y = ys; y <= ye; y++) {
					for (int z = zs; z <= ze; z++) {
						BlockState s = sec.getBlockState(x & 15, y & 15, z & 15);
						if (want.test(s) && !v.visit(x, y, z, s)) {
							return;
						}
					}
				}
			}
		}
	}
}
