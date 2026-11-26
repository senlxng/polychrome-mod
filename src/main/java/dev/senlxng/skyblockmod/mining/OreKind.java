package dev.senlxng.skyblockmod.mining;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The ores and gemstones of the Dwarven Mines, Crystal Hollows and Glacite Tunnels, with a map /
 * outline colour, and which ones a commission needs. Pure Java (which Minecraft blocks each one
 * is lives in {@link OreBlocks}).
 */
public enum OreKind {
	// Gemstones (stained glass + panes)
	RUBY("Ruby", 0xFFFF3030, true),
	AMBER("Amber", 0xFFFF9A1A, true),
	SAPPHIRE("Sapphire", 0xFF40C8FF, true),
	JADE("Jade", 0xFF7CFF40, true),
	AMETHYST("Amethyst", 0xFFB050FF, true),
	TOPAZ("Topaz", 0xFFFFF040, true),
	JASPER("Jasper", 0xFFFF50D0, true),
	OPAL("Opal", 0xFFFFFFFF, true),
	ONYX("Onyx", 0xFF6E6E6E, true),
	AQUAMARINE("Aquamarine", 0xFF3060FF, true),
	CITRINE("Citrine", 0xFFE0B830, true),
	PERIDOT("Peridot", 0xFF30A030, true),
	// Ores
	GLACITE("Glacite", 0xFFA8D8FF, false),
	TUNGSTEN("Tungsten", 0xFFB8C0CC, false),
	UMBER("Umber", 0xFFFF8040, false),
	TITANIUM("Titanium", 0xFFE8E8E8, false),
	MITHRIL("Mithril", 0xFF3FD0B0, false);

	public final String label;
	public final int color;
	public final boolean gem;

	OreKind(String label, int color, boolean gem) {
		this.label = label;
		this.color = color;
		this.gem = gem;
	}

	/** The four gemstones of the Glacite Tunnels. */
	public static final Set<OreKind> TUNNEL_GEMS = EnumSet.of(ONYX, AQUAMARINE, CITRINE, PERIDOT);

	/**
	 * What a commission needs mined, added to {@code out}: "Umber Collector" -> Umber, "Onyx
	 * Gemstone Collector" -> Onyx, "Lava Springs Mithril" -> Mithril, "Gemstone Collector" -> every
	 * Crystal Hollows gem. Slayer / treasure / corpse / scrap / Hard Stone commissions need no ore.
	 */
	public static void forCommission(String name, Set<OreKind> out) {
		if (name == null) {
			return;
		}
		String n = name.toLowerCase(Locale.ROOT);
		if (n.contains("slayer") || n.contains("walker") || n.contains("goblin") || n.contains("corpse")
				|| n.contains("scrap") || n.contains("treasure") || n.contains("hard stone") || n.contains("mineshaft")) {
			return;
		}
		int before = out.size();
		for (OreKind k : values()) {
			if (n.contains(k.label.toLowerCase(Locale.ROOT))) {
				out.add(k);
			}
		}
		if (out.size() == before && n.contains("gemstone")) {
			for (OreKind k : values()) {
				if (k.gem && !TUNNEL_GEMS.contains(k)) {
					out.add(k);
				}
			}
		}
	}

	/**
	 * One item of the Commissions menu (Emissary or Royal Pigeon), "Commission #1" with the
	 * commission's name in the lore. Finished ones ("COMPLETED") are skipped. Returns true if it
	 * was a commission item.
	 */
	public static boolean fromMenuItem(String itemName, List<String> lore, Set<OreKind> out) {
		if (itemName == null || !itemName.contains("Commission #")) {
			return false;
		}
		for (String l : lore) {
			if (l.contains("COMPLETED")) {
				return true;
			}
		}
		for (String l : lore) {
			String t = l.trim();
			// The name line, e.g. "Umber Collector" (descriptions like "Mine 1,500 Umber" agree anyway)
			if (!t.isEmpty() && !t.startsWith("Reward") && !t.contains("Click") && !t.startsWith("+")) {
				forCommission(t, out);
			}
		}
		return true;
	}
}
