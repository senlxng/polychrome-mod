package dev.senlxng.skyblockmod.mining;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Scatha mining (0.5.22): Crystal Hollows Worms. "You hear the sound of something approaching..." means a Worm
 * or a Scatha spawned; after that no new one can spawn for the spawn cooldown (30 s by default, the number other
 * Scatha mods use; unverified by us). Which one it was shows on its name tag a moment later: "[Lv5] Worm" or
 * "[Lv10] Scatha" (a "Flaming Worm" is a different mob and doesn't count). Pure Java; times in ms.
 */
public final class WormWatch {
	public static final String SPAWN_LINE = "You hear the sound of something approaching...";
	/** How long after the spawn line we look for its name tag. */
	public static final long TAG_WINDOW_MS = 5000;
	private static final Pattern TAG = Pattern.compile("\\[Lv\\d+\\] (Worm|Scatha)\\b");

	public enum Kind { WORM, SCATHA }

	private long cooldownMs = 30_000;
	private long spawnedAt = -1;
	private boolean pending;
	private Kind last;
	private int worms;
	private int scathas;

	/** Which worm a (clean) name tag belongs to, or null. */
	public static Kind kind(String name) {
		if (name == null) {
			return null;
		}
		Matcher m = TAG.matcher(name);
		if (!m.find()) {
			return null;
		}
		return m.group(1).equals("Scatha") ? Kind.SCATHA : Kind.WORM;
	}

	/** True if this chat line is the spawn line. */
	public static boolean isSpawnLine(String clean) {
		return clean.strip().equals(SPAWN_LINE);
	}

	public void setCooldownSeconds(double s) {
		cooldownMs = Math.round(s * 1000);
	}

	public long cooldownMs() {
		return cooldownMs;
	}

	/** The spawn line was seen. */
	public void spawned(long now) {
		spawnedAt = now;
		pending = true;
		last = null;
		worms++;
	}

	/** Still waiting to learn whether the last spawn was a Worm or a Scatha. */
	public boolean pending(long now) {
		if (pending && now - spawnedAt > TAG_WINDOW_MS) {
			pending = false;
		}
		return pending;
	}

	/** Its name tag showed up. Returns true the first time (the caller announces it). */
	public boolean identified(Kind k) {
		if (!pending || k == null) {
			return false;
		}
		pending = false;
		last = k;
		if (k == Kind.SCATHA) {
			scathas++;
		}
		return true;
	}

	/** Ms until a worm can spawn again: 0 = it can, -1 = none seen yet. */
	public long remaining(long now) {
		if (spawnedAt < 0) {
			return -1;
		}
		return Math.max(0, spawnedAt + cooldownMs - now);
	}

	/** Ms since the cooldown ended (-1 while it runs or before the first spawn). */
	public long readyFor(long now) {
		if (spawnedAt < 0 || now < spawnedAt + cooldownMs) {
			return -1;
		}
		return now - spawnedAt - cooldownMs;
	}

	/** 0 right after a spawn .. 1 when a new one can spawn. */
	public float progress(long now) {
		long left = remaining(now);
		return left < 0 ? 1f : 1f - (float) left / Math.max(1, cooldownMs);
	}

	public Kind last() {
		return last;
	}

	public int worms() {
		return worms;
	}

	public int scathas() {
		return scathas;
	}

	/** A new lobby: the cooldown and the pending tag belong to the old one; the counts stay. */
	public void newLobby() {
		spawnedAt = -1;
		pending = false;
		last = null;
	}
}
