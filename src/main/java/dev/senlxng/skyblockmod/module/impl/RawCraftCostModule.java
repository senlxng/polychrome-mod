package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.RawCraftCost;
import dev.senlxng.skyblockmod.itemlist.Recipe;
import dev.senlxng.skyblockmod.itemlist.SkyItem;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;

/**
 * Raw Craft Cost: on an item's tooltip, what it costs to make when every crafted or forged part
 * (plates, refined ores, enchanted items) is counted from its own ingredients, all the way down
 * ({@link RawCraftCost}). Hold Shift for the list of raw materials.
 *
 * <p>Recipes are the NEU repo files ({@link ItemRepository#neu}), downloaded the first time a
 * part is needed; while some are loading the line says so and is worked out again a few times a
 * second. Otherwise the lines are cached until the item, Shift, prices or settings change.
 */
public final class RawCraftCostModule extends Module implements TooltipListener {
	private static final int MAX_PARTS = 10;
	private static final long RETRY_NS = 250_000_000L;

	private final ChoiceSetting mode = add(new ChoiceSetting(
			"mode", "Break down", "Everything: every crafted or forged part (plates, refined ores, enchanted items) is counted"
					+ " from what it's made of. Only when cheaper: a part that's cheaper to buy is bought",
			0, "Everything (raw)", "Only when cheaper"));
	private final BooleanSetting showParts = add(new BooleanSetting(
			"parts", "Shift shows parts", "Hold Shift to see the raw materials and what each costs", true));

	private ItemStack lastStack;
	private int lastPrices = -1;
	private boolean lastShift;
	private int lastMode = -1;
	private boolean lastParts;
	private long retryAt;
	private final List<Component> lastLines = new ArrayList<>(MAX_PARTS + 3);

	public RawCraftCostModule() {
		super("raw_craft_cost", "Raw Craft Cost",
				"What an item costs to make from raw materials (plates and refined parts broken down too)", Category.ITEMS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		lastStack = null;
		lastLines.clear();
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		boolean shift = Minecraft.getInstance().hasShiftDown();
		boolean stale = stack != lastStack || PriceService.version() != lastPrices || shift != lastShift
				|| mode.index() != lastMode || showParts.get() != lastParts;
		if (stale || retryAt != 0 && System.nanoTime() >= retryAt) {
			lastStack = stack;
			lastPrices = PriceService.version();
			lastShift = shift;
			lastMode = mode.index();
			lastParts = showParts.get();
			lastLines.clear();
			boolean loading = build(id(stack), shift, lastLines);
			retryAt = loading ? System.nanoTime() + RETRY_NS : 0;
		}
		lines.addAll(lastLines);
	}

	/** Fills the lines for an item; true while recipes are still loading. */
	private boolean build(String id, boolean shift, List<Component> out) {
		if (id == null) {
			return false;
		}
		RawCraftCost.Result r = RawCraftCost.of(id, RawCraftCostModule::recipes, ItemValue::buyById, mode.index() == 1);
		if (r == null) {
			return false;
		}
		if (r.parts().isEmpty() || r.unpriced() == r.parts().size()) {
			if (r.loading()) {
				out.add(Component.literal("Raw craft cost: working it out…").withStyle(ChatFormatting.DARK_GRAY));
			}
			return r.loading(); // no price for any part: nothing useful to say
		}
		var line = Component.literal("Raw craft cost: ").withStyle(ChatFormatting.GRAY)
				.append(Component.literal(PriceFormat.coins(r.cost(), true)).withStyle(ChatFormatting.GOLD));
		if (r.unpriced() > 0) {
			line.append(Component.literal(" + " + r.unpriced() + " without a price").withStyle(ChatFormatting.DARK_GRAY));
		}
		if (r.loading()) {
			line.append(Component.literal(" (loading…)").withStyle(ChatFormatting.DARK_GRAY));
		}
		out.add(line);
		if (!showParts.get()) {
			return r.loading();
		}
		if (!shift) {
			out.add(Component.literal("Hold Shift for the raw materials").withStyle(ChatFormatting.DARK_GRAY));
			return r.loading();
		}
		int n = Math.min(MAX_PARTS, r.parts().size());
		for (int i = 0; i < n; i++) {
			RawCraftCost.Part p = r.parts().get(i);
			out.add(Component.literal(" " + count(p.count()) + "× ").withStyle(ChatFormatting.GRAY)
					.append(Component.literal(name(p.id())).withStyle(ChatFormatting.WHITE))
					.append(Component.literal(" " + (Double.isNaN(p.cost()) ? "no price" : PriceFormat.coins(p.cost(), true)))
							.withStyle(Double.isNaN(p.cost()) ? ChatFormatting.DARK_GRAY : ChatFormatting.GOLD)));
		}
		if (r.parts().size() > n) {
			out.add(Component.literal(" +" + (r.parts().size() - n) + " more").withStyle(ChatFormatting.DARK_GRAY));
		}
		return r.loading();
	}

	/** Recipes for an item, starting the download the first time; null while it's loading. */
	private static List<Recipe> recipes(String id) {
		ItemRepository.NeuResult r = ItemRepository.neu(id);
		return switch (r.status()) {
			case LOADING -> null;
			case READY -> r.item().recipes();
			default -> List.of();
		};
	}

	private static String id(ItemStack st) {
		if (st.isEmpty()) {
			return null;
		}
		CustomData data = st.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return null;
		}
		String id = data.copyTag().getStringOr("id", "");
		return id.isEmpty() ? null : id;
	}

	/** "25.6k", "160", "17.8", "0.1" */
	private static String count(double c) {
		return c >= 10_000 ? TextUtil.formatCompact(c) : TextUtil.formatNumber(c);
	}

	/** Item name from Hypixel's item list ("INK_SACK-4" is also tried as "INK_SACK:4"), else the id tidied up. */
	private static String name(String id) {
		if (id.equals("SKYBLOCK_COIN")) {
			return "Coins";
		}
		SkyItem item = ItemRepository.db().byId(id);
		if (item == null && id.indexOf('-') > 0) {
			item = ItemRepository.db().byId(id.replace('-', ':'));
		}
		if (item != null) {
			return TextUtil.clean(item.name);
		}
		StringBuilder sb = new StringBuilder();
		for (String w : id.toLowerCase(java.util.Locale.ROOT).split("_")) {
			if (!w.isEmpty()) {
				sb.append(sb.isEmpty() ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
			}
		}
		return sb.toString();
	}

	/** Tooltip lines for a stack as text (smoke test). */
	public List<String> linesFor(ItemStack stack, boolean shift) {
		List<Component> l = new ArrayList<>();
		build(id(stack), shift, l);
		List<String> out = new ArrayList<>(l.size());
		for (Component c : l) {
			out.add(c.getString());
		}
		return out;
	}
}
