package dev.senlxng.skyblockmod.dungeon;

import dev.senlxng.skyblockmod.hud.HudElement;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Draws a read {@link DungeonMap.Layout} as clean coloured rooms with doors, checkmarks and
 * player arrows, plus a stats line underneath. The module sets the layout and markers from a
 * tick; drawing only reads them.
 */
public final class DungeonMapElement extends HudElement {
	public static final int MAX_MARKERS = 8;
	public static final int MAX_CELLS = DungeonMap.MAX_CELLS * DungeonMap.MAX_CELLS;
	private static final int STATS_H = 11;

	private DungeonMap.Layout layout;
	/** Drawn width in GUI pixels (the module sets it from its setting). */
	public int size = 120;
	public String stats = "";
	public boolean showNames = true;
	/** Draw the player's own arrow from their position every frame (in real dungeons). */
	public boolean showSelf;

	// Player arrows, in map pixels
	private final float[] markerX = new float[MAX_MARKERS];
	private final float[] markerY = new float[MAX_MARKERS];
	private final float[] markerRot = new float[MAX_MARKERS];
	private final String[] markerName = new String[MAX_MARKERS];
	private final int[] markerColor = new int[MAX_MARKERS];
	private int markers;
	/** Small text per cell (secret counts), or null. */
	private final String[] cellText = new String[MAX_CELLS];

	public DungeonMapElement() {
		super("dungeon_map", "Dungeon Map", 0f, 0f);
	}

	public void setLayout(DungeonMap.Layout l) {
		layout = l;
	}

	public DungeonMap.Layout layout() {
		return layout;
	}

	public void setMarker(int i, float x, float y, float rotDegrees, String name, int color) {
		markerX[i] = x;
		markerY[i] = y;
		markerRot[i] = rotDegrees;
		markerName[i] = name;
		markerColor[i] = color;
	}

	public void setCellText(int i, String text) {
		if (i >= 0 && i < MAX_CELLS) {
			cellText[i] = text;
		}
	}

	public void setMarkerCount(int n) {
		markers = Math.min(n, MAX_MARKERS);
	}

	@Override
	public boolean hasContent() {
		return layout != null;
	}

	/** GUI pixels per map pixel. */
	public float pixelScale() {
		DungeonMap.Layout l = layout;
		return l == null ? 1 : size / (float) (l.usedCols * l.cell - 4);
	}

	private int mapHeight(boolean preview) {
		DungeonMap.Layout l = layout;
		if (preview || l == null) {
			return size;
		}
		return Math.round((l.usedRows * l.cell - 4) * pixelScale());
	}

	@Override
	public int width(boolean preview) {
		return size + 6;
	}

	@Override
	public int height(boolean preview) {
		return mapHeight(preview) + 6 + STATS_H;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, boolean preview) {
		int w = width(preview);
		int h = height(preview);
		g.fill(0, 0, w, h, 0x99000000);
		g.outline(0, 0, w, h, 0x40FFFFFF);
		DungeonMap.Layout l = layout;
		if (preview || l == null) {
			// A plain 4×4 grid stands in for the map in edit mode
			int cell = size / 4;
			for (int y = 0; y < 4; y++) {
				for (int x = 0; x < 4; x++) {
					g.fill(3 + x * cell + 2, 3 + y * cell + 2, 3 + (x + 1) * cell - 2, 3 + (y + 1) * cell - 2, 0xFF6B5440);
				}
			}
			g.text(font, "Dungeon Map", 6, size + 5, 0xFFAAAAAA, false);
			return;
		}
		float s = pixelScale();
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(3, 3);
		int room = l.roomSize;
		for (int cy = 0; cy < l.rows; cy++) {
			for (int cx = 0; cx < l.cols; cx++) {
				int i = l.index(cx, cy);
				DungeonMap.RoomType t = l.type[i];
				if (t == DungeonMap.RoomType.NONE) {
					continue;
				}
				int color = color(t);
				int x0 = cx * l.cell;
				int y0 = cy * l.cell;
				rect(g, s, x0, y0, room, room, color);
				if (l.right[i] == DungeonMap.Link.SAME_ROOM) {
					rect(g, s, x0 + room, y0, 4, room, color);
				} else if (l.right[i] == DungeonMap.Link.DOOR) {
					rect(g, s, x0 + room, y0 + room / 2 - 2, 4, 4, doorColor(l.rightDoor[i]));
				}
				if (l.down[i] == DungeonMap.Link.SAME_ROOM) {
					rect(g, s, x0, y0 + room, room, 4, color);
				} else if (l.down[i] == DungeonMap.Link.DOOR) {
					rect(g, s, x0 + room / 2 - 2, y0 + room, 4, 4, doorColor(l.downDoor[i]));
				}
				if (l.corner[i]) {
					rect(g, s, x0 + room, y0 + room, 4, 4, color);
				}
			}
		}
		// Checkmarks on top of the rooms
		for (int cy = 0; cy < l.rows; cy++) {
			for (int cx = 0; cx < l.cols; cx++) {
				DungeonMap.Check c = l.check[l.index(cx, cy)];
				if (c == DungeonMap.Check.NONE) {
					continue;
				}
				String mark = switch (c) {
					case CLEARED, ALL_SECRETS -> "✔";
					case FAILED -> "✖";
					default -> "?";
				};
				int mc = switch (c) {
					case CLEARED -> 0xFFFFFFFF;
					case ALL_SECRETS -> 0xFF55FF55;
					case FAILED -> 0xFFFF5555;
					default -> 0xFFAAAAAA;
				};
				float cxp = (cx * l.cell + room / 2f) * s;
				float cyp = (cy * l.cell + room / 2f) * s;
				g.text(font, mark, Math.round(cxp - font.width(mark) / 2f), Math.round(cyp - 4), mc, true);
			}
		}
		// Checkmarks Hypixel drew in a big room's gap: at that gap
		for (int cy = 0; cy < l.rows; cy++) {
			for (int cx = 0; cx < l.cols; cx++) {
				int i = l.index(cx, cy);
				if (l.gapCheck[i] == DungeonMap.Check.NONE) {
					continue;
				}
				DungeonMap.Check c = l.gapCheck[i];
				String mark = c == DungeonMap.Check.FAILED ? "✖" : c == DungeonMap.Check.UNKNOWN ? "?" : "✔";
				int mc = c == DungeonMap.Check.CLEARED ? 0xFFFFFFFF : c == DungeonMap.Check.ALL_SECRETS ? 0xFF55FF55
						: c == DungeonMap.Check.FAILED ? 0xFFFF5555 : 0xFFAAAAAA;
				float gx = cx * l.cell + (l.gapWhere[i] == 2 ? room / 2f : room + 2f);
				float gy = cy * l.cell + (l.gapWhere[i] == 1 ? room / 2f : room + 2f);
				g.text(font, mark, Math.round(gx * s - font.width(mark) / 2f), Math.round(gy * s - 4), mc, true);
			}
		}
		// Secret counts, small, in the bottom-left corner of the room's first cell
		for (int i = 0; i < l.cols * l.rows && i < MAX_CELLS; i++) {
			String t = cellText[i];
			if (t != null) {
				pose.pushMatrix();
				pose.translate(((i % l.cols) * l.cell + 1) * s, ((i / l.cols) * l.cell + room) * s - 5);
				pose.scale(0.5f, 0.5f);
				g.text(font, t, 0, 0, 0xFFFFFFFF, true);
				pose.popMatrix();
			}
		}
		// Player arrows
		for (int m = 0; m < markers; m++) {
			float mx = (markerX[m] - l.offX) * s;
			float my = (markerY[m] - l.offY) * s;
			pose.pushMatrix();
			pose.translate(mx, my);
			pose.rotate((float) Math.toRadians(markerRot[m]));
			arrow(g, markerColor[m]);
			pose.popMatrix();
			if (showNames && markerName[m] != null) {
				pose.pushMatrix();
				pose.translate(mx, my + 4);
				pose.scale(0.5f, 0.5f);
				g.text(font, markerName[m], -font.width(markerName[m]) / 2, 0, 0xFFFFFFFF, true);
				pose.popMatrix();
			}
		}
		// Your own arrow, smooth: from where you are this frame
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (showSelf && mc.player != null) {
			float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
			double wx = mc.player.xo + (mc.player.getX() - mc.player.xo) * pt;
			double wz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * pt;
			float mx = (float) (DungeonMap.worldToMap(wx, l.offX, l.cell) - l.offX) * s;
			float my = (float) (DungeonMap.worldToMap(wz, l.offY, l.cell) - l.offY) * s;
			pose.pushMatrix();
			pose.translate(mx, my);
			pose.rotate((float) Math.toRadians(DungeonMap.yawAngle(mc.player.getViewYRot(pt))));
			arrow(g, 0xFF55FF55);
			pose.popMatrix();
		}
		pose.popMatrix();
		g.text(font, stats, 4, mapHeight(false) + 5, 0xFFAAAAAA, false);
	}

	/** A small arrow pointing up (before rotation): tip, body, wings. */
	private static void arrow(GuiGraphicsExtractor g, int c) {
		g.fill(-1, -4, 1, -2, c);
		g.fill(-2, -2, 2, 1, c);
		g.fill(-3, 1, -1, 3, c);
		g.fill(1, 1, 3, 3, c);
	}

	private static void rect(GuiGraphicsExtractor g, float s, int x, int y, int w, int h, int color) {
		int x0 = Math.round(x * s);
		int y0 = Math.round(y * s);
		int x1 = Math.round((x + w) * s);
		int y1 = Math.round((y + h) * s);
		if (x1 > x0 && y1 > y0) {
			g.fill(x0, y0, x1, y1, color);
		}
	}

	/** Polychrome's palette for room types (a bit brighter and calmer than the map's). */
	public static int color(DungeonMap.RoomType t) {
		return switch (t) {
			case ENTRANCE -> 0xFF2FA24F;
			case BLOOD -> 0xFFC93636;
			case NORMAL, OTHER -> 0xFF8A6A48;
			case PUZZLE -> 0xFF9150B8;
			case FAIRY -> 0xFFEC7DBE;
			case TRAP -> 0xFFE58A2C;
			case MINIBOSS -> 0xFFE8C93A;
			case UNOPENED -> 0xFF4E4E4E;
			case NONE -> 0;
		};
	}

	private static int doorColor(int raw) {
		return switch (raw) {
			case DungeonMap.C_WITHER -> 0xFF151515;
			case DungeonMap.C_BLOOD -> 0xFFC93636;
			case DungeonMap.C_UNOPENED -> 0xFF4E4E4E;
			case DungeonMap.C_ENTRANCE -> 0xFF2FA24F;
			default -> 0xFF8A6A48;
		};
	}
}
