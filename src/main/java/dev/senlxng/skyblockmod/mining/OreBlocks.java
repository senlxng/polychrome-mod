package dev.senlxng.skyblockmod.mining;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Which Minecraft blocks are which ore / gemstone on Hypixel (from the wiki): gemstones are
 * stained glass and panes of their colour; Umber = terracotta, brown terracotta and smooth red
 * sandstone; Tungsten = cobblestone and clay; Glacite = packed ice; Titanium = polished diorite;
 * Mithril = gray / light blue wool, cyan terracotta and prismarine. Built on first use (the
 * block registry must be ready).
 */
public final class OreBlocks {
	private static Map<Block, OreKind> map;

	private OreBlocks() {
	}

	/** The ore a block is, or null. Main thread. */
	public static OreKind of(Block b) {
		Map<Block, OreKind> m = map;
		if (m == null) {
			m = build();
			map = m;
		}
		return m.get(b);
	}

	private static Map<Block, OreKind> build() {
		Map<Block, OreKind> m = new IdentityHashMap<>();
		gem(m, OreKind.RUBY, Blocks.STAINED_GLASS.red(), Blocks.STAINED_GLASS_PANE.red());
		gem(m, OreKind.AMBER, Blocks.STAINED_GLASS.orange(), Blocks.STAINED_GLASS_PANE.orange());
		gem(m, OreKind.SAPPHIRE, Blocks.STAINED_GLASS.lightBlue(), Blocks.STAINED_GLASS_PANE.lightBlue());
		gem(m, OreKind.JADE, Blocks.STAINED_GLASS.lime(), Blocks.STAINED_GLASS_PANE.lime());
		gem(m, OreKind.AMETHYST, Blocks.STAINED_GLASS.purple(), Blocks.STAINED_GLASS_PANE.purple());
		gem(m, OreKind.TOPAZ, Blocks.STAINED_GLASS.yellow(), Blocks.STAINED_GLASS_PANE.yellow());
		gem(m, OreKind.JASPER, Blocks.STAINED_GLASS.magenta(), Blocks.STAINED_GLASS_PANE.magenta());
		gem(m, OreKind.OPAL, Blocks.STAINED_GLASS.white(), Blocks.STAINED_GLASS_PANE.white());
		gem(m, OreKind.ONYX, Blocks.STAINED_GLASS.black(), Blocks.STAINED_GLASS_PANE.black());
		gem(m, OreKind.AQUAMARINE, Blocks.STAINED_GLASS.blue(), Blocks.STAINED_GLASS_PANE.blue());
		gem(m, OreKind.CITRINE, Blocks.STAINED_GLASS.brown(), Blocks.STAINED_GLASS_PANE.brown());
		gem(m, OreKind.PERIDOT, Blocks.STAINED_GLASS.green(), Blocks.STAINED_GLASS_PANE.green());
		gem(m, OreKind.GLACITE, Blocks.PACKED_ICE);
		gem(m, OreKind.TUNGSTEN, Blocks.COBBLESTONE, Blocks.CLAY);
		gem(m, OreKind.UMBER, Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.brown(), Blocks.SMOOTH_RED_SANDSTONE);
		gem(m, OreKind.TITANIUM, Blocks.POLISHED_DIORITE);
		gem(m, OreKind.MITHRIL, Blocks.WOOL.gray(), Blocks.WOOL.lightBlue(), Blocks.DYED_TERRACOTTA.cyan(),
				Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE);
		return m;
	}

	private static void gem(Map<Block, OreKind> m, OreKind k, Block... blocks) {
		for (Block b : blocks) {
			m.put(b, k);
		}
	}
}
