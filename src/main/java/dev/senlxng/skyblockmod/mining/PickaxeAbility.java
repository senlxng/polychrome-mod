package dev.senlxng.skyblockmod.mining;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pickaxe ability cooldowns from chat: "You used your Mining Speed Boost Pickaxe Ability!"
 * starts the clock, "Your Mining Speed Boost is now available!" ends it. The real cooldown
 * (it depends on your Heart of the Mountain) is learned from the time between the two.
 * Pure Java; times in ms.
 */
public final class PickaxeAbility {
	private static final Pattern USED = Pattern.compile("You used your (.+?) Pickaxe Ability!");
	private static final Pattern READY = Pattern.compile("Your (.+?) is now available!");
	/** Hypixel's answer when you click too early ("This ability is on cooldown for 12s."). */
	private static final Pattern ON_COOLDOWN = Pattern.compile(
			"^(This ability|Your pickaxe ability) is on cooldown for (\\d+(?:\\.\\d+)?)s\\.?$");
	public static final long DEFAULT_COOLDOWN_MS = 120_000;

	private final Map<String, Long> cooldown = new HashMap<>();
	private String ability;
	private long usedAt = -1;
	private boolean ready = true;

	/** Feeds a chat line; returns true if it was an ability line. */
	public boolean onChat(String line, long now) {
		Matcher u = USED.matcher(line);
		if (u.find()) {
			ability = u.group(1);
			usedAt = now;
			ready = false;
			return true;
		}
		Matcher r = READY.matcher(line);
		if (r.find() && (ability == null || r.group(1).equals(ability))) {
			if (ability != null && usedAt >= 0) {
				long took = now - usedAt;
				if (took > 5_000 && took < 30 * 60_000) {
					cooldown.put(ability, took);
				}
			} else {
				ability = r.group(1);
			}
			ready = true;
			return true;
		}
		return false;
	}

	/**
	 * Seconds left from a "... is on cooldown for 12s." line, or -1 if it isn't one.
	 * {@link #isPickaxeCooldownLine} says whether it names the pickaxe ability for sure.
	 */
	public static double cooldownSeconds(String line) {
		Matcher m = ON_COOLDOWN.matcher(line.trim());
		return m.matches() ? Double.parseDouble(m.group(2)) : -1;
	}

	public static boolean isPickaxeCooldownLine(String line) {
		Matcher m = ON_COOLDOWN.matcher(line.trim());
		return m.matches() && m.group(1).startsWith("Your pickaxe");
	}

	/** Hypixel said how long is left: line the clock up with it. */
	public void syncRemaining(long remainingMs, long now) {
		if (ability == null) {
			return;
		}
		ready = remainingMs <= 0;
		usedAt = now + remainingMs - cooldownMs(ability);
	}

	public String ability() {
		return ability;
	}

	public long cooldownMs(String name) {
		return cooldown.getOrDefault(name, DEFAULT_COOLDOWN_MS);
	}

	public void setCooldown(String name, long ms) {
		cooldown.put(name, ms);
	}

	public Map<String, Long> learned() {
		return cooldown;
	}

	/** Milliseconds until it's ready (0 = ready), -1 if no ability seen yet. */
	public long remaining(long now) {
		if (ability == null) {
			return -1;
		}
		if (ready) {
			return 0;
		}
		return Math.max(0, usedAt + cooldownMs(ability) - now);
	}
}
