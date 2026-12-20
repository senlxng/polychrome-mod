package dev.senlxng.skyblockmod.itemlist;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.impl.ItemListModule;
import dev.senlxng.skyblockmod.module.impl.ItemPricesModule;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.price.PriceKeys;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Theme;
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
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Spec 4.3: the item list panel to the right of inventory and chest screens.
 *
 * <p>Two views: a grid of all items (search box on top, scroll with the wheel) and an info
 * view for one item (price, NPC price, recipe from the NEU repo). Only the visible slots are
 * drawn, their ItemStacks are built once and reused, and search results are cached until
 * the query or the item list changes, so opening a chest costs almost nothing.
 *
 * <p>Search, scroll position and the open item are shared by all screens, so the list
 * looks the same in the next chest. The left edge can be dragged to change the width (saved
 * as the module's "List width" setting). Hovering an item for a moment downloads its full
 * description, which then shows in the tooltip.
 */
public final class ItemListOverlay {
	private static final int SLOT = 18;
	private static final int PAD = 4;
	private static final int SEARCH_H = 16;
	private static final int HEADER_Y = PAD + SEARCH_H + 5;
	private static final int GRID_Y = HEADER_Y + 12;
	private static final int MIN_COLS = 3;
	/** How long the mouse rests on an item before its description is downloaded. */
	private static final long HOVER_DELAY_MS = 250;

	// ---- Shared state (all screens) ----
	private static String query = "";
	private static int scrollRow;
	private static String infoId;
	private static int recipeIndex;
	private static final Deque<String> HISTORY = new ArrayDeque<>();
	private static int[] results = new int[0];
	private static int resultCount;
	private static String resultsQuery;
	private static int resultsVersion = -1;
	private static ItemListOverlay current;
	private static final String BACK = "< Back";
	private static String headerText = "";
	private static int headerCount = -1;
	private static String pageText = "";
	private static int pageRow = -1;
	private static int pageMax = -1;
	private static int pageWidth;
	private static String hoverId;
	private static long hoverSince;
	private static int testHoverSlot = -1;
	/** List item under the mouse this frame (for the compare key), or null. */
	private static String hoveredListId;
	private int lastMx;
	private int lastMy;
	// Compare popup text, rebuilt when the picks change
	private static int compareVersion = -1;
	private static final List<Compare.Row> COMPARE_ROWS = new ArrayList<>();
	private static ItemStack compareSourceA;
	private static ItemStack compareSourceB;

	// ---- This screen ----
	private final AbstractContainerScreen<?> screen;
	private final ItemListModule module;
	private final Font font;
	private final EditBox search;
	private int x0;
	private int x1;
	private int gridX;
	private int cols;
	/** Grid cell size in pixels: 18 at Icon Scale 1. */
	private int slot = SLOT;
	/** Visibility modes: is the grid open right now (sticky for the right-edge mode). */
	private boolean open = true;
	private int rows;
	private int maxCols;
	private boolean fits;
	private boolean dragging;
	private int dragCols;
	/** True only after the player clicked the search box (or pressed Ctrl+F); it never starts focused. */
	private boolean wantFocus;

	// Info view hit boxes, set while drawing
	private int backX1;
	private int prevX0 = -1;
	private int nextX0 = -1;
	private int arrowsY;
	private final int[] slotX = new int[32];
	private final int[] slotY = new int[32];
	private final String[] slotId = new String[32];
	private int slotCount;

	private ItemListOverlay(AbstractContainerScreen<?> screen, ItemListModule module) {
		this.screen = screen;
		this.module = module;
		this.font = Screens.getFont(screen);
		this.search = new EditBox(font, 0, 0, 100, SEARCH_H, Component.literal("Search items"));
		search.setHint(Component.literal("Search items  (@legendary, @sword)"));
		search.setMaxLength(64);
		search.setValue(query);
		search.setResponder(this::onSearch);
	}

	/** Called after every container screen (re)init. Per-screen listeners are reset by Fabric on init. */
	public static void attach(Minecraft mc, Screen screen, ItemListModule module) {
		if (!(screen instanceof AbstractContainerScreen<?> container) || screen instanceof CreativeModeInventoryScreen) {
			return;
		}
		long start = System.nanoTime();
		ItemListOverlay o = new ItemListOverlay(container, module);
		current = o;
		o.layout();
		Screens.getWidgets(screen).add(o.search);
		o.setSearchFocus(false); // Minecraft may give the only text box the focus when the screen opens
		ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> o.render(g, mx, my));
		ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> o.allowClick(e));
		ScreenMouseEvents.allowMouseDrag(screen).register((s, e, dx, dy) -> o.allowDrag(e));
		ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> o.allowRelease(e));
		ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, sx, sy) -> o.allowScroll(mx, my, sy != 0 ? sy : sx));
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> o.allowKey(e));
		ScreenEvents.remove(screen).register(s -> {
			if (current == o) {
				current = null;
			}
		});
		lastAttachNanos = System.nanoTime() - start;
	}

	/** How long the last attach took (smoke test checks that opening a chest stays cheap). */
	public static long lastAttachNanos;

	/** What's typed in the item list's search box (shared by every screen; "" when empty). */
	public static String query() {
		return query;
	}

	/** The overlay on the open screen, or null (used by the smoke test). */
	public static ItemListOverlay current() {
		return current;
	}

	/** Forgets shared state (module turned off). */
	public static void reset() {
		query = "";
		scrollRow = 0;
		infoId = null;
		HISTORY.clear();
		results = new int[0];
		resultCount = 0;
		resultsQuery = null;
		current = null;
		hoverId = null;
		testHoverSlot = -1;
	}

	// ------------------------------------------------------------------ layout

	/** A screen where another feature needs the room (the Forge Helper); the list stays hidden there. */
	public static net.minecraft.client.gui.screens.Screen hiddenOn;

	private boolean shown() {
		return module.isEnabled() && module.listVisible() && fits && screen != hiddenOn && open;
	}

	/** Shown before the visibility mode is applied (the search box may still show). */
	private boolean allowed() {
		return module.isEnabled() && module.listVisible() && fits && screen != hiddenOn;
	}

	/** Visibility modes: 0 always, 1 only while searching, 2 right screen edge reveals it. */
	private void updateOpen(int mx) {
		switch (module.visibilityMode()) {
			case 1 -> open = search.isFocused() || !query.isEmpty();
			case 2 -> {
				if (mx >= screen.width - 6) {
					open = true;
				} else if (mx < x0 - 12 && !search.isFocused() && !dragging) {
					open = false;
				}
			}
			default -> open = true;
		}
	}

	private void layout() {
		int imageWidth = dev.senlxng.skyblockmod.ui.ContainerAccess.imageWidth(screen);
		int leftPos = dev.senlxng.skyblockmod.ui.ContainerAccess.leftPos(screen);
		int left = leftPos + imageWidth + 8; // never further left than this: don't cover the inventory
		slot = Math.max(SLOT, (int) Math.round(SLOT * module.iconScale()));
		x1 = screen.width - PAD;
		maxCols = Math.max(0, (x1 - left) / slot);
		int want = dragging ? dragCols : module.widthColumns();
		cols = Math.min(Math.max(want, ItemListModule.MIN_COLUMNS), maxCols);
		rows = Math.max(0, (screen.height - PAD - GRID_Y) / slot);
		fits = cols >= MIN_COLS && rows >= 2;
		x0 = x1 - cols * slot;
		int w = x1 - x0;
		gridX = x0;
		search.setX(x0);
		search.setY(PAD);
		search.setWidth(Math.max(20, w));
		search.visible = shown() || (allowed() && module.visibilityMode() == 1);
	}

	private void onSearch(String text) {
		query = text;
		scrollRow = 0;
		infoId = null;
		HISTORY.clear();
	}

	private void refreshResults(ItemDb db) {
		int version = ItemRepository.version();
		if (query.equals(resultsQuery) && version == resultsVersion && results.length == db.size()) {
			return;
		}
		if (results.length != db.size()) {
			results = new int[db.size()];
		}
		resultCount = ItemSearch.search(db, query, results);
		resultsQuery = query;
		resultsVersion = version;
	}

	private int maxScroll() {
		int totalRows = (resultCount + cols - 1) / Math.max(1, cols);
		return Math.max(0, totalRows - rows);
	}

	// ------------------------------------------------------------------ drawing

	/** Gives the search box focus, or takes it away. Only the player's own click or Ctrl+F turns it on. */
	private void setSearchFocus(boolean on) {
		wantFocus = on;
		search.setFocused(on);
		if (on) {
			screen.setFocused(search);
		} else if (screen.getFocused() == search) {
			screen.setFocused(null);
		}
	}

	private void render(GuiGraphicsExtractor g, int mx, int my) {
		if (search.isFocused() && !wantFocus) {
			setSearchFocus(false);
		}
		layout();
		updateOpen(mx);
		search.visible = shown() || (allowed() && module.visibilityMode() == 1);
		lastMx = mx;
		lastMy = my;
		hoveredListId = null;
		if (shown()) {
			long start = System.nanoTime();
			draw(g, mx, my);
			long took = System.nanoTime() - start;
			renderNanos = renderNanos == 0 ? took : renderNanos * 0.9 + took * 0.1;
		}
		if (module.isEnabled() && Compare.first() != null) {
			drawCompare(g);
		}
	}

	/** Smoothed time one frame of the panel takes (nanoseconds); shown by the smoke test. */
	public static double renderNanos;

	private void draw(GuiGraphicsExtractor g, int mx, int my) {
		ItemDb db = ItemRepository.db();
		refreshResults(db);
		if (module.hideMenuWhileSearching() && search.isFocused()) {
			// Typing a search: cover the menu behind so only the list is in view
			g.nextStratum();
			g.fill(0, 0, x0 - 4, screen.height, 0xF00C0C10);
			coveredFrames++;
			g.centeredText(font, "Searching...  Enter or Esc to go back", (x0 - 4) / 2, screen.height / 2 - 4,
					Theme.TEXT_DIM);
		}
		g.fill(x0 - 4, 0, screen.width, screen.height, 0x60000000);
		// No "is the button still down?" check here: Minecraft only tracks that while no
		// screen is open, so it always says "up" in menus. The release event ends the drag.
		if (dragging || onEdge(mx, my)) {
			g.fill(x0 - 5, 0, x0 - 3, screen.height, Theme.ACCENT);
			g.requestCursor(CursorTypes.RESIZE_EW);
		} else {
			g.verticalLine(x0 - 4, 0, screen.height, Theme.SEPARATOR);
		}
		if (infoId != null) {
			renderInfo(g, db, mx, my);
		} else {
			renderGrid(g, db, mx, my);
		}
	}

	private void renderGrid(GuiGraphicsExtractor g, ItemDb db, int mx, int my) {
		if (db.size() == 0) {
			g.text(font, ItemRepository.loading() ? "Loading items..." : "No item data yet", x0, HEADER_Y, Theme.TEXT_DIM, false);
			return;
		}
		int max = maxScroll();
		scrollRow = Math.max(0, Math.min(scrollRow, max));
		// Header text is rebuilt only when the numbers change, not every frame
		if (resultCount != headerCount) {
			headerCount = resultCount;
			headerText = resultCount == 0 ? "No items match" : TextUtil.formatNumber(resultCount) + " items";
		}
		g.text(font, headerText, x0, HEADER_Y, Theme.TEXT_DIM, false);
		if (max > 0) {
			if (scrollRow != pageRow || max != pageMax) {
				pageRow = scrollRow;
				pageMax = max;
				pageText = (scrollRow + 1) + "/" + (max + 1);
				pageWidth = font.width(pageText);
			}
			g.text(font, pageText, x1 - pageWidth, HEADER_Y, Theme.TEXT_DISABLED, false);
		}

		String hovered = null;
		int tipX = mx;
		int tipY = my;
		boolean rarityBg = module.rarityBackgrounds();
		// Only the rows on screen are visited (virtualised grid)
		for (int r = 0; r < rows; r++) {
			for (int c = 0; c < cols; c++) {
				int i = (scrollRow + r) * cols + c;
				if (i >= resultCount) {
					break;
				}
				int index = results[i];
				int x = gridX + c * slot;
				int y = GRID_Y + r * slot;
				if (rarityBg) {
					SkyItem it = db.get(index);
					if (!it.tier.isEmpty()) {
						g.fill(x + 1, y + 1, x + slot - 1, y + slot - 1, (Rarity.color(it.tier) & 0xFFFFFF) | 0x30000000);
					}
				}
				ItemStack stack = ItemStacks.get(db, index);
				boolean hov = testHoverSlot >= 0 ? r * cols + c == testHoverSlot
						: !dragging && mx >= x && mx < x + slot && my >= y && my < y + slot;
				if (hov) {
					g.fill(x + 1, y + 1, x + slot - 1, y + slot - 1, 0x60FFFFFF);
					hovered = db.get(index).id;
					if (testHoverSlot >= 0) {
						tipX = x + slot / 2;
						tipY = y + slot / 2;
					}
				}
				if (slot == SLOT) {
					g.item(stack, x + 1, y + 1);
				} else {
					float sc = (slot - 2) / 16f;
					g.pose().pushMatrix();
					g.pose().translate(x + 1, y + 1);
					g.pose().scale(sc, sc);
					g.item(stack, 0, 0);
					g.pose().popMatrix();
				}
			}
		}
		// Scroll bar
		if (max > 0) {
			int trackH = rows * slot;
			int barH = Math.max(8, trackH * rows / (rows + max));
			int barY = GRID_Y + (trackH - barH) * scrollRow / max;
			g.fill(x1 + 1, GRID_Y, x1 + 2, GRID_Y + trackH, 0x30FFFFFF);
			g.fill(x1 + 1, barY, x1 + 2, barY + barH, Theme.ACCENT);
		}
		hoveredListId = hovered;
		if (hovered != null) {
			drawTooltip(g, tooltipStack(db, hovered), tipX, tipY);
		} else {
			hoverId = null;
		}
	}

	/**
	 * Draws an item tooltip right now, on top of everything. The list draws in Fabric's
	 * "after render" event, which runs after the screen has already drawn its queued
	 * tooltip, so {@code setTooltipForNextFrame} from here would never show. The lines come
	 * from the item the normal way, so other mods' tooltip lines (Item Prices) are included.
	 */
	private void drawTooltip(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
		dev.senlxng.skyblockmod.ui.TooltipNow.item(g, font, stack, x, y);
	}

	/**
	 * The stack for a hovered item's tooltip. After the mouse has rested on a list item for
	 * {@link #HOVER_DELAY_MS}, its NEU file is requested; once it's there the tooltip shows
	 * the full description. Sweeping the mouse over the grid downloads nothing.
	 */
	private ItemStack tooltipStack(ItemDb db, String id) {
		if (!module.fullTooltips()) {
			return ItemStacks.forId(db, id, 1);
		}
		long now = System.currentTimeMillis();
		if (!id.equals(hoverId)) {
			hoverId = id;
			hoverSince = now;
		} else if ((testHoverSlot >= 0 || now - hoverSince >= HOVER_DELAY_MS) && db.indexOf(id) >= 0
				&& ItemRepository.peekNeu(id) == null) {
			ItemRepository.neu(id); // starts the download once
		}
		ItemStack full = ItemStacks.full(db, id);
		return ItemStacks.asStack(full, id);
	}

	/**
	 * Everything the info view shows as text, built once and rebuilt only when the item,
	 * recipe page, downloaded data, prices or panel width change. Drawing just reads it.
	 */
	private static final class InfoView {
		String id;
		int recipeIndex = -1;
		Object neu;
		int priceVersion = -1;
		int width = -1;
		String name = "";
		String rarity = "";
		String npc = "";
		int nameColor;
		final List<FormattedCharSequence> priceLines = new ArrayList<>();
		String status;         // "Loading recipe..." etc., or null when a recipe is shown
		Recipe recipe;
		String label = "";
		String pager;          // "<  1/2  >" or null
		int pagerX;
		Recipe.Ingredient output;
		String craftText = "";
		String wiki = "";
		/** "Cost 1.2M · Sells 1.5M (+300k)" under the recipe, wrapped; empty if not known. */
		final List<FormattedCharSequence> costLines = new ArrayList<>();
	}

	private static final InfoView INFO = new InfoView();

	private void refreshInfo(ItemDb db, ItemRepository.NeuResult neu) {
		int priceVersion = PriceService.version();
		int width = x1 - x0;
		List<Recipe> recipes = neu.status() == ItemRepository.Status.READY ? neu.item().recipes() : List.of();
		if (!recipes.isEmpty()) {
			recipeIndex = Math.floorMod(recipeIndex, recipes.size());
		}
		InfoView v = INFO;
		if (infoId.equals(v.id) && v.recipeIndex == recipeIndex && v.neu == neu
				&& v.priceVersion == priceVersion && v.width == width) {
			return;
		}
		v.id = infoId;
		v.recipeIndex = recipeIndex;
		v.neu = neu;
		v.priceVersion = priceVersion;
		v.width = width;

		SkyItem it = db.byId(infoId);
		int textW = x1 - (x0 + 38);
		v.name = cut(it != null ? it.name : infoId, textW);
		v.nameColor = it != null ? Rarity.color(it.tier) : Theme.TEXT;
		v.rarity = it != null ? cut(it.rarityLine(), textW) : "";
		v.npc = it != null && !Double.isNaN(it.npcSell) ? "NPC sell: " + PriceFormat.coins(it.npcSell, true) : "";

		v.priceLines.clear();
		if (ModuleManager.byId("item_prices") instanceof ItemPricesModule prices && prices.isEnabled()) {
			PriceKeys keys = PriceKeys.build(infoId, null, null, -1, null, 0, null, 0);
			for (Component line : prices.linesFor(keys, 1, false)) {
				v.priceLines.addAll(font.split(line, width)); // wrap long lines
			}
		}

		v.recipe = null;
		v.pager = null;
		v.costLines.clear();
		v.craftText = "";
		v.wiki = "";
		switch (neu.status()) {
			case LOADING -> v.status = "Loading recipe...";
			case MISSING -> v.status = "No recipe known";
			case FAILED -> v.status = "Couldn't load the recipe";
			case READY -> {
				NeuItem item = neu.item();
				if (recipes.isEmpty()) {
					v.status = "No recipe known";
				} else {
					v.status = null;
					Recipe r = recipes.get(recipeIndex);
					v.recipe = r;
					v.output = new Recipe.Ingredient(infoId, r.outputCount());
					v.label = r.label() + (r.durationSeconds() > 0 ? " (" + TextUtil.formatDuration(r.durationSeconds()) + ")" : "");
					String cost = costText(r, infoId);
					if (cost != null) {
						v.costLines.addAll(font.split(Component.literal(cost), width));
					}
					if (recipes.size() > 1) {
						v.pager = "<  " + (recipeIndex + 1) + "/" + recipes.size() + "  >";
						v.pagerX = x1 - font.width(v.pager);
					}
				}
				v.craftText = item.craftText().isEmpty() ? "" : cut(item.craftText(), width);
				v.wiki = item.wikiUrls().isEmpty() ? ""
						: cut("Wiki: " + item.wikiUrls().get(0).replaceFirst("^https?://", ""), width);
			}
		}
	}

	private void renderInfo(GuiGraphicsExtractor g, ItemDb db, int mx, int my) {
		slotCount = 0;
		prevX0 = -1;
		nextX0 = -1;
		backX1 = x0 + font.width(BACK) + 4;
		boolean backHover = mx >= x0 && mx < backX1 && my >= HEADER_Y - 2 && my < HEADER_Y + 10;
		g.text(font, BACK, x0, HEADER_Y, backHover ? Theme.TEXT : Theme.TEXT_DIM, true);

		ItemRepository.NeuResult neu = ItemRepository.neu(infoId);
		refreshInfo(db, neu);
		InfoView v = INFO;

		int y = GRID_Y;
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(x0, y);
		pose.scale(2f, 2f);
		g.item(ItemStacks.forId(db, infoId, 1), 0, 0);
		pose.popMatrix();
		int tx = x0 + 38;
		g.text(font, v.name, tx, y + 2, v.nameColor, true);
		if (!v.rarity.isEmpty()) {
			g.text(font, v.rarity, tx, y + 13, v.nameColor & 0xFFFFFF | 0xA0000000, false);
		}
		if (!v.npc.isEmpty()) {
			g.text(font, v.npc, tx, y + 23, Theme.TEXT_DIM, false);
		}
		y += 38;
		if (!v.priceLines.isEmpty()) {
			for (int i = 0; i < v.priceLines.size(); i++) {
				g.text(font, v.priceLines.get(i), x0, y, Theme.TEXT, false);
				y += 10;
			}
			y += 4;
		}

		if (v.status != null) {
			g.text(font, v.status, x0, y, Theme.TEXT_DIM, false);
			y += 12;
		} else {
			y = renderRecipe(g, db, v, y, mx, my);
			for (FormattedCharSequence line : v.costLines) {
				g.text(font, line, x0, y, Theme.TEXT, false);
				y += 10;
			}
			if (!v.costLines.isEmpty()) {
				y += 2;
			}
		}
		if (!v.craftText.isEmpty()) {
			g.text(font, v.craftText, x0, y, Theme.TEXT_DIM, false);
			y += 10;
		}
		if (!v.wiki.isEmpty()) {
			g.text(font, v.wiki, x0, y, Theme.TEXT_DISABLED, false);
		}

		// Hovered recipe slot tooltip
		boolean any = false;
		for (int i = 0; i < slotCount && !dragging; i++) {
			if (mx >= slotX[i] && mx < slotX[i] + SLOT && my >= slotY[i] && my < slotY[i] + SLOT) {
				drawTooltip(g, tooltipStack(db, slotId[i]), mx, my);
				any = true;
				break;
			}
		}
		if (!any) {
			hoverId = null;
		}
	}

	private int renderRecipe(GuiGraphicsExtractor g, ItemDb db, InfoView v, int y, int mx, int my) {
		Recipe r = v.recipe;
		g.text(font, v.label, x0, y, Theme.TEXT, true);
		if (v.pager != null) {
			prevX0 = v.pagerX;
			nextX0 = x1 - font.width(">");
			arrowsY = y;
			g.text(font, v.pager, v.pagerX, y, Theme.TEXT_DIM, false);
		}
		y += 12;
		if (r.isCrafting()) {
			for (int i = 0; i < 9; i++) {
				drawSlot(g, db, x0 + (i % 3) * SLOT, y + (i / 3) * SLOT, r.grid()[i], mx, my);
			}
			int ax = x0 + 3 * SLOT + 6;
			g.text(font, "→", ax, y + SLOT + 5, Theme.TEXT_DIM, false);
			drawSlot(g, db, ax + 12, y + SLOT, v.output, mx, my);
			return y + 3 * SLOT + 6;
		}
		int perRow = Math.max(1, (x1 - x0) / SLOT);
		List<Recipe.Ingredient> in = r.inputs();
		for (int i = 0; i < in.size() && slotCount < slotId.length - 1; i++) {
			drawSlot(g, db, x0 + (i % perRow) * SLOT, y + (i / perRow) * SLOT, in.get(i), mx, my);
		}
		y += ((in.size() + perRow - 1) / perRow) * SLOT + 4;
		g.text(font, "→", x0, y + 5, Theme.TEXT_DIM, false);
		drawSlot(g, db, x0 + 12, y, v.output, mx, my);
		return y + SLOT + 6;
	}

	/** Buying price for one: bazaar instant-buy, else lowest BIN, NaN if unknown. */
	private static double buyPrice(String id) {
		PriceKeys k = PriceKeys.build(id.replace('-', ':'), null, null, -1, null, 0, null, 0);
		double v = k.bazaar() == null ? Double.NaN : PriceService.bazaarBuy(k.bazaar());
		return Double.isNaN(v) && k.lowestBin() != null ? PriceService.lowestBin(k.lowestBin()) : v;
	}

	/** Selling price for one: bazaar instant-sell, else lowest BIN, NaN if unknown. */
	private static double sellPrice(String id) {
		PriceKeys k = PriceKeys.build(id, null, null, -1, null, 0, null, 0);
		double v = k.bazaar() == null ? Double.NaN : PriceService.bazaarSell(k.bazaar());
		return Double.isNaN(v) && k.lowestBin() != null ? PriceService.lowestBin(k.lowestBin()) : v;
	}

	/**
	 * "Cost 1.2M · Sells 1.5M (+300k)" for a recipe, using today's prices; null when the recipe
	 * kind has no cost (mob drops) or nothing is priced.
	 */
	public static String costText(Recipe r, String outputId) {
		if (!CraftCost.applies(r)) {
			return null;
		}
		CraftCost.Result c = CraftCost.of(r, ItemListOverlay::buyPrice);
		if (c.cost() <= 0) {
			return null;
		}
		StringBuilder b = new StringBuilder("§7Cost §6").append(PriceFormat.coins(c.cost(), true));
		if (c.unpriced() > 0) {
			b.append(" §8(+").append(c.unpriced()).append(" unpriced)");
		}
		double sell = sellPrice(outputId);
		if (!Double.isNaN(sell)) {
			double value = sell * Math.max(1, r.outputCount());
			double profit = value - c.cost();
			b.append(" §7· Sells §6").append(PriceFormat.coins(value, true))
					.append(profit >= 0 ? " §a(+" : " §c(-").append(PriceFormat.coins(Math.abs(profit), true)).append(")");
		}
		return b.toString();
	}

	/** "1".."999" built once each, so drawing item counts doesn't make new strings. */
	private static final String[] COUNT_TEXT = new String[1000];

	private static String countText(int n) {
		if (n < 0 || n >= COUNT_TEXT.length) {
			return Integer.toString(n);
		}
		String s = COUNT_TEXT[n];
		if (s == null) {
			s = Integer.toString(n);
			COUNT_TEXT[n] = s;
		}
		return s;
	}

	private void drawSlot(GuiGraphicsExtractor g, ItemDb db, int x, int y, Recipe.Ingredient ing, int mx, int my) {
		g.fill(x, y, x + SLOT, y + SLOT, 0x40000000);
		g.outline(x, y, SLOT, SLOT, 0x30FFFFFF);
		if (ing == null) {
			return;
		}
		if (mx >= x && mx < x + SLOT && my >= y && my < y + SLOT) {
			g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x60FFFFFF);
		}
		ItemStack stack = ItemStacks.forId(db, ing.id(), 1);
		g.item(stack, x + 1, y + 1);
		if (ing.count() > 1) {
			g.itemDecorations(font, stack, x + 1, y + 1, countText(ing.count()));
		}
		if (slotCount < slotId.length) {
			slotX[slotCount] = x;
			slotY[slotCount] = y;
			slotId[slotCount] = ing.id();
			slotCount++;
		}
	}

	private String cut(String s, int w) {
		if (w <= 0 || font.width(s) <= w) {
			return s;
		}
		return font.plainSubstrByWidth(s, Math.max(0, w - font.width("..."))) + "...";
	}

	// ------------------------------------------------------------------ input

	private boolean insideSearch(double mx, double my) {
		return mx >= search.getX() && mx < search.getX() + search.getWidth() && my >= search.getY() && my < search.getY() + SEARCH_H;
	}

	private boolean insidePanel(double mx, double my) {
		return mx >= x0 - 4 && mx < screen.width;
	}

	/** The grab zone around the panel's left edge (a few pixels either side of the line). */
	private boolean onEdge(double mx, double my) {
		return shown() && mx >= x0 - 7 && mx < x0 - 1 && my >= 0 && my < screen.height;
	}

	private boolean allowDrag(MouseButtonEvent e) {
		if (!dragging) {
			return true;
		}
		// The line sits 4 px left of the grid, so the grid starts where the mouse is + 4
		int c = (int) Math.round((x1 - (e.x() + 4)) / slot);
		dragCols = Math.max(ItemListModule.MIN_COLUMNS, Math.min(c, Math.max(ItemListModule.MIN_COLUMNS, maxCols)));
		return false;
	}

	private boolean allowRelease(MouseButtonEvent e) {
		if (!dragging) {
			return true;
		}
		finishDrag();
		return false;
	}

	/** Saves the new width. Dragged all the way to the inventory = "fill all free space". */
	private void finishDrag() {
		dragging = false;
		module.setWidthColumns(dragCols >= maxCols ? ItemListModule.MAX_COLUMNS : dragCols);
	}

	/** Returns false when the click was ours (so the container doesn't also handle it). */
	private boolean allowClick(MouseButtonEvent e) {
		if (!shown()) {
			if (search.visible && insideSearch(e.x(), e.y())) {
				open = true;
				setSearchFocus(true);
				search.mouseClicked(e, false);
				return false;
			}
			return true;
		}
		double mx = e.x();
		double my = e.y();
		if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && onEdge(mx, my)) {
			dragging = true;
			dragCols = cols;
			return false;
		}
		if (insideSearch(mx, my)) {
			setSearchFocus(true);
			search.mouseClicked(e, false);
			if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
				search.setValue(""); // right-click clears, like in many item list mods
			}
			return false;
		}
		if (search.isFocused()) {
			setSearchFocus(false);
		}
		if (!insidePanel(mx, my)) {
			return true;
		}
		if (infoId == null) {
			int c = (int) ((mx - gridX) / slot);
			int r = (int) ((my - GRID_Y) / slot);
			if (mx >= gridX && my >= GRID_Y && c < cols && r < rows) {
				int i = (scrollRow + r) * cols + c;
				if (i < resultCount && e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
					openInfo(ItemRepository.db().get(results[i]).id);
				}
			}
			return false;
		}
		// Info view
		if (my >= HEADER_Y - 2 && my < HEADER_Y + 10 && mx < backX1) {
			back();
			return false;
		}
		if (prevX0 >= 0 && my >= arrowsY - 2 && my < arrowsY + 10) {
			if (mx >= nextX0) {
				recipeIndex++;
			} else if (mx >= prevX0 && mx < prevX0 + 8) {
				recipeIndex--;
			}
			return false;
		}
		for (int i = 0; i < slotCount; i++) {
			if (mx >= slotX[i] && mx < slotX[i] + SLOT && my >= slotY[i] && my < slotY[i] + SLOT) {
				if (!slotId[i].equals(infoId)) {
					openInfo(slotId[i]);
				}
				break;
			}
		}
		return false;
	}

	private boolean allowScroll(double mx, double my, double sy) {
		if (!shown() || !insidePanel(mx, my) || infoId != null) {
			return true;
		}
		if ((InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
				|| InputConstants.isKeyDown(InputConstants.KEY_RSHIFT))
				&& dev.senlxng.skyblockmod.ui.TooltipWindow.active(System.currentTimeMillis())) {
			return true; // Shift + wheel scrolls a long tooltip (Tooltip Scroll)
		}
		scrollRow = Math.max(0, Math.min(maxScroll(), scrollRow - (int) Math.signum(sy) * 2));
		return false;
	}

	private boolean allowKey(KeyEvent e) {
		if (!module.isEnabled()) {
			return true;
		}
		if (search.isFocused() && !wantFocus) {
			setSearchFocus(false); // it got focus by itself, not from the player
		}
		if (search.isFocused() && search.visible) {
			if (e.isEscape() || e.key() == InputConstants.KEY_RETURN) {
				setSearchFocus(false);
			} else {
				search.keyPressed(e); // typing must not trigger inventory keys (E, Q, 1-9)
			}
			return false;
		}
		if (Compare.first() != null && (e.isEscape() && Compare.ready() || e.key() == module.compareKey() && Compare.ready())) {
			Compare.clear();
			return false;
		}
		if (e.key() == module.compareKey() && pickForCompare()) {
			return false;
		}
		if (e.key() == module.compareKey() && Compare.first() != null) {
			Compare.clear(); // pressed on nothing: forget the first pick
			return false;
		}
		if (e.key() == module.toggleKey()) {
			module.toggleListVisible();
			return false;
		}
		if (!shown()) {
			return true;
		}
		if (e.key() == InputConstants.KEY_F && e.hasControlDown()) {
			setSearchFocus(true);
			return false;
		}
		if (infoId != null && e.key() == InputConstants.KEY_BACKSPACE) {
			back();
			return false;
		}
		return true;
	}

	// ------------------------------------------------------------------ compare

	/** Adds the item under the mouse (list item or menu slot) to the comparison. */
	private boolean pickForCompare() {
		ItemDb db = ItemRepository.db();
		if (hoveredListId != null && db.indexOf(hoveredListId) >= 0) {
			if (ItemRepository.peekNeu(hoveredListId) == null) {
				ItemRepository.neu(hoveredListId); // its stats come with the description
			}
			ItemStack st = ItemStacks.full(db, hoveredListId);
			Compare.add(compareItem(st, hoveredListId));
			return true;
		}
		net.minecraft.world.inventory.Slot slot = dev.senlxng.skyblockmod.ui.ContainerAccess.hoveredSlot(screen);
		if (slot != null && !slot.getItem().isEmpty()) {
			Compare.add(compareItem(slot.getItem(), null));
			return true;
		}
		return false;
	}

	/** A comparison entry from a stack (copied: the menu may change). */
	public static Compare.Item compareItem(ItemStack st, String listId) {
		Component name = st.getHoverName();
		int color = name.visit((style, text) -> style.getColor() != null && !text.isBlank()
				? java.util.Optional.of(style.getColor().getValue()) : java.util.Optional.empty(),
				net.minecraft.network.chat.Style.EMPTY).orElse(0xFFFFFF);
		List<String> lore = new ArrayList<>();
		var l = st.get(DataComponents.LORE);
		if (l != null) {
			for (Component c : l.lines()) {
				lore.add(TextUtil.clean(c.getString()));
			}
		}
		double value = dev.senlxng.skyblockmod.price.StackValue.each(st);
		return new Compare.Item(TextUtil.clean(name.getString()), 0xFF000000 | color, lore, value, listId);
	}

	/** One picked: a hint at the bottom. Two: the side-by-side box in the middle. */
	private void drawCompare(GuiGraphicsExtractor g) {
		Compare.Item a = Compare.first();
		Compare.Item b = Compare.second();
		g.nextStratum();
		if (b == null) {
			String hint = "Comparing " + a.name() + " - press " + keyName(module.compareKey()) + " on another item";
			int w = font.width(hint);
			g.fill(4, screen.height - 18, 12 + w, screen.height - 4, 0xE0101014);
			g.text(font, hint, 8, screen.height - 15, Theme.TEXT, false);
			return;
		}
		ItemDb db = ItemRepository.db();
		a = refreshPick(db, a, true);
		b = refreshPick(db, b, false);
		if (Compare.version() != compareVersion) {
			compareVersion = Compare.version();
			COMPARE_ROWS.clear();
			COMPARE_ROWS.addAll(Compare.rows(a, b));
		}
		int rowsN = COMPARE_ROWS.size() + 1;
		int labelW = 60;
		int colW = Math.min(110, Math.max(70, (screen.width - 40 - labelW) / 3));
		int w = labelW + colW * 3 + 16;
		int h = 40 + rowsN * 11 + (COMPARE_ROWS.isEmpty() ? 11 : 0);
		int bx = (screen.width - w) / 2;
		int by = Math.max(4, (screen.height - h) / 2);
		g.fill(bx, by, bx + w, by + h, 0xF0101014);
		g.outline(bx, by, w, h, Theme.ACCENT);
		int x = bx + 8;
		int y = by + 6;
		g.text(font, "Compare", x, y, Theme.ACCENT, false);
		String close = "Esc / " + keyName(module.compareKey()) + " to close";
		g.text(font, close, bx + w - 8 - font.width(close), y, Theme.TEXT_DISABLED, false);
		y += 13;
		g.text(font, cut(a.name(), colW - 4), x + labelW, y, a.color(), false);
		g.text(font, cut(b.name(), colW - 4), x + labelW + colW, y, b.color(), false);
		g.text(font, "Difference", x + labelW + colW * 2, y, Theme.TEXT_DIM, false);
		y += 12;
		for (Compare.Row r : COMPARE_ROWS) {
			g.text(font, r.label(), x, y, Theme.TEXT_DIM, false);
			g.text(font, r.a().isEmpty() ? "-" : r.a(), x + labelW, y, r.better() == 1 ? 0xFF7CFF7C : Theme.TEXT, false);
			g.text(font, r.b().isEmpty() ? "-" : r.b(), x + labelW + colW, y, r.better() == 2 ? 0xFF7CFF7C : Theme.TEXT, false);
			String d = Compare.diff(r.a(), r.b());
			g.text(font, d, x + labelW + colW * 2, y, d.startsWith("+") ? 0xFF7CFF7C : 0xFFFF6B6B, false);
			y += 11;
		}
		if (COMPARE_ROWS.isEmpty()) {
			g.text(font, "No stats on these items", x, y, Theme.TEXT_DISABLED, false);
			y += 11;
		}
		g.text(font, "Value", x, y, Theme.TEXT_DIM, false);
		g.text(font, coins(a.value()), x + labelW, y, Theme.TEXT, false);
		g.text(font, coins(b.value()), x + labelW + colW, y, Theme.TEXT, false);
		if (!Double.isNaN(a.value()) && !Double.isNaN(b.value())) {
			double d = b.value() - a.value();
			g.text(font, (d >= 0 ? "+" : "-") + PriceFormat.coins(Math.abs(d), true), x + labelW + colW * 2, y,
					d >= 0 ? 0xFF7CFF7C : 0xFFFF6B6B, false);
		}
	}

	/** A list pick whose description has arrived since it was picked gets its stats now. */
	private static Compare.Item refreshPick(ItemDb db, Compare.Item it, boolean first) {
		if (it.listId() == null || db.indexOf(it.listId()) < 0) {
			return it;
		}
		ItemStack st = ItemStacks.full(db, it.listId());
		if (st == (first ? compareSourceA : compareSourceB)) {
			return it;
		}
		if (first) {
			compareSourceA = st;
		} else {
			compareSourceB = st;
		}
		Compare.Item now = compareItem(st, it.listId());
		Compare.refresh(it, now);
		return now;
	}

	private static String coins(double v) {
		return Double.isNaN(v) ? "-" : PriceFormat.coins(v, true);
	}

	private static String keyName(int key) {
		return key < 0 ? "?" : InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString();
	}

	// ------------------------------------------------------------------ navigation

	/** Shows one item's info and recipe (also used by the smoke test). */
	public static void openInfo(String id) {
		if (infoId != null) {
			HISTORY.push(infoId);
		}
		infoId = id;
		recipeIndex = 0;
	}

	private static void back() {
		infoId = HISTORY.isEmpty() ? null : HISTORY.pop();
		recipeIndex = 0;
	}

	/** Frames in which the menu was covered for searching (smoke test). */
	public static int coveredFrames;

	/** Clicks into the search box, like a player would (smoke test). */
	public void focusSearchForTest(boolean on) {
		setSearchFocus(on);
	}

	/** Does the search box have focus? (smoke test) */
	public boolean searchFocusedForTest() {
		return search.isFocused();
	}

	/** Sets the search text (smoke test). */
	public void setQuery(String text) {
		search.setValue(text);
	}

	public static int resultCount() {
		return resultCount;
	}

	/** Id of search result {@code i}, or null (smoke test). */
	public static String resultId(int i) {
		return i >= 0 && i < resultCount ? ItemRepository.db().get(results[i]).id : null;
	}

	/** Columns shown right now (smoke test). */
	public int columns() {
		return cols;
	}

	/** Columns there is room for next to this container (smoke test). */
	public int maxColumns() {
		return maxCols;
	}

	/**
	 * Smoke test: drags the left edge with the same handlers real mouse input goes through,
	 * so that afterwards {@code targetCols} columns are shown. Returns true if every step
	 * was taken by the list.
	 */
	/** Smoke test, step by step with frames in between (like a real drag): press on the edge. */
	public boolean dragPressForTest() {
		layout();
		return !allowClick(new MouseButtonEvent(x0 - 4, 50, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)));
	}

	/** Smoke test: move while held, to where {@code targetCols} columns would show. */
	public boolean dragMoveForTest(int targetCols) {
		return !allowDrag(new MouseButtonEvent(x1 - targetCols * SLOT - 4, 50, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)));
	}

	/** Smoke test: let go. */
	public boolean dragReleaseForTest() {
		boolean handled = !allowRelease(new MouseButtonEvent(x0 - 4, 50, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)));
		layout();
		return handled;
	}

	/** True while the edge is being dragged (smoke test). */
	public boolean dragging() {
		return dragging;
	}

	public boolean dragEdgeForTest(int targetCols) {
		layout();
		MouseButtonInfo left = new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0);
		boolean press = !allowClick(new MouseButtonEvent(x0 - 4, 50, left));
		boolean move = !allowDrag(new MouseButtonEvent(x1 - targetCols * SLOT - 4, 50, left));
		boolean release = !allowRelease(new MouseButtonEvent(x1 - targetCols * SLOT - 4, 50, left));
		layout();
		return press && move && release;
	}

	/** Smoke test: pretend the mouse rests on grid slot {@code slot} (-1 = real mouse again). */
	public static void hoverForTest(int slot) {
		testHoverSlot = slot;
	}
}
