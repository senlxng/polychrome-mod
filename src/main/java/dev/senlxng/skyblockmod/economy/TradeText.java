package dev.senlxng.skyblockmod.economy;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Trade window helpers, pure Java. Hypixel's trade menu is titled "You    PlayerName"; your
 * items are in the left four columns, theirs in the right four; coins show as an item named
 * like "1.5M coins" or "1,500,000 coins" (unverified live).
 */
public final class TradeText {
	private static final Pattern COINS = Pattern.compile("^([\\d,.]+[kMB]?)\\s*coins?$", Pattern.CASE_INSENSITIVE);

	public enum Verdict { FAIR, LOWBALL, OVERPAY, UNKNOWN }

	private TradeText() {
	}

	/** True for the trade menu title. */
	public static boolean isTrade(String title) {
		return title.startsWith("You ") && title.trim().length() > 4 && title.indexOf("   ") > 0;
	}

	/** The other player's name from the title, "" if none. */
	public static String partner(String title) {
		return title.length() > 3 ? title.substring(3).trim() : "";
	}

	/** Coins from an item name like "1.5M coins", NaN if it isn't a coins item. */
	public static double coins(String name) {
		Matcher m = COINS.matcher(name.trim());
		return m.matches() ? TextUtil.parseCompact(m.group(1)) : Double.NaN;
	}

	/** Column of a slot in a 9-wide menu: 0-3 is your side, 5-8 theirs, 4 the middle. */
	public static boolean yourSide(int slot) {
		return slot % 9 < 4;
	}

	public static boolean theirSide(int slot) {
		return slot % 9 > 4;
	}

	/**
	 * What you think of the deal: LOWBALL when you get at least {@code percent} less than you
	 * give, OVERPAY when they give that much more, else FAIR. UNKNOWN if your side is empty.
	 */
	public static Verdict verdict(double give, double get, double percent) {
		if (!(give > 0)) {
			return Verdict.UNKNOWN;
		}
		double diff = (get - give) / give * 100;
		if (diff <= -percent) {
			return Verdict.LOWBALL;
		}
		if (diff >= percent) {
			return Verdict.OVERPAY;
		}
		return Verdict.FAIR;
	}
}
