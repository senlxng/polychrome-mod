package dev.senlxng.skyblockmod.itemlist;

/** Rarity colours (vanilla chat colours, as ARGB) used for names and slot backgrounds. */
public final class Rarity {
	private Rarity() {
	}

	public static int color(String tier) {
		return switch (tier) {
			case "COMMON" -> 0xFFFFFFFF;
			case "UNCOMMON" -> 0xFF55FF55;
			case "RARE" -> 0xFF5555FF;
			case "EPIC" -> 0xFFAA00AA;
			case "LEGENDARY" -> 0xFFFFAA00;
			case "MYTHIC" -> 0xFFFF55FF;
			case "DIVINE" -> 0xFF55FFFF;
			case "SPECIAL", "VERY_SPECIAL" -> 0xFFFF5555;
			case "SUPREME", "UNOBTAINABLE", "ADMIN", "ULTIMATE" -> 0xFFAA0000;
			default -> 0xFFFFFFFF;
		};
	}
}
