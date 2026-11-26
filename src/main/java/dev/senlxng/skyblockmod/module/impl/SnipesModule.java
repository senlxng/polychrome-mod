package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.economy.Snipes;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.SkyItem;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Auction snipe alerts: when the price lists refresh (every minute), items whose cheapest
 * BIN is far under their usual price are posted in chat. Notifications only: Polychrome never
 * opens, bids on or buys anything. Optional watch list (/polychrome snipe add &lt;item&gt;).
 */
public final class SnipesModule extends Module implements TickListener {
	private final NumberSetting percent = add(new NumberSetting(
			"percent", "Below usual by", "Only items at least this much under their average price", 40, 10, 90, 5, "%"));
	private final NumberSetting profit = add(new NumberSetting(
			"profit", "Minimum gap", "And at least this many million coins under it", 5, 0.1, 500, 0.1, "M"));
	private final NumberSetting perRefresh = add(new NumberSetting(
			"max", "Alerts per refresh", "At most this many alerts each minute", 2, 1, 10, 1, ""));
	private final BooleanSetting watchOnly = add(new BooleanSetting(
			"watch_only", "Only my watch list", "Only alert for items on your list (/polychrome snipe add <item>)", false));
	private final BooleanSetting sound = add(new BooleanSetting(
			"sound", "Ping", "Play a short sound with each alert", true));

	private final Snipes snipes = new Snipes();
	private final Set<String> watch = new TreeSet<>();
	private int prices = -1;

	public SnipesModule() {
		super("snipes", "AH Snipe Alerts", "Chat alert when an auction is far under its usual price (never buys)",
				Category.ECONOMY);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		watch.forEach(a::add);
		out.add("watch", a);
	}

	@Override
	public void loadData(JsonObject in) {
		watch.clear();
		JsonElement el = in.get("watch");
		if (el != null && el.isJsonArray()) {
			for (JsonElement e : el.getAsJsonArray()) {
				watch.add(e.getAsString());
			}
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (PriceService.version() == prices) {
			return;
		}
		boolean first = prices < 0;
		prices = PriceService.version();
		if (first || !SkyblockContext.onSkyblock()) {
			return; // the first list after starting is often the old cache: skip it
		}
		check(PriceService.lowestBinAll(), PriceService.averageAll(), System.currentTimeMillis());
	}

	/** Looks for deals in these lists and posts them (also the smoke test's way in). Returns how many. */
	public int check(Map<String, Double> lowestBin, Map<String, Double> average, long now) {
		Set<String> only = watchOnly.get() ? watch : Set.of();
		if (watchOnly.get() && watch.isEmpty()) {
			return 0;
		}
		List<Snipes.Deal> deals = snipes.scan(lowestBin, average, percent.get(), profit.get() * 1e6, only, now,
				3_600_000, (int) Math.round(perRefresh.get()));
		for (Snipes.Deal d : deals) {
			SkyItem item = ItemRepository.db().byId(d.id());
			String name = item == null ? d.id() : TextUtil.clean(item.name);
			Alerts.alert(String.format(Locale.ROOT, "Snipe: %s at %s, usually %s (-%.0f%%, %s under). Click to open it!",
					name, TextUtil.formatCompact(d.lowestBin()), TextUtil.formatCompact(d.average()), d.percentOff(),
					TextUtil.formatCompact(d.profit())), ChatFormatting.GOLD, false, sound.get(),
					"/polychrome snipe open " + d.id(), "Click: open the cheapest " + name + " auction (only opens it; you decide)");
		}
		return deals.size();
	}

	/** Adds an item by name or id; returns the id, or null if no such item. */
	public String watchAdd(String text) {
		String id = resolve(text);
		if (id != null && watch.add(id)) {
			ConfigManager.markDirty();
		}
		return id;
	}

	public boolean watchRemove(String text) {
		String id = resolve(text);
		boolean removed = id != null && watch.remove(id);
		if (removed) {
			ConfigManager.markDirty();
		}
		return removed;
	}

	public void watchClear() {
		watch.clear();
		ConfigManager.markDirty();
	}

	public Set<String> watchList() {
		return watch;
	}

	private static String resolve(String text) {
		String t = text.trim();
		SkyItem byName = ItemRepository.db().byName(t);
		if (byName != null) {
			return byName.id;
		}
		String id = t.toUpperCase(Locale.ROOT).replace(' ', '_');
		return ItemRepository.db().byId(id) != null ? id : null;
	}

	public void resetForTest() {
		snipes.clear();
	}
}
