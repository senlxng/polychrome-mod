package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.qol.Session;
import dev.senlxng.skyblockmod.skyblock.Skill;
import dev.senlxng.skyblockmod.skyblock.SkillTracker;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/**
 * Session summary: from when you join SkyBlock until you leave (or log out), the coins you
 * made, skill XP per skill and rare drops. When you leave it's saved; the next time you join
 * SkyBlock chat shows "Last session: ...". /polychrome session shows the current one.
 */
public final class SessionModule extends Module implements TickListener {
	private Session session;
	private final double[] xpAtStart = new double[Skill.VALUES.length];
	private final List<String> lastSummary = new ArrayList<>();
	private boolean lastShown = true;
	private boolean wasOn;
	private int ticks;

	public SessionModule() {
		super("session", "Session Summary", "Coins, skill XP and rare drops of your play session, shown when you come back",
				Category.UTILITIES);
		// Logging out doesn't pass through a SkyBlock island change, so end the session here too
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			if (isEnabled()) {
				end(false);
			}
		});
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		lastSummary.forEach(a::add);
		out.add("last", a);
		out.addProperty("shown", lastShown);
	}

	@Override
	public void loadData(JsonObject in) {
		lastSummary.clear();
		JsonElement el = in.get("last");
		if (el != null && el.isJsonArray()) {
			for (JsonElement e : el.getAsJsonArray()) {
				lastSummary.add(e.getAsString());
			}
		}
		lastShown = !in.has("shown") || in.get("shown").getAsBoolean();
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 20 != 0) {
			return;
		}
		boolean on = SkyblockContext.onSkyblock();
		if (on && !wasOn) {
			joined();
		} else if (!on && wasOn) {
			end(true);
		}
		wasOn = on;
		if (on && session == null && SkyblockContext.purse() > 0) {
			begin(System.currentTimeMillis(), SkyblockContext.purse());
		}
	}

	private void joined() {
		if (!lastShown && !lastSummary.isEmpty()) {
			lastShown = true;
			Alerts.chat("Last session:", ChatFormatting.AQUA);
			for (String l : lastSummary) {
				Alerts.chat("  " + l, ChatFormatting.GRAY);
			}
			ConfigManager.markDirty();
		}
	}

	/** Starts a session now (also the smoke test's way in). */
	public void begin(long now, double purse) {
		session = new Session(now, purse);
		startPurse = purse;
		SkillTracker t = tracker();
		for (Skill s : Skill.VALUES) {
			xpAtStart[s.ordinal()] = t == null ? 0 : t.state(s).rate.sessionXp();
		}
	}

	/** The current session's lines (skill XP and drops read now). */
	public List<String> current() {
		if (session == null) {
			return List.of();
		}
		// Built from the skill trackers and the drop log, so nothing is counted twice
		return fill(session.start(), startPurse)
				.lines(System.currentTimeMillis(), SkyblockContext.purse() > 0 ? SkyblockContext.purse() : Double.NaN);
	}

	private double startPurse = Double.NaN;

	private Session fill(long start, double purse) {
		Session s = new Session(start, purse);
		SkillTracker t = tracker();
		if (t != null) {
			for (Skill k : Skill.VALUES) {
				s.xp(k.displayName, t.state(k).rate.sessionXp() - xpAtStart[k.ordinal()]);
			}
		}
		DropLogModule drops = (DropLogModule) ModuleManager.byId("drop_log");
		if (drops != null) {
			for (DropLogModule.Entry e : drops.log()) {
				if (e.time() >= start) {
					s.drop(e.value());
				}
			}
		}
		return s;
	}

	/** Ends the session: saves the summary (and says it in chat when {@code say}). */
	public void end(boolean say) {
		end(say, SkyblockContext.purse() > 0 ? SkyblockContext.purse() : Double.NaN);
	}

	/** Ends the session with this purse (NaN = unknown); also the smoke test's way in. */
	public void end(boolean say, double purseNow) {
		if (session == null) {
			return;
		}
		List<String> lines = fill(session.start(), startPurse).lines(System.currentTimeMillis(), purseNow);
		session = null;
		if (lines.isEmpty()) {
			return;
		}
		lastSummary.clear();
		lastSummary.addAll(lines);
		lastShown = say;
		if (say) {
			Alerts.chat("Session summary:", ChatFormatting.AQUA);
			for (String l : lines) {
				Alerts.chat("  " + l, ChatFormatting.GRAY);
			}
		}
		ConfigManager.markDirty();
		ConfigManager.saveNow(); // the game may be closing
	}

	private static SkillTracker tracker() {
		SkillTrackerModule m = (SkillTrackerModule) ModuleManager.byId("skill_tracker");
		return m == null ? null : m.tracker();
	}

	public List<String> lastForTest() {
		return lastSummary;
	}

	public void forgetForTest() {
		lastSummary.clear();
		lastShown = true;
		session = null;
	}
}
