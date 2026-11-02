package dev.senlxng.skyblockmod.combat;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Combat text readers. Pure Java; pass text without colour codes.
 *
 * <pre>
 * RNG Meter - 12,345 Stored XP                      (slayer quest summary)
 * RARE DROP! Foul Flesh (+123% ✯ Magic Find)        (also VERY RARE, CRAZY RARE, PET DROP...)
 * RARE DROP! (2x Revenant Viscera) (+80 ✯ Magic Find)
 * ✧12,345✧  /  1,234  /  1.2M                       (damage numbers)
 * </pre>
 */
public final class CombatText {
	private static final Pattern RNG = Pattern.compile("RNG Meter - ([\\d,]+) Stored XP");
	private static final Pattern DROP = Pattern.compile(
			"^(RARE DROP|VERY RARE DROP|CRAZY RARE DROP|INSANE DROP|PRAY TO RNGESUS DROP|PET DROP)!\\s*(.+?)"
					+ "(?:\\s*\\(\\+?[\\d,.]+%? ✯ Magic Find\\))?$");
	private static final Pattern COUNT = Pattern.compile("^(?:(\\d+)x )?(.+?)(?: x(\\d+))?$");
	private static final Pattern DAMAGE = Pattern.compile("^[✧✯✦⚔+\\s]*([\\d][\\d,.]*[kKmMbB]?)[✧✯✦⚔❤♞☄ൠ+\\s]*$");
	private static final Pattern NUMBERS = Pattern.compile("([\\d,.]+[kMB]?)\\s*/\\s*([\\d,.]+[kMB]?)");

	private CombatText() {
	}

	/** Stored RNG meter XP in a chat line, or -1. */
	public static long rngStored(String line) {
		Matcher m = RNG.matcher(line);
		return m.find() ? Long.parseLong(m.group(1).replace(",", "")) : -1;
	}

	/** A rare drop: how rare, what, how many. */
	public record Drop(String rarity, String item, int count) {
	}

	public static Drop drop(String line) {
		Matcher m = DROP.matcher(line.trim());
		if (!m.matches()) {
			return null;
		}
		String what = m.group(2).trim();
		if (what.startsWith("(") && what.endsWith(")")) {
			what = what.substring(1, what.length() - 1).trim();
		}
		Matcher c = COUNT.matcher(what);
		int n = 1;
		if (c.matches()) {
			String num = c.group(1) != null ? c.group(1) : c.group(3);
			n = num == null ? 1 : Integer.parseInt(num);
			what = c.group(2).trim();
		}
		return what.isEmpty() ? null : new Drop(m.group(1), what, n);
	}

	/** A damage number on a floating tag, or NaN if the name isn't one. */
	public static double damage(String name) {
		Matcher m = DAMAGE.matcher(name.trim());
		return m.matches() ? TextUtil.parseCompact(m.group(1)) : Double.NaN;
	}

	/** {stored, goal} from an RNG Meter menu item ("12,345/50k" under the selected drop), or null. */
	public static double[] rngFromLore(List<String> lore) {
		boolean selected = false;
		for (String l : lore) {
			if (l.toLowerCase(Locale.ROOT).contains("selected")) {
				selected = true;
			}
		}
		if (!selected) {
			return null;
		}
		for (String l : lore) {
			Matcher m = NUMBERS.matcher(l.replace(" ", ""));
			if (m.find()) {
				double a = TextUtil.parseCompact(m.group(1));
				double b = TextUtil.parseCompact(m.group(2));
				if (b > 0 && !Double.isNaN(a)) {
					return new double[] {a, b};
				}
			}
		}
		return null;
	}
}
