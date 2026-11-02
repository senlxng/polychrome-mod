package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.dungeon.DungeonText;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Teammate alerts in dungeons: a title when a teammate's health (from the dungeon scoreboard)
 * drops low, and when someone dies. Healers can turn on "Only as Healer"... it's just alerts.
 */
public final class TeammatesModule extends Module implements TickListener, MessageListener {
	private final NumberSetting low = add(new NumberSetting(
			"low", "Low health at", "Alert when a teammate drops below this much of their health", 30, 5, 80, 5, "%"));
	private final BooleanSetting lowAlert = add(new BooleanSetting(
			"low_alert", "Low health alert", "Title and ping when a teammate is low", true));
	private final BooleanSetting deathAlert = add(new BooleanSetting(
			"death_alert", "Death alert", "Title when a teammate dies", true));

	private final Map<String, Double> max = new HashMap<>();
	private final Map<String, Boolean> warned = new HashMap<>();
	private int seenSidebar = -1;

	public TeammatesModule() {
		super("teammates", "Teammate Alerts", "Alerts when a dungeon teammate is low on health or dies", Category.DUNGEONS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		max.clear();
		warned.clear();
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || !deathAlert.get() || (!SkyblockContext.inDungeon() && !testMode)) {
			return;
		}
		String who = DungeonText.death(TextUtil.clean(message.getString()));
		if (who != null && !who.equals("You")) {
			Alerts.alert(who + " died!", ChatFormatting.RED, true, false);
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if ((!SkyblockContext.inDungeon() && !testMode) || mc.player == null) {
			if (!max.isEmpty()) {
				max.clear();
				warned.clear();
			}
			return;
		}
		int v = SkyblockContext.sidebarVersion();
		if (v == seenSidebar) {
			return;
		}
		seenSidebar = v;
		String me = mc.player.getName().getString();
		for (int i = 0; i < SkyblockContext.sidebarCount(); i++) {
			DungeonText.Mate m = DungeonText.mate(TextUtil.clean(SkyblockContext.sidebarLine(i)));
			if (m == null || m.dead() || m.name().equals(me)) {
				continue;
			}
			double top = Math.max(max.getOrDefault(m.name(), 0.0), m.health());
			max.put(m.name(), top);
			double pct = m.health() / top * 100;
			boolean isLow = pct < low.get();
			if (isLow && lowAlert.get() && !warned.getOrDefault(m.name(), false)) {
				warned.put(m.name(), true);
				Alerts.alert(m.name() + " is low (" + Math.round(pct) + "%)!", ChatFormatting.GOLD, true, true);
			} else if (pct > low.get() + 15) {
				warned.put(m.name(), false);
			}
		}
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}
}
