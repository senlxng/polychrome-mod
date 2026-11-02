package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.economy.NetWorth;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.price.StackValue;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Net worth by category: purse, bank (tab list), inventory and armour right now, plus every
 * storage page you've opened (ender chest, backpacks, wardrobe, pets, accessory bag), each
 * at its last value. Per profile. /polychrome networth shows it.
 */
public final class NetWorthModule extends Module implements TickListener {
	private final Map<String, NetWorth> profiles = new HashMap<>();
	private int ticks;

	public NetWorthModule() {
		super("networth", "Net Worth", "What your items and coins are worth, by category (/polychrome networth)", Category.ECONOMY);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public void saveData(JsonObject out) {
		JsonObject o = new JsonObject();
		profiles.forEach((k, v) -> o.add(k, v.toJson()));
		out.add("profiles", o);
	}

	@Override
	public void loadData(JsonObject in) {
		profiles.clear();
		if (in.has("profiles") && in.get("profiles").isJsonObject()) {
			for (var e : in.getAsJsonObject("profiles").entrySet()) {
				NetWorth n = new NetWorth();
				n.fromJson(e.getValue());
				profiles.put(e.getKey(), n);
			}
		}
	}

	private NetWorth current() {
		String p = SkyblockContext.profile();
		return profiles.computeIfAbsent(p == null || p.isEmpty() ? "default" : p, k -> new NetWorth());
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 20 != 0 || !(mc.gui.screen() instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		String title = TextUtil.clean(cs.getTitle().getString());
		if (NetWorth.category(title) >= 0) {
			readPage(cs, title);
		}
	}

	/** Values a storage page (also the smoke test's way in). */
	public void readPage(AbstractContainerScreen<?> cs, String title) {
		double total = 0;
		for (Slot s : cs.getMenu().slots) {
			if (!(s.container instanceof Inventory) && s.hasItem()) {
				double v = StackValue.of(s.getItem());
				if (!Double.isNaN(v)) {
					total += v;
				}
			}
		}
		current().page(title, total, System.currentTimeMillis());
		ConfigManager.markDirty();
	}

	/** Chat lines for /polychrome networth. */
	public List<String> report(Minecraft mc) {
		List<String> out = new ArrayList<>();
		double inv = Double.NaN;
		double armor = Double.NaN;
		if (mc.player != null) {
			inv = 0;
			Inventory in = mc.player.getInventory();
			for (int i = 0; i < 36; i++) {
				double v = StackValue.of(in.getItem(i));
				inv += Double.isNaN(v) ? 0 : v;
			}
			armor = 0;
			for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				double v = StackValue.of(mc.player.getItemBySlot(slot));
				armor += Double.isNaN(v) ? 0 : v;
			}
		}
		double purse = SkyblockContext.onSkyblock() ? SkyblockContext.purse() : Double.NaN;
		Map<String, Double> totals = current().totals(purse, bank(), inv, armor);
		double sum = 0;
		for (double v : totals.values()) {
			sum += v;
		}
		out.add("Net worth: " + TextUtil.formatCompact(sum) + " (items at bazaar sell / lowest BIN)");
		for (var e : totals.entrySet()) {
			out.add("  " + e.getKey() + ": " + TextUtil.formatCompact(e.getValue())
					+ (sum > 0 ? String.format(java.util.Locale.ROOT, " (%.0f%%)", e.getValue() / sum * 100) : ""));
		}
		List<String> missing = new ArrayList<>();
		for (String c : new String[] {"Storage", "Wardrobe", "Pets", "Accessories"}) {
			if (!totals.containsKey(c)) {
				missing.add(c.toLowerCase(java.util.Locale.ROOT));
			}
		}
		if (!missing.isEmpty()) {
			out.add("Open your " + String.join(", ", missing) + " once to include them.");
		}
		return out;
	}

	/** "Bank: 12.5M" from the tab list (Profile widget), NaN if not shown. */
	private static double bank() {
		for (int i = 0; i < SkyblockContext.tabCount(); i++) {
			String l = SkyblockContext.tabLine(i).trim();
			if (l.startsWith("Bank:")) {
				String v = l.substring(5).trim().split("[\\s/]")[0];
				double d = TextUtil.parseCompact(v);
				if (!Double.isNaN(d)) {
					return d;
				}
			}
		}
		return Double.NaN;
	}

	public NetWorth currentForTest() {
		return current();
	}

	public void clearForTest() {
		current().clear();
	}
}
