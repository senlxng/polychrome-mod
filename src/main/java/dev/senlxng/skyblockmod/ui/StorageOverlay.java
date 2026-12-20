package dev.senlxng.skyblockmod.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.itemlist.ItemListOverlay;
import dev.senlxng.skyblockmod.mixin.SlotAccessor;
import dev.senlxng.skyblockmod.module.impl.StorageModule;
import dev.senlxng.skyblockmod.qol.StorageLayout;
import dev.senlxng.skyblockmod.qol.StoragePages;
import dev.senlxng.skyblockmod.qol.StorageStore;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The big storage view (0.5.21), like other SkyBlock mods: an ender chest page, a backpack or the Storage
 * menu fills the screen with ALL your pages in a grid. The open page is the real menu (its slots are moved
 * onto its spot in the grid, so clicking, Shift-click, number keys and dragging all work as usual); the other
 * pages show what they held last time and open with one click (sends {@code /enderchest N} or
 * {@code /backpack N}, like the page buttons). Your inventory sits at the bottom. Search on top: matches
 * light up, the rest dims. "Normal view" (top-left) goes back to the plain menu.
 */
public final class StorageOverlay {
	/** The view on the open screen, or null (the mixins check it). */
	public static StorageOverlay active;
	/** Kept between pages: switching pages keeps the search and the scroll. */
	private static String query = "";
	private static float scroll;
	/** Where the menu's slots were before the view moved them (to put them back). */
	private static AbstractContainerMenu savedMenu;
	private static int[] savedX = new int[0];
	private static int[] savedY = new int[0];

	static final int PAD = 4;
	static final int CELL = StorageLayout.CELL;
	static final int PANEL_W = StorageLayout.PAGE_W + PAD * 2;
	static final int GAP = 6;
	static final int TITLE = 12;
	static final int INV_H = TITLE + 3 * CELL + 4 + CELL + PAD;
	static final int MAX_COLS = 4;
	private static final int TOP = 24;
	private static final int HIDDEN = -10000;
	private static final int CELL_BG = 0xFF2A2A2A;
	private static final int DIM = 0xB0000000;
	private static final String NORMAL = "Normal view";
	private static final String BIG = "Big storage view";

	public final AbstractContainerScreen<?> screen;
	private final StorageModule module;
	private final Minecraft mc;
	private final Font font;
	/** The open page, or null on the Storage menu (nothing open, every slot hidden). */
	private final String openTitle;
	private final EditBox search;
	private boolean wantFocus;

	private final List<Entry> entries = new ArrayList<>();
	private Entry openEntry;
	private int builtVersion = Integer.MIN_VALUE;
	private int gridX;
	private int gridY;
	private int gridW;
	private int gridH;
	private int contentH;
	private int invX;
	private int invY;
	private int liveFirst = -1;
	private int liveLast = -1;
	private int frame;

	/** One page in the grid; {@code page} is null for the open page (its real slots are drawn). */
	private static final class Entry {
		final String key;
		final String label;
		final int rows;
		final StorageGrid.Page page;
		int x;
		int y;

		Entry(String key, String label, int rows, StorageGrid.Page page) {
			this.key = key;
			this.label = label;
			this.rows = rows;
			this.page = page;
		}

		int height() {
			return TITLE + Math.max(1, rows) * CELL + PAD;
		}
	}

	private StorageOverlay(Minecraft mc, AbstractContainerScreen<?> screen, String title, StorageModule module) {
		this.mc = mc;
		this.font = mc.font;
		this.screen = screen;
		this.module = module;
		this.openTitle = title.equalsIgnoreCase("Storage") ? null : title;
		int w = Math.min(200, screen.width - 2 * (font.width(NORMAL) + 20));
		search = new EditBox(font, (screen.width - w) / 2, 5, Math.max(60, w), 14, Component.literal("Search storage"));
		search.setHint(Component.literal("Search your storage"));
		search.setValue(query);
		search.setResponder(t -> {
			String q = t.trim().toLowerCase(Locale.ROOT);
			if (!q.equals(query)) {
				query = q;
				builtVersion = Integer.MIN_VALUE; // rebuild with the new matches
			}
		});
	}

	/** Turns the big view on for a freshly opened (or resized) storage menu. */
	public static void attach(Minecraft mc, AbstractContainerScreen<?> cs, String title, StorageModule module) {
		StorageOverlay o = new StorageOverlay(mc, cs, title, module);
		active = o;
		ItemListOverlay.hiddenOn = cs; // the whole screen is used
		Screens.getWidgets(cs).add(o.search);
		o.setSearchFocus(false);
		o.saveSlots();
		ContainerAccess.setPos(cs, 0, 0);
		o.updateLiveRows();
		o.rebuild();
		o.scrollToOpen();
		ScreenEvents.afterExtract(cs).register((s, g, mx, my, pt) -> o.afterExtract(g));
		ScreenMouseEvents.allowMouseClick(cs).register((s, e) -> o.allowClick(e));
		ScreenMouseEvents.allowMouseScroll(cs).register((s, mx, my, sx, sy) -> o.allowScroll(mx, my, sy != 0 ? sy : sx));
		ScreenKeyboardEvents.allowKeyPress(cs).register((s, e) -> o.allowKey(e));
		ScreenEvents.remove(cs).register(s -> {
			if (active == o) {
				active = null;
			}
			if (ItemListOverlay.hiddenOn == s) {
				ItemListOverlay.hiddenOn = null;
			}
		});
	}

	/** In the normal view of a storage menu: a small "Big storage view" button top-left. */
	public static void attachToggle(Minecraft mc, AbstractContainerScreen<?> cs, Runnable onClick) {
		restoreSlots(cs);
		ScreenEvents.afterExtract(cs).register((s, g, mx, my, pt) -> drawButton(g, mc.font, BIG, mx, my));
		ScreenMouseEvents.allowMouseClick(cs).register((s, e) -> {
			if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && inButton(mc.font, BIG, e.x(), e.y())) {
				onClick.run();
				return false;
			}
			return true;
		});
	}

	/** Takes the view off this screen (module turned off): slots and menu back where they were. */
	public void detach() {
		if (active == this) {
			active = null;
		}
		if (ItemListOverlay.hiddenOn == screen) {
			ItemListOverlay.hiddenOn = null;
		}
		search.visible = false;
		setSearchFocus(false);
		restoreSlots(screen);
		ContainerAccess.setPos(screen, (screen.width - ContainerAccess.imageWidth(screen)) / 2,
				(screen.height - ContainerAccess.imageHeight(screen)) / 2);
	}

	// ------------------------------------------------------------------ slots

	private void saveSlots() {
		List<Slot> slots = screen.getMenu().slots;
		if (savedMenu == screen.getMenu() && savedX.length == slots.size()) {
			return; // same menu again (resize): the slots are already moved, keep the first positions
		}
		savedMenu = screen.getMenu();
		savedX = new int[slots.size()];
		savedY = new int[slots.size()];
		for (int i = 0; i < slots.size(); i++) {
			savedX[i] = slots.get(i).x;
			savedY[i] = slots.get(i).y;
		}
	}

	private static void restoreSlots(AbstractContainerScreen<?> cs) {
		List<Slot> slots = cs.getMenu().slots;
		if (savedMenu != cs.getMenu() || savedX.length != slots.size()) {
			return;
		}
		for (int i = 0; i < slots.size(); i++) {
			move(slots.get(i), savedX[i], savedY[i]);
		}
	}

	private static void move(Slot s, int x, int y) {
		if (s.x != x) {
			((SlotAccessor) s).polychrome$setX(x);
		}
		if (s.y != y) {
			((SlotAccessor) s).polychrome$setY(y);
		}
	}

	/** Puts every slot on its spot: the open page's in the grid, the inventory at the bottom, the rest away. */
	private void placeSlots() {
		int scr = (int) scroll;
		for (Slot s : screen.getMenu().slots) {
			int x = HIDDEN;
			int y = HIDDEN;
			int k = s.getContainerSlot();
			if (s.container instanceof Inventory) {
				if (k >= 0 && k < 9) {
					x = invX + PAD + k * CELL + 1;
					y = invY + TITLE + 3 * CELL + 4 + 1;
				} else if (k >= 9 && k < 36) {
					x = invX + PAD + ((k - 9) % 9) * CELL + 1;
					y = invY + TITLE + ((k - 9) / 9) * CELL + 1;
				}
			} else if (openEntry != null) {
				int row = k / 9;
				if (row >= liveFirst && row <= liveLast) {
					int cy = gridY + openEntry.y - scr + TITLE + (row - liveFirst) * CELL;
					if (cy >= gridY && cy + CELL <= gridY + gridH) {
						x = openEntry.x + PAD + (k % 9) * CELL + 1;
						y = cy + 1;
					}
				}
			}
			move(s, x, y);
		}
	}

	/**
	 * Which rows of the open page are storage (not the top row of page buttons and glass). Before the
	 * items arrive every row counts. Returns true when it changed.
	 */
	private boolean updateLiveRows() {
		int first = -1;
		int last = -1;
		int n = 0;
		if (openTitle != null) {
			for (Slot s : screen.getMenu().slots) {
				if (s.container instanceof Inventory) {
					continue;
				}
				int k = s.getContainerSlot();
				n = Math.max(n, k + 1);
				if (!s.hasItem() || !isButton(s.getItem())) {
					if (first < 0 || k / 9 < first) {
						first = k / 9;
					}
					last = Math.max(last, k / 9);
				}
			}
			if (first < 0 && n > 0) {
				first = 0;
				last = (n - 1) / 9;
			}
		}
		boolean changed = first != liveFirst || last != liveLast;
		liveFirst = first;
		liveLast = last;
		return changed;
	}

	private static boolean isButton(ItemStack st) {
		if (!StorageModule.id(st).isEmpty()) {
			return false;
		}
		String name = TextUtil.clean(st.getHoverName().getString());
		return name.isBlank() || StoragePages.isButton(name);
	}

	// ------------------------------------------------------------------ layout

	private void rebuild() {
		builtVersion = module.version();
		entries.clear();
		openEntry = null;
		for (StorageGrid.Page p : module.gridPages(query, openTitle, false)) {
			entries.add(new Entry(p.key(), font.plainSubstrByWidth(p.title(), PANEL_W - 2 * PAD), p.rows(), p));
		}
		if (openTitle != null && liveFirst >= 0) {
			openEntry = new Entry(openTitle, font.plainSubstrByWidth(openTitle, PANEL_W - 2 * PAD),
					liveLast - liveFirst + 1, null);
			int at = 0;
			while (at < entries.size() && StorageStore.compareTitles(entries.get(at).key, openTitle) < 0) {
				at++;
			}
			entries.add(at, openEntry);
		}
		layout();
	}

	private void layout() {
		int w = screen.width;
		int h = screen.height;
		gridX = 8;
		gridW = w - 16;
		gridY = TOP;
		invX = (w - PANEL_W) / 2;
		invY = h - INV_H - 4;
		gridH = Math.max(CELL * 2, invY - GAP - gridY);
		int cols = Math.max(1, Math.min(MAX_COLS, (gridW + GAP) / (PANEL_W + GAP)));
		int[] heights = new int[entries.size()];
		for (int i = 0; i < heights.length; i++) {
			heights[i] = entries.get(i).height();
		}
		int[] m = StorageLayout.masonry(heights, cols, GAP);
		int total = cols * PANEL_W + (cols - 1) * GAP;
		int ox = gridX + Math.max(0, (gridW - total) / 2);
		for (int i = 0; i < heights.length; i++) {
			Entry e = entries.get(i);
			e.x = ox + m[2 * i] * (PANEL_W + GAP);
			e.y = m[2 * i + 1];
		}
		contentH = m[m.length - 1];
		scroll = Math.max(0, Math.min(maxScroll(), scroll));
		placeSlots();
	}

	private float maxScroll() {
		return Math.max(0, contentH - gridH);
	}

	/** Scrolls so the open page is in view (it may be further down than the last page was). */
	private void scrollToOpen() {
		if (openEntry == null) {
			return;
		}
		if (openEntry.y < scroll) {
			scroll = openEntry.y;
		} else if (openEntry.y + openEntry.height() > scroll + gridH) {
			scroll = openEntry.y + openEntry.height() - gridH;
		}
		scroll = Math.max(0, Math.min(maxScroll(), scroll));
		placeSlots();
	}

	private boolean inGrid(double mx, double my) {
		return mx >= gridX && mx < gridX + gridW && my >= gridY && my < gridY + gridH;
	}

	private boolean inInventory(double mx, double my) {
		return mx >= invX && mx < invX + PANEL_W && my >= invY && my < invY + INV_H;
	}

	/** Inside the view (a click here never drops the held item; outside it does, like outside a chest). */
	public boolean insidePanels(double x, double y) {
		return (x >= gridX && x < gridX + gridW && y < invY + INV_H) || inInventory(x, y);
	}

	private Entry entryAt(double mx, double my) {
		if (!inGrid(mx, my)) {
			return null;
		}
		int scr = (int) scroll;
		for (Entry e : entries) {
			int y = gridY + e.y - scr;
			if (mx >= e.x && mx < e.x + PANEL_W && my >= y && my < y + e.height()) {
				return e;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ drawing

	/** Called instead of the chest picture (see ContainerScreenMixin). No allocation unless hovering. */
	public void drawBackground(GuiGraphicsExtractor g, int mx, int my) {
		if (search.isFocused() && !wantFocus) {
			setSearchFocus(false); // it got focus by itself, not from the player
		}
		if (++frame % 10 == 0 && updateLiveRows()) {
			builtVersion = Integer.MIN_VALUE;
		}
		if (builtVersion != module.version()) {
			rebuild();
		}
		int scr = (int) scroll;
		boolean mouseInGrid = inGrid(mx, my);
		boolean searching = !query.isEmpty();
		ItemStack hoverStack = null;
		Entry hoverEntry = null;
		g.enableScissor(gridX, gridY, gridX + gridW, gridY + gridH);
		for (Entry e : entries) {
			int y = gridY + e.y - scr;
			int h = e.height();
			if (y > gridY + gridH || y + h < gridY) {
				continue;
			}
			boolean open = e == openEntry;
			boolean hit = e.page != null && e.page.matches() > 0;
			boolean hov = !open && mouseInGrid && mx >= e.x && mx < e.x + PANEL_W && my >= y && my < y + h;
			if (hov) {
				hoverEntry = e;
			}
			g.fill(e.x, y, e.x + PANEL_W, y + h, Theme.PANEL);
			g.outline(e.x, y, PANEL_W, h, open || hit ? Theme.ACCENT : hov ? Theme.BORDER_FOCUS : Theme.BORDER);
			g.text(font, e.label, e.x + PAD, y + 3, open || hit ? Theme.ACCENT : Theme.TEXT, true);
			int top = y + TITLE;
			int rows = Math.max(1, e.rows);
			for (int r = 0; r < rows; r++) {
				int cy = top + r * CELL;
				for (int c = 0; c < StorageLayout.COLS; c++) {
					int cx = e.x + PAD + c * CELL;
					g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, CELL_BG);
				}
			}
			if (e.page == null) {
				continue;
			}
			StorageGrid.Page p = e.page;
			for (int i = 0; i < p.stacks().length; i++) {
				int cell = p.cells()[i];
				int cx = e.x + PAD + (cell % StorageLayout.COLS) * CELL;
				int cy = top + (cell / StorageLayout.COLS) * CELL;
				ItemStack st = p.stacks()[i];
				g.item(st, cx + 1, cy + 1);
				g.itemDecorations(font, st, cx + 1, cy + 1);
				if (searching) {
					if (p.match()[i]) {
						g.outline(cx - 1, cy - 1, CELL + 1, CELL + 1, Theme.ACCENT);
					} else {
						g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, DIM);
					}
				}
				if (hov && mx >= cx && mx < cx + CELL - 1 && my >= cy && my < cy + CELL - 1) {
					hoverStack = st;
				}
			}
		}
		if (entries.isEmpty() || entries.size() == 1 && openEntry != null) {
			g.centeredText(font, "Open your other ender chest pages and backpacks once to see them here",
					screen.width / 2, gridY + Math.min(gridH - 10, openEntry != null ? openEntry.height() + 8 : gridH / 2), Theme.TEXT_DIM);
		}
		g.disableScissor();
		if (maxScroll() > 0) {
			int barH = Math.max(12, (int) ((long) gridH * gridH / Math.max(1, contentH)));
			int by = gridY + (int) ((gridH - barH) * scroll / maxScroll());
			g.fill(gridX + gridW - 2, gridY, gridX + gridW, gridY + gridH, 0x40FFFFFF);
			g.fill(gridX + gridW - 2, by, gridX + gridW, by + barH, Theme.ACCENT);
		}
		// your inventory at the bottom
		g.fill(invX, invY, invX + PANEL_W, invY + INV_H, 0xF0101010); // solid: the hotbar sits behind it
		g.outline(invX, invY, PANEL_W, INV_H, Theme.BORDER);
		g.text(font, "Inventory", invX + PAD, invY + 3, Theme.TEXT, true);
		for (int r = 0; r < 4; r++) {
			int cy = invY + TITLE + r * CELL + (r == 3 ? 4 : 0);
			for (int c = 0; c < 9; c++) {
				int cx = invX + PAD + c * CELL;
				g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, CELL_BG);
			}
		}
		drawButton(g, font, NORMAL, mx, my);
		if (hoverStack != null) {
			List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(mc, hoverStack));
			lines.add(Component.literal("§7From " + hoverEntry.key + " (last seen). §dClick to open"));
			g.setComponentTooltipForNextFrame(font, lines, mx, my);
		} else if (hoverEntry != null) {
			g.setComponentTooltipForNextFrame(font, List.of(Component.literal(hoverEntry.key),
					Component.literal(StoragePages.command(hoverEntry.key) != null ? "§dClick to open" : "§7Open it from the Storage menu")), mx, my);
		}
		drawnForTest = entries.size();
	}

	/** After the real slots: search dims / outlines on the open page and your inventory. */
	private void afterExtract(GuiGraphicsExtractor g) {
		if (query.isEmpty()) {
			return;
		}
		for (Slot s : screen.getMenu().slots) {
			if (s.x <= HIDDEN / 2 || !s.hasItem()) {
				continue;
			}
			if (matches(s.getItem())) {
				g.outline(s.x - 2, s.y - 2, CELL + 1, CELL + 1, Theme.ACCENT);
			} else {
				g.fill(s.x - 1, s.y - 1, s.x + CELL - 2, s.y + CELL - 2, DIM);
			}
		}
	}

	private static boolean matches(ItemStack st) {
		String text = TextUtil.clean(st.getHoverName().getString()) + " " + StorageModule.id(st).replace('_', ' ');
		return text.toLowerCase(Locale.ROOT).contains(query);
	}

	private static void drawButton(GuiGraphicsExtractor g, Font font, String text, int mx, int my) {
		int w = font.width(text) + 8;
		boolean hov = inButton(font, text, mx, my);
		g.fill(4, 5, 4 + w, 19, hov ? 0xE0303030 : Theme.PANEL);
		g.outline(4, 5, w, 14, hov ? Theme.ACCENT : Theme.BORDER);
		g.text(font, text, 8, 8, Theme.TEXT, true);
	}

	private static boolean inButton(Font font, String text, double mx, double my) {
		return mx >= 4 && mx < 8 + font.width(text) && my >= 5 && my < 19;
	}

	// ------------------------------------------------------------------ input

	private void setSearchFocus(boolean on) {
		wantFocus = on;
		search.setFocused(on);
		if (on) {
			screen.setFocused(search);
		} else if (screen.getFocused() == search) {
			screen.setFocused(null);
		}
	}

	private boolean allowClick(MouseButtonEvent e) {
		double mx = e.x();
		double my = e.y();
		if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && inButton(font, NORMAL, mx, my)) {
			module.setBigView(false);
			return false;
		}
		if (mx >= search.getX() && mx < search.getX() + search.getWidth() && my >= search.getY() && my < search.getY() + search.getHeight()) {
			setSearchFocus(true);
			search.mouseClicked(e, false);
			if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
				search.setValue(""); // right-click clears
			}
			return false;
		}
		if (search.isFocused()) {
			setSearchFocus(false);
		}
		if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
			String cmd = commandAt(mx, my);
			if (cmd != null && mc.player != null) {
				mc.player.connection.sendCommand(cmd); // your click opens that page, like its page button
				return false;
			}
		}
		return true;
	}

	/** The command a click here sends (another page that has a page number), or null. */
	public String commandAt(double mx, double my) {
		Entry e = entryAt(mx, my);
		return e == null || e == openEntry ? null : StoragePages.command(e.key);
	}

	private boolean allowScroll(double mx, double my, double amount) {
		if (!inGrid(mx, my) || maxScroll() <= 0) {
			return true;
		}
		scroll = (float) Math.max(0, Math.min(maxScroll(), scroll - amount * CELL * 2));
		placeSlots();
		return false;
	}

	private boolean allowKey(KeyEvent e) {
		if (search.isFocused() && !wantFocus) {
			setSearchFocus(false);
		}
		if (search.isFocused()) {
			if (e.isEscape() || e.key() == InputConstants.KEY_RETURN) {
				setSearchFocus(false);
			} else {
				search.keyPressed(e); // typing must not trigger inventory keys (E, Q, 1-9)
			}
			return false;
		}
		return true;
	}

	// ------------------------------------------------------------------ smoke test

	/** Pages drawn last frame. */
	public static int drawnForTest;

	/** Centre of another page's panel (to test a click there), or null. */
	public int[] otherPageCentreForTest() {
		for (Entry e : entries) {
			if (e != openEntry && StoragePages.command(e.key) != null) {
				return new int[] {e.x + PANEL_W / 2, gridY + e.y - (int) scroll + TITLE / 2};
			}
		}
		return null;
	}

	public boolean hasOpenPageForTest() {
		return openEntry != null;
	}

	public static void searchForTest(String q) {
		query = q;
		if (active != null) {
			active.search.setValue(q);
			active.builtVersion = Integer.MIN_VALUE;
		}
	}
}
