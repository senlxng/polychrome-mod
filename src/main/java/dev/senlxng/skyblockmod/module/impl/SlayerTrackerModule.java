package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.slayer.SlayerTracker;
import dev.senlxng.skyblockmod.slayer.SlayerType;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * M14: slayer profit, drops and XP per hour, per boss type, for this session and all time.
 * Counts from the scoreboard's slayer quest and Hypixel's chat lines; drop values from the
 * bazaar (instant sell) or lowest BIN. Shown in a movable window while you're slaying.
 */
public final class SlayerTrackerModule extends Module implements TickListener, MessageListener {
	private static final int MAX_LINES = 16;

	private final BooleanSetting allTime = add(new BooleanSetting(
			"all_time", "All-time numbers", "Show all-time totals instead of this session", false));
	private final NumberSetting topDrops = add(new NumberSetting(
			"top_drops", "Drops listed", "How many drops to list (most valuable first)", 4, 0, 8, 1, ""));
	private final NumberSetting hideAfter = add(new NumberSetting(
			"hide_after", "Hide after", "Hide the window after this many minutes without slaying", 10, 1, 60, 1, " min"));
	private final KeySetting resetKey = add(new KeySetting(
			"reset_key", "Reset key", "Starts a new session (all-time totals stay). Also: /polychrome slayer reset", KeySetting.NONE));
	private final NumberSetting opacity = add(new NumberSetting(
			"opacity", "Background", "Background opacity", 63, 0, 100, 1, "%"));
	private final ColorSetting accent = add(new ColorSetting(
			"accent", "Accent colour", "Colour of the bar on the left", Theme.ACCENT));

	private final TextBoxElement hud = addHud(new TextBoxElement("slayer", "Slayer Tracker", 0f, 0.78f,
			"Slayer · Revenant Horror IV", "Bosses: 12 §8(3.2/h)", "XP: 6,000 §8(1.6k/h)",
			"Drops: §61.2M §7· Cost: §c600k", "Profit: §a+600k §8(+150k/h)", "§7 Foul Flesh ×9 §6(270k)",
			"§8Session · 3h 45m"));

	private final SlayerTracker tracker = new SlayerTracker();
	private final String[] buf = new String[MAX_LINES];
	// RNG meter per slayer type: stored XP (from the quest summary) and goal (from the RNG Meter menu)
	private final double[] rngStored = new double[SlayerType.VALUES.length];
	private final double[] rngGoal = new double[SlayerType.VALUES.length];
	private final List<String> loreBuf = new ArrayList<>();

	{
		java.util.Arrays.fill(rngStored, Double.NaN);
		java.util.Arrays.fill(rngGoal, Double.NaN);
	}
	private long lastTickAt;
	private int tickCounter;
	private boolean keyWasDown;
	private boolean testShow;

	public SlayerTrackerModule() {
		super("slayer_tracker", "Slayer Tracker",
				"Slayer profit, drops and XP per hour, per boss, for the session and all time", Category.SLAYER);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		lastTickAt = 0;
		keyWasDown = true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	/** What one drop is worth: bazaar instant-sell, else lowest BIN; NaN if unknown. */
	private static double price(String name) {
		return dev.senlxng.skyblockmod.price.ItemValue.sellByName(name);
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (!actionBar && SkyblockContext.onSkyblock()) {
			readRng(TextUtil.clean(message.getString()));
		}
		if (!actionBar && SkyblockContext.onSkyblock() && tracker.onChat(message.getString(), now(), SlayerTrackerModule::price)) {
			dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.SLAYER_CHAT);
			ConfigManager.markDirty();
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (resetKey.isBound()) {
			boolean down = mc.gui.screen() == null && InputConstants.isKeyDown(mc.getWindow(), resetKey.get());
			if (down && !keyWasDown) {
				resetSession(mc);
			}
			keyWasDown = down;
		}
		if (++tickCounter < 10) {
			return;
		}
		tickCounter = 0;
		readRngMenu(mc);
		long now = now();
		if (SkyblockContext.onSkyblock()) {
			tracker.tick(SkyblockContext.slayerBoss(), now, lastTickAt == 0 ? 0 : now - lastTickAt);
		}
		lastTickAt = now;
		hud.backgroundAlpha = (int) Math.round(opacity.get() * 2.55);
		hud.accent = accent.get();
		SlayerType type = tracker.currentType();
		boolean recent = now - tracker.lastActive() < hideAfter.get() * 60_000;
		// No slayer bosses in the Garden or the mines; their boxes use that space
		boolean garden = SkyblockContext.island() == dev.senlxng.skyblockmod.skyblock.Island.GARDEN
				|| dev.senlxng.skyblockmod.mining.MiningState.onMiningIsland() || SkyblockContext.inDungeon();
		if (type == null || (!testShow && (!recent || !SkyblockContext.onSkyblock())) || garden) {
			hud.clear();
			return;
		}
		// Rebuilt every half second: the per-hour numbers and time move even without new events
		int n = buildLines(type);
		hud.setLines(buf, n, mc.font);
	}

	private int buildLines(SlayerType type) {
		boolean all = allTime.get();
		SlayerTracker.Stats s = tracker.stats(type, all);
		SlayerType.Quest q = tracker.lastQuest();
		int n = 0;
		buf[n++] = "Slayer · " + type.bossName + (q != null && q.type() == type && q.tier() > 0 ? " " + roman(q.tier()) : "");
		buf[n++] = "Bosses: " + s.kills + perHour(s, s.kills, false) + (s.fails > 0 ? " §c" + s.fails + " failed" : "");
		buf[n++] = "XP: " + TextUtil.formatNumber(s.xp) + perHour(s, s.xp, false);
		long toNext = tracker.toNextLevel(type);
		if (toNext > 0) {
			// How many more bosses of the current tier that is
			int perBoss = q != null && q.type() == type ? type.xp(q.tier()) : 0;
			buf[n++] = "§7Level " + tracker.level(type) + " · next in " + TextUtil.formatNumber(toNext) + " XP"
					+ (perBoss > 0 ? " §8(~" + (toNext + perBoss - 1) / perBoss + " bosses)" : "");
		} else if (toNext == 0) {
			buf[n++] = "§7Level " + tracker.level(type) + " · §6maxed";
		}
		double goal = rngGoal[type.ordinal()];
		if (!Double.isNaN(goal) && goal > 0) {
			double stored = Double.isNaN(rngStored[type.ordinal()]) ? 0 : rngStored[type.ordinal()];
			int perBoss = q != null && q.type() == type ? type.xp(q.tier()) : 0;
			double left = Math.max(0, goal - stored);
			buf[n++] = "§dRNG " + Math.round(Math.min(1, stored / goal) * 100) + "% §7(" + TextUtil.formatCompact(stored)
					+ " / " + TextUtil.formatCompact(goal) + ")" + (perBoss > 0 ? " §8~" + (long) Math.ceil(left / perBoss) + " bosses" : "");
		}
		buf[n++] = "Drops: §6" + PriceFormat.coins(s.dropValue, true) + " §7· Cost: §c" + PriceFormat.coins(s.cost, true);
		double profit = s.profit();
		buf[n++] = "Profit: " + signed(profit) + perHour(s, profit, true);
		// Most valuable drops first
		List<Map.Entry<String, Double>> drops = new ArrayList<>(s.dropValues.entrySet());
		drops.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
		int shown = 0;
		for (Map.Entry<String, Double> d : drops) {
			if (shown >= topDrops.getInt() || n >= MAX_LINES - 1) {
				break;
			}
			buf[n++] = "§7 " + d.getKey() + " ×" + s.drops.getOrDefault(d.getKey(), 0)
					+ (d.getValue() > 0 ? " §6(" + PriceFormat.coins(d.getValue(), true) + ")" : "");
			shown++;
		}
		buf[n++] = "§8" + (all ? "All time" : "Session") + " · " + TextUtil.formatDuration(s.activeMs / 1000.0);
		return n;
	}

	private static String perHour(SlayerTracker.Stats s, double v, boolean coins) {
		double h = s.perHour(v);
		if (Double.isNaN(h)) {
			return "";
		}
		String text = coins ? (h >= 0 ? "+" : "-") + PriceFormat.coins(Math.abs(h), true)
				: TextUtil.formatCompact(h);
		return " §8(" + text + "/h)";
	}

	private static String signed(double v) {
		return (v >= 0 ? "§a+" : "§c-") + PriceFormat.coins(Math.abs(v), true);
	}

	private static String roman(int tier) {
		return switch (tier) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			default -> "V";
		};
	}

	/** New session; all-time totals stay. Used by the key and /polychrome slayer reset. */
	public void resetSession(Minecraft mc) {
		tracker.resetSession();
		if (mc.player != null) {
			mc.player.sendOverlayMessage(Component.literal("Slayer session reset").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Clears all-time totals too (/polychrome slayer reset all). */
	public void resetAll() {
		tracker.resetAll();
		ConfigManager.markDirty();
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("total", tracker.toJson());
		JsonObject rng = new JsonObject();
		for (SlayerType t : SlayerType.VALUES) {
			if (!Double.isNaN(rngGoal[t.ordinal()])) {
				JsonObject e = new JsonObject();
				e.addProperty("stored", Double.isNaN(rngStored[t.ordinal()]) ? 0 : rngStored[t.ordinal()]);
				e.addProperty("goal", rngGoal[t.ordinal()]);
				rng.add(t.name(), e);
			}
		}
		out.add("rng", rng);
	}

	@Override
	public void loadData(JsonObject in) {
		tracker.fromJson(in.has("total") && in.get("total").isJsonObject() ? in.getAsJsonObject("total") : null);
		java.util.Arrays.fill(rngStored, Double.NaN);
		java.util.Arrays.fill(rngGoal, Double.NaN);
		if (in.has("rng") && in.get("rng").isJsonObject()) {
			JsonObject rng = in.getAsJsonObject("rng");
			for (SlayerType t : SlayerType.VALUES) {
				if (rng.has(t.name())) {
					JsonObject e = rng.getAsJsonObject(t.name());
					rngStored[t.ordinal()] = e.get("stored").getAsDouble();
					rngGoal[t.ordinal()] = e.get("goal").getAsDouble();
				}
			}
		}
	}

	/** "RNG Meter - 12,345 Stored XP" after a boss: stored XP for the current slayer. */
	private void readRng(String line) {
		long stored = dev.senlxng.skyblockmod.combat.CombatText.rngStored(line);
		SlayerType t = tracker.currentType();
		if (stored >= 0 && t != null) {
			rngStored[t.ordinal()] = stored;
			ConfigManager.markDirty();
		}
	}

	/** In an RNG Meter menu: the selected drop's "stored / goal". */
	private void readRngMenu(Minecraft mc) {
		if (!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen)) {
			return;
		}
		String title = TextUtil.clean(screen.getTitle().getString());
		if (!title.contains("RNG Meter")) {
			return;
		}
		SlayerType type = tracker.currentType();
		for (SlayerType t : SlayerType.VALUES) {
			if (title.contains(t.bossName) || title.contains(t.bossName.split(" ")[0])) {
				type = t;
			}
		}
		if (type == null) {
			return;
		}
		for (var slot : screen.getMenu().slots) {
			var lore = slot.getItem().get(net.minecraft.core.component.DataComponents.LORE);
			if (lore == null) {
				continue;
			}
			loreBuf.clear();
			for (Component c : lore.lines()) {
				loreBuf.add(TextUtil.clean(c.getString()));
			}
			double[] r = dev.senlxng.skyblockmod.combat.CombatText.rngFromLore(loreBuf);
			if (r != null) {
				setRng(type, r[0], r[1]);
				return;
			}
		}
	}

	/** Sets a slayer's RNG meter (menu reader and smoke test). */
	public void setRng(SlayerType type, double stored, double goal) {
		rngStored[type.ordinal()] = stored;
		rngGoal[type.ordinal()] = goal;
		ConfigManager.markDirty();
	}

	// ------------------------------------------------------------------ smoke test

	public SlayerTracker trackerForTest() {
		return tracker;
	}

	/** A chat line through the same path as real chat, without the SkyBlock check (smoke test). */
	public void chatForTest(String line) {
		tracker.onChat(line, now(), SlayerTrackerModule::price);
	}

	/** Keeps the window on screen even off SkyBlock (smoke test screenshot). */
	public void showForTest(boolean show) {
		testShow = show;
	}

	/** Window lines without colour codes (smoke test). */
	public List<String> linesForTest() {
		SlayerType type = tracker.currentType();
		List<String> out = new ArrayList<>();
		if (type != null) {
			int n = buildLines(type);
			for (int i = 0; i < n; i++) {
				out.add(buf[i].replaceAll("§.", ""));
			}
		}
		return out;
	}
}
