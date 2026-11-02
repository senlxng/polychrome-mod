package dev.senlxng.skyblockmod.skyblock;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the SkyBlock sidebar. Pure Java: give it the title and the lines top to bottom
 * (raw text, colour codes allowed). Unknown lines are ignored, so new Hypixel lines never
 * break it.
 *
 * <pre>
 * SKYBLOCK CO-OP
 * 07/31/26 m45CD
 *  Late Summer 24th
 *  9:40pm ☀
 *  ⏣ Village
 * Purse: 1,234,567 (+12)
 * Bits: 1,234
 * Objective
 * Talk to the Banker
 *
 * Slayer Quest
 * Revenant Horror I
 * (12/100) Combat XP
 * www.hypixel.net
 * </pre>
 */
public final class ScoreboardParser {
	private static final Pattern DATE_SERVER = Pattern.compile("^\\d{2}/\\d{2}/\\d{2} (\\S+)");
	private static final Pattern SEASON_DATE = Pattern.compile(
			"^(?:Early |Late )?(?:Spring|Summer|Autumn|Winter) \\d{1,2}(?:st|nd|rd|th)$");
	private static final Pattern TIME = Pattern.compile("^(\\d{1,2}:\\d{2}(?:am|pm))");

	private ScoreboardParser() {
	}

	/**
	 * Fills the scoreboard fields of {@code out} (resets them first).
	 *
	 * @return true if this looks like a SkyBlock scoreboard
	 */
	public static boolean parse(String rawTitle, String[] rawLines, int count, ContextData out) {
		out.resetScoreboard();
		String title = TextUtil.clean(rawTitle).toUpperCase(Locale.ROOT);
		if (!title.contains("SKYBLOCK")) {
			return false;
		}
		out.onSkyblock = true;
		out.coop = title.contains("CO-OP");
		out.guest = title.contains("GUEST");

		// Multi-line blocks: "Objective" + up to 3 lines, "Slayer Quest" + boss + progress.
		// A blank line ends a block.
		int block = 0; // 0 none, 1 objective, 2 slayer
		for (int i = 0; i < count; i++) {
			String line = TextUtil.clean(rawLines[i]);
			if (line.isEmpty()) {
				block = 0;
				continue;
			}
			if (block == 1) {
				if (line.startsWith("www.hypixel") || out.objectiveCount >= ContextData.MAX_OBJECTIVE_LINES) {
					block = 0;
				} else {
					if (out.objectiveCount == 0) {
						out.objective = line;
					}
					out.objectiveLines[out.objectiveCount++] = line;
					continue;
				}
			} else if (block == 2) {
				if (out.slayerBoss.isEmpty()) {
					out.slayerBoss = line;
					continue;
				}
				out.slayerProgress = line;
				block = 0;
				continue;
			}
			char first = line.charAt(0);
			if (first == '⏣' || first == 'ф') {
				out.zone = line.substring(1).trim();
			} else if (line.startsWith("Purse: ") || line.startsWith("Piggy: ")) {
				out.purse = TextUtil.parseNumber(line, 7); // both prefixes are 7 characters
			} else if (line.startsWith("Bits: ")) {
				out.bits = TextUtil.numberAfter(line, "Bits: ");
			} else if (line.startsWith("Motes: ")) {
				out.motes = TextUtil.numberAfter(line, "Motes: ");
			} else if (line.equals("Objective") || line.equals("Objectives")) {
				block = 1;
			} else if (line.equals("Slayer Quest")) {
				block = 2;
			} else if (first >= '0' && first <= '9') {
				Matcher m = DATE_SERVER.matcher(line);
				if (m.find()) {
					out.serverFromScoreboard = m.group(1);
					continue;
				}
				m = TIME.matcher(line);
				if (m.find()) {
					out.time = m.group(1);
				}
			} else if (SEASON_DATE.matcher(line).matches()) {
				out.date = line;
			}
		}
		return true;
	}
}
