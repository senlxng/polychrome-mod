package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.economy.CraftFlips;
import dev.senlxng.skyblockmod.itemlist.CraftCost;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.Recipe;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Craft flips: on an item's tooltip, what its ingredients cost (bazaar instant-buy, from its
 * crafting recipe) against what it sells for. Items you see in menus (bazaar, auction house,
 * anything) are checked in the background, slowly, so /polychrome flips can list the best
 * ones found so far.
 */
public final class CraftFlipModule extends Module implements TickListener, TooltipListener {
	private static final int MAX_QUEUE = 300;

	private final NumberSetting minProfit = add(new NumberSetting(
			"min", "Minimum profit", "Leave out flips that make less than this (thousand coins)", 10, 0, 1000, 5, "k"));
	private final BooleanSetting scan = add(new BooleanSetting(
			"scan", "Check items in menus", "Look up recipes of items you see in menus, a few per second", true));

	private final CraftFlips flips = new CraftFlips();
	private final ArrayDeque<String> queue = new ArrayDeque<>();
	private final Set<String> seen = new HashSet<>();
	private final List<String> loading = new ArrayList<>();
	private int prices = -1;
	private ItemStack lastStack;
	private int lastPrices = -1;
	private Component lastLine;
	private int ticks;

	public CraftFlipModule() {
		super("craft_flips", "Craft Flips", "Ingredient cost vs sell price on tooltips, and the best flips you've seen",
				Category.ECONOMY);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		queue.clear();
		loading.clear();
		lastStack = null;
	}

	@Override
	public void onTick(Minecraft mc) {
		ticks++;
		if (PriceService.version() != prices) {
			prices = PriceService.version();
			// New prices: work every known flip out again
			for (CraftFlips.Flip f : flips.best(Double.NEGATIVE_INFINITY, Integer.MAX_VALUE)) {
				update(f.id());
			}
		}
		if (scan.get() && ticks % 20 == 0 && mc.gui.screen() instanceof AbstractContainerScreen<?> cs) {
			for (Slot s : cs.getMenu().slots) {
				if (!(s.container instanceof Inventory) && s.hasItem()) {
					offer(id(s.getItem()));
				}
			}
		}
		// One recipe request every half second, so the item repo isn't hammered
		if (ticks % 10 == 0) {
			for (int i = loading.size() - 1; i >= 0; i--) {
				if (ItemRepository.peekNeu(loading.get(i)) == null
						|| ItemRepository.peekNeu(loading.get(i)).status() != ItemRepository.Status.LOADING) {
					update(loading.remove(i));
				}
			}
			String next = queue.poll();
			if (next != null) {
				ItemRepository.NeuResult r = ItemRepository.neu(next);
				if (r.status() == ItemRepository.Status.LOADING) {
					loading.add(next);
				} else {
					update(next);
				}
			}
		}
	}

	/** Queues an item id to be checked (once). */
	public void offer(String id) {
		if (id != null && queue.size() < MAX_QUEUE && seen.add(id)) {
			queue.add(id);
		}
	}

	private static String id(ItemStack st) {
		CustomData data = st.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return null;
		}
		String id = data.copyTag().getStringOr("id", "");
		return id.isEmpty() ? null : id;
	}

	/** Recomputes one item's flip from its recipe and the current prices. */
	private CraftFlips.Flip update(String id) {
		ItemRepository.NeuResult r = ItemRepository.peekNeu(id);
		if (r == null || r.status() != ItemRepository.Status.READY) {
			return flips.put(id, Double.NaN, Double.NaN);
		}
		return flips.put(id, cost(r), ItemValue.sellById(id));
	}

	/** What one crafted item costs from its first crafting recipe, NaN if not all ingredients have a price. */
	private static double cost(ItemRepository.NeuResult r) {
		for (Recipe rec : r.item().recipes()) {
			if (rec.isCrafting()) {
				CraftCost.Result c = CraftCost.of(rec, ItemValue::buyById);
				return c.unpriced() > 0 ? Double.NaN : c.cost() / Math.max(1, rec.outputCount());
			}
		}
		return Double.NaN;
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		if (stack != lastStack || PriceService.version() != lastPrices) {
			lastStack = stack;
			lastPrices = PriceService.version();
			lastLine = null;
			String id = id(stack);
			if (id != null) {
				ItemRepository.NeuResult r = ItemRepository.neu(id); // starts the download once
				if (r.status() == ItemRepository.Status.READY) {
					lastLine = line(update(id));
				} else if (r.status() == ItemRepository.Status.LOADING) {
					lastStack = null; // try again next frame
				}
			}
		}
		if (lastLine != null) {
			lines.add(lastLine);
		}
	}

	private static Component line(CraftFlips.Flip f) {
		if (f == null) {
			return null;
		}
		String text = "Craft: " + TextUtil.formatCompact(f.cost()) + " → sells " + TextUtil.formatCompact(f.sell())
				+ " (" + (f.profit() >= 0 ? "+" : "-") + TextUtil.formatCompact(Math.abs(f.profit()))
				+ String.format(java.util.Locale.ROOT, ", %.0f%%)", f.percent());
		return Component.literal(text).withStyle(f.profit() > 0 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY);
	}

	/** Chat lines for /polychrome flips. */
	public List<String> report() {
		List<String> out = new ArrayList<>();
		List<CraftFlips.Flip> best = flips.best(minProfit.get() * 1000, 10);
		if (best.isEmpty()) {
			out.add(flips.size() == 0 ? "No recipes checked yet: open the bazaar or auction house and browse a few pages."
					: "No flip above " + TextUtil.formatCompact(minProfit.get() * 1000) + " among " + flips.size() + " items checked.");
			return out;
		}
		out.add("Best craft flips (" + flips.size() + " items checked; buy ingredients, craft, sell):");
		for (int i = 0; i < best.size(); i++) {
			CraftFlips.Flip f = best.get(i);
			var item = ItemRepository.db().byId(f.id());
			out.add((i + 1) + ". " + (item == null ? f.id() : TextUtil.clean(item.name)) + ": cost "
					+ TextUtil.formatCompact(f.cost()) + ", sells " + TextUtil.formatCompact(f.sell()) + ", +"
					+ TextUtil.formatCompact(f.profit()) + String.format(java.util.Locale.ROOT, " (%.0f%%)", f.percent()));
		}
		out.add("Prices move: check the bazaar before buying.");
		return out;
	}

	/** Tooltip line for a stack, "" if none yet (smoke test). */
	public String lineFor(ItemStack stack) {
		lastStack = null;
		List<Component> l = new ArrayList<>();
		onTooltip(stack, l);
		return l.isEmpty() ? "" : l.get(0).getString();
	}

	public CraftFlips flipsForTest() {
		return flips;
	}
}
