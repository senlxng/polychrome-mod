package dev.senlxng.skyblockmod.dungeon;

import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * Shared by the dungeon modules: are we in a dungeon, the map layout (read at most every 10
 * ticks, whoever asks first), and a fresh {@link DungeonRun} each time a dungeon starts.
 * Game thread only.
 */
public final class DungeonState {
	private static final int MAP_SLOT = 8;

	private static long lastTick = Long.MIN_VALUE;
	private static long parsedAt = Long.MIN_VALUE;
	private static boolean wasInDungeon;
	private static boolean testDungeon;
	private static MapItemSavedData data;
	private static DungeonMap.Layout layout;
	private static int runNumber;

	private DungeonState() {
	}

	/** In a dungeon (tab list says so), or the smoke test pretends. */
	public static boolean inDungeon() {
		return testDungeon || SkyblockContext.inDungeon();
	}

	/** Call every tick from any dungeon module; does its work once per game tick. */
	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		long t = mc.level.getGameTime();
		if (t == lastTick) {
			return;
		}
		lastTick = t;
		boolean in = inDungeon();
		if (in && !wasInDungeon) {
			DungeonRun.CURRENT.reset(); // a new run starts
			runNumber++;
		}
		wasInDungeon = in;
		if (!in) {
			data = null;
			layout = null;
			return;
		}
		ItemStack stack = mc.player.getInventory().getItem(MAP_SLOT);
		data = stack.is(Items.FILLED_MAP) ? MapItem.getSavedData(stack, mc.level) : null;
		if (data == null) {
			layout = null; // e.g. the boss room has no map
		} else if (t - parsedAt >= 10 || layout == null || t < parsedAt) {
			parsedAt = t;
			layout = DungeonMap.parse(data.colors);
			if (layout != null) {
				dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.DUNGEON_MAP);
			}
		}
	}

	public static DungeonMap.Layout layout() {
		return layout;
	}

	public static MapItemSavedData mapData() {
		return data;
	}

	/** Changes every time a new dungeon starts. */
	public static int runNumber() {
		return runNumber;
	}

	private static net.minecraft.network.chat.Component lastBar;
	private static int[] lastBarResult;

	/**
	 * Reads Hypixel's "x/y Secrets" from an action bar message into the run (for the room the
	 * player is in). Several modules see the same message; it's only counted once. Returns
	 * {newly found, room key, found, total}, or null if the message has no secret count.
	 */
	public static int[] actionBar(Minecraft mc, net.minecraft.network.chat.Component message) {
		if (message == lastBar) {
			return lastBarResult;
		}
		lastBar = message;
		lastBarResult = null;
		if (!inDungeon() || mc.player == null) {
			return null;
		}
		int[] s = DungeonRun.parseSecrets(dev.senlxng.skyblockmod.skyblock.TextUtil.clean(message.getString()));
		if (s == null) {
			return null;
		}
		int cx = RoomPrint.cellOf(mc.player.getX());
		int cz = RoomPrint.cellOf(mc.player.getZ());
		DungeonMap.Layout l = layout;
		int grid = DungeonMap.MAX_CELLS;
		int room = l != null ? DungeonRun.roomKey(l, cx, cz)
				: cx >= 0 && cz >= 0 && cx < grid && cz < grid ? cz * grid + cx : -1;
		int newly = DungeonRun.CURRENT.setSecrets(room, s[0], s[1]);
		dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.DUNGEON_SECRETS);
		lastBarResult = new int[] {newly, room, s[0], s[1]};
		return lastBarResult;
	}

	/** Smoke test: pretend to be in a dungeon (or not). */
	public static void setTestDungeon(boolean value) {
		testDungeon = value;
	}
}
