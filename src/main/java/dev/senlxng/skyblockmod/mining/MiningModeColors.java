package dev.senlxng.skyblockmod.mining;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mining Mode's colour table: which block textures (sprite paths in the block atlas) get painted
 * one flat colour. Hard Stone = the stone texture; each gemstone = its stained glass texture and
 * the pane's edge texture, in the gem's colour. Pure Java.
 */
public final class MiningModeColors {
	/** The stone texture (Hard Stone, also used by infested stone). */
	public static final String HARD_STONE = "block/stone";

	/** Gem -> stained glass colour name, in {@link OreKind} order. */
	private static final OreKind[] GEMS = {
			OreKind.RUBY, OreKind.AMBER, OreKind.SAPPHIRE, OreKind.JADE, OreKind.AMETHYST, OreKind.TOPAZ,
			OreKind.JASPER, OreKind.OPAL, OreKind.ONYX, OreKind.AQUAMARINE, OreKind.CITRINE, OreKind.PERIDOT};
	private static final String[] DYES = {
			"red", "orange", "light_blue", "lime", "purple", "yellow",
			"magenta", "white", "black", "blue", "brown", "green"};

	private MiningModeColors() {
	}

	/** The flat colour of a gem (opaque). Onyx is near-black here (it's grey on maps so it shows). */
	public static int gemColor(OreKind k) {
		return k == OreKind.ONYX ? 0xFF1C1C1C : 0xFF000000 | k.color;
	}

	/** The stained glass colour name of a gem ("light_blue" for Sapphire), or null for an ore. */
	public static String dye(OreKind k) {
		for (int i = 0; i < GEMS.length; i++) {
			if (GEMS[i] == k) {
				return DYES[i];
			}
		}
		return null;
	}

	/**
	 * Sprite path -> ARGB for what's switched on: the stone texture in {@code stoneColor} (made
	 * opaque), and every gem's glass + pane edge in its own colour.
	 */
	public static Map<String, Integer> build(boolean hardStone, int stoneColor, boolean gems) {
		Map<String, Integer> out = new LinkedHashMap<>();
		if (hardStone) {
			out.put(HARD_STONE, 0xFF000000 | stoneColor);
		}
		if (gems) {
			for (int i = 0; i < GEMS.length; i++) {
				int c = gemColor(GEMS[i]);
				out.put("block/" + DYES[i] + "_stained_glass", c);
				out.put("block/" + DYES[i] + "_stained_glass_pane_top", c);
			}
		}
		return out;
	}

	/** One number that changes whenever {@link #build}'s result would (0 = nothing painted). */
	public static int key(boolean hardStone, int stoneColor, boolean gems) {
		if (!hardStone && !gems) {
			return 0;
		}
		int k = (hardStone ? 1 : 2) + (gems ? 4 : 8);
		return 31 * k + (hardStone ? (stoneColor | 0xFF000000) : 0);
	}
}
