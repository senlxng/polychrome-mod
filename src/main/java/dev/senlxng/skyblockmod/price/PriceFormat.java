package dev.senlxng.skyblockmod.price;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

/** Coin amounts for tooltips. Pure Java. */
public final class PriceFormat {
	private PriceFormat() {
	}

	/**
	 * Compact: "447.5M", "12.3k", "1,318", "2.3". Full: "447,500,000", "2.3".
	 * Small prices keep one decimal because some bazaar items cost under a coin or two.
	 */
	public static String coins(double v, boolean compact) {
		if (Double.isNaN(v)) {
			return "?";
		}
		if (Math.abs(v) < 100) {
			return TextUtil.formatNumber(v);
		}
		return compact ? TextUtil.formatCompact(v) : TextUtil.formatNumber(Math.round(v));
	}
}
