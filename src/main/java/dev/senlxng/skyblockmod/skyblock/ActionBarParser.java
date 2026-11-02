package dev.senlxng.skyblockmod.skyblock;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the skill XP part of the SkyBlock action bar. Pure Java.
 *
 * <pre>
 * 1,234/1,234❤   +12.5 Farming (1,234,567/2M)   500/500✎ Mana   -> current / needed
 * +12.5 Farming (45.2%)                                           -> percent (a Hypixel setting)
 * +1,234 Combat (55,172,503)                                      -> total only (maxed skill)
 * </pre>
 */
public final class ActionBarParser {
	private static final Pattern SKILL = Pattern.compile(
			"\\+([\\d,.]+) (Farming|Mining|Combat|Foraging|Fishing|Enchanting|Alchemy|Carpentry"
					+ "|Taming|Hunting|Runecrafting|Social) \\(([^)]+)\\)");

	private ActionBarParser() {
	}

	/** What one action bar message said. Reused between messages to avoid garbage. */
	public static final class Result {
		public Skill skill;
		/** The "+12.5" number. */
		public double gain;
		/** XP into the current level (or total XP for maxed skills), NaN if not shown. */
		public double current;
		/** XP needed for the current level, NaN if not shown. */
		public double needed;
		/** Progress 0..100 when Hypixel shows a percentage, else NaN. */
		public double percent;
		/** True when only a total is shown (maxed skill). */
		public boolean totalOnly;

		void clear() {
			skill = null;
			gain = Double.NaN;
			current = Double.NaN;
			needed = Double.NaN;
			percent = Double.NaN;
			totalOnly = false;
		}
	}

	/** Returns true and fills {@code out} if the text contains a skill XP gain. */
	public static boolean parse(String raw, Result out) {
		out.clear();
		if (raw == null || raw.indexOf('+') < 0) {
			return false; // cheap early exit: most action bars have no gain
		}
		Matcher m = SKILL.matcher(TextUtil.clean(raw));
		if (!m.find()) {
			return false;
		}
		Skill skill = Skill.fromName(m.group(2));
		double gain = TextUtil.parseNumber(m.group(1), 0);
		if (skill == null || Double.isNaN(gain)) {
			return false;
		}
		out.skill = skill;
		out.gain = gain;

		String progress = m.group(3).trim();
		int slash = progress.indexOf('/');
		if (slash >= 0) {
			out.current = TextUtil.parseCompact(progress.substring(0, slash));
			double needed = TextUtil.parseCompact(progress.substring(slash + 1));
			if (needed > 0) {
				out.needed = needed;
			} else {
				out.totalOnly = true; // "(55,172,503/0)" also means maxed
			}
		} else if (progress.endsWith("%")) {
			out.percent = TextUtil.parseNumber(progress, 0);
		} else {
			out.current = TextUtil.parseCompact(progress);
			out.totalOnly = !Double.isNaN(out.current);
		}
		return true;
	}
}
