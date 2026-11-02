package dev.senlxng.skyblockmod.itemlist;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits old-style "§"-coded text (what the NEU repo stores item descriptions as) into runs
 * of text with one style each. Pure Java so it can be unit-tested; {@link ItemStacks} turns
 * the runs into Minecraft text.
 */
public final class LegacyText {
	/** Colours for §0..§f. */
	private static final int[] COLORS = {
			0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
			0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

	/** One piece of text. {@code color} is 0xRRGGBB, or -1 for "no colour code yet". */
	public record Run(String text, int color, boolean bold, boolean italic, boolean underlined,
			boolean strikethrough, boolean obfuscated) {
	}

	private LegacyText() {
	}

	public static List<Run> parse(String s) {
		List<Run> out = new ArrayList<>(4);
		if (s == null || s.isEmpty()) {
			return out;
		}
		StringBuilder text = new StringBuilder(s.length());
		int color = -1;
		boolean bold = false, italic = false, under = false, strike = false, obf = false;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c != '§' || i + 1 >= s.length()) {
				text.append(c);
				continue;
			}
			char code = Character.toLowerCase(s.charAt(++i));
			int hex = Character.digit(code, 16);
			boolean known = hex >= 0 || "klmnor".indexOf(code) >= 0;
			if (!known) {
				continue; // unknown code: drop it, like Minecraft does
			}
			if (!text.isEmpty()) {
				out.add(new Run(text.toString(), color, bold, italic, under, strike, obf));
				text.setLength(0);
			}
			if (hex >= 0) {
				// A colour code also resets bold/italic/etc., like in Minecraft 1.8
				color = COLORS[hex];
				bold = italic = under = strike = obf = false;
			} else {
				switch (code) {
					case 'k' -> obf = true;
					case 'l' -> bold = true;
					case 'm' -> strike = true;
					case 'n' -> under = true;
					case 'o' -> italic = true;
					default -> { // 'r'
						color = -1;
						bold = italic = under = strike = obf = false;
					}
				}
			}
		}
		if (!text.isEmpty()) {
			out.add(new Run(text.toString(), color, bold, italic, under, strike, obf));
		}
		return out;
	}
}
