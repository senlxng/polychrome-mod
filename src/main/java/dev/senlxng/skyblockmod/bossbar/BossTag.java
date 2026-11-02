package dev.senlxng.skyblockmod.bossbar;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a slayer boss name tag like "☠ Revenant Horror 1.2M❤" (plain text) and the
 * "Spawned by: Name" tag Hypixel puts under it. Pure Java, never throws.
 */
public final class BossTag {
	/** Name and current health. */
	public record Parsed(String name, double health) {
	}

	/** "☠ <name> <number>❤", with an optional timer or other text in front. */
	private static final Pattern BOSS = Pattern.compile("☠\\s*(.+?)\\s+([\\d.,]+[kKmMbB]?)\\s*❤");
	private static final Pattern SPAWNED_BY = Pattern.compile("^Spawned by:\\s*(\\S+)");

	private BossTag() {
	}

	/** The boss name and health, or null if this isn't a boss tag. */
	public static Parsed parse(String plain) {
		if (plain == null || plain.indexOf('☠') < 0) {
			return null;
		}
		Matcher m = BOSS.matcher(TextUtil.clean(plain));
		if (!m.find()) {
			return null;
		}
		double hp = TextUtil.parseCompact(m.group(2));
		return Double.isNaN(hp) ? null : new Parsed(m.group(1).strip(), hp);
	}

	/** The player name in a "Spawned by: Name" tag, or null. */
	public static String spawnedBy(String plain) {
		if (plain == null) {
			return null;
		}
		Matcher m = SPAWNED_BY.matcher(TextUtil.clean(plain));
		return m.find() ? m.group(1) : null;
	}
}
