package dev.senlxng.skyblockmod.garden;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads the Garden's tab list widgets. Pure Java: give it the lines without colour codes and,
 * per line, whether it was indented (a widget's content) or not (a widget's title).
 * Widgets only show if they're switched on in Hypixel's /tab settings.
 *
 * <pre>
 * Pests:                     Composter:                 Visitors: (3)
 *  Alive: 4                   Organic Matter: 12.5k      Liam
 *  Infested Plots: 3, 5, 12   Fuel: 20k                  Jacob
 *                             Time Left: 3m 4s           Duke
 *                             Stored Compost: 4
 * Jacob's Contest: 12m 30s
 *  ○ Wheat
 *  ○ Carrot
 *  ○ Cactus                  Stats: ... Farming Fortune: ☘1,234
 * </pre>
 */
public final class GardenTab {
	/** What was found. Unknown numbers are NaN / -1, lists empty. */
	public static final class Data {
		public int pestsAlive = -1;
		public final List<Integer> infestedPlots = new ArrayList<>();
		public boolean pestsSeen;
		public double organicMatter = Double.NaN;
		public double fuel = Double.NaN;
		/** Seconds; NaN unknown. */
		public double composterTimeLeft = Double.NaN;
		public boolean composterInactive;
		public int storedCompost = -1;
		public boolean composterSeen;
		public int visitorCount = -1;
		public final List<String> visitors = new ArrayList<>();
		public final List<Crop> jacobCrops = new ArrayList<>();
		/** Seconds until the next contest as the tab shows it; NaN unknown. */
		public double jacobStartsIn = Double.NaN;
		public double farmingFortune = Double.NaN;

		public void reset() {
			pestsAlive = -1;
			infestedPlots.clear();
			pestsSeen = false;
			organicMatter = Double.NaN;
			fuel = Double.NaN;
			composterTimeLeft = Double.NaN;
			composterInactive = false;
			storedCompost = -1;
			composterSeen = false;
			visitorCount = -1;
			visitors.clear();
			jacobCrops.clear();
			jacobStartsIn = Double.NaN;
			farmingFortune = Double.NaN;
		}
	}

	private enum Section { NONE, PESTS, COMPOSTER, VISITORS, JACOB }

	private GardenTab() {
	}

	public static void parse(String[] lines, boolean[] indented, int count, Data out) {
		out.reset();
		Section sec = Section.NONE;
		for (int i = 0; i < count; i++) {
			String line = lines[i];
			if (line == null || line.isEmpty()) {
				sec = Section.NONE;
				continue;
			}
			if (!indented[i]) {
				sec = header(line, out);
				continue;
			}
			switch (sec) {
				case PESTS -> pests(line, out);
				case COMPOSTER -> composter(line, out);
				case VISITORS -> {
					if (out.visitors.size() < 10 && !line.startsWith("...") && !line.contains(":")) {
						out.visitors.add(stripSymbols(line));
					}
				}
				case JACOB -> {
					if (line.startsWith("Starts In:")) {
						out.jacobStartsIn = GardenText.parseDuration(line.substring(10));
					} else {
						Crop c = Crop.find(line);
						if (c != null && !out.jacobCrops.contains(c)) {
							out.jacobCrops.add(c);
						}
					}
				}
				default -> other(line, out);
			}
		}
	}

	private static Section header(String line, Data out) {
		if (line.startsWith("Pests:")) {
			out.pestsSeen = true;
			return Section.PESTS;
		}
		if (line.startsWith("Composter:")) {
			out.composterSeen = true;
			return Section.COMPOSTER;
		}
		if (line.startsWith("Visitors:")) {
			double n = GardenText.valueAfterColon(line.replace("(", " ").replace(")", " "));
			out.visitorCount = Double.isNaN(n) ? -1 : (int) n;
			return Section.VISITORS;
		}
		if (line.startsWith("Jacob's Contest:")) {
			out.jacobStartsIn = GardenText.parseDuration(line.substring(16));
			return Section.JACOB;
		}
		other(line, out);
		return Section.NONE;
	}

	private static void pests(String line, Data out) {
		if (line.startsWith("Alive:")) {
			double n = GardenText.valueAfterColon(line);
			out.pestsAlive = Double.isNaN(n) ? -1 : (int) n;
		} else if (line.startsWith("Infested Plots:") || line.startsWith("Plots:")) {
			for (String part : line.substring(line.indexOf(':') + 1).split(",")) {
				String p = part.trim();
				if (!p.isEmpty() && p.chars().allMatch(Character::isDigit)) {
					out.infestedPlots.add(Integer.parseInt(p));
				}
			}
		}
	}

	private static void composter(String line, Data out) {
		if (line.startsWith("Organic Matter:")) {
			out.organicMatter = GardenText.valueAfterColon(line);
		} else if (line.startsWith("Fuel:")) {
			out.fuel = GardenText.valueAfterColon(line);
		} else if (line.startsWith("Time Left:")) {
			String v = line.substring(10).trim();
			out.composterInactive = v.equalsIgnoreCase("INACTIVE");
			out.composterTimeLeft = out.composterInactive ? 0 : GardenText.parseDuration(v);
		} else if (line.startsWith("Stored Compost:")) {
			double n = GardenText.valueAfterColon(line);
			out.storedCompost = Double.isNaN(n) ? -1 : (int) n;
		}
	}

	private static void other(String line, Data out) {
		if (line.startsWith("Farming Fortune:")) {
			out.farmingFortune = GardenText.valueAfterColon(line);
		}
	}

	/** "✔ Liam" -> "Liam": drops leading symbols. */
	static String stripSymbols(String s) {
		int i = 0;
		while (i < s.length() && !Character.isLetterOrDigit(s.charAt(i))) {
			i++;
		}
		return s.substring(i).trim();
	}
}
