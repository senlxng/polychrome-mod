package dev.senlxng.skyblockmod.garden;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Progress shown in a menu item's lore, used for crop milestones and the Garden level:
 * <pre>
 * Progress to Tier XV: 45.2%      (or "Progress to Level 13: 45.2%")
 * 12,345/50,000                   (sometimes "12.3k/50k")
 * </pre>
 * Pure Java; pass lore without colour codes.
 */
public final class MenuProgress {
	private static final Pattern NEXT = Pattern.compile("Progress to (?:Tier|Level) ([IVXLC\\d]+): ([\\d.]+)%");
	private static final Pattern NUMBERS = Pattern.compile("^([\\d,.]+[kMB]?)\\s*/\\s*([\\d,.]+[kMB]?)$");

	/** Level being worked towards, -1 if unknown. */
	public int nextLevel = -1;
	public double percent = Double.NaN;
	public double current = Double.NaN;
	public double needed = Double.NaN;

	public static MenuProgress parse(List<String> lore) {
		MenuProgress p = new MenuProgress();
		boolean found = false;
		for (String raw : lore) {
			String line = raw.trim();
			Matcher m = NEXT.matcher(line);
			if (m.find()) {
				p.nextLevel = GardenText.level(m.group(1));
				p.percent = Double.parseDouble(m.group(2));
				found = true;
				continue;
			}
			if (found && Double.isNaN(p.current)) {
				Matcher n = NUMBERS.matcher(line.replace(" ", ""));
				if (n.matches()) {
					p.current = TextUtil.parseCompact(n.group(1));
					p.needed = TextUtil.parseCompact(n.group(2));
				}
			}
		}
		return found ? p : null;
	}

	/** Amount still needed for the next level (from the numbers, else unknown). */
	public double remaining() {
		return current >= 0 && needed > 0 ? Math.max(0, needed - current) : Double.NaN;
	}
}
