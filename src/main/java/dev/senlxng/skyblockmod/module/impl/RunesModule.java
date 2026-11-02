package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.runes.RuneText;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;

/**
 * Rune tooltips: on a rune, the price of each level and whether fusing two into the next
 * level beats buying it; on gear with a rune applied, which rune and what it's worth.
 * Worked out once per item.
 */
public final class RunesModule extends Module implements TooltipListener {
	private ItemStack lastStack;
	private int lastPrices = -1;
	private final List<Component> cached = new ArrayList<>();

	public RunesModule() {
		super("runes", "Rune Helper", "Rune values per level and fusion profit on rune tooltips", Category.SKILLS);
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
			build(stack, cached);
		}
		lines.addAll(cached);
	}

	private static void build(ItemStack stack, List<Component> out) {
		out.clear();
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return;
		}
		CompoundTag tag = data.copyTag();
		CompoundTag runes = tag.getCompoundOrEmpty("runes");
		if (runes.keySet().size() != 1) {
			return;
		}
		String type = runes.keySet().iterator().next();
		int level = runes.getIntOr(type, 0);
		if (level <= 0) {
			return;
		}
		String id = tag.getStringOr("id", "");
		String name = RuneText.name(type) + " " + RuneText.roman(level);
		if (!id.equals("RUNE") && !id.equals("UNIQUE_RUNE")) {
			// Gear with a rune on it
			double v = ItemValue.rune(type, level);
			out.add(Component.literal("Rune: " + name + (Double.isNaN(v) ? "" : " (" + TextUtil.formatCompact(v) + ")"))
					.withStyle(ChatFormatting.LIGHT_PURPLE));
			return;
		}
		StringBuilder levels = new StringBuilder("Rune levels:");
		boolean any = false;
		for (int l = 1; l <= RuneText.MAX_LEVEL; l++) {
			double p = ItemValue.rune(type, l);
			levels.append(l == 1 ? " " : " · ").append(RuneText.roman(l)).append(' ')
					.append(Double.isNaN(p) ? "?" : TextUtil.formatCompact(p));
			any |= !Double.isNaN(p);
		}
		if (any) {
			out.add(Component.literal(levels.toString()).withStyle(ChatFormatting.LIGHT_PURPLE));
		}
		if (level < RuneText.MAX_LEVEL) {
			double profit = RuneText.fusionProfit(ItemValue.rune(type, level), ItemValue.rune(type, level + 1));
			String head = "Fuse 2× " + RuneText.roman(level) + " → " + RuneText.roman(level + 1) + ": ";
			if (Double.isNaN(profit)) {
				out.add(Component.literal(head + "no price yet").withStyle(ChatFormatting.DARK_GRAY));
			} else {
				out.add(Component.literal(head + (profit >= 0 ? "saves " : "costs ") + TextUtil.formatCompact(Math.abs(profit))
						+ " vs buying").withStyle(profit >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
			}
		} else {
			out.add(Component.literal("Max level (" + RuneText.baseRunesFor(level) + " level I runes fused)")
					.withStyle(ChatFormatting.DARK_GRAY));
		}
	}

	/** Tooltip lines for a stack (smoke test). */
	public List<String> linesFor(ItemStack stack) {
		List<Component> out = new ArrayList<>();
		build(stack, out);
		List<String> s = new ArrayList<>();
		for (Component c : out) {
			s.add(c.getString());
		}
		return s;
	}
}
