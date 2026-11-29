package dev.senlxng.skyblockmod.quest;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Keeps the quest list: current objective and slayer quest from the scoreboard, plus a
 * short "done" list. Objectives count as done when the scoreboard objective changes to a new
 * one, or when chat says so. Pure Java; times in milliseconds.
 *
 * <p>Chat lines it understands (formats as seen on Hypixel; anything else is ignored):
 * "OBJECTIVE COMPLETE", "SLAYER QUEST STARTED!", "SLAYER QUEST COMPLETE!",
 * "SLAYER QUEST FAILED!", "NICE! SLAYER BOSS SLAIN!".
 */
public final class QuestTracker {
	public static final long DONE_SHOWN_MS = 60_000;
	private static final int MAX_DONE = 3;

	private String objective = "";
	private String slayerBoss = "";
	private String slayerProgress = "";
	private String slayerEvent = "";
	private long slayerEventAt = -1;
	private final List<String> done = new ArrayList<>();
	private final List<Long> doneAt = new ArrayList<>();

	/** Feeds the latest scoreboard values. */
	public void update(String objectiveText, String boss, String progress, long now) {
		String obj = objectiveText == null ? "" : objectiveText;
		// "Kill Endermen 0/5" -> "Kill Endermen 1/5" is the same objective with new progress, not a finished one
		if (!objective.isEmpty() && !base(obj).equals(base(objective))) {
			addDone(objective, now); // the old objective was finished
		}
		objective = obj;
		slayerBoss = boss == null ? "" : boss;
		slayerProgress = progress == null ? "" : progress;
	}

	/** Feeds one chat message (plain text, may contain several lines). */
	public void onChat(String raw, long now) {
		if (raw == null || raw.isEmpty()) {
			return;
		}
		String text = TextUtil.clean(raw).toUpperCase(Locale.ROOT);
		if (text.contains("SLAYER QUEST STARTED")) {
			slayerEvent("Slayer quest started", now);
		} else if (text.contains("SLAYER QUEST COMPLETE") || text.contains("SLAYER BOSS SLAIN")) {
			slayerEvent("Slayer quest complete", now);
		} else if (text.contains("SLAYER QUEST FAILED")) {
			slayerEvent("Slayer quest failed", now);
		} else if (text.contains("OBJECTIVE COMPLETE")) {
			// The objective's text follows on the next line, when Hypixel sends it
			String[] parts = raw.split("\n");
			for (int i = 1; i < parts.length; i++) {
				String line = TextUtil.clean(parts[i]);
				if (!line.isEmpty()) {
					addDone(line, now);
					return;
				}
			}
		}
	}

	private static final java.util.regex.Pattern PROGRESS = java.util.regex.Pattern.compile(
			"\\(?\\s*\\d[\\d,.]*\\s*/\\s*\\d[\\d,.]*\\s*\\)?|\\(?\\d+(\\.\\d+)?%\\)?");

	/** The objective without its progress ("Kill Endermen (3/5)" -> "Kill Endermen"), to tell objectives apart. */
	static String base(String text) {
		return PROGRESS.matcher(text).replaceAll("").replaceAll("\\s+", " ").trim();
	}

	private void slayerEvent(String text, long now) {
		slayerEvent = text;
		slayerEventAt = now;
	}

	private void addDone(String text, long now) {
		String key = base(text);
		for (int i = done.size() - 1; i >= 0; i--) {
			if (base(done.get(i)).equals(key)) { // same objective at another progress: keep only the latest
				done.remove(i);
				doneAt.remove(i);
			}
		}
		done.add(0, text);
		doneAt.add(0, now);
		while (done.size() > MAX_DONE) {
			done.remove(done.size() - 1);
			doneAt.remove(doneAt.size() - 1);
		}
	}

	/** The lines to show, title first. Empty when there's nothing. */
	public List<String> lines(long now) {
		List<String> out = new ArrayList<>(6);
		if (!objective.isEmpty()) {
			out.add("» " + objective);
		}
		if (!slayerBoss.isEmpty()) {
			out.add("Slayer: " + slayerBoss + (slayerProgress.isEmpty() ? "" : "  " + slayerProgress));
		} else if (slayerEventAt >= 0 && now - slayerEventAt < DONE_SHOWN_MS) {
			out.add(slayerEvent);
		}
		for (int i = 0; i < done.size(); i++) {
			if (now - doneAt.get(i) < DONE_SHOWN_MS) {
				out.add("✔ " + done.get(i));
			}
		}
		if (!out.isEmpty()) {
			out.add(0, "Quests");
		}
		return out;
	}

	public void clear() {
		objective = "";
		slayerBoss = "";
		slayerProgress = "";
		slayerEventAt = -1;
		done.clear();
		doneAt.clear();
	}
}
