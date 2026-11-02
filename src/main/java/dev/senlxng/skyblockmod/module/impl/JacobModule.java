package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.garden.Crop;
import dev.senlxng.skyblockmod.garden.GardenState;
import dev.senlxng.skyblockmod.garden.JacobContest;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/**
 * Jacob's Farming Contests: a countdown to the next one (with its crops, from the tab list),
 * and during a contest your amount, your bracket, your best ever for that crop and the
 * lowest amounts you've held each medal with. Contests start every hour at :15.
 */
public final class JacobModule extends Module implements TickListener {
	private final BooleanSetting remind = add(new BooleanSetting(
			"remind", "1-minute reminder", "Say in chat a minute before a contest starts", true));
	private final BooleanSetting everywhere = add(new BooleanSetting(
			"everywhere", "Show everywhere", "Show the countdown anywhere on SkyBlock, not just the Garden", false));

	private final TextBoxElement hud = addHud(new TextBoxElement("jacob", "Jacob's Contest", 0.5f, 0f,
			"Jacob's · Wheat · 14m 02s left", "Collected 123,456 (GOLD)", "Best 1.2M · Plat ≤ 1.1M"));
	private final JacobContest.Records records = new JacobContest.Records();
	private final JacobContest.Status status = new JacobContest.Status();
	private final String[] sidebar = new String[15];
	private final String[] lines = new String[4];
	private final List<Crop> nextCrops = new ArrayList<>();
	private long remindedFor;
	private int seenSidebar = -1;
	private int ticks;

	public JacobModule() {
		super("jacob", "Jacob's Contest", "Countdown, your amount and medal, best ever and medal amounts per crop",
				Category.GARDEN);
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
		out.add("records", records.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		if (in.has("records") && in.get("records").isJsonObject()) {
			records.fromJson(in.getAsJsonObject("records"));
		}
	}

	public JacobContest.Records records() {
		return records;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 10 != 0) {
			return;
		}
		GardenState.tick();
		if (!SkyblockContext.onSkyblock()) {
			hud.clear();
			return;
		}
		int sv = SkyblockContext.sidebarVersion();
		if (sv != seenSidebar) { // only read the sidebar again when it changed
			seenSidebar = sv;
			int n = Math.min(SkyblockContext.sidebarCount(), sidebar.length);
			for (int i = 0; i < n; i++) {
				sidebar[i] = TextUtil.clean(SkyblockContext.sidebarLine(i));
			}
			JacobContest.parseSidebar(sidebar, n, status);
		}
		if (status.active()) {
			records.record(status.crop, status.collected, status.medal);
			if (records.takeDirty()) {
				ConfigManager.markDirty();
			}
		}
		if (GardenState.inGarden() && !GardenState.tab().jacobCrops.isEmpty()) {
			nextCrops.clear();
			nextCrops.addAll(GardenState.tab().jacobCrops);
		}
		long now = System.currentTimeMillis();
		long start = JacobContest.currentOrNextStart(now);
		if (remind.get() && start > now && start - now <= 60_000 && remindedFor != start) {
			remindedFor = start;
			Alerts.alert("Jacob's contest in 1 minute" + (nextCrops.isEmpty() ? "" : ": " + cropNames()), ChatFormatting.YELLOW,
					false, true);
		}
		if (!everywhere.get() && !GardenState.inGarden() && !status.active()) {
			hud.clear();
			return;
		}
		build(now, start);
		hud.setLines(lines, count, mc.font);
	}

	private int count;

	private void build(long now, long start) {
		count = 0;
		if (status.active()) {
			Crop c = status.crop;
			lines[count++] = "Jacob's · " + c.displayName
					+ (Double.isNaN(status.timeLeft) ? "" : " · " + TextUtil.formatDuration(status.timeLeft) + " left");
			lines[count++] = "Collected " + (status.collected < 0 ? "?" : TextUtil.formatNumber(status.collected))
					+ (status.medal != null ? " (" + status.medal.name() + ")" : "");
			lines[count++] = "Best " + TextUtil.formatCompact(records.best(c)) + medals(c);
		} else {
			long in = start - now;
			lines[count++] = "Jacob's in " + TextUtil.formatDuration(in / 1000.0);
			if (!nextCrops.isEmpty()) {
				lines[count++] = cropNames();
			}
		}
	}

	private String cropNames() {
		StringBuilder sb = new StringBuilder();
		for (Crop c : nextCrops) {
			sb.append(sb.isEmpty() ? "" : ", ").append(c.displayName);
		}
		return sb.toString();
	}

	/** " · Gold ≤ 812k · Plat ≤ 1.1M" for medals you've held this crop with. */
	private String medals(Crop c) {
		StringBuilder sb = new StringBuilder();
		for (JacobContest.Medal m : new JacobContest.Medal[] {JacobContest.Medal.GOLD, JacobContest.Medal.PLATINUM,
				JacobContest.Medal.DIAMOND}) {
			long at = records.medalAt(c, m);
			if (at >= 0) {
				String name = m == JacobContest.Medal.PLATINUM ? "Plat" : m.name().charAt(0) + m.name().substring(1).toLowerCase(java.util.Locale.ROOT);
				sb.append(" · ").append(name).append(" ≤ ").append(TextUtil.formatCompact(at));
			}
		}
		return sb.toString();
	}

	/** Box lines (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}
