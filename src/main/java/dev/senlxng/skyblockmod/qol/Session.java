package dev.senlxng.skyblockmod.qol;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One play session on SkyBlock, pure Java: how long, coins made (purse change), skill XP per
 * skill and rare drops. {@link #lines} turns it into a short summary.
 */
public final class Session {
	private final long start;
	private final double startPurse;
	private final Map<String, Double> xp = new LinkedHashMap<>();
	private int drops;
	private double dropValue;

	public Session(long start, double startPurse) {
		this.start = start;
		this.startPurse = startPurse;
	}

	public void xp(String skill, double amount) {
		if (amount > 0) {
			xp.merge(skill, amount, Double::sum);
		}
	}

	public void drop(double value) {
		drops++;
		if (!Double.isNaN(value)) {
			dropValue += value;
		}
	}

	public long start() {
		return start;
	}

	public double totalXp() {
		double t = 0;
		for (double v : xp.values()) {
			t += v;
		}
		return t;
	}

	/** Summary lines; {@code purseNow} NaN if unknown. Empty if nothing happened. */
	public List<String> lines(long now, double purseNow) {
		List<String> out = new ArrayList<>();
		double coins = Double.isNaN(purseNow) || Double.isNaN(startPurse) ? Double.NaN : purseNow - startPurse;
		boolean any = !xp.isEmpty() || drops > 0 || (!Double.isNaN(coins) && coins != 0);
		if (!any) {
			return out;
		}
		out.add("Session: " + TextUtil.formatDuration((now - start) / 1000.0)
				+ (Double.isNaN(coins) ? "" : " · coins " + (coins >= 0 ? "+" : "-") + TextUtil.formatCompact(Math.abs(coins))));
		if (!xp.isEmpty()) {
			StringBuilder b = new StringBuilder("XP:");
			xp.entrySet().stream().sorted((a, c) -> Double.compare(c.getValue(), a.getValue())).limit(4)
					.forEach(e -> b.append(' ').append(e.getKey()).append(" +").append(TextUtil.formatCompact(e.getValue())).append(','));
			b.setLength(b.length() - 1);
			out.add(b.toString());
		}
		if (drops > 0) {
			out.add("Rare drops: " + drops + (dropValue > 0 ? " worth " + TextUtil.formatCompact(dropValue) : ""));
		}
		return out;
	}
}
