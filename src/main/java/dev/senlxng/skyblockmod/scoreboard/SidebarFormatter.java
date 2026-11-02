package dev.senlxng.skyblockmod.scoreboard;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the custom scoreboard's lines from Hypixel's sidebar. Pure Java.
 *
 * <ul>
 *   <li>Hidden emoji and doubled spaces are removed; colours stay.</li>
 *   <li>Optionally the "www.hypixel.net" line goes.</li>
 *   <li>With a quest section, Hypixel's own "Objective" and "Slayer Quest" blocks are taken
 *       out (they'd be shown twice) and the quest lines go at the bottom.</li>
 *   <li>Extra lines (level, profile...) form their own block.</li>
 *   <li>Runs of blank lines become one; no blank lines at the top or bottom.</li>
 * </ul>
 */
public final class SidebarFormatter {
	/** Block headers Hypixel uses for quests. A block runs until the next blank line. */
	private static final String[] QUEST_HEADERS = {"Objective", "Slayer Quest"};

	public record Options(boolean hideWebsite, boolean questSection) {
	}

	private SidebarFormatter() {
	}

	/**
	 * @param title  sidebar title with colour codes
	 * @param lines  sidebar lines with colour codes, top to bottom
	 * @param extras extra lines to add as a block (may be empty)
	 * @param quest  quest lines for the quest section (empty = no section)
	 * @return the title first, then the lines
	 */
	public static List<String> build(String title, List<String> lines, Options options,
			List<String> extras, List<String> quest) {
		List<String> body = new ArrayList<>(lines.size() + extras.size() + quest.size() + 4);
		boolean skipping = false;
		for (String raw : lines) {
			String line = TextUtil.cleanKeepColors(raw);
			String plain = TextUtil.clean(raw);
			if (plain.isEmpty()) {
				skipping = false; // a blank line ends a skipped block
				body.add("");
				continue;
			}
			if (skipping) {
				continue;
			}
			if (options.questSection() && isQuestHeader(plain)) {
				skipping = true;
				continue;
			}
			if (options.hideWebsite() && plain.toLowerCase(java.util.Locale.ROOT).contains("hypixel.net")) {
				continue;
			}
			body.add(line);
		}
		if (!extras.isEmpty()) {
			body.add("");
			body.addAll(extras);
		}
		if (options.questSection() && !quest.isEmpty()) {
			body.add("");
			body.addAll(quest);
		}

		List<String> out = new ArrayList<>(body.size() + 1);
		out.add(TextUtil.cleanKeepColors(title));
		boolean lastBlank = true; // drops blank lines right after the title
		for (String line : body) {
			boolean blank = TextUtil.clean(line).isEmpty();
			if (blank && lastBlank) {
				continue;
			}
			out.add(blank ? "" : line);
			lastBlank = blank;
		}
		while (out.size() > 1 && out.get(out.size() - 1).isEmpty()) {
			out.remove(out.size() - 1);
		}
		return out;
	}

	private static boolean isQuestHeader(String plain) {
		for (String h : QUEST_HEADERS) {
			if (plain.equals(h) || plain.startsWith(h + ":")) {
				return true;
			}
		}
		return false;
	}
}
