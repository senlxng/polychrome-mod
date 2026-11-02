package dev.senlxng.skyblockmod.garden;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A Garden visitor's offer, read from the "Accept Offer" item's lore. Pure Java.
 *
 * <pre>
 * Items Required:
 *  Enchanted Hay Bale x2
 *  Wheat x64
 *
 * Rewards:
 *  +1,543 Farming XP
 *  +3 Garden Experience
 *  +12 Copper
 *  Jungle Key
 * </pre>
 */
public final class VisitorOffer {
	private static final Pattern ITEM = Pattern.compile("^(?:([\\d,]+)x )?(.+?)(?: x([\\d,]+))?$");
	private static final Pattern NUMBER_REWARD = Pattern.compile(
			"^\\+([\\d,.]+[kMB]?) (Farming XP|Farming Experience|Garden Experience|Garden XP|Copper|Bits|.+ XP)$");

	public record Stack(String name, int count) {
	}

	public final List<Stack> required = new ArrayList<>();
	public final List<Stack> rewardItems = new ArrayList<>();
	public double copper;
	public double gardenXp;
	public double farmingXp;

	/** Reads the lore; returns null if it isn't a visitor offer. */
	public static VisitorOffer parse(List<String> lore) {
		VisitorOffer o = new VisitorOffer();
		int section = 0; // 1 = items required, 2 = rewards
		boolean found = false;
		for (String raw : lore) {
			String line = raw.trim();
			if (line.startsWith("Items Required")) {
				section = 1;
				found = true;
				continue;
			}
			if (line.startsWith("Rewards")) {
				section = 2;
				continue;
			}
			if (line.isEmpty()) {
				section = 0;
				continue;
			}
			if (section == 1) {
				Stack s = stack(line);
				if (s != null) {
					o.required.add(s);
				}
			} else if (section == 2) {
				o.reward(line);
			}
		}
		return found && !o.required.isEmpty() ? o : null;
	}

	private void reward(String line) {
		Matcher m = NUMBER_REWARD.matcher(line);
		if (m.matches()) {
			double v = TextUtil.parseCompact(m.group(1));
			String what = m.group(2);
			if (what.equals("Copper")) {
				copper += v;
			} else if (what.startsWith("Garden")) {
				gardenXp += v;
			} else if (what.startsWith("Farming")) {
				farmingXp += v;
			}
			return;
		}
		Stack s = stack(line.startsWith("+") ? line.substring(1).trim() : line);
		if (s != null) {
			rewardItems.add(s);
		}
	}

	private static Stack stack(String line) {
		Matcher m = ITEM.matcher(line);
		if (!m.matches()) {
			return null;
		}
		String count = m.group(3) != null ? m.group(3) : m.group(1);
		int n = count == null ? 1 : (int) TextUtil.parseCompact(count);
		return new Stack(m.group(2).trim(), Math.max(1, n));
	}

	/** Coins to buy everything required; NaN if any item has no price. */
	public double cost(ToDoubleFunction<String> buyPrice) {
		double sum = 0;
		for (Stack s : required) {
			double p = buyPrice.applyAsDouble(s.name());
			if (Double.isNaN(p)) {
				return Double.NaN;
			}
			sum += p * s.count();
		}
		return sum;
	}

	/** Coins the reward items sell for (unpriced ones count 0). */
	public double rewardValue(ToDoubleFunction<String> sellPrice) {
		double sum = 0;
		for (Stack s : rewardItems) {
			double p = sellPrice.applyAsDouble(s.name());
			if (!Double.isNaN(p)) {
				sum += p * s.count();
			}
		}
		return sum;
	}
}
