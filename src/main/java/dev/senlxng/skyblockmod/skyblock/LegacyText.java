package dev.senlxng.skyblockmod.skyblock;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.Optional;

/**
 * Turns Minecraft text into an old-style "§"-coded string, so it can be drawn and compared
 * as one plain string. Colours that aren't one of the 16 named ones become the closest
 * named colour. Text that already contains "§" codes passes through as it is.
 */
public final class LegacyText {
	private LegacyText() {
	}

	public static String of(Component text) {
		StringBuilder out = new StringBuilder(32);
		text.visit((style, part) -> {
			if (!part.isEmpty()) {
				out.append(codes(style)).append(part);
			}
			return Optional.empty();
		}, Style.EMPTY);
		return out.toString();
	}

	private static String codes(Style style) {
		StringBuilder b = new StringBuilder(6);
		TextColor color = style.getColor();
		b.append('§').append(color == null ? 'r' : closest(color.getValue()));
		if (style.isBold()) {
			b.append("§l");
		}
		if (style.isItalic()) {
			b.append("§o");
		}
		if (style.isUnderlined()) {
			b.append("§n");
		}
		if (style.isStrikethrough()) {
			b.append("§m");
		}
		if (style.isObfuscated()) {
			b.append("§k");
		}
		return b.toString();
	}

	/** The 16 named colours, §0..§f. */
	private static final int[] COLORS = {
			0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
			0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
	private static final String CODES = "0123456789abcdef";

	/** Code character of the named colour closest to {@code rgb}. */
	static char closest(int rgb) {
		int best = 15;
		long bestDist = Long.MAX_VALUE;
		for (int i = 0; i < COLORS.length; i++) {
			int c = COLORS[i];
			long dr = ((c >> 16) & 0xFF) - ((rgb >> 16) & 0xFF);
			long dg = ((c >> 8) & 0xFF) - ((rgb >> 8) & 0xFF);
			long db = (c & 0xFF) - (rgb & 0xFF);
			long d = dr * dr + dg * dg + db * db;
			if (d < bestDist) {
				bestDist = d;
				best = i;
			}
		}
		return CODES.charAt(best);
	}
}
