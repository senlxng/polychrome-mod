package dev.senlxng.skyblockmod.qol;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hypixel storage menus by title (0.5.21): which menus get the big storage view, the command that opens a
 * page ("Ender Chest (3/9)" -> {@code enderchest 3}, "Large Backpack (Slot #2)" -> {@code backpack 2}; the
 * same commands other SkyBlock mods use, sent only when you click a page), and which items are page
 * buttons rather than storage. Pure Java.
 */
public final class StoragePages {
	private static final Pattern ENDER = Pattern.compile("^ender chest \\((\\d+)/\\d+\\)");
	private static final Pattern BACKPACK = Pattern.compile("backpack.*\\(slot #(\\d+)\\)");

	private StoragePages() {
	}

	/** Menus shown in the big storage view: the Storage menu, ender chest pages, backpacks. */
	public static boolean bigView(String title) {
		String t = title.toLowerCase(Locale.ROOT);
		return t.equals("storage") || t.startsWith("ender chest") || t.contains("backpack");
	}

	/** The command (without "/") that opens this page, or null when the title has no page number. */
	public static String command(String title) {
		String t = title.toLowerCase(Locale.ROOT).trim();
		Matcher m = ENDER.matcher(t);
		if (m.find()) {
			return "enderchest " + Integer.parseInt(m.group(1));
		}
		m = BACKPACK.matcher(t);
		if (m.find()) {
			return "backpack " + Integer.parseInt(m.group(1));
		}
		return null;
	}

	/** Names of the page buttons in a storage menu's top row (not storage). */
	public static boolean isButton(String name) {
		return name.equals("Next Page") || name.equals("Previous Page") || name.equals("Go Back") || name.equals("Close")
				|| name.startsWith("Page ") || name.equals("Ender Chest") || name.equals("Backpack");
	}
}
