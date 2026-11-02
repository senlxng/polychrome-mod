package dev.senlxng.skyblockmod.debug;

/**
 * When each kind of Hypixel text was last recognised, for {@code /polychrome status}. The
 * readers call {@link #mark} when they understand something; it's one array write, cheap
 * enough for any path. Lets the player see at a glance what works on live Hypixel.
 */
public final class Seen {
	public enum What {
		SCOREBOARD("SkyBlock scoreboard"),
		TAB_LIST("Tab list (area)"),
		OBJECTIVE("Objective on the scoreboard"),
		SLAYER_QUEST("Slayer quest on the scoreboard"),
		SKILL_XP("Skill XP in the action bar"),
		ITEM_DATA("SkyBlock item data (ids)"),
		PRICES("Prices downloaded"),
		BOSS_BAR("Boss bar"),
		SLAYER_CHAT("Slayer chat (complete / drops)"),
		SLAYER_TAG("Slayer boss name tag"),
		BAZAAR_CHAT("Bazaar chat lines"),
		BAZAAR_MENU("Manage Orders menu"),
		DUNGEON_MAP("Dungeon map"),
		DUNGEON_SECRETS("Secrets in the action bar"),
		REWARD_CHEST("Reward chest menu");

		public final String label;

		What(String label) {
			this.label = label;
		}
	}

	private static final long[] LAST = new long[What.values().length];

	private Seen() {
	}

	public static void mark(What w) {
		LAST[w.ordinal()] = System.currentTimeMillis();
	}

	/** Milliseconds since last seen, or -1 if never (this game session). */
	public static long ago(What w) {
		long t = LAST[w.ordinal()];
		return t == 0 ? -1 : System.currentTimeMillis() - t;
	}
}
