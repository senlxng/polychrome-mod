package dev.senlxng.skyblockmod.mining;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A drill's fuel and parts from its tooltip:
 * <pre>
 * Fuel: 2,345/3k
 * Fuel Tank: Titanium-Infused Fuel Tank      (or "Not Installed")
 * Drill Engine: Ruby-polished Drill Engine
 * Upgrade Module: Goblin Omelette
 * </pre>
 * Pure Java; lines without colour codes.
 */
public final class Drill {
	private static final Pattern FUEL = Pattern.compile("^Fuel: ([\\d,.]+[kM]?)\\s*/\\s*([\\d,.]+[kM]?)");

	public double fuel = Double.NaN;
	public double maxFuel = Double.NaN;
	public String tank = "";
	public String engine = "";
	public String module = "";

	/** Null when the item has no fuel line (not a drill). */
	public static Drill parse(List<String> lore) {
		Drill d = new Drill();
		boolean found = false;
		for (String raw : lore) {
			String l = raw.trim();
			Matcher m = FUEL.matcher(l);
			if (m.find()) {
				d.fuel = TextUtil.parseCompact(m.group(1));
				d.maxFuel = TextUtil.parseCompact(m.group(2));
				found = true;
			} else if (l.startsWith("Fuel Tank:")) {
				d.tank = l.substring(10).trim();
			} else if (l.startsWith("Drill Engine:")) {
				d.engine = l.substring(13).trim();
			} else if (l.startsWith("Upgrade Module:")) {
				d.module = l.substring(15).trim();
			}
		}
		return found ? d : null;
	}

	/** Fuel left as 0..1, NaN unknown. */
	public double fraction() {
		return maxFuel > 0 ? fuel / maxFuel : Double.NaN;
	}
}
