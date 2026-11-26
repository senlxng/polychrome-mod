package dev.senlxng.skyblockmod.skyblock;

import dev.senlxng.skyblockmod.QuietLog;
import dev.senlxng.skyblockmod.module.ModuleManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Locale;

/**
 * Where the player is on SkyBlock: island, zone, purse, bits, server, profile...
 *
 * <p>Only reads what the game already shows: the sidebar scoreboard (every 10 ticks) and
 * the tab list (every 20 ticks). Read the values with the static getters; they are cheap
 * field reads. Modules that care about island changes implement {@code LocationListener}.
 *
 * <p>If reading fails (e.g. Hypixel changes a format), the error is logged once and the
 * last good values stay.
 */
public final class SkyblockContext {
	private static final int SCOREBOARD_EVERY = 10;
	private static final int TAB_EVERY = 20;
	private static final int FAST_EVERY = 5;
	private static final int MAX_SIDEBAR = 15; // what vanilla shows
	private static final int MAX_TAB = 100;

	// Same order the vanilla sidebar uses: highest score first, then by name
	private static final Comparator<PlayerScoreEntry> SIDEBAR_ORDER =
			Comparator.comparing(PlayerScoreEntry::value, Comparator.reverseOrder())
					.thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
	// Hypixel names its tab entries "!A-a", "!A-b"... so sorting by name gives screen order
	private static final Comparator<PlayerInfo> TAB_ORDER =
			Comparator.comparing(p -> p.getProfile().name());

	private static final ContextData DATA = new ContextData();

	// Reused buffers, so reading allocates as little as possible
	private static final String[] SIDEBAR = new String[MAX_SIDEBAR];
	private static final String[] TAB = new String[MAX_TAB];
	// The tab list without colour codes, kept for readers like the Garden widgets
	private static final String[] TAB_CLEAN = new String[MAX_TAB];
	private static final boolean[] TAB_INDENT = new boolean[MAX_TAB];
	private static int tabCount;
	private static int tabVersion;
	// The sidebar as shown, with colour codes (for the custom scoreboard)
	private static final String[] SIDEBAR_SHOWN = new String[MAX_SIDEBAR];
	private static int sidebarCount;
	private static String sidebarTitle = "";
	private static int sidebarVersion;
	private static PlayerScoreEntry[] entryBuf = new PlayerScoreEntry[32];
	private static PlayerInfo[] infoBuf = new PlayerInfo[128];

	private static int ticks = -1;
	private static boolean onHypixel;
	private static int failures;

	private SkyblockContext() {
	}

	public static void init() {
		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
			ServerData server = mc.getCurrentServer();
			onHypixel = server != null && server.ip.toLowerCase(Locale.ROOT).contains("hypixel");
			clear();
		});
		// May run off the main thread, so hop over before touching state
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> {
			onHypixel = false;
			clear();
		}));
		// Hypixel moves you between servers by changing the world: read again right away
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((mc, level) -> ticks = -1);
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.getConnection() == null) {
			return;
		}
		ticks++;
		// 0.5.2: on mining islands the sidebar + tab are read every 5 ticks, so commissions update fast
		boolean fast = DATA.island == Island.DWARVEN_MINES || DATA.island == Island.CRYSTAL_HOLLOWS
				|| DATA.island == Island.MINESHAFT;
		if (ticks % (fast ? FAST_EVERY : SCOREBOARD_EVERY) != 0) {
			return;
		}
		boolean readTab = fast || ticks % TAB_EVERY == 0;
		update(mc.level.getScoreboard(), readTab ? mc.getConnection().getListedOnlinePlayers() : null);
	}

	private static void clear() {
		Island before = DATA.island;
		DATA.reset();
		ticks = -1;
		if (before != Island.NONE) {
			ModuleManager.fireLocationChange(before, Island.NONE);
		}
	}

	/**
	 * Reads the sidebar, and the tab list when {@code tabPlayers} is not null.
	 * Public so the developer smoke test can feed it a fake scoreboard.
	 */
	public static void update(Scoreboard scoreboard, Collection<PlayerInfo> tabPlayers) {
		Island before = DATA.island;
		try {
			Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
			if (objective == null) {
				DATA.reset();
				if (sidebarCount != 0) {
					sidebarCount = 0;
					sidebarVersion++;
				}
			} else {
				int lines = readSidebar(scoreboard, objective);
				storeShown(LegacyText.of(objective.getDisplayName()), lines);
				boolean skyblock = ScoreboardParser.parse(objective.getDisplayName().getString(), SIDEBAR, lines, DATA);
				if (!skyblock) {
					DATA.resetTab();
				} else {
					if (tabPlayers != null) {
						TabListParser.parse(TAB, readTab(tabPlayers), DATA);
					}
					if (DATA.island == Island.NONE) {
						DATA.island = Island.UNKNOWN; // on SkyBlock, but no "Area:" line (yet)
					} else if (tabPlayers != null) {
						dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.TAB_LIST);
					}
					dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.SCOREBOARD);
					if (DATA.objectiveCount > 0) {
						dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.OBJECTIVE);
					}
					if (!DATA.slayerBoss.isEmpty()) {
						dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.SLAYER_QUEST);
					}
				}
			}
		} catch (Throwable t) {
			failures++;
			QuietLog.warnOnce("context", "Could not read the SkyBlock scoreboard or tab list", t);
		}
		if (DATA.island != before) {
			ModuleManager.fireLocationChange(before, DATA.island);
		}
	}

	private static int readSidebar(Scoreboard scoreboard, Objective objective) {
		Collection<PlayerScoreEntry> all = scoreboard.listPlayerScores(objective);
		if (entryBuf.length < all.size()) {
			entryBuf = new PlayerScoreEntry[all.size() * 2];
		}
		int n = 0;
		for (PlayerScoreEntry e : all) {
			if (!e.isHidden()) {
				entryBuf[n++] = e;
			}
		}
		Arrays.sort(entryBuf, 0, n, SIDEBAR_ORDER);
		int count = Math.min(n, MAX_SIDEBAR);
		for (int i = 0; i < count; i++) {
			PlayerScoreEntry e = entryBuf[i];
			// A line is: team prefix + the (fake) player name + team suffix
			Component line = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(e.owner()), e.ownerName());
			SIDEBAR[i] = line.getString();
			SHOWN_BUF[i] = LegacyText.of(line);
		}
		Arrays.fill(entryBuf, 0, n, null); // don't keep old entries alive
		return count;
	}

	private static final String[] SHOWN_BUF = new String[MAX_SIDEBAR];

	/** Keeps the coloured lines; bumps the version only when something changed. */
	private static void storeShown(String title, int count) {
		boolean changed = count != sidebarCount || !title.equals(sidebarTitle);
		for (int i = 0; i < count && !changed; i++) {
			changed = !SHOWN_BUF[i].equals(SIDEBAR_SHOWN[i]);
		}
		if (!changed) {
			return;
		}
		System.arraycopy(SHOWN_BUF, 0, SIDEBAR_SHOWN, 0, count);
		Arrays.fill(SIDEBAR_SHOWN, count, MAX_SIDEBAR, null);
		sidebarCount = count;
		sidebarTitle = title;
		sidebarVersion++;
	}

	private static int readTab(Collection<PlayerInfo> players) {
		if (tabFrozen) {
			return tabCount; // the smoke test's fake tab list
		}
		if (infoBuf.length < players.size()) {
			infoBuf = new PlayerInfo[players.size() * 2];
		}
		int n = 0;
		for (PlayerInfo p : players) {
			infoBuf[n++] = p;
		}
		Arrays.sort(infoBuf, 0, n, TAB_ORDER);
		int count = 0;
		boolean changed = false;
		for (int i = 0; i < n && count < MAX_TAB; i++) {
			Component name = infoBuf[i].getTabListDisplayName();
			if (name != null) { // SkyBlock widget lines always have one; real players may not
				String raw = name.getString();
				if (!raw.equals(TAB[count])) {
					TAB[count] = raw;
					TAB_CLEAN[count] = TextUtil.clean(raw);
					TAB_INDENT[count] = indented(raw);
					changed = true;
				}
				count++;
			}
		}
		Arrays.fill(infoBuf, 0, n, null);
		if (changed || count != tabCount) {
			tabCount = count;
			tabVersion++;
		}
		return count;
	}

	// ---- Getters (cheap; call as often as you like) ----

	/** Tab list lines without colour codes, in screen order (column by column). */
	public static String tabLine(int i) {
		return i < tabCount ? TAB_CLEAN[i] : "";
	}

	/** Tab list line as received, with "§" colour codes (for rarity colours). */
	public static String tabRaw(int i) {
		return i < tabCount && TAB[i] != null ? TAB[i] : "";
	}

	/** True if the line starts with a space (a widget's content line, not its title). */
	public static boolean tabIndented(int i) {
		return i < tabCount && TAB_INDENT[i];
	}

	/** First visible character (skipping § codes) is a space. */
	static boolean indented(String raw) {
		for (int i = 0; i < raw.length(); i++) {
			char c = raw.charAt(i);
			if (c == '§') {
				i++;
			} else {
				return c == ' ';
			}
		}
		return false;
	}

	public static int tabCount() {
		return tabCount;
	}

	/** Changes whenever the tab list text changes. */
	public static int tabVersion() {
		return tabVersion;
	}

	private static boolean tabFrozen;

	/** Smoke test: pretend the tab list shows these lines (none = back to the real tab list). */
	public static void setTabForTest(String... lines) {
		tabFrozen = lines.length > 0;
		for (int i = 0; i < lines.length && i < MAX_TAB; i++) {
			TAB[i] = lines[i];
			TAB_CLEAN[i] = TextUtil.clean(lines[i]);
			TAB_INDENT[i] = indented(lines[i]);
		}
		tabCount = Math.min(lines.length, MAX_TAB);
		tabVersion++;
	}

	/** Sidebar lines as shown (with "§" colour codes), top to bottom. */
	public static String sidebarLine(int i) {
		return i < sidebarCount ? SIDEBAR_SHOWN[i] : "";
	}

	public static int sidebarCount() {
		return sidebarCount;
	}

	/** Sidebar title with colour codes. */
	public static String sidebarTitle() {
		return sidebarTitle;
	}

	/** Changes whenever the sidebar text changes. */
	public static int sidebarVersion() {
		return sidebarVersion;
	}

	public static boolean onHypixel() {
		return onHypixel;
	}

	public static boolean onSkyblock() {
		return DATA.onSkyblock;
	}

	public static Island island() {
		return DATA.island;
	}

	/** Raw "Area:" text from the tab list, useful when {@link #island()} is UNKNOWN. */
	public static String islandName() {
		return DATA.islandName;
	}

	/** Smaller place inside the island, from the "⏣" scoreboard line. */
	public static String zone() {
		return DATA.zone;
	}

	/** Dungeon stats from the tab list, -1 when unknown. */
	public static int dungeonSecrets() {
		return DATA.dungeonSecrets;
	}

	public static int dungeonCrypts() {
		return DATA.dungeonCrypts;
	}

	public static int dungeonRooms() {
		return DATA.dungeonRooms;
	}

	public static boolean inDungeon() {
		return DATA.dungeon;
	}

	public static boolean coop() {
		return DATA.coop;
	}

	public static boolean guest() {
		return DATA.guest;
	}

	public static String server() {
		return DATA.server();
	}

	public static String profile() {
		return DATA.profile;
	}

	/** Coins in purse, or NaN if not shown. */
	public static double purse() {
		return DATA.purse;
	}

	public static double bits() {
		return DATA.bits;
	}

	public static double motes() {
		return DATA.motes;
	}

	public static int sbLevel() {
		return DATA.sbLevel;
	}

	public static String date() {
		return DATA.date;
	}

	public static String time() {
		return DATA.time;
	}

	public static String objective() {
		return DATA.objective;
	}

	/** Skill level from the tab list "Skills" widget, or -1 if not shown. */
	public static int skillLevel(Skill skill) {
		return DATA.skillLevel[skill.ordinal()];
	}

	/** Skill progress 0..100 from the tab list, or NaN. */
	public static double skillPercent(Skill skill) {
		return DATA.skillPercent[skill.ordinal()];
	}

	public static boolean skillMaxed(Skill skill) {
		return DATA.skillMaxed[skill.ordinal()];
	}

	/** Lines under "Objective" on the scoreboard (index 0..objectiveCount-1). */
	public static String objectiveLine(int i) {
		return DATA.objectiveLines[i];
	}

	public static int objectiveCount() {
		return DATA.objectiveCount;
	}

	/** Slayer boss from the scoreboard's "Slayer Quest" block, or "". */
	public static String slayerBoss() {
		return DATA.slayerBoss;
	}

	/** Slayer progress line, e.g. "(12/100) Combat XP" or "Slay the boss!", or "". */
	public static String slayerProgress() {
		return DATA.slayerProgress;
	}

	/** How many times reading has failed since the game started (shown in the debug overlay). */
	public static int failures() {
		return failures;
	}
}
