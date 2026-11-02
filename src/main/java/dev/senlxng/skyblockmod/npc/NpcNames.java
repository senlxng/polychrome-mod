package dev.senlxng.skyblockmod.npc;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Rules for telling NPCs apart from players and mobs. Pure Java.
 *
 * <ul>
 *   <li>Hypixel's NPCs are fake players whose UUID is version 2 (real players have version 4).</li>
 *   <li>Their name floats above them on an invisible armor stand; a second stand may say "CLICK".</li>
 *   <li>Mob name tags look like "[Lv5] Zombie 100/100❤" and are not NPCs.</li>
 * </ul>
 */
public final class NpcNames {
	private static final Pattern LEVEL_TAG = Pattern.compile("^\\[Lv\\s?\\d+]");

	private NpcNames() {
	}

	public static boolean isNpcUuid(UUID id) {
		return id != null && id.version() == 2;
	}

	/** The cleaned label if it looks like an NPC name, else null. */
	public static String npcLabel(String raw) {
		String s = TextUtil.clean(raw);
		if (s.length() < 2 || s.length() > 40) {
			return null;
		}
		String upper = s.toUpperCase(java.util.Locale.ROOT);
		if (upper.equals("CLICK") || upper.startsWith("CLICK ") || upper.contains("RIGHT CLICK")
				|| upper.equals("NEW") || upper.equals("QUEST")) {
			return null;
		}
		if (s.indexOf('❤') >= 0 || LEVEL_TAG.matcher(s).find()) {
			return null; // a mob's health / level tag
		}
		return s;
	}
}
