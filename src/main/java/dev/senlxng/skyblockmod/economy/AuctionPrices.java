package dev.senlxng.skyblockmod.economy;

import dev.senlxng.skyblockmod.ui.Calc;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Remembers the prices you type on the auction house price sign (0.5.15-alpha, "Same as last").
 * Pure: the module feeds it the typed text and the item's SkyBlock id.
 * <p>
 * Two memories: the last price you used for anything, and the last price per "kind" of item, so a
 * Biohazard Helmet and Biohazard Boots share one price (the armour / equipment piece word is taken
 * off the id: BIOHAZARD_HELMET and BIOHAZARD_BOOTS are both kind BIOHAZARD).
 */
public final class AuctionPrices {
	/** How many kinds are kept (oldest forgotten first). */
	public static final int MAX_KINDS = 200;

	/** Id endings that name one piece of a set; taken off to get the kind. Longest first. */
	private static final String[] PIECES = {
			"_CHESTPLATE", "_LEGGINGS", "_TROUSERS", "_SLIPPERS", "_GALOSHES", "_NECKLACE", "_BRACELET",
			"_GAUNTLET", "_HELMET", "_TUNIC", "_PANTS", "_BOOTS", "_SHOES", "_GLOVES", "_CLOAK", "_HOOD",
			"_BELT", "_HAT", "_CAP", "_VEST", "_ROBE"};

	private String last;
	private final LinkedHashMap<String, String> byKind = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, String> e) {
			return size() > MAX_KINDS;
		}
	};

	/** True for Hypixel's auction set-up menus ("Create BIN Auction", "Create Auction"). */
	public static boolean isCreateMenu(String title) {
		if (title == null) {
			return false;
		}
		String t = title.trim().toLowerCase(Locale.ROOT);
		return t.equals("create bin auction") || t.equals("create auction");
	}

	/** BIOHAZARD_HELMET -> BIOHAZARD; an id with no piece word stays as it is; null/blank -> "". */
	public static String kind(String id) {
		if (id == null || id.isBlank()) {
			return "";
		}
		String u = id.trim().toUpperCase(Locale.ROOT);
		// Starred dungeon items ("STARRED_SHADOW_ASSASSIN_HELMET") are the same kind as the plain ones
		if (u.startsWith("STARRED_")) {
			u = u.substring("STARRED_".length());
		}
		for (String p : PIECES) {
			if (u.endsWith(p) && u.length() > p.length()) {
				return u.substring(0, u.length() - p.length());
			}
		}
		return u;
	}

	/** SUPERIOR_DRAGON -> "Superior Dragon". */
	public static String kindName(String kind) {
		if (kind == null || kind.isEmpty()) {
			return "";
		}
		StringBuilder b = new StringBuilder(kind.length());
		boolean up = true;
		for (int k = 0; k < kind.length(); k++) {
			char ch = kind.charAt(k);
			if (ch == '_') {
				b.append(' ');
				up = true;
			} else {
				b.append(up ? Character.toUpperCase(ch) : Character.toLowerCase(ch));
				up = false;
			}
		}
		return b.toString();
	}

	/**
	 * The price to remember for what was typed on the sign ("1.5m" -> "1500000"), or null if it
	 * isn't a positive price. Always a plain number, which Hypixel reads.
	 */
	public static String price(String typed) {
		double v = Calc.eval(typed);
		if (Double.isNaN(v) || v < 1 || v > 1e13) {
			return null;
		}
		return Long.toString(Math.round(v));
	}

	/** The sign was done with this text for an item of this kind ("" if unknown). True if remembered. */
	public boolean remember(String kind, String typed) {
		String p = price(typed);
		if (p == null) {
			return false;
		}
		last = p;
		if (kind != null && !kind.isEmpty()) {
			byKind.put(kind, p);
		}
		return true;
	}

	/** The last price used for anything, or null. */
	public String last() {
		return last;
	}

	/** The last price used for this kind, or null. */
	public String forKind(String kind) {
		return kind == null || kind.isEmpty() ? null : byKind.get(kind);
	}

	/** Kinds with their price, oldest first (for saving). */
	public Map<String, String> kinds() {
		return byKind;
	}

	/** Puts back saved state (ignores anything that isn't a price). */
	public void load(String lastPrice, Map<String, String> kinds) {
		last = price(lastPrice);
		byKind.clear();
		if (kinds != null) {
			for (Map.Entry<String, String> e : kinds.entrySet()) {
				String p = price(e.getValue());
				if (p != null && e.getKey() != null && !e.getKey().isEmpty()) {
					byKind.put(e.getKey(), p);
				}
			}
		}
	}
}
