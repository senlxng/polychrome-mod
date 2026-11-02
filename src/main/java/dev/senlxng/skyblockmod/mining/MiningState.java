package dev.senlxng.skyblockmod.mining;

import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;

/**
 * What the Mining features share: the Commissions and Powders widgets (re-read only when the
 * tab list changes). Any Mining module calls {@link #tick}; twice per tick costs nothing.
 */
public final class MiningState {
	private static final MiningTab TAB = new MiningTab();
	private static final String[] LINES = new String[100];
	private static final boolean[] INDENT = new boolean[100];
	private static int seenTabVersion = -1;
	private static int version;

	private MiningState() {
	}

	/** Dwarven Mines, Crystal Hollows or a Glacite Mineshaft. */
	public static boolean onMiningIsland() {
		Island i = SkyblockContext.island();
		return i == Island.DWARVEN_MINES || i == Island.CRYSTAL_HOLLOWS || i == Island.MINESHAFT;
	}

	public static MiningTab tab() {
		return TAB;
	}

	public static int version() {
		return version;
	}

	public static void tick() {
		int tv = SkyblockContext.tabVersion();
		if (tv == seenTabVersion) {
			return;
		}
		seenTabVersion = tv;
		int n = Math.min(SkyblockContext.tabCount(), LINES.length);
		for (int i = 0; i < n; i++) {
			LINES[i] = SkyblockContext.tabLine(i);
			INDENT[i] = SkyblockContext.tabIndented(i);
		}
		TAB.parse(LINES, INDENT, n);
		version++;
	}
}
