package dev.senlxng.skyblockmod.price;

import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.SkyItem;

/**
 * What an item is worth, looked up by id or by its display name ("Enchanted Hay Bale").
 * Bazaar first, lowest BIN as a fallback. NaN when unknown (prices not loaded yet, or the
 * Item Prices module is off). Main thread; plain map lookups.
 */
public final class ItemValue {
	private ItemValue() {
	}

	/** Selling it now: bazaar instant-sell, else lowest BIN. */
	public static double sellById(String id) {
		if (id == null) {
			return Double.NaN;
		}
		PriceKeys keys = PriceKeys.build(id, null, null, -1, null, 0, null, 0);
		double v = keys.bazaar() == null ? Double.NaN : PriceService.bazaarSell(keys.bazaar());
		if (Double.isNaN(v) && keys.lowestBin() != null) {
			v = PriceService.lowestBin(keys.lowestBin());
		}
		return v;
	}

	/** Buying it now: bazaar instant-buy, else lowest BIN. */
	public static double buyById(String id) {
		if (id == null) {
			return Double.NaN;
		}
		PriceKeys keys = PriceKeys.build(id, null, null, -1, null, 0, null, 0);
		double v = keys.bazaar() == null ? Double.NaN : PriceService.bazaarBuy(keys.bazaar());
		if (Double.isNaN(v) && keys.lowestBin() != null) {
			v = PriceService.lowestBin(keys.lowestBin());
		}
		return v;
	}

	public static double sellByName(String name) {
		SkyItem item = ItemRepository.db().byName(name);
		return item == null ? Double.NaN : sellById(item.id);
	}

	public static double buyByName(String name) {
		SkyItem item = ItemRepository.db().byName(name);
		return item == null ? Double.NaN : buyById(item.id);
	}

	/** Bazaar instant-buy price of an enchanted book (e.g. "harvesting", 5), else lowest BIN. */
	public static double book(String enchant, int level) {
		PriceKeys keys = PriceKeys.build("ENCHANTED_BOOK", null, null, -1, enchant, level, null, 0);
		double v = keys.bazaar() == null ? Double.NaN : PriceService.bazaarBuy(keys.bazaar());
		if (Double.isNaN(v) && keys.lowestBin() != null) {
			v = PriceService.lowestBin(keys.lowestBin());
		}
		return v;
	}

	/** Price of a rune ("ZAP", 3): bazaar instant-buy if it's there, else lowest BIN. */
	public static double rune(String type, int level) {
		PriceKeys keys = PriceKeys.build("RUNE", null, null, -1, null, 0, type, level);
		double v = keys.bazaar() == null ? Double.NaN : PriceService.bazaarBuy(keys.bazaar());
		if (Double.isNaN(v) && keys.lowestBin() != null) {
			v = PriceService.lowestBin(keys.lowestBin());
		}
		return v;
	}
}
