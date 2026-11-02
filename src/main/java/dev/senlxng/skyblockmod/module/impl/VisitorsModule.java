package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.garden.GardenState;
import dev.senlxng.skyblockmod.garden.VisitorOffer;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Garden visitors: the "Accept Offer" tooltip gets what the items cost to buy, what the
 * reward items are worth and the coins you pay per copper. A small box lists who is waiting
 * (from the tab list's Visitors widget).
 */
public final class VisitorsModule extends Module implements TooltipListener, TickListener {
	private final BooleanSetting tooltip = add(new BooleanSetting(
			"tooltip", "Cost vs. reward", "Add cost, reward value and coins per copper to visitor offers", true));
	private final BooleanSetting box = add(new BooleanSetting(
			"box", "Visitors box", "List the visitors waiting (needs the Visitors tab widget)", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("visitors", "Visitors", 0.36f, 0.22f,
			"Visitors (3)", "Liam, Jacob, Duke"));
	private final String[] lines = new String[2];
	private final List<String> lore = new ArrayList<>();
	private ItemStack lastStack;
	private int lastPrices = -1;
	private final List<Component> lastLines = new ArrayList<>();
	private int seenVersion = -1;
	private boolean wasWanted;

	public VisitorsModule() {
		super("visitors", "Visitors", "Visitor offers: cost vs. reward and coins per copper; who's waiting",
				Category.GARDEN);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		lastStack = null;
	}

	@Override
	public void onTick(Minecraft mc) {
		GardenState.tick();
		int v = GardenState.version();
		boolean want = box.get() && GardenState.inGarden();
		if (v == seenVersion && want == wasWanted) {
			return;
		}
		seenVersion = v;
		wasWanted = want;
		var tab = GardenState.tab();
		if (!box.get() || !GardenState.inGarden() || tab.visitorCount <= 0) {
			hud.clear();
			return;
		}
		lines[0] = "Visitors (" + tab.visitorCount + ")";
		lines[1] = String.join(", ", tab.visitors);
		hud.setLines(lines, tab.visitors.isEmpty() ? 1 : 2, mc.font);
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		if (!tooltip.get()) {
			return;
		}
		if (stack != lastStack || PriceService.version() != lastPrices) {
			lastStack = stack;
			lastPrices = PriceService.version();
			build(stack);
		}
		lines.addAll(lastLines);
	}

	private void build(ItemStack stack) {
		lastLines.clear();
		if (!TextUtil.clean(stack.getHoverName().getString()).contains("Accept Offer")) {
			return;
		}
		ItemLore l = stack.get(DataComponents.LORE);
		if (l == null) {
			return;
		}
		lore.clear();
		for (Component c : l.lines()) {
			lore.add(TextUtil.clean(c.getString()));
		}
		VisitorOffer offer = VisitorOffer.parse(lore);
		if (offer == null) {
			return;
		}
		lastLines.addAll(describe(offer));
	}

	/** The tooltip lines for an offer (also used by the smoke test). */
	public static List<Component> describe(VisitorOffer offer) {
		List<Component> out = new ArrayList<>();
		double cost = offer.cost(ItemValue::buyByName);
		double reward = offer.rewardValue(ItemValue::sellByName);
		out.add(Component.literal(""));
		if (Double.isNaN(cost)) {
			out.add(Component.literal("Cost: unknown (no price for an item yet)").withStyle(ChatFormatting.GRAY));
			return out;
		}
		out.add(Component.literal("Cost: " + TextUtil.formatCompact(cost)
				+ (reward > 0 ? "  ·  Rewards: " + TextUtil.formatCompact(reward) : "")).withStyle(ChatFormatting.GOLD));
		double net = cost - reward;
		if (offer.copper > 0) {
			double per = net / offer.copper;
			out.add(Component.literal("Copper: " + TextUtil.formatCompact(offer.copper) + "  ("
					+ (per <= 0 ? "free" : TextUtil.formatCompact(per) + " coins each") + ")")
					.withStyle(per <= 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
		} else if (reward > cost) {
			out.add(Component.literal("Profit: +" + TextUtil.formatCompact(reward - cost)).withStyle(ChatFormatting.GREEN));
		}
		return out;
	}
}
