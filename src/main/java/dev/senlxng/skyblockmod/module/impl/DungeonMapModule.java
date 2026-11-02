package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.dungeon.DungeonMap;
import dev.senlxng.skyblockmod.dungeon.DungeonMapElement;
import dev.senlxng.skyblockmod.dungeon.DungeonRun;
import dev.senlxng.skyblockmod.dungeon.DungeonState;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.List;

/**
 * M15: a clean, movable dungeon map, read from the map item Hypixel puts in the last hotbar
 * slot: room types in colour, doors, checkmarks, player arrows with names, and a stats line
 * (secrets, crypts, cleared rooms) from the tab list. With a screen open (chat, inventory),
 * hovering a room shows what it is. Reads only what the client already has; never clicks.
 */
public final class DungeonMapModule extends Module implements TickListener, ScreenListener, MessageListener {
	private static final int MAP_SLOT = 8;

	private final NumberSetting size = add(new NumberSetting(
			"size", "Size", "Width of the map", 120, 70, 240, 2, " px"));
	private final BooleanSetting names = add(new BooleanSetting(
			"names", "Player names", "Small names under the player arrows", true));
	private final BooleanSetting statsLine = add(new BooleanSetting(
			"stats", "Stats line", "Secrets, crypts and cleared rooms under the map", true));
	private final BooleanSetting counts = add(new BooleanSetting(
			"counts", "Secret counts", "Found/total secrets on each room you've been in (from Hypixel's action bar)", true));
	private final BooleanSetting dungeonOnly = add(new BooleanSetting(
			"dungeon_only", "Only in dungeons", "Hide the map outside dungeons", true));

	private final DungeonMapElement hud = addHud(new DungeonMapElement());
	private int tickCounter;
	private final List<AbstractClientPlayer> playerBuf = new ArrayList<>();

	public DungeonMapModule() {
		super("dungeon_map", "Dungeon Map",
				"A clean, movable map of the dungeon: rooms, doors, checkmarks and players", Category.DUNGEONS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.setLayout(null);
		hud.setMarkerCount(0);
	}

	/** The dungeon map's data from the last hotbar slot, or null. */
	private static MapItemSavedData mapData(Minecraft mc) {
		ItemStack stack = mc.player.getInventory().getItem(MAP_SLOT);
		return stack.is(Items.FILLED_MAP) ? MapItem.getSavedData(stack, mc.level) : null;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			hud.setLayout(null);
			return;
		}
		DungeonState.tick(mc);
		tickCounter++;
		hud.size = size.getInt();
		hud.showNames = names.get();
		MapItemSavedData data;
		DungeonMap.Layout l;
		if (DungeonState.inDungeon()) {
			data = DungeonState.mapData();
			l = DungeonState.layout();
		} else if (!dungeonOnly.get()) {
			data = mapData(mc); // outside dungeons only when asked to (and for the smoke test)
			l = data == null ? null : tickCounter % 10 == 0 || hud.layout() == null ? DungeonMap.parse(data.colors) : hud.layout();
		} else {
			hud.setLayout(null);
			return;
		}
		if (data == null || l == null) {
			hud.setLayout(null); // e.g. in the boss room, where there's no map
			return;
		}
		dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.DUNGEON_MAP);
		if (l != hud.layout() || tickCounter % 10 == 0) {
			hud.setLayout(l);
			hud.stats = statsLine.get() ? stats(l) : "";
			roomTexts(l);
		}
		// Your own arrow comes from your real position (smooth) when the map is a real dungeon's
		hud.showSelf = DungeonState.inDungeon();
		if (tickCounter % 2 == 0) {
			markers(mc, data, l);
		}
	}

	/** Hypixel's "3/7 Secrets" action bar: the per-room counts shown on the map. */
	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			DungeonState.actionBar(Minecraft.getInstance(), message);
		}
	}

	/** "3/7" secret counts on each room the action bar has told us about (Dungeon Secrets data). */
	private void roomTexts(DungeonMap.Layout l) {
		DungeonRun run = DungeonRun.CURRENT;
		for (int i = 0; i < l.cols * l.rows && i < DungeonMapElement.MAX_CELLS; i++) {
			String text = null;
			if (counts.get() && l.type[i] != DungeonMap.RoomType.NONE
					&& DungeonRun.roomKey(l, i % l.cols, i / l.cols) == i && run.total(i) > 0) {
				text = (run.found(i) >= run.total(i) ? "§a" : "§f") + run.found(i) + "/" + run.total(i);
			}
			hud.setCellText(i, text);
		}
	}

	private static String stats(DungeonMap.Layout l) {
		StringBuilder b = new StringBuilder();
		int secrets = SkyblockContext.dungeonSecrets();
		if (secrets >= 0) {
			b.append("Secrets ").append(secrets).append(" · ");
		}
		int crypts = SkyblockContext.dungeonCrypts();
		if (crypts >= 0) {
			b.append("Crypts ").append(crypts).append(" · ");
		}
		b.append("Rooms ").append(l.clearedRooms()).append('/').append(l.groups);
		return b.toString();
	}

	/**
	 * Player arrows come from the map's own markers (they cover players out of sight too);
	 * each gets the name of the real player standing closest to it, if one is loaded.
	 */
	private void markers(Minecraft mc, MapItemSavedData data, DungeonMap.Layout l) {
		playerBuf.clear();
		for (AbstractClientPlayer p : mc.level.players()) {
			if (p.getUUID().version() == 4) { // real players; NPCs use version 2
				playerBuf.add(p);
			}
		}
		int n = 0;
		for (MapDecoration d : data.getDecorations()) {
			if (n >= DungeonMapElement.MAX_MARKERS) {
				break;
			}
			float x = DungeonMap.decorationToPixel(d.x());
			float y = DungeonMap.decorationToPixel(d.y());
			AbstractClientPlayer best = null;
			double bestSq = 6 * 6;
			for (AbstractClientPlayer p : playerBuf) {
				double dx = worldToMap(p.getX(), l.offX, l.cell) - x;
				double dy = worldToMap(p.getZ(), l.offY, l.cell) - y;
				double sq = dx * dx + dy * dy;
				if (sq < bestSq) {
					bestSq = sq;
					best = p;
				}
			}
			boolean me = best == mc.player;
			if (me && hud.showSelf) {
				continue; // you're drawn every frame from your real position instead
			}
			hud.setMarker(n++, x, y, DungeonMap.markerAngle(d.rot()), best == null ? null : best.getName().getString(),
					me ? 0xFF55FF55 : 0xFFFFFFFF);
		}
		hud.setMarkerCount(n);
	}

	/** A world x or z position -> map pixel, using Hypixel's dungeon grid. */
	public static double worldToMap(double world, int off, int cell) {
		return DungeonMap.worldToMap(world, off, cell);
	}

	// ------------------------------------------------------------------ hover

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> {
			if (isEnabled() && hud.hasContent()) {
				hover(mc, g, mx, my);
			}
		});
	}

	private void hover(Minecraft mc, GuiGraphicsExtractor g, int mx, int my) {
		int sx = hud.screenX(g.guiWidth(), false);
		int sy = hud.screenY(g.guiHeight(), false);
		float scale = hud.scale();
		// Mouse -> map pixel (the map is drawn 3 px inside the box)
		float lx = (mx - sx) / scale - 3;
		float ly = (my - sy) / scale - 3;
		DungeonMap.Layout l = hud.layout();
		float ps = hud.pixelScale();
		if (lx < 0 || ly < 0 || lx >= (l.usedCols * l.cell - 4) * ps || ly >= (l.usedRows * l.cell - 4) * ps) {
			return;
		}
		List<String> lines = hoverLines(l, (int) (lx / ps / l.cell), (int) (ly / ps / l.cell));
		if (lines.isEmpty()) {
			return;
		}
		List<ClientTooltipComponent> parts = new ArrayList<>(lines.size());
		for (String line : lines) {
			parts.add(ClientTooltipComponent.create(Component.literal(line).getVisualOrderText()));
		}
		// Drawn right away: Fabric's after-render event runs after the screen's own tooltips
		g.nextStratum();
		g.tooltip(mc.font, parts, mx, my, DefaultTooltipPositioner.INSTANCE, null);
	}

	/** Tooltip lines for a cell ("Puzzle", "2×1 room", "All secrets found"), empty for nothing. */
	public List<String> hoverLines(DungeonMap.Layout l, int cx, int cy) {
		List<String> out = new ArrayList<>(3);
		if (cx < 0 || cy < 0 || cx >= l.cols || cy >= l.rows) {
			return out;
		}
		int i = l.index(cx, cy);
		DungeonMap.RoomType t = l.type[i];
		if (t == DungeonMap.RoomType.NONE) {
			return out;
		}
		out.add("§f" + t.label);
		int cells = l.cellsInRoom(i);
		out.add("§7" + switch (cells) {
			case 1 -> "1×1 room";
			case 2 -> "2×1 room";
			case 3 -> "L-shaped room";
			case 4 -> "2×2 or 1×4 room";
			default -> cells + " cells";
		});
		DungeonMap.Check c = l.roomCheck(i);
		if (c != DungeonMap.Check.NONE) {
			out.add((c == DungeonMap.Check.FAILED ? "§c" : c == DungeonMap.Check.ALL_SECRETS ? "§a" : "§f") + c.label);
		}
		int room = DungeonRun.roomKey(l, cx, cy);
		DungeonRun run = DungeonRun.CURRENT;
		if (run.total(room) >= 0) {
			out.add("§7Secrets: §f" + run.found(room) + "/" + run.total(room));
		}
		if (run.loot(room) > 0) {
			out.add("§7Loot picked up: §6" + PriceFormat.coins(run.loot(room), true));
		}
		return out;
	}

	// ------------------------------------------------------------------ smoke test

	public void setDungeonOnly(boolean value) {
		dungeonOnly.set(value);
	}

	public DungeonMap.Layout layoutForTest() {
		return hud.layout();
	}
}
