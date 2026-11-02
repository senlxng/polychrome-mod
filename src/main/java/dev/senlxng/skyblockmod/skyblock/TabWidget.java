package dev.senlxng.skyblockmod.skyblock;

import java.util.List;

/**
 * Finds one tab list widget by its title ("Commissions:", "Powders:") and gives its content
 * lines (the indented ones right under it). Pure Java.
 */
public final class TabWidget {
	private TabWidget() {
	}

	/**
	 * Adds the content lines of the widget whose title starts with {@code header} to {@code out}.
	 * Returns the title line (e.g. "Visitors: (3)"), or null if the widget isn't there.
	 */
	public static String section(String[] lines, boolean[] indented, int count, String header, List<String> out) {
		for (int i = 0; i < count; i++) {
			if (!indented[i] && lines[i] != null && lines[i].startsWith(header)) {
				for (int j = i + 1; j < count && indented[j]; j++) {
					if (lines[j] != null && !lines[j].isEmpty()) {
						out.add(lines[j]);
					}
				}
				return lines[i];
			}
		}
		return null;
	}
}
