package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.dungeon.RewardChest;
import dev.senlxng.skyblockmod.events.EventText;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.price.StackValue;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.ui.SideBox;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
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
 * Kuudra: a box with the run's phase (supplies, build, fight, kill) and its timer, supplies
 * recovered, and the run time; a split summary in chat at the end. In the Paid/Free reward
 * chest, a box with its value, cost (coins + key) and profit; the last runs' average.
 */
public final class KuudraModule extends Module implements TickListener, MessageListener, ScreenListener {
	private static final String[] PHASE = {"Supplies", "Build", "Fight", "Kill", "Done", "Failed"};

	private final TextBoxElement hud = addHud(new TextBoxElement("kuudra", "Kuudra", 0f, 0.25f,
			"Kuudra T5 · Supplies 3/6", "Build  0:42", "Run  3:15"));
	private final String[] lines = new String[4];
	private final TextBoxElement chestBox = new TextBoxElement("kuudra_chest", "Kuudra Chest", 0f, 0f, "Chest");
	private final String[] chestLines = new String[4];
	private final List<Double> profits = new ArrayList<>();
	private EventText.Kuudra phase;
	private final long[] phaseStart = new long[6];
	private long runStart;
	private int supplies;
	private int suppliesOf = 6;
	private String tier = "";
	private AbstractContainerScreen<?> chest;
	private double chestProfit = Double.NaN;
	private boolean chestCounted;
	private int ticks;

	{
		chestBox.backgroundAlpha = 230;
	}

	public KuudraModule() {
		super("kuudra", "Kuudra Helper", "Kuudra phases, supplies, run splits and reward chest profit", Category.EVENTS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		chest = null;
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		profits.forEach(a::add);
		out.add("profits", a);
	}

	@Override
	public void loadData(JsonObject in) {
		profits.clear();
		JsonElement el = in.get("profits");
		if (el != null && el.isJsonArray()) {
			for (JsonElement e : el.getAsJsonArray()) {
				profits.add(e.getAsDouble());
			}
		}
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return;
		}
		String s = TextUtil.clean(message.getString());
		long now = System.currentTimeMillis();
		int[] sup = EventText.supplies(s);
		if (sup != null) {
			supplies = sup[0];
			suppliesOf = sup[1];
			return;
		}
		EventText.Kuudra k = EventText.kuudra(s);
		if (k == null) {
			return;
		}
		if (k == EventText.Kuudra.SUPPLIES) {
			runStart = now;
			supplies = 0;
		}
		phase = k;
		phaseStart[k.ordinal()] = now;
		if (k == EventText.Kuudra.DONE || k == EventText.Kuudra.FAILED) {
			summary(now);
		}
	}

	private void summary(long now) {
		if (runStart == 0) {
			return;
		}
		StringBuilder b = new StringBuilder("Kuudra " + (tier.isEmpty() ? "" : tier + " ")
				+ (phase == EventText.Kuudra.DONE ? "done" : "failed") + " in " + mmss(now - runStart));
		String sep = " (";
		for (int i = 0; i < 4; i++) {
			long start = phaseStart[i];
			long end = i < 3 && phaseStart[i + 1] > start ? phaseStart[i + 1] : now;
			if (start >= runStart && start > 0) {
				b.append(sep).append(PHASE[i].toLowerCase(java.util.Locale.ROOT)).append(' ').append(mmss(end - start));
				sep = ", ";
			}
		}
		if (!sep.equals(" (")) {
			b.append(')');
		}
		Alerts.chat(b.toString(), ChatFormatting.GOLD);
	}

	@Override
	public void onTick(Minecraft mc) {
		if (chest != null && mc.gui.screen() != chest) {
			chest = null;
			chestBox.clear();
		}
		if (++ticks % 10 != 0) {
			return;
		}
		if (chest != null) {
			readChest(chest);
		}
		boolean here = SkyblockContext.island() == Island.KUUDRA || testMode;
		if (!here) {
			if (phase != null && phase != EventText.Kuudra.DONE && phase != EventText.Kuudra.FAILED) {
				phase = null; // left mid-run
			}
			hud.clear();
			return;
		}
		for (int i = 0; i < SkyblockContext.sidebarCount() && tier.isEmpty(); i++) {
			String t = EventText.kuudraTier(TextUtil.clean(SkyblockContext.sidebarLine(i)));
			if (t != null) {
				tier = t;
			}
		}
		long now = System.currentTimeMillis();
		int n = 0;
		lines[n++] = "Kuudra" + (tier.isEmpty() ? "" : " " + tier) + " · Supplies " + supplies + "/" + suppliesOf;
		if (phase == null) {
			lines[n++] = "Waiting for the run to start";
		} else {
			lines[n++] = PHASE[phase.ordinal()] + (phase.ordinal() < 4 ? "  " + mmss(now - phaseStart[phase.ordinal()]) : "");
			if (runStart > 0) {
				lines[n++] = "Run  " + mmss((phase.ordinal() >= 4 ? phaseStart[phase.ordinal()] : now) - runStart);
			}
		}
		if (!profits.isEmpty()) {
			lines[n++] = "Avg chest profit " + TextUtil.formatCompact(average());
		}
		hud.setLines(lines, n, mc.font);
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen s, int width, int height) {
		if (!(s instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		String title = TextUtil.clean(s.getTitle().getString());
		if (!title.equals("Paid Chest") && !title.equals("Free Chest")) {
			return;
		}
		if (cs != chest) {
			chest = cs;
			chestCounted = false;
		}
		ScreenEvents.afterExtract(s).register((x, g, mx, my, pt) -> SideBox.draw(g, mc.font, cs, chestBox));
	}

	/** Values the open reward chest (also the smoke test's way in). */
	public void readChest(AbstractContainerScreen<?> cs) {
		double value = 0;
		double cost = 0;
		List<String> lore = new ArrayList<>();
		for (Slot s : cs.getMenu().slots) {
			if (s.container instanceof Inventory || !s.hasItem()) {
				continue;
			}
			ItemStack st = s.getItem();
			String name = TextUtil.clean(st.getHoverName().getString());
			ItemLore l = st.get(DataComponents.LORE);
			lore.clear();
			if (l != null) {
				for (Component c : l.lines()) {
					lore.add(TextUtil.clean(c.getString()));
				}
			}
			if (lore.contains("Cost")) {
				// The open button: coins, plus a key if one is listed
				cost += RewardChest.cost(lore);
				for (String line : lore) {
					if (line.contains("Kuudra Key")) {
						double key = ItemValue.buyByName(line.replaceAll("\\s*x\\d+$", "").trim());
						if (!Double.isNaN(key)) {
							cost += key;
						}
					}
				}
				continue;
			}
			String[] ess = RewardChest.essence(name);
			if (ess != null) {
				double each = PriceService.bazaarSell(ess[0]);
				if (!Double.isNaN(each)) {
					value += each * Double.parseDouble(ess[1]);
				}
				continue;
			}
			double v = StackValue.of(st);
			if (!Double.isNaN(v)) {
				value += v;
			}
		}
		chestProfit = value - cost;
		chestLines[0] = TextUtil.clean(cs.getTitle().getString());
		chestLines[1] = "Value " + TextUtil.formatCompact(value);
		chestLines[2] = "Cost " + TextUtil.formatCompact(cost);
		chestLines[3] = "Profit " + TextUtil.formatCompact(chestProfit);
		chestBox.accent = chestProfit >= 0 ? 0xFF55FF55 : 0xFFFF5050;
		chestBox.setLines(chestLines, 4, Minecraft.getInstance().font);
		if (!chestCounted && value > 0) {
			chestCounted = true;
			profits.add(chestProfit);
			while (profits.size() > 20) {
				profits.remove(0);
			}
			ConfigManager.markDirty();
		}
	}

	private double average() {
		double s = 0;
		for (double p : profits) {
			s += p;
		}
		return profits.isEmpty() ? 0 : s / profits.size();
	}

	private static String mmss(long ms) {
		long s = Math.max(0, ms / 1000);
		return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			phase = null;
			runStart = 0;
			supplies = 0;
			tier = "";
			hud.clear();
		}
	}

	public String phaseForTest() {
		return phase == null ? "" : phase.name();
	}

	public int suppliesForTest() {
		return supplies;
	}

	public double chestProfitForTest() {
		return chestProfit;
	}

	public void forgetProfitsForTest(int keep) {
		while (profits.size() > keep) {
			profits.remove(profits.size() - 1);
		}
	}

	public int profitCount() {
		return profits.size();
	}

	public TextBoxElement hudForTest() {
		return hud;
	}
}
