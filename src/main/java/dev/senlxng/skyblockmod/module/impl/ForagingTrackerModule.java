package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.foraging.ChopWatcher;
import dev.senlxng.skyblockmod.foraging.ForagingText;
import dev.senlxng.skyblockmod.garden.GardenText;
import dev.senlxng.skyblockmod.hud.BarBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.skyblock.XpRate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Foraging box: logs per hour (log items going into your inventory, paused when you stop),
 * logs chopped, your Foraging Fortune (tab list Stats widget) and the axe's, and a cooldown
 * bar for the axe ability (Treecapitator etc.: started when you chop a log, length from the
 * axe's "Cooldown:" line, 2 s if it has none).
 */
public final class ForagingTrackerModule extends Module implements TickListener {
	private final NumberSetting idle = add(new NumberSetting(
			"idle", "Pause after", "Stop the clock when no logs come in for this long", 30, 5, 300, 5, " s"));

	private final BarBoxElement hud = addHud(new BarBoxElement("foraging", "Foraging", 0f, 0.7f,
			"Foraging", "Logs 3.2k/h · +540 · 120 chopped", "Fortune ☘210 · axe +45", "Treecapitator  1.2s"));
	private final XpRate logs = new XpRate();
	private final List<String> lore = new ArrayList<>();
	private int lastLogCount = -1;
	private final ItemStack[] slotStack = new ItemStack[64];
	private final boolean[] slotIsLog = new boolean[64];
	private ItemStack lastHeld;
	private double axeCooldown = Double.NaN;
	private double axeFortune;
	private String axeName = "";
	private long seenChop;
	private long cooldownStart;
	private int ticks;

	public ForagingTrackerModule() {
		super("foraging_tracker", "Foraging Tracker", "Logs per hour, foraging fortune and axe cooldown", Category.FORAGING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		ChopWatcher.tick(mc);
		if (mc.player == null || (!SkyblockContext.onSkyblock() && !testMode)) {
			hud.clear();
			return;
		}
		long nowMs = System.currentTimeMillis();
		if (ChopWatcher.lastChopAt() != seenChop) {
			seenChop = ChopWatcher.lastChopAt();
			cooldownStart = nowMs; // the ability fired with this chop
		}
		if (++ticks % 5 != 0) {
			return;
		}
		ItemStack held = mc.player.getMainHandItem();
		if (held != lastHeld) {
			lastHeld = held;
			readAxe(held);
		}
		// Log items in the inventory: count what comes in (dropping or selling isn't counted)
		int count = 0;
		var inv = mc.player.getInventory();
		for (int i = 0; i < inv.getContainerSize() && i < slotStack.length; i++) {
			ItemStack st = inv.getItem(i);
			if (st != slotStack[i]) { // only read the name of an item we haven't seen in this slot
				slotStack[i] = st;
				slotIsLog[i] = !st.isEmpty() && ForagingText.isLogItem(TextUtil.clean(st.getHoverName().getString()));
			}
			if (slotIsLog[i]) {
				count += st.getCount();
			}
		}
		long t = System.nanoTime() / 1_000_000;
		long idleMs = Math.round(idle.get() * 1000);
		if (lastLogCount >= 0 && count > lastLogCount) {
			logs.add(t, count - lastLogCount, idleMs);
		}
		lastLogCount = count;
		boolean axe = held.getItem() instanceof AxeItem;
		boolean recent = logs.sessionXp() > 0 && !logs.idle(t, 5 * 60_000);
		if (!axe && !recent) {
			hud.clear();
			return;
		}
		double ph = logs.perHour(10 * 60_000);
		hud.begin();
		hud.line("Foraging", logs.idle(t, idleMs) && logs.sessionXp() > 0 ? "Paused" : null);
		hud.line("Logs " + (Double.isNaN(ph) ? "..." : TextUtil.formatCompact(ph) + "/h") + " · +"
				+ TextUtil.formatCompact(logs.sessionXp()) + " · " + ChopWatcher.chops() + " chopped", null);
		double total = tabFortune();
		hud.line("Fortune " + (Double.isNaN(total) ? "?" : "☘" + TextUtil.formatNumber(total))
				+ (axeFortune > 0 ? " · axe +" + TextUtil.formatNumber(axeFortune) : ""), null);
		if (axe) {
			double cd = Double.isNaN(axeCooldown) ? 2 : axeCooldown;
			double left = cd - (nowMs - cooldownStart) / 1000.0;
			if (cooldownStart == 0 || left <= 0) {
				hud.bar(axeName, "ready", 1);
			} else {
				hud.bar(axeName, String.format(java.util.Locale.ROOT, "%.1fs", left), 1 - left / cd);
			}
		}
		hud.end(mc.font);
	}

	private void readAxe(ItemStack held) {
		axeCooldown = Double.NaN;
		axeFortune = 0;
		axeName = TextUtil.clean(held.getHoverName().getString());
		ItemLore l = held.get(DataComponents.LORE);
		if (l == null) {
			return;
		}
		lore.clear();
		for (Component c : l.lines()) {
			lore.add(TextUtil.clean(c.getString()));
		}
		axeCooldown = ForagingText.cooldown(lore);
		axeFortune = ForagingText.fortune(lore);
	}

	/** "Foraging Fortune: ☘123" from the tab list, NaN if not shown. */
	private static double tabFortune() {
		for (int i = 0; i < SkyblockContext.tabCount(); i++) {
			String l = SkyblockContext.tabLine(i);
			if (l.startsWith("Foraging Fortune:")) {
				return GardenText.valueAfterColon(l);
			}
		}
		return Double.NaN;
	}

	public double logsForTest() {
		return logs.sessionXp();
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}

	/** Box (smoke test). */
	public BarBoxElement hudForTest() {
		return hud;
	}
}
