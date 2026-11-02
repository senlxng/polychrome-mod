package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.economy.Minions;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.SkyItem;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.SideBox;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Minion profit: next to a minion's menu, a box with its speed (from the menu's "Time Between
 * Actions"), the fuel and upgrades it has, items and coins per day, fuel cost, and profit.
 * Each minion's storage is remembered, so opening it again later shows the real rate too.
 */
public final class MinionModule extends Module implements ScreenListener, TickListener {
	private final TextBoxElement box = new TextBoxElement("minion", "Minion", 0f, 0f, "Minion");
	private final String[] lines = new String[8];
	private final List<String> lore = new ArrayList<>();
	/** Minion position key -> [storage count, time]. */
	private final JsonObject seen = new JsonObject();
	private AbstractContainerScreen<?> open;
	private String type;
	private int tier;
	private BlockPos pos;
	private int ticks;
	/** Last profit per day worked out (smoke test). */
	private double lastProfit = Double.NaN;

	{
		box.backgroundAlpha = 230;
	}

	public MinionModule() {
		super("minions", "Minion Profit", "Items, coins and profit per day next to a minion's menu, fuel and upgrades included",
				Category.ECONOMY);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		open = null;
		box.clear();
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("seen", seen);
	}

	@Override
	public void loadData(JsonObject in) {
		for (String k : new ArrayList<>(seen.keySet())) {
			seen.remove(k);
		}
		if (in.has("seen") && in.get("seen").isJsonObject()) {
			for (var e : in.getAsJsonObject("seen").entrySet()) {
				seen.add(e.getKey(), e.getValue());
			}
		}
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen s, int width, int height) {
		if (!(s instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		String[] t = Minions.title(TextUtil.clean(s.getTitle().getString()));
		if (t == null) {
			return;
		}
		if (cs != open) {
			open = cs;
			type = t[0];
			tier = Integer.parseInt(t[1]);
			HitResult hit = mc.hitResult;
			pos = hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK ? bh.getBlockPos()
					: mc.player == null ? BlockPos.ZERO : mc.player.blockPosition();
			ticks = 19; // read on the next tick
		}
		ScreenEvents.afterExtract(s).register((x, g, mx, my, pt) -> SideBox.draw(g, mc.font, cs, box));
	}

	@Override
	public void onTick(Minecraft mc) {
		if (open == null) {
			return;
		}
		if (mc.gui.screen() != open) {
			open = null;
			box.clear();
			return;
		}
		if (++ticks % 20 == 0) {
			read(mc, System.currentTimeMillis());
		}
	}

	/** Reads the open minion menu and fills the box (also the smoke test's way in). */
	public void read(Minecraft mc, long now) {
		Minions.Produce produce = Minions.produce(type);
		double delay = Double.NaN;
		double speed = 0;
		Minions.Fuel fuel = null;
		List<String> upgrades = new ArrayList<>();
		boolean spreading = false;
		int stored = 0;
		for (Slot s : open.getMenu().slots) {
			if (s.container instanceof Inventory || !s.hasItem()) {
				continue;
			}
			ItemStack st = s.getItem();
			String name = TextUtil.clean(st.getHoverName().getString());
			if (Double.isNaN(delay)) {
				ItemLore l = st.get(DataComponents.LORE);
				if (l != null) {
					lore.clear();
					for (Component c : l.lines()) {
						lore.add(TextUtil.clean(c.getString()));
					}
					delay = Minions.delay(lore);
				}
			}
			if (produce != null && name.equals(produce.name())) {
				stored += st.getCount(); // checked first: a Coal minion's coal is storage, not fuel
				continue;
			}
			Minions.Fuel f = Minions.fuel(name);
			if (f != null && fuel == null && !name.contains("Minion")) {
				fuel = f;
				continue;
			}
			double up = Minions.upgrade(name);
			if (!Double.isNaN(up)) {
				upgrades.add(name);
				speed += up;
				spreading |= name.contains("Diamond Spreading");
			}
		}
		if (fuel != null) {
			speed += fuel.speedPercent();
		}
		int n = 0;
		lines[n++] = type + " Minion " + Minions.roman(tier);
		lines[n++] = (Double.isNaN(delay) ? "Speed: ?" : trim(delay) + "s/action") + (speed > 0 ? " · +" + trim(speed) + "%" : "");
		lines[n++] = "Fuel: " + (fuel == null ? "none" : fuel.name().replace("Enchanted ", "Ench. "));
		if (!upgrades.isEmpty()) {
			lines[n++] = "+ " + String.join(", ", upgrades).replace("Super Compactor 3000", "SC3000");
		}
		lastProfit = Double.NaN;
		if (produce == null) {
			lines[n++] = "Unknown produce";
		} else {
			double perDay = Minions.itemsPerDay(delay, speed, fuel == null ? 1 : fuel.multiplier(), produce.perHarvest());
			double each = value(produce.id());
			double coins = perDay * each;
			if (spreading && !Double.isNaN(perDay)) {
				coins += perDay * 0.1 * value("DIAMOND");
			}
			double fuelCost = fuel == null ? 0 : Minions.fuelPerDay(fuel, ItemValue.buyByName(fuel.name()));
			if (!Double.isNaN(perDay)) {
				lines[n++] = TextUtil.formatCompact(perDay) + " items/day";
				if (!Double.isNaN(coins)) {
					lastProfit = coins - fuelCost;
					lines[n++] = "Profit " + TextUtil.formatCompact(lastProfit) + "/day"
							+ (fuelCost > 0 ? " (fuel -" + TextUtil.formatCompact(fuelCost) + ")" : "");
				}
			}
			lines[n++] = measured(stored, now, each);
		}
		box.setLines(lines, n, mc.font);
	}

	/** Real rate from the storage count last time vs now; remembers the first reading. */
	private String measured(int stored, long now, double each) {
		String key = pos.getX() + "," + pos.getY() + "," + pos.getZ();
		JsonObject s = seen.has(key) ? seen.getAsJsonObject(key) : null;
		if (s == null || s.get("n").getAsInt() > stored) {
			// first time here, or it was emptied: start measuring from now
			JsonObject o = new JsonObject();
			o.addProperty("n", stored);
			o.addProperty("t", now);
			seen.add(key, o);
			ConfigManager.markDirty();
			return "Real rate: open again later";
		}
		long t = s.get("t").getAsLong();
		double rate = Minions.measured(s.get("n").getAsInt(), t, stored, now);
		if (Double.isNaN(rate)) {
			return "Real rate: open again later";
		}
		return "Real: " + TextUtil.formatCompact(rate) + "/day" + (Double.isNaN(each) ? "" : " · " + TextUtil.formatCompact(rate * each))
				+ " (" + TextUtil.formatDuration((now - t) / 1000.0) + ")";
	}

	/** What one item sells for: the better of bazaar instant-sell and an NPC. */
	private static double value(String id) {
		double bz = ItemValue.sellById(id);
		SkyItem item = ItemRepository.db().byId(id);
		double npc = item == null ? Double.NaN : item.npcSell;
		if (Double.isNaN(bz)) {
			return npc;
		}
		return Double.isNaN(npc) ? bz : Math.max(bz, npc);
	}

	private static String trim(double v) {
		return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 10) / 10.0);
	}

	/** Forgets every minion's storage readings (smoke test cleanup). */
	public void clearForTest() {
		for (String k : new ArrayList<>(seen.keySet())) {
			seen.remove(k);
		}
	}

	public TextBoxElement boxForTest() {
		return box;
	}

	public double profitForTest() {
		return lastProfit;
	}
}
