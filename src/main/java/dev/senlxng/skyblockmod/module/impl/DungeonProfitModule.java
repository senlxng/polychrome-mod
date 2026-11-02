package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.dungeon.DungeonRun;
import dev.senlxng.skyblockmod.dungeon.DungeonState;
import dev.senlxng.skyblockmod.dungeon.RewardChest;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.ItemKeyReader;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.price.PriceKeys;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * M16: what each dungeon reward chest is worth against what it costs to open, read from the
 * chest menus when you look at them (end of run or at Croesus), plus loot picked up during
 * the run and a short history of past runs. Only reads the menus; never clicks.
 */
public final class DungeonProfitModule extends Module implements TickListener {
	private static final int MAX_HISTORY = 10;
	private static final long SHOW_AFTER_MS = 5 * 60_000;

	private final BooleanSetting loot = add(new BooleanSetting(
			"loot", "Loot picked up", "Add up the value of items you pick up in a run (per room on the map's hover too)", true));
	private final BooleanSetting history = add(new BooleanSetting(
			"history", "Run history", "Show the average profit of your last runs", true));
	private final NumberSetting opacity = add(new NumberSetting(
			"opacity", "Background", "Background opacity", 63, 0, 100, 1, "%"));
	private final ColorSetting accent = add(new ColorSetting(
			"accent", "Accent colour", "Colour of the bar on the left", Theme.ACCENT));

	private final TextBoxElement hud = addHud(new TextBoxElement("run_profit", "Run Profit", 0f, 0.78f,
			"Run Profit", "§6Gold Chest§7: §a+1.2M §8(cost 100k) §e★", "§6Diamond Chest§7: §c-80k §8(cost 250k)",
			"§7Loot picked up: §6320k", "§8Last 10 runs: avg §a+640k"));

	private final List<Double> past = new ArrayList<>();
	// Loot: SkyBlock item counts in the inventory last time we looked
	private java.util.Map<String, Integer> lastCounts;
	private final java.util.Map<ItemStack, PriceKeys> keyCache = new java.util.WeakHashMap<>();
	private boolean wasInDungeon;
	private int tickCounter;
	private final String[] buf = new String[16];

	public DungeonProfitModule() {
		super("run_profit", "Run Profit",
				"What each reward chest is worth against its cost, loot picked up, and past runs", Category.DUNGEONS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		keyCache.clear();
		lastCounts = null;
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	@Override
	public void onTick(Minecraft mc) {
		DungeonState.tick(mc);
		boolean in = DungeonState.inDungeon();
		if (wasInDungeon && !in) {
			endRun();
		}
		wasInDungeon = in;
		if (++tickCounter < 10) {
			return;
		}
		tickCounter = 0;
		if (in && loot.get() && mc.player != null) {
			trackLoot(mc);
		} else {
			lastCounts = null;
		}
		Screen screen = mc.gui.screen();
		if (screen instanceof AbstractContainerScreen<?> c) {
			String name = RewardChest.chestName(screen.getTitle().getString());
			if (name != null) {
				readChest(c, name);
			}
		}
		hud.backgroundAlpha = (int) Math.round(opacity.get() * 2.55);
		hud.accent = accent.get();
		DungeonRun run = DungeonRun.CURRENT;
		boolean recentChests = !run.chests().isEmpty() && now() - run.chestsSeenAt() < SHOW_AFTER_MS;
		if (!recentChests || !(SkyblockContext.onSkyblock() || DungeonState.inDungeon())) {
			hud.clear();
			return;
		}
		hud.setLines(buf, buildLines(), mc.font);
	}

	/** Items that appeared in the inventory since last time count as loot of the room you're in. */
	private void trackLoot(Minecraft mc) {
		java.util.Map<String, Integer> counts = new java.util.HashMap<>();
		java.util.Map<String, PriceKeys> keys = new java.util.HashMap<>();
		var inv = mc.player.getInventory();
		for (int slot = 0; slot < 36; slot++) {
			if (slot == 8) {
				continue; // the dungeon map
			}
			ItemStack stack = inv.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			PriceKeys k = keyCache.computeIfAbsent(stack, ItemKeyReader::read);
			if (k == null) {
				continue;
			}
			String id = k.toString();
			counts.merge(id, stack.getCount(), Integer::sum);
			keys.putIfAbsent(id, k);
		}
		if (lastCounts != null) {
			int cx = dev.senlxng.skyblockmod.dungeon.RoomPrint.cellOf(mc.player.getX());
			int cz = dev.senlxng.skyblockmod.dungeon.RoomPrint.cellOf(mc.player.getZ());
			var l = DungeonState.layout();
			int grid = dev.senlxng.skyblockmod.dungeon.DungeonMap.MAX_CELLS;
			int room = l != null ? DungeonRun.roomKey(l, cx, cz) : cx >= 0 && cz >= 0 && cx < grid && cz < grid ? cz * grid + cx : -1;
			for (java.util.Map.Entry<String, Integer> e : counts.entrySet()) {
				int gained = e.getValue() - lastCounts.getOrDefault(e.getKey(), 0);
				if (gained > 0) {
					DungeonRun.CURRENT.addLoot(room, price(keys.get(e.getKey())) * gained);
				}
			}
		}
		lastCounts = counts;
	}

	/** Bazaar instant-sell, else lowest BIN, else 0. */
	static double price(PriceKeys k) {
		double v = k.bazaar() == null ? Double.NaN : PriceService.bazaarSell(k.bazaar());
		if (Double.isNaN(v) && k.lowestBin() != null) {
			v = PriceService.lowestBin(k.lowestBin());
		}
		return Double.isNaN(v) ? 0 : v;
	}

	/** Leaving the dungeon: the best chest's profit goes into the history. */
	private void endRun() {
		DungeonRun.Chest best = DungeonRun.CURRENT.bestChest();
		if (best != null) {
			past.add(best.profit());
			while (past.size() > MAX_HISTORY) {
				past.remove(0);
			}
			ConfigManager.markDirty();
		}
	}

	private void readChest(AbstractContainerScreen<?> screen, String name) {
		double value = 0;
		double cost = 0;
		int items = 0;
		boolean any = false;
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof Inventory) {
				continue;
			}
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) {
				continue;
			}
			any = true;
			String itemName = stack.getHoverName().getString();
			if (RewardChest.isOpenButton(itemName)) {
				List<String> lore = new ArrayList<>();
				ItemLore l = stack.get(DataComponents.LORE);
				if (l != null) {
					for (Component line : l.lines()) {
						lore.add(line.getString());
					}
				}
				cost = RewardChest.cost(lore);
				continue;
			}
			double each = 0;
			int count = stack.getCount();
			PriceKeys keys = ItemKeyReader.read(stack);
			if (keys != null) {
				each = price(keys);
			} else {
				String[] essence = RewardChest.essence(itemName);
				if (essence != null) {
					double p = PriceService.bazaarSell(essence[0]);
					each = Double.isNaN(p) ? 0 : p;
					count = Integer.parseInt(essence[1]);
				}
			}
			if (each > 0) {
				value += each * count;
				items++;
			}
		}
		if (any) {
			dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.REWARD_CHEST);
			DungeonRun.CURRENT.putChest(new DungeonRun.Chest(name, value, cost, items), now());
		}
	}

	private int buildLines() {
		DungeonRun run = DungeonRun.CURRENT;
		DungeonRun.Chest best = run.bestChest();
		int n = 0;
		buf[n++] = "Run Profit";
		for (DungeonRun.Chest c : run.chests()) {
			if (n >= buf.length - 3) {
				break;
			}
			buf[n++] = "§6" + c.name() + "§7: " + signed(c.profit()) + " §8(cost " + PriceFormat.coins(c.cost(), true) + ")"
					+ (c == best && run.chests().size() > 1 ? " §e★" : "");
		}
		if (run.totalLoot() > 0) {
			buf[n++] = "§7Loot picked up: §6" + PriceFormat.coins(run.totalLoot(), true);
		}
		if (history.get() && !past.isEmpty()) {
			double sum = 0;
			for (double v : past) {
				sum += v;
			}
			buf[n++] = "§8Last " + past.size() + " run" + (past.size() == 1 ? "" : "s") + ": avg " + signed(sum / past.size());
		}
		return n;
	}

	private static String signed(double v) {
		return (v >= 0 ? "§a+" : "§c-") + PriceFormat.coins(Math.abs(v), true);
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		for (double v : past) {
			a.add(v);
		}
		out.add("history", a);
	}

	@Override
	public void loadData(JsonObject in) {
		past.clear();
		if (in.has("history") && in.get("history").isJsonArray()) {
			for (JsonElement e : in.getAsJsonArray("history")) {
				try {
					past.add(e.getAsDouble());
				} catch (RuntimeException ignored) {
					// skip
				}
			}
		}
	}

	// ------------------------------------------------------------------ smoke test

	public List<String> linesForTest() {
		int n = buildLines();
		List<String> out = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			out.add(buf[i].replaceAll("§.", ""));
		}
		return out;
	}

	public int historySizeForTest() {
		return past.size();
	}

	public void clearHistoryForTest() {
		past.clear();
		ConfigManager.markDirty();
	}
}
