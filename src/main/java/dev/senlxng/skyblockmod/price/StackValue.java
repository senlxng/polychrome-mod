package dev.senlxng.skyblockmod.price;

import net.minecraft.world.item.ItemStack;

/**
 * What an item stack is worth if you sold it: bazaar instant-sell, else lowest BIN, else the
 * average auction price (pets, books and runes priced by their own keys). NaN when unknown.
 */
public final class StackValue {
	private StackValue() {
	}

	/** Value of one item of this stack, NaN if unknown or not a SkyBlock item. */
	public static double each(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return Double.NaN;
		}
		PriceKeys keys = ItemKeyReader.read(stack);
		return keys == null ? Double.NaN : each(keys);
	}

	public static double each(PriceKeys keys) {
		double v = PriceService.bazaarSell(keys.bazaar());
		if (Double.isNaN(v)) {
			v = PriceService.lowestBin(keys.lowestBin());
		}
		if (Double.isNaN(v)) {
			v = PriceService.average(keys.average());
		}
		return v;
	}

	/** Value of the whole stack (× count), NaN if unknown. */
	public static double of(ItemStack stack) {
		double v = each(stack);
		return Double.isNaN(v) ? v : v * stack.getCount();
	}
}
