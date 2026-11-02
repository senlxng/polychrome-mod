package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.carpentry.CarpentryXp;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.itemlist.CraftCost;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.Recipe;
import dev.senlxng.skyblockmod.itemlist.SkyItem;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.ActionBarParser;
import dev.senlxng.skyblockmod.skyblock.Skill;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.ui.ContainerAccess;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Carpentry: learns how much Carpentry XP each item gives when you craft it (the XP message
 * right after you take it from the crafting result), then ranks what you've learned by XP
 * per coin, with ingredient costs from bazaar prices and the item's recipe. The list shows
 * next to crafting menus, on item tooltips and with /polychrome carpentry.
 */
public final class CarpentryModule extends Module implements ScreenListener, TickListener, MessageListener, TooltipListener {
	/** Hypixel's "Craft Item" menu puts the result here (unverified live). */
	private static final int CHEST_RESULT_SLOT = 23;

	// Not a HUD box: drawn beside the crafting menu only
	private final TextBoxElement hud = new TextBoxElement("carpentry", "Carpentry", 0f, 0f, "Carpentry XP per coin");

	{
		hud.backgroundAlpha = 230; // drawn over other boxes beside the menu
	}
	private final String[] lines = new String[9];
	private final CarpentryXp xp = new CarpentryXp();
	private final ActionBarParser.Result parsed = new ActionBarParser.Result();
	private final Map<String, Double> costCache = new HashMap<>();
	private int costPrices = -1;
	private int costRepo = -1;
	private AbstractContainerScreen<?> crafting;
	private int ticks;

	public CarpentryModule() {
		super("carpentry", "Carpentry", "Learns Carpentry XP per craft and shows the best XP per coin", Category.SKILLS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		crafting = null;
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("xp", xp.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		xp.fromJson(in.get("xp"));
	}

	private static boolean isCrafting(Screen s) {
		return s instanceof CraftingScreen || s instanceof InventoryScreen
				|| (s instanceof AbstractContainerScreen<?> && TextUtil.clean(s.getTitle().getString()).equals("Craft Item"));
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen s, int width, int height) {
		if (!(s instanceof AbstractContainerScreen<?> cs) || !isCrafting(s)) {
			return;
		}
		if (!(s instanceof InventoryScreen)) { // the 2x2 grid still learns, but gets no list
			crafting = cs;
			refresh(mc);
			ScreenEvents.afterExtract(s).register((x, g, mx, my, pt) -> {
				if (hud.hasContent()) {
					// Left of the menu (on top of its edge if the screen is very narrow)
					int w = hud.width(false);
					int left = ContainerAccess.leftPos(cs);
					int bx = Math.max(2, left - w - 4);
					int by = ContainerAccess.topPos(cs);
					g.pose().pushMatrix();
					g.pose().translate(bx, by);
					hud.render(g, mc.font, false);
					g.pose().popMatrix();
				}
			});
		}
		ScreenMouseEvents.allowMouseClick(s).register((x, e) -> {
			Slot hovered = ContainerAccess.hoveredSlot(cs);
			if (hovered != null && hovered.hasItem() && isResult(cs, hovered)) {
				ItemStack st = hovered.getItem();
				String id = idOf(st);
				if (id != null) {
					xp.crafted(id, st.getCount(), System.currentTimeMillis());
				}
			}
			return true; // only watching, never blocking
		});
	}

	private static boolean isResult(AbstractContainerScreen<?> cs, Slot s) {
		if (s instanceof ResultSlot) {
			return true;
		}
		return !(s.container instanceof Inventory) && s.index == CHEST_RESULT_SLOT && !(cs instanceof CraftingScreen);
	}

	private static String idOf(ItemStack st) {
		CustomData data = st.get(DataComponents.CUSTOM_DATA);
		if (data != null && !data.isEmpty()) {
			String id = data.copyTag().getStringOr("id", "");
			if (!id.isEmpty()) {
				return id;
			}
		}
		SkyItem item = ItemRepository.db().byName(TextUtil.clean(st.getHoverName().getString()));
		return item == null ? null : item.id;
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (!actionBar) {
			return;
		}
		String raw = message.getString();
		if (raw.indexOf("Carpentry") < 0 || !ActionBarParser.parse(raw, parsed) || parsed.skill != Skill.CARPENTRY) {
			return;
		}
		learned(parsed.gain, System.currentTimeMillis());
	}

	/** A Carpentry XP gain (also the smoke test's way in). */
	public void learned(double gain, long now) {
		String id = xp.xpGained(gain, now);
		if (id != null) {
			ConfigManager.markDirty();
			Alerts.chat("Carpentry: " + name(id) + " gives " + TextUtil.formatNumber(xp.xpFor(id)) + " XP per craft",
					ChatFormatting.GRAY);
			Minecraft mc = Minecraft.getInstance();
			if (crafting != null && mc.gui.screen() == crafting) {
				refresh(mc);
			}
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (crafting != null && mc.gui.screen() != crafting) {
			crafting = null;
			hud.clear();
		}
		if (crafting != null && ++ticks % 20 == 0) {
			refresh(mc);
		}
	}

	/** What one crafted item costs to make right now (ingredients from its first crafting recipe), NaN if unknown. */
	public double costEach(String id) {
		if (PriceService.version() != costPrices || ItemRepository.version() != costRepo) {
			costCache.clear();
			costPrices = PriceService.version();
			costRepo = ItemRepository.version();
		}
		Double c = costCache.get(id);
		if (c != null) {
			return c;
		}
		ItemRepository.NeuResult neu = ItemRepository.neu(id);
		if (neu.status() == ItemRepository.Status.LOADING) {
			return Double.NaN; // try again next refresh
		}
		double v = Double.NaN;
		if (neu.status() == ItemRepository.Status.READY) {
			for (Recipe r : neu.item().recipes()) {
				if (r.isCrafting()) {
					CraftCost.Result res = CraftCost.of(r, ItemValue::buyById);
					if (res.unpriced() == 0 && res.cost() > 0) {
						v = res.cost() / Math.max(1, r.outputCount());
					}
					break;
				}
			}
		}
		costCache.put(id, v);
		return v;
	}

	private void refresh(Minecraft mc) {
		int n = 0;
		lines[n++] = "Carpentry XP per coin";
		List<CarpentryXp.Row> rows = xp.ranked(this::costEach);
		if (rows.isEmpty()) {
			lines[n++] = xp.size() == 0 ? "Craft something to learn its XP" : "Waiting for prices...";
		}
		for (int i = 0; i < rows.size() && n + 1 < lines.length; i++) {
			CarpentryXp.Row r = rows.get(i);
			lines[n++] = (i + 1) + ". " + name(r.id()); // two short lines per item: fits beside the menu
			lines[n++] = "   " + stats(r);
		}
		hud.setLines(lines, n, mc.font);
	}

	private static String row(int i, CarpentryXp.Row r) {
		return (i + 1) + ". " + name(r.id()) + "  " + stats(r);
	}

	/** "10 XP · 8.3k · 1.2/1k" (XP per craft, cost, XP per 1,000 coins). */
	private static String stats(CarpentryXp.Row r) {
		return TextUtil.formatNumber(r.xp()) + " XP · " + TextUtil.formatCompact(r.cost()) + " · "
				+ TextUtil.formatNumber(Math.round(r.xpPerCoin() * 10_000) / 10.0) + "/1k";
	}

	private static String name(String id) {
		SkyItem item = ItemRepository.db().byId(id);
		return item == null ? id : TextUtil.clean(item.name);
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> out) {
		if (xp.size() == 0) {
			return;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return;
		}
		String id = data.copyTag().getStringOr("id", "");
		double each = xp.xpFor(id);
		if (!Double.isNaN(each)) {
			out.add(Component.literal("Carpentry: " + TextUtil.formatNumber(each) + " XP per craft").withStyle(ChatFormatting.DARK_AQUA));
		}
	}

	/** Chat lines for /polychrome carpentry. */
	public List<String> report() {
		List<CarpentryXp.Row> rows = xp.ranked(this::costEach);
		java.util.ArrayList<String> out = new java.util.ArrayList<>();
		if (xp.size() == 0) {
			out.add("Nothing learned yet: craft items at a crafting table and Polychrome notes the Carpentry XP each gives.");
			return out;
		}
		out.add("Best Carpentry XP per coin (" + xp.size() + " items learned, XP · cost · XP per 1k coins):");
		for (int i = 0; i < rows.size() && i < 10; i++) {
			out.add(row(i, rows.get(i)));
		}
		if (rows.size() < xp.size()) {
			out.add((xp.size() - rows.size()) + " more without a price yet.");
		}
		return out;
	}

	public void clearLearned() {
		xp.clear();
		ConfigManager.markDirty();
	}

	public CarpentryXp xpForTest() {
		return xp;
	}

	public TextBoxElement hudForTest() {
		return hud;
	}
}
