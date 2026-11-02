package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * What an item's enchants are worth: every enchant priced as its own book (bazaar buy, else
 * lowest BIN), added up. Shown on books with several enchants (a single-enchant book already
 * gets its price from Item Prices) and on gear. Worked out once per item.
 */
public final class EnchantValueModule extends Module implements TooltipListener {
	private final BooleanSetting gear = add(new BooleanSetting(
			"gear", "On gear too", "Also show it on weapons, armour and tools", true));

	private ItemStack lastStack;
	private int lastPrices = -1;
	private Component lastLine;

	public EnchantValueModule() {
		super("enchant_value", "Enchant Value", "What the enchants on a book or item are worth", Category.ENCHANTING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		lastStack = null;
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		if (stack != lastStack || PriceService.version() != lastPrices) {
			lastStack = stack;
			lastPrices = PriceService.version();
			lastLine = build(stack);
		}
		if (lastLine != null) {
			lines.add(lastLine);
		}
	}

	private Component build(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return null;
		}
		CompoundTag tag = data.copyTag();
		CompoundTag ench = tag.getCompoundOrEmpty("enchantments");
		int n = ench.keySet().size();
		boolean book = tag.getStringOr("id", "").equals("ENCHANTED_BOOK");
		if (n == 0 || (book && n == 1) || (!book && !gear.get())) {
			return null;
		}
		double total = 0;
		int priced = 0;
		for (String k : ench.keySet()) {
			double p = ItemValue.book(k, ench.getIntOr(k, 0));
			if (!Double.isNaN(p)) {
				total += p;
				priced++;
			}
		}
		if (priced == 0) {
			return null;
		}
		return Component.literal((book ? "Book value: " : "Enchants worth: ") + TextUtil.formatCompact(total)
				+ (priced < n ? " (" + priced + " of " + n + " priced)" : "")).withStyle(ChatFormatting.GOLD);
	}

	/** Tooltip line for a stack (smoke test). */
	public String lineFor(ItemStack stack) {
		lastStack = null;
		Component c = build(stack);
		return c == null ? "" : c.getString();
	}
}
