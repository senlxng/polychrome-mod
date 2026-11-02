package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.dungeon.DungeonText;
import dev.senlxng.skyblockmod.dungeon.RewardChest;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.ContainerAccess;
import dev.senlxng.skyblockmod.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Croesus (and end-of-run) chest overview: each chest's tooltip gets its value, cost and
 * profit; the most profitable chest is outlined green, and a line above the menu says what a
 * Dungeon Chest Key is worth here (the second-best chest's profit minus the key's price).
 */
public final class CroesusModule extends Module implements TooltipListener, ScreenListener {
	private static final String KEY_ID = "DUNGEON_CHEST_KEY";

	/** Value, cost (coins + key if needed), whether it needs a key. */
	private record Chest(double value, double cost, boolean key) {
		double profit() {
			return value - cost;
		}
	}

	private final Map<ItemStack, Chest> cache = new IdentityHashMap<>();
	private int cachePrices = -1;
	private final List<String> lore = new ArrayList<>();
	private String headline = "";

	public CroesusModule() {
		super("croesus", "Chest Profit", "Value and profit of dungeon reward chests, best one marked, key worth",
				Category.DUNGEONS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		cache.clear();
	}

	/** The chest an item describes, or null if it isn't a reward chest item. */
	private Chest chest(ItemStack stack) {
		if (PriceService.version() != cachePrices) {
			cache.clear();
			cachePrices = PriceService.version();
		}
		if (cache.containsKey(stack)) {
			return cache.get(stack);
		}
		Chest c = read(stack);
		if (cache.size() > 200) {
			cache.clear();
		}
		cache.put(stack, c);
		return c;
	}

	private Chest read(ItemStack stack) {
		ItemLore l = stack.get(DataComponents.LORE);
		if (l == null) {
			return null;
		}
		lore.clear();
		boolean key = false;
		boolean hasCost = false;
		for (Component c : l.lines()) {
			String s = TextUtil.clean(c.getString());
			lore.add(s);
			key |= s.contains("Dungeon Chest Key");
			hasCost |= s.equals("Cost");
		}
		List<String> items = DungeonText.contents(lore);
		if (items.isEmpty() || !hasCost) {
			return null;
		}
		return value(items, RewardChest.cost(lore), key);
	}

	/** A chest from its contents lines and coin cost (also used by the smoke test). */
	public static Chest value(List<String> items, double coins, boolean key) {
		double v = 0;
		for (String line : items) {
			String[] essence = RewardChest.essence(line); // essence is priced by id, not by name
			String[] nc = essence != null ? essence : DungeonText.nameCount(line);
			double p = essence != null ? ItemValue.sellById(nc[0]) : ItemValue.sellByName(nc[0]);
			if (!Double.isNaN(p)) {
				v += p * Double.parseDouble(nc[1]);
			}
		}
		double keyPrice = key ? ItemValue.buyById(KEY_ID) : 0;
		return new Chest(v, coins + (Double.isNaN(keyPrice) ? 0 : keyPrice), key);
	}

	/** Profit of a chest from its lines (smoke test). */
	public static double profitForTest(List<String> items, double coins) {
		return value(items, coins, false).profit();
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		Chest c = chest(stack);
		if (c == null) {
			return;
		}
		lines.add(Component.literal("Value " + TextUtil.formatCompact(c.value()) + " · Cost " + TextUtil.formatCompact(c.cost())
				+ (c.key() ? " (incl. key)" : "")).withStyle(ChatFormatting.GRAY));
		double p = c.profit();
		lines.add(Component.literal("Profit " + (p >= 0 ? "+" : "-") + TextUtil.formatCompact(Math.abs(p)))
				.withStyle(p >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (screen instanceof AbstractContainerScreen<?> cs) {
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> render(mc, cs, g));
		}
	}

	private void render(Minecraft mc, AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		if (!isEnabled()) {
			return;
		}
		Slot best = null;
		double bestP = Double.NEGATIVE_INFINITY;
		double second = Double.NEGATIVE_INFINITY;
		int count = 0;
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof Inventory || slot.getItem().isEmpty()) {
				continue;
			}
			Chest c = chest(slot.getItem());
			if (c == null) {
				continue;
			}
			count++;
			double p = c.profit();
			if (p > bestP) {
				second = bestP;
				bestP = p;
				best = slot;
			} else if (p > second) {
				second = p;
			}
		}
		if (best == null || count < 2) {
			return;
		}
		int left = ContainerAccess.leftPos(screen);
		int top = ContainerAccess.topPos(screen);
		g.outline(left + best.x - 1, top + best.y - 1, 18, 18, 0xFF50FF78);
		double key = ItemValue.buyById(KEY_ID);
		headline = "Best +" + TextUtil.formatCompact(Math.max(0, bestP))
				+ (Double.isNaN(key) || second == Double.NEGATIVE_INFINITY ? ""
				: " · Key worth " + (second - key >= 0 ? "+" : "-") + TextUtil.formatCompact(Math.abs(second - key)));
		g.text(mc.font, headline, left, Math.max(2, top - 11), Theme.TEXT, true);
	}

	public String headlineForTest() {
		return headline;
	}
}
