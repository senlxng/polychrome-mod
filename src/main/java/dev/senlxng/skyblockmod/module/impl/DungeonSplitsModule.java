package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.dungeon.DungeonSplits;
import dev.senlxng.skyblockmod.dungeon.DungeonText;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Dungeon split timer (blood open, blood done, to boss, boss, total) with your best per floor,
 * and a short run summary in chat at the end: time, secrets, crypts, deaths, new bests.
 */
public final class DungeonSplitsModule extends Module implements MessageListener, TickListener {
	private final BooleanSetting summary = add(new BooleanSetting(
			"summary", "Run summary", "A short summary in chat when the run ends", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("splits", "Dungeon Splits", 0f, 0.5f,
			"Splits · F7", "Blood open 0:45 (0:41)", "Blood done 1:10", "To boss 0:30", "Boss 2:31", "Total 4:56"));
	private final DungeonSplits splits = new DungeonSplits();
	private final String[] lines = new String[7];
	private String floor = "";
	private int deaths;
	private int ticks;
	private long endedAt;

	public DungeonSplitsModule() {
		super("dungeon_splits", "Dungeon Splits", "Split timer with bests per floor, and a run summary", Category.DUNGEONS);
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
	public void saveData(JsonObject out) {
		out.add("best", splits.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		splits.fromJson(in.has("best") && in.get("best").isJsonObject() ? in.getAsJsonObject("best") : null);
	}

	public DungeonSplits splits() {
		return splits;
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || (!SkyblockContext.inDungeon() && !testMode)) {
			return;
		}
		String line = TextUtil.clean(message.getString());
		if (DungeonText.death(line) != null && splits.running()) {
			deaths++;
		}
		DungeonText.Split s = DungeonText.split(line);
		if (s == null || !splits.mark(s, now())) {
			return;
		}
		if (s == DungeonText.Split.START) {
			deaths = 0;
			String f = DungeonText.floor(SkyblockContext.zone());
			floor = f.isEmpty() ? floor : f;
		} else if (s == DungeonText.Split.END) {
			endedAt = now();
			int news = splits.saveBests(floor);
			ConfigManager.markDirty();
			if (summary.get()) {
				summary(news);
			}
		}
	}

	private void summary(int news) {
		StringBuilder sb = new StringBuilder("Run" + (floor.isEmpty() ? "" : " " + floor) + ": "
				+ clock(splits.part(4, 0)) + (((news >> 4) & 1) == 1 ? " (new best!)" : ""));
		int secrets = SkyblockContext.dungeonSecrets();
		int crypts = SkyblockContext.dungeonCrypts();
		if (secrets >= 0) {
			sb.append(" · ").append(secrets).append(" secrets");
		}
		if (crypts >= 0) {
			sb.append(" · ").append(crypts).append(" crypts");
		}
		sb.append(" · ").append(deaths).append(deaths == 1 ? " death" : " deaths");
		Alerts.chat(sb.toString(), ChatFormatting.AQUA);
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 10 != 0) {
			return;
		}
		boolean show = splits.running() || (splits.ended() && now() - endedAt < 60_000);
		if (!show || (!SkyblockContext.inDungeon() && !testMode && !splits.ended())) {
			hud.clear();
			return;
		}
		long now = now();
		int n = 0;
		lines[n++] = "Splits" + (floor.isEmpty() ? "" : " · " + floor);
		for (int i = 0; i < DungeonSplits.PARTS.length; i++) {
			long t = splits.part(i, now);
			if (t < 0) {
				continue;
			}
			long b = splits.best(floor, i);
			lines[n++] = DungeonSplits.PARTS[i] + " " + clock(t) + (b > 0 ? " (" + clock(b) + ")" : "");
		}
		hud.setLines(lines, n, mc.font);
	}

	static String clock(long ms) {
		long s = Math.max(0, ms / 1000);
		return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
	}

	private boolean testMode;

	public void setTestMode(boolean v, String testFloor) {
		testMode = v;
		floor = testFloor;
	}

	/** Box (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}
