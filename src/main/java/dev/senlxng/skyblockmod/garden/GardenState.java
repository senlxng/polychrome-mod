package dev.senlxng.skyblockmod.garden;

import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.skyblock.XpRate;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What every Garden feature shares: the tab widgets (read again only when the tab list
 * changes), pests per plot and Garden XP per hour. Any Garden module calls {@link #tick}
 * and {@link #onChat}; doing it twice in a tick costs nothing. Main thread.
 */
public final class GardenState {
	private static final Pattern GARDEN_XP = Pattern.compile("\\+([\\d,.]+[kM]?) Garden Experience");

	private static final GardenTab.Data TAB = new GardenTab.Data();
	private static final String[] LINES = new String[100];
	private static final boolean[] INDENT = new boolean[100];
	private static int seenTabVersion = -1;
	private static String seenZone = "";
	private static int version;

	/** Pests per plot (index = plot number 1..24). */
	private static final int[] PESTS = new int[25];
	private static final XpRate GARDEN_XP_RATE = new XpRate();
	/** Chat line we last counted (Hypixel can send the same object twice to listeners). */
	private static Object lastChat;
	private static double gardenXpTotal;
	private static int lastResult = -1;

	private GardenState() {
	}

	public static boolean inGarden() {
		return SkyblockContext.island() == Island.GARDEN;
	}

	public static GardenTab.Data tab() {
		return TAB;
	}

	/** Changes whenever tab data or pest counts change. */
	public static int version() {
		return version;
	}

	/** Re-reads the tab widgets and the scoreboard plot when they changed. */
	public static void tick() {
		int tv = SkyblockContext.tabVersion();
		if (tv != seenTabVersion) {
			seenTabVersion = tv;
			int n = Math.min(SkyblockContext.tabCount(), LINES.length);
			for (int i = 0; i < n; i++) {
				LINES[i] = SkyblockContext.tabLine(i);
				INDENT[i] = SkyblockContext.tabIndented(i);
			}
			GardenTab.parse(LINES, INDENT, n, TAB);
			if (TAB.pestsSeen) {
				boolean[] listed = new boolean[25];
				for (int p : TAB.infestedPlots) {
					if (p > 0 && p < 25) {
						listed[p] = true;
					}
				}
				for (int p = 1; p < 25; p++) {
					if (!listed[p]) {
						PESTS[p] = 0;
					} else if (PESTS[p] == 0) {
						PESTS[p] = 1; // has pests, count unknown: at least one
					}
				}
			}
			version++;
		}
		String zone = SkyblockContext.zone();
		if (!zone.equals(seenZone)) {
			seenZone = zone;
			int plot = PestChat.zonePlot(zone);
			if (plot > 0 && plot < 25 && inGarden()) {
				PESTS[plot] = PestChat.zonePests(zone); // exact for the plot you stand in
				version++;
			}
		}
	}

	/** Chat lines: pest spawns and Garden XP gains. Returns the plot pests spawned in, or -1. */
	public static int onChat(Object message, String line, long nowMs) {
		if (message == lastChat) {
			return lastResult; // another Garden module already handled this line
		}
		lastChat = message;
		lastResult = -1;
		Matcher xp = GARDEN_XP.matcher(line);
		double gained = 0;
		while (xp.find()) {
			double v = TextUtil.parseCompact(xp.group(1));
			if (v > 0) {
				gained += v;
			}
		}
		if (gained > 0) {
			GARDEN_XP_RATE.add(nowMs, gained, 30 * 60_000L);
			gardenXpTotal += gained;
		}
		int[] spawn = PestChat.spawn(line);
		if (spawn != null && spawn[1] > 0 && spawn[1] < 25) {
			PESTS[spawn[1]] += spawn[0];
			version++;
			lastResult = spawn[1];
			return spawn[1];
		}
		return -1;
	}

	public static int pests(int plot) {
		return plot > 0 && plot < 25 ? PESTS[plot] : 0;
	}

	/** Pests alive: the tab's number if shown, else the sum of known plots. */
	public static int pestsTotal() {
		if (TAB.pestsAlive >= 0) {
			return TAB.pestsAlive;
		}
		int sum = 0;
		for (int p = 1; p < 25; p++) {
			sum += PESTS[p];
		}
		return sum;
	}

	/** Garden XP per hour over the last 2 hours of visitor play, NaN if unknown. */
	public static double gardenXpPerHour() {
		return GARDEN_XP_RATE.perHour(2 * 3_600_000L);
	}

	/** Garden XP seen in chat since the game started. */
	public static double gardenXpTotal() {
		return gardenXpTotal;
	}

	/** Forget pests (leaving the Garden or a new server). */
	public static void clearPests() {
		java.util.Arrays.fill(PESTS, 0);
		seenTabVersion = -1; // read the tab and scoreboard again
		seenZone = "";
		version++;
	}
}
