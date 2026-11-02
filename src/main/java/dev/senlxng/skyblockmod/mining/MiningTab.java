package dev.senlxng.skyblockmod.mining;

import dev.senlxng.skyblockmod.garden.GardenText;
import dev.senlxng.skyblockmod.skyblock.TabWidget;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mining tab list widgets. Pure Java (lines without colour codes + which are indented).
 *
 * <pre>
 * Commissions:              Powders:
 *  Mithril Miner: 45.5%      Mithril: 1,234,567
 *  Goblin Slayer: DONE       Gemstone: 456,789
 *                            Glacite: 12,345
 * </pre>
 */
public final class MiningTab {
	private static final Pattern COMMISSION = Pattern.compile("^(.+?): (DONE|[\\d.]+%)$");

	public record Commission(String name, double percent, boolean done) {
	}

	public final List<Commission> commissions = new ArrayList<>();
	public boolean commissionsSeen;
	/** Powder amounts, NaN unknown: index 0 Mithril, 1 Gemstone, 2 Glacite. */
	public final double[] powder = {Double.NaN, Double.NaN, Double.NaN};
	public static final String[] POWDERS = {"Mithril", "Gemstone", "Glacite"};

	private final List<String> buf = new ArrayList<>();

	public void parse(String[] lines, boolean[] indented, int count) {
		commissions.clear();
		java.util.Arrays.fill(powder, Double.NaN);
		buf.clear();
		commissionsSeen = TabWidget.section(lines, indented, count, "Commissions", buf) != null;
		for (String l : buf) {
			Matcher m = COMMISSION.matcher(l);
			if (m.matches()) {
				boolean done = m.group(2).equals("DONE");
				commissions.add(new Commission(m.group(1).trim(), done ? 100 : Double.parseDouble(
						m.group(2).substring(0, m.group(2).length() - 1)), done));
			}
		}
		buf.clear();
		TabWidget.section(lines, indented, count, "Powders", buf);
		for (String l : buf) {
			for (int p = 0; p < POWDERS.length; p++) {
				if (l.startsWith(POWDERS[p])) {
					powder[p] = GardenText.valueAfterColon(l);
				}
			}
		}
	}
}
