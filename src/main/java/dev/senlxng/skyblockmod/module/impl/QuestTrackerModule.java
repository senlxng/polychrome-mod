package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.quest.QuestTracker;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Spec 4.4: a small list of what you're doing: the scoreboard objective, the slayer quest,
 * and objectives you just finished (from the scoreboard changing and from chat).
 */
public final class QuestTrackerModule extends Module implements TickListener, MessageListener {
	private static final int REFRESH_TICKS = 10;
	private static final int MAX_LINES = 8;

	private final BooleanSetting showDone = add(new BooleanSetting(
			"show_done", "Finished objectives", "Keep finished objectives on the list for a minute", true));
	private final BooleanSetting skyblockOnly = add(new BooleanSetting(
			"skyblock_only", "Only on SkyBlock", "Hide the list outside SkyBlock", true));
	private final NumberSetting opacity = add(new NumberSetting(
			"opacity", "Background", "Background opacity", 63, 0, 100, 1, "%"));
	private final ColorSetting accent = add(new ColorSetting(
			"accent", "Accent colour", "Colour of the bar on the left", Theme.ACCENT));

	private final TextBoxElement hud = addHud(new TextBoxElement("quests", "Quest Tracker", 0f, 0.4f,
			"Quests", "» Talk to the Banker", "Slayer: Revenant Horror I  (12/100) Combat XP", "✔ Collect 10 Wheat"));

	private final QuestTracker tracker = new QuestTracker();
	private final String[] buf = new String[MAX_LINES];
	private final StringBuilder objective = new StringBuilder(64);
	private int tickCounter;

	public QuestTrackerModule() {
		super("quest_tracker", "Quest Tracker",
				"Your objective, slayer quest and finished objectives on screen", Category.QUESTS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		tracker.clear();
		tickCounter = REFRESH_TICKS;
	}

	@Override
	protected void onDisable() {
		tracker.clear();
		hud.clear();
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (!actionBar && SkyblockContext.onSkyblock()) {
			tracker.onChat(message.getString(), now());
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++tickCounter < REFRESH_TICKS) {
			return;
		}
		tickCounter = 0;
		if (skyblockOnly.get() && !SkyblockContext.onSkyblock()) {
			hud.clear();
			return;
		}
		// Long objectives wrap onto several scoreboard lines: join them back together
		objective.setLength(0);
		for (int i = 0; i < SkyblockContext.objectiveCount(); i++) {
			if (i > 0) {
				objective.append(' ');
			}
			objective.append(SkyblockContext.objectiveLine(i));
		}
		long now = now();
		tracker.update(objective.toString(), SkyblockContext.slayerBoss(), SkyblockContext.slayerProgress(), now);

		hud.backgroundAlpha = (int) Math.round(opacity.get() * 2.55);
		hud.accent = accent.get();
		List<String> lines = tracker.lines(now);
		int n = 0;
		for (String line : lines) {
			if (n >= MAX_LINES) {
				break;
			}
			if (!showDone.get() && line.startsWith("✔")) {
				continue;
			}
			buf[n++] = line;
		}
		if (n <= 1) {
			hud.clear(); // just the title: nothing to show
		} else {
			hud.setLines(buf, n, mc.font);
		}
	}

	/** The lines on screen right now (smoke test). */
	public List<String> currentLines() {
		return tracker.lines(now());
	}
}
