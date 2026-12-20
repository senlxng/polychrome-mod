package dev.senlxng.skyblockmod.forge;

import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.ItemStacks;
import dev.senlxng.skyblockmod.itemlist.Recipe;
import dev.senlxng.skyblockmod.itemlist.SkyItem;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Calc;
import dev.senlxng.skyblockmod.ui.Round;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Forge Helper's panels, either side of the Forge menu (or of the middle of
 * {@code /polychrome forge}), as tall as the menu, with slightly rounded corners:
 *
 * <ul>
 *   <li>A bar on top when there's room (else the top of the left panel): icon tabs for the
 *   categories and Bookmarks, a "Can make" switch and the sort button (it opens a small menu).</li>
 *   <li>Left: what to forge, best first; right-click a row to bookmark it.</li>
 *   <li>Right: the item's profit, raw cost, price and time, then how it's made: a 3×3 grid for a
 *   crafting recipe or a furnace for a Forge recipe (click a part to see how <i>it</i> is made,
 *   ◀ goes back), or the whole tree; at the bottom a calculator for how many.</li>
 * </ul>
 *
 * Both side panels can be made wider or narrower by dragging their outer edge. Hovering an item
 * shows its tooltip on top of everything.
 */
public final class ForgeHelperView {
	private static final int BG = 0xE8121216;
	private static final int ROW_H = 12;
	private static final int SLOT = 18;
	private static final int GREEN = 0xFF55FF7A;
	private static final int RED = 0xFFFF6060;
	private static final int GOLD = 0xFFFFC850;
	private static final int MIN_W = 90;
	private static final int MAX_W = 260;

	public interface Source {
		List<ForgeFlips.Row> rows();

		double purse();

		int quickForge();

		/** Your HOTM tier, -1 if unknown. */
		int hotmTier();

		Set<String> bookmarks();

		void toggleBookmark(String id);

		boolean onlyCanMake();

		void setOnlyCanMake(boolean v);

		/** The recipe used to make an item (Forge first), null for a raw material. */
		Recipe recipe(String id);

		/** The crafting tree under an item. */
		List<RecipeTree.Line> tree(String id);

		/** {raw cost, buy price} of any item (NaN = unknown). */
		double[] costs(String id);

		int leftWidth();

		int rightWidth();

		void saveWidths(int left, int right);
	}

	private final Source source;
	public final EditBox amount;
	private ForgeFlips.Category cat = ForgeFlips.Category.ALL;
	private ForgeFlips.Sort sort = ForgeFlips.Sort.PROFIT;
	private boolean sortOpen;
	private int scroll;
	private int treeScroll;
	private boolean treeMode;
	private String selected;
	/** The items you clicked into from the selected one (its parts, their parts...). */
	private final List<String> path = new ArrayList<>();
	private List<ForgeFlips.Row> view = List.of();
	private List<ForgeFlips.Row> viewOf;
	private ForgeFlips.Category viewCat;
	private ForgeFlips.Sort viewSort;
	private boolean viewOnly;
	private int viewBookmarks = -1;

	// Layout
	private Font font;
	private int sw, sh, cx, cy, cw, ch;
	private boolean topBar;
	private int topX0, topY0, topX1, topY1;
	private int lX0, lY0, lX1, lY1;
	private int rX0, rY0, rX1, rY1;
	private int listY0;
	private int tabX, tabY;
	private int tabW = 15;
	private int canX0, canX1, canY;
	private int sortX0, sortX1, sortY;
	private int areaY0, areaY1;
	private int calcY;
	private boolean visible = true;
	private int dragging; // 0 none, 1 left edge, 2 right edge
	private int leftW;
	private int rightW;

	// Hit boxes of the recipe slots / tree lines drawn last frame (for clicks and tooltips)
	private final List<int[]> hitBox = new ArrayList<>();
	private final List<String> hitId = new ArrayList<>();
	private ItemStack[] tabIcons;
	/** The tooltip to draw on top at the end of this frame (an item id, or a text). */
	private String tipItem;
	private Component tipText;

	public ForgeHelperView(Font font, Source source) {
		this.source = source;
		this.font = font;
		this.amount = new EditBox(font, 0, 0, 60, 12, Component.literal("Amount"));
		amount.setMaxLength(32);
		amount.setValue("1");
		amount.setHint(Component.literal("5 or 2*3"));
		leftW = source.leftWidth();
		rightW = source.rightWidth();
	}

	public boolean visible() {
		return visible;
	}

	/**
	 * Places the panels either side of a centre box (the Forge menu; width 0 for the whole
	 * screen). Remembered, so dragging an edge can lay out again.
	 */
	public void layout(Font font, int sw, int sh, int cx, int cy, int cw, int ch) {
		this.font = font;
		this.sw = sw;
		this.sh = sh;
		this.cx = cx;
		this.cy = cy;
		this.cw = cw;
		this.ch = ch;
		relayout();
	}

	private void relayout() {
		int gap = 3;
		lY0 = cy;
		lY1 = Math.min(sh - 2, cy + ch);
		rY0 = lY0;
		rY1 = lY1;
		int roomL = cx - gap - 2;
		int roomR = sw - (cx + cw + gap) - 2;
		leftW = Math.max(MIN_W, Math.min(Math.min(MAX_W, roomL), leftW));
		rightW = Math.max(MIN_W, Math.min(Math.min(MAX_W, roomR), rightW));
		lX1 = cx - gap;
		lX0 = lX1 - Math.min(leftW, roomL);
		rX0 = cx + cw + gap;
		rX1 = rX0 + Math.min(rightW, roomR);
		visible = lX1 - lX0 >= 70;
		topBar = cy >= 22;
		topX0 = lX0;
		topX1 = rX1;
		topY0 = cy - 19;
		topY1 = cy - 3;
		int nTabs = ForgeFlips.Category.values().length;
		tabW = topBar ? 15 : Math.max(11, Math.min(15, (lX1 - lX0 - 6) / nTabs));
		String sortText = sortLabel();
		String canText = canLabel();
		if (topBar) {
			tabX = topX0 + 4;
			tabY = topY0 + 1;
			sortX1 = topX1 - 4;
			sortX0 = sortX1 - font.width(sortText) - 8;
			canX1 = sortX0 - 4;
			canX0 = canX1 - font.width(canText) - 8;
			canY = tabY;
			sortY = tabY;
			listY0 = lY0 + 4;
		} else {
			tabX = lX0 + 4;
			tabY = lY0 + 4;
			canY = tabY + 16;
			sortY = canY;
			canX0 = lX0 + 4;
			canX1 = canX0 + font.width(canText) + 8;
			sortX0 = canX1 + 3;
			sortX1 = Math.min(lX1 - 4, sortX0 + font.width(sortText) + 8);
			listY0 = canY + 17;
		}
		calcY = rY1 - 46;
		amount.setX(rX0 + 4 + font.width("How many ") );
		amount.setY(calcY);
		amount.setWidth(Math.max(24, rX1 - amount.getX() - 4));
		amount.visible = visible;
	}

	private String sortLabel() {
		return "⇅ " + sort.label;
	}

	private String canLabel() {
		return (source.onlyCanMake() ? "✔" : "☐") + " Can make";
	}

	private void refreshView() {
		List<ForgeFlips.Row> rows = source.rows();
		Set<String> bm = source.bookmarks();
		boolean only = source.onlyCanMake();
		if (rows != viewOf || cat != viewCat || sort != viewSort || only != viewOnly || bm.size() != viewBookmarks) {
			viewOf = rows;
			viewCat = cat;
			viewSort = sort;
			viewOnly = only;
			viewBookmarks = bm.size();
			view = ForgeFlips.view(rows, cat, sort, source.purse(), bm, only, source.hotmTier());
			scroll = Math.max(0, Math.min(scroll, Math.max(0, view.size() - rowsFit())));
		}
	}

	private int rowsFit() {
		return Math.max(1, (lY1 - listY0 - 3) / ROW_H);
	}

	private ForgeFlips.Row selectedRow() {
		for (ForgeFlips.Row r : view) {
			if (r.id().equals(selected)) {
				return r;
			}
		}
		return view.isEmpty() ? null : view.get(0);
	}

	private static String name(String id) {
		if (id.equals("SKYBLOCK_COIN")) {
			return "Coins";
		}
		SkyItem item = ItemRepository.db().byId(id);
		if (item == null && id.indexOf('-') > 0) {
			item = ItemRepository.db().byId(id.replace('-', ':'));
		}
		return item == null ? id : TextUtil.clean(item.name);
	}

	private static ItemStack icon(String id) {
		return id.equals("SKYBLOCK_COIN") ? new ItemStack(Items.GOLD_NUGGET) : ItemStacks.forId(ItemRepository.db(), id, 1);
	}

	/** The stack whose tooltip shows when you hover an item (its full in-game description when known). */
	private static ItemStack tooltipStack(String id) {
		return id.equals("SKYBLOCK_COIN") ? new ItemStack(Items.GOLD_NUGGET) : ItemStacks.full(ItemRepository.db(), id);
	}

	// ------------------------------------------------------------------ drawing

	/** Draws the helper; true if it drew a tooltip of its own (on top of everything). */
	public boolean render(GuiGraphicsExtractor g, Font font, int mx, int my) {
		if (!visible) {
			return false;
		}
		tipItem = null;
		tipText = null;
		refreshView();
		hitBox.clear();
		hitId.clear();
		if (topBar) {
			Round.fill(g, topX0, topY0, topX1, topY1, BG);
		}
		drawList(g, mx, my);
		drawDetails(g, mx, my);
		if (amount.visible) {
			amount.extractRenderState(g, mx, my, 0f); // again, on top of the panel
		}
		drawControls(g, mx, my);
		if (sortOpen) {
			drawSortMenu(g, mx, my);
		}
		// Edges you can drag
		if (dragging == 1 || nearLeftEdge(mx, my)) {
			g.fill(lX0, lY0 + 3, lX0 + 1, lY1 - 3, Theme.ACCENT);
		}
		if (dragging == 2 || nearRightEdge(mx, my)) {
			g.fill(rX1 - 1, rY0 + 3, rX1, rY1 - 3, Theme.ACCENT);
		}
		// Last, on a layer of its own: the hovered item's tooltip over every panel
		if (tipItem != null && !sortOpen) {
			dev.senlxng.skyblockmod.ui.TooltipNow.item(g, font, tooltipStack(tipItem), mx, my);
			return true;
		}
		if (tipText != null && !sortOpen) {
			dev.senlxng.skyblockmod.ui.TooltipNow.text(g, font, tipText, mx, my);
			return true;
		}
		return false;
	}

	private void drawControls(GuiGraphicsExtractor g, int mx, int my) {
		if (tabIcons == null) {
			tabIcons = new ItemStack[] {new ItemStack(Items.NETHER_STAR), new ItemStack(Items.IRON_INGOT),
					new ItemStack(Items.PISTON), new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.DIAMOND_CHESTPLATE),
					new ItemStack(Items.CHEST), new ItemStack(Items.WRITABLE_BOOK)};
		}
		ForgeFlips.Category[] cats = ForgeFlips.Category.values();
		var pose = g.pose();
		for (int i = 0; i < cats.length; i++) {
			int x = tabX + i * tabW;
			boolean on = cats[i] == cat;
			boolean hover = mx >= x && mx < x + tabW - 1 && my >= tabY && my < tabY + 14;
			Round.fill(g, x, tabY, x + tabW - 1, tabY + 14, on ? Theme.ACCENT : hover ? 0xFF3A3A44 : 0xFF24242C);
			pose.pushMatrix();
			pose.translate(x + 1.5f, tabY + 1.5f);
			pose.scale(0.6875f, 0.6875f);
			g.item(tabIcons[i], 0, 0);
			pose.popMatrix();
			if (hover) {
				tipText = Component.literal(cats[i].label);
			}
		}
		boolean canHover = mx >= canX0 && mx < canX1 && my >= canY && my < canY + 14;
		Round.fill(g, canX0, canY, canX1, canY + 14, source.onlyCanMake() ? 0xFF2E5A3A : canHover ? 0xFF3A3A44 : 0xFF24242C);
		g.text(font, canLabel(), canX0 + 4, canY + 3, Theme.TEXT, false);
		if (canHover) {
			String why = source.hotmTier() >= 0 ? "Only items with a price that your HOTM " + source.hotmTier() + " can forge"
					: "Only items with a price (open /hotm so tier requirements count too)";
			tipText = Component.literal(why);
		}
		boolean sortHover = mx >= sortX0 && mx < sortX1 && my >= sortY && my < sortY + 14;
		Round.fill(g, sortX0, sortY, sortX1, sortY + 14, sortOpen || sortHover ? 0xFF3A3A44 : 0xFF24242C);
		Round.outline(g, sortX0, sortY, sortX1, sortY + 14, Theme.ACCENT);
		g.text(font, font.plainSubstrByWidth(sortLabel(), sortX1 - sortX0 - 6), sortX0 + 4, sortY + 3, Theme.TEXT, false);
	}

	private void drawSortMenu(GuiGraphicsExtractor g, int mx, int my) {
		ForgeFlips.Sort[] sorts = ForgeFlips.Sort.values();
		int w = 0;
		for (ForgeFlips.Sort s : sorts) {
			w = Math.max(w, font.width(s.label));
		}
		int x1 = Math.max(sortX1, sortX0 + w + 12);
		int x0 = x1 - w - 12;
		int y0 = sortY + 16;
		Round.fill(g, x0, y0, x1, y0 + sorts.length * 12 + 4, 0xF6181820);
		Round.outline(g, x0, y0, x1, y0 + sorts.length * 12 + 4, 0xFF555560);
		for (int i = 0; i < sorts.length; i++) {
			int y = y0 + 2 + i * 12;
			if (mx >= x0 && mx < x1 && my >= y && my < y + 12) {
				g.fill(x0 + 2, y, x1 - 2, y + 12, 0xFF3A3A44);
			}
			g.text(font, sorts[i].label, x0 + 6, y + 2, sorts[i] == sort ? Theme.ACCENT : Theme.TEXT, false);
		}
	}

	private void drawList(GuiGraphicsExtractor g, int mx, int my) {
		Round.fill(g, lX0, lY0, lX1, lY1, BG);
		if (view.isEmpty()) {
			String msg = source.rows().isEmpty() ? "Loading recipes…"
					: cat == ForgeFlips.Category.BOOKMARKS ? "Right-click an item to bookmark it" : "Nothing here";
			g.text(font, font.plainSubstrByWidth(msg, lX1 - lX0 - 8), lX0 + 4, listY0 + 2, Theme.TEXT_DIM, false);
			return;
		}
		ForgeFlips.Row sel = selectedRow();
		Set<String> bm = source.bookmarks();
		int fit = rowsFit();
		var pose = g.pose();
		for (int i = 0; i < fit && scroll + i < view.size(); i++) {
			ForgeFlips.Row r = view.get(scroll + i);
			int y = listY0 + i * ROW_H;
			boolean hover = mx >= lX0 && mx < lX1 && my >= y && my < y + ROW_H && !sortOpen;
			if (r == sel) {
				g.fill(lX0 + 2, y, lX1 - 2, y + ROW_H, 0x60E85CC8);
			} else if (hover) {
				g.fill(lX0 + 2, y, lX1 - 2, y + ROW_H, 0x30FFFFFF);
			}
			pose.pushMatrix();
			pose.translate(lX0 + 3, y + 1);
			pose.scale(0.625f, 0.625f);
			g.item(icon(r.id()), 0, 0);
			pose.popMatrix();
			String value = r.priced() ? (r.profit() >= 0 ? "+" : "-") + TextUtil.formatCompact(Math.abs(r.profit()))
					+ (r.loading() ? "…" : "") : "?";
			int vw = font.width(value);
			String star = bm.contains(r.id()) ? "★" : "";
			int nameX = lX0 + 15;
			if (!star.isEmpty()) {
				g.text(font, star, nameX, y + 2, GOLD, false);
				nameX += font.width(star) + 1;
			}
			g.text(font, font.plainSubstrByWidth(r.name(), Math.max(10, lX1 - 4 - vw - 3 - nameX)), nameX, y + 2, Theme.TEXT, false);
			g.text(font, value, lX1 - 4 - vw, y + 2, !r.priced() ? Theme.TEXT_DIM : r.profit() >= 0 ? GREEN : RED, false);
			if (hover && mx < lX1 - 4 - vw) {
				tipItem = r.id();
			}
		}
		if (view.size() > fit) {
			int track = lY1 - listY0 - 3;
			int bar = Math.max(8, track * fit / view.size());
			int by = listY0 + (track - bar) * scroll / Math.max(1, view.size() - fit);
			g.fill(lX1 - 2, by, lX1 - 1, by + bar, 0x80FFFFFF);
		}
	}

	private String current() {
		ForgeFlips.Row r = selectedRow();
		if (r == null) {
			return null;
		}
		if (!path.isEmpty() && !path.get(0).equals(r.id())) {
			path.clear();
		}
		return path.isEmpty() ? r.id() : path.get(path.size() - 1);
	}

	private void drawDetails(GuiGraphicsExtractor g, int mx, int my) {
		Round.fill(g, rX0, rY0, rX1, rY1, BG);
		ForgeFlips.Row root = selectedRow();
		String id = current();
		if (root == null || id == null) {
			g.text(font, "Pick an item", rX0 + 4, rY0 + 4, Theme.TEXT_DIM, false);
			return;
		}
		boolean atRoot = id.equals(root.id());
		int x = rX0 + 4;
		int w = rX1 - rX0 - 8;
		int y = rY0 + 3;
		// Header: ◀ back, icon, name, bookmark star
		int hx = x;
		if (!atRoot) {
			boolean hb = mx >= x && mx < x + 9 && my >= y && my < y + 16;
			g.text(font, "◀", x, y + 4, hb ? Theme.ACCENT : Theme.TEXT, false);
			hx += 10;
		}
		g.item(icon(id), hx, y);
		if (mx >= hx && mx < hx + 16 && my >= y && my < y + 16) {
			tipItem = id;
		}
		String star = source.bookmarks().contains(root.id()) ? "★" : "☆";
		int starW = atRoot ? font.width(star) + 2 : 0;
		g.text(font, font.plainSubstrByWidth(name(id), w - (hx - x) - 18 - starW), hx + 18, y + 4, Theme.TEXT, true);
		if (atRoot) {
			boolean hs = mx >= rX1 - 4 - starW && mx < rX1 && my >= y && my < y + 16;
			g.text(font, star, rX1 - 4 - font.width(star), y + 4, hs || star.equals("★") ? GOLD : Theme.TEXT_DIM, false);
		}
		y += 19;
		// Numbers
		if (atRoot) {
			String more = root.loading() ? "…" : "";
			y = line(g, "Profit", root.priced() ? signed(root.profit()) + more : "?", root.profit() >= 0 ? GREEN : RED, x, y, w);
			y = line(g, "Raw cost", money(root.rawCost()) + more, GOLD, x, y, w);
			y = line(g, "Sells", money(root.sell()), GOLD, x, y, w);
			double cut = ForgeFlips.quickForgeCut(source.quickForge());
			String t = ForgeFlips.time(root.seconds()) + (cut > 0 ? " (-" + Math.round(cut * 100) + "%)" : "");
			y = line(g, "Time", t, Theme.TEXT, x, y, w);
		} else {
			double[] c = source.costs(id);
			y = line(g, "Buy", money(c[1]), GOLD, x, y, w);
			y = line(g, "Raw cost", money(c[0]), GOLD, x, y, w);
		}
		// Recipe / Tree switch
		y += 2;
		y = modeButtons(g, mx, my, x, y);
		areaY0 = y + 2;
		areaY1 = atRoot ? calcY - 6 : rY1 - 4;
		if (treeMode) {
			drawTree(g, mx, my, id, x, w);
		} else {
			drawRecipe(g, mx, my, id, x, w);
		}
		if (atRoot) {
			drawCalc(g, root, x, w);
		}
		amount.visible = atRoot;
	}

	private int modeButtons(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
		String[] labels = {"Recipe", "Tree"};
		int bx = x;
		for (int i = 0; i < 2; i++) {
			int bw = font.width(labels[i]) + 8;
			boolean on = treeMode == (i == 1);
			boolean hover = mx >= bx && mx < bx + bw && my >= y && my < y + 12;
			Round.fill(g, bx, y, bx + bw, y + 12, on ? Theme.ACCENT : hover ? 0xFF3A3A44 : 0xFF24242C);
			g.text(font, labels[i], bx + 4, y + 2, on ? 0xFF000000 : Theme.TEXT, false);
			bx += bw + 3;
		}
		return y + 12;
	}

	/** A 3×3 grid for crafting, a furnace for the Forge; parts can be clicked. */
	private void drawRecipe(GuiGraphicsExtractor g, int mx, int my, String id, int x, int w) {
		Recipe r = source.recipe(id);
		int y = areaY0;
		if (r == null) {
			g.text(font, "Raw material: buy it", x, y + 2, Theme.TEXT_DIM, false);
			return;
		}
		if (r.isCrafting()) {
			for (int i = 0; i < 9; i++) {
				int sx = x + (i % 3) * SLOT;
				int sy = y + (i / 3) * SLOT;
				Recipe.Ingredient ing = r.grid()[i];
				slot(g, mx, my, sx, sy, ing == null ? null : ing.id(), ing == null ? 0 : ing.count());
			}
			int ax = x + 3 * SLOT + 4;
			g.text(font, "→", ax, y + SLOT + 5, Theme.TEXT, false);
			slot(g, mx, my, ax + 12, y + SLOT, id, r.outputCount());
		} else {
			// The Forge: parts on the left like a furnace's input, the result on the right
			Map<String, Double> parts = RecipeTree.parts(r);
			int i = 0;
			for (Map.Entry<String, Double> e : parts.entrySet()) {
				if (i >= 9) {
					break;
				}
				int count = (int) Math.round(e.getValue() * Math.max(1, r.outputCount()));
				slot(g, mx, my, x + (i % 3) * SLOT, y + (i / 3) * SLOT, e.getKey(), count);
				i++;
			}
			int rows = Math.max(1, (i + 2) / 3);
			int ax = x + 3 * SLOT + 4;
			int midY = y + (rows * SLOT) / 2 - 9;
			// A little flame under the arrow
			g.text(font, "→", ax + 2, midY + 4, Theme.TEXT, false);
			g.fill(ax + 3, midY + 16, ax + 9, midY + 18, 0xFFFF8A20);
			g.fill(ax + 4, midY + 14, ax + 8, midY + 16, 0xFFFFC040);
			g.fill(ax + 5, midY + 12, ax + 7, midY + 14, 0xFFFFE080);
			slot(g, mx, my, ax + 14, midY, id, Math.max(1, r.outputCount()));
			int ty = y + rows * SLOT + 3;
			long secs = ForgeFlips.withQuickForge(r.durationSeconds(), source.quickForge());
			g.text(font, font.plainSubstrByWidth("Forge time " + ForgeFlips.time(secs), w), x, ty, 0xFF8AD0FF, false);
		}
	}

	private void slot(GuiGraphicsExtractor g, int mx, int my, int sx, int sy, String id, int count) {
		g.fill(sx, sy, sx + SLOT - 1, sy + SLOT - 1, 0xFF8B8B8B);
		g.fill(sx, sy, sx + SLOT - 2, sy + SLOT - 2, 0xFF373737);
		g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xFFFFFFFF);
		g.fill(sx + 1, sy + 1, sx + SLOT - 2, sy + SLOT - 2, 0xFF8B8B8B);
		if (id == null) {
			return;
		}
		ItemStack st = icon(id);
		g.item(st, sx + 1, sy + 1);
		if (count > 1) {
			g.itemDecorations(font, st, sx + 1, sy + 1, count >= 1000 ? TextUtil.formatCompact(count) : Integer.toString(count));
		}
		hitBox.add(new int[] {sx, sy, sx + SLOT - 1, sy + SLOT - 1});
		hitId.add(id);
		if (mx >= sx && mx < sx + SLOT - 1 && my >= sy && my < sy + SLOT - 1 && !sortOpen) {
			g.fill(sx + 1, sy + 1, sx + SLOT - 2, sy + SLOT - 2, 0x40FFFFFF);
			tipItem = id;
		}
	}

	private void drawTree(GuiGraphicsExtractor g, int mx, int my, String id, int x, int w) {
		List<RecipeTree.Line> lines = source.tree(id);
		if (lines.isEmpty()) {
			g.text(font, "Raw material: buy it", x, areaY0 + 2, Theme.TEXT_DIM, false);
			return;
		}
		int fit = Math.max(1, (areaY1 - areaY0) / 10);
		treeScroll = Math.max(0, Math.min(treeScroll, Math.max(0, lines.size() - fit)));
		var pose = g.pose();
		for (int i = 0; i < fit && treeScroll + i < lines.size(); i++) {
			RecipeTree.Line l = lines.get(treeScroll + i);
			int y = areaY0 + i * 10;
			int lx = x + Math.min(5, l.depth()) * 5;
			boolean hover = mx >= x && mx < x + w && my >= y && my < y + 10 && !sortOpen;
			if (hover) {
				g.fill(x - 1, y, x + w + 1, y + 10, 0x30FFFFFF);
				tipItem = l.id();
			}
			pose.pushMatrix();
			pose.translate(lx, y + 1);
			pose.scale(0.5f, 0.5f);
			g.item(icon(l.id()), 0, 0);
			pose.popMatrix();
			String count = l.count() >= 10_000 ? TextUtil.formatCompact(l.count()) : TextUtil.formatNumber(l.count());
			String text = count + "× " + name(l.id());
			g.text(font, font.plainSubstrByWidth(text, x + w - lx - 10), lx + 10, y + 1, l.forge() ? 0xFF8AD0FF : 0xFFD0D0D0, false);
			hitBox.add(new int[] {x, y, x + w, y + 10});
			hitId.add(l.id());
		}
		if (lines.size() > fit) {
			int track = areaY1 - areaY0;
			int bar = Math.max(6, track * fit / lines.size());
			int by = areaY0 + (track - bar) * treeScroll / Math.max(1, lines.size() - fit);
			g.fill(rX1 - 2, by, rX1 - 1, by + bar, 0x80FFFFFF);
		}
	}

	private void drawCalc(GuiGraphicsExtractor g, ForgeFlips.Row r, int x, int w) {
		g.fill(x, calcY - 4, x + w, calcY - 3, Theme.SEPARATOR);
		g.text(font, "How many", x, calcY + 2, Theme.TEXT_DIM, false);
		double n = Calc.eval(amount.getValue());
		int y = calcY + 15;
		if (!Double.isNaN(n) && n > 0) {
			n = Math.floor(n);
			y = line(g, "Cost", money(r.rawCost() * n), GOLD, x, y, w);
			y = line(g, "Profit", r.priced() ? signed(r.profit() * n) : "?", r.profit() >= 0 ? GREEN : RED, x, y, w);
			line(g, "Time (1 slot)", ForgeFlips.time((long) (r.seconds() * n)), Theme.TEXT, x, y, w);
		} else {
			g.text(font, "Type a number or a sum", x, y, Theme.TEXT_DIM, false);
		}
	}

	private int line(GuiGraphicsExtractor g, String label, String value, int color, int x, int y, int w) {
		g.text(font, label, x, y, Theme.TEXT_DIM, false);
		g.text(font, value, x + w - font.width(value), y, color, false);
		return y + 10;
	}

	private static String money(double v) {
		return Double.isNaN(v) ? "?" : PriceFormat.coins(v, true);
	}

	private static String signed(double v) {
		return (v >= 0 ? "+" : "-") + PriceFormat.coins(Math.abs(v), true);
	}

	// ------------------------------------------------------------------ input

	private boolean nearLeftEdge(double mx, double my) {
		return visible && Math.abs(mx - lX0) <= 2 && my >= lY0 && my < lY1;
	}

	private boolean nearRightEdge(double mx, double my) {
		return visible && Math.abs(mx - rX1) <= 2 && my >= rY0 && my < rY1;
	}

	/** A click. True = it was on the helper (the menu behind doesn't get it). */
	public boolean click(double mx, double my, int button) {
		if (!visible) {
			return false;
		}
		if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && nearLeftEdge(mx, my)) {
			dragging = 1;
			return true;
		}
		if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && nearRightEdge(mx, my)) {
			dragging = 2;
			return true;
		}
		if (sortOpen) {
			ForgeFlips.Sort[] sorts = ForgeFlips.Sort.values();
			int y0 = sortY + 18;
			for (int i = 0; i < sorts.length; i++) {
				int y = y0 + i * 12;
				if (my >= y && my < y + 12 && mx >= sortX0 - 60 && mx <= sortX1 + 60) {
					sort = sorts[i];
					sortOpen = false;
					scroll = 0;
					relayout();
					return true;
				}
			}
			sortOpen = false;
			if (inside(mx, my)) {
				return true;
			}
		}
		if (mx >= sortX0 && mx < sortX1 && my >= sortY && my < sortY + 14) {
			sortOpen = true;
			return true;
		}
		if (mx >= canX0 && mx < canX1 && my >= canY && my < canY + 14) {
			source.setOnlyCanMake(!source.onlyCanMake());
			scroll = 0;
			relayout();
			return true;
		}
		ForgeFlips.Category[] cats = ForgeFlips.Category.values();
		for (int i = 0; i < cats.length; i++) {
			int x = tabX + i * tabW;
			if (mx >= x && mx < x + tabW - 1 && my >= tabY && my < tabY + 14) {
				cat = cats[i];
				scroll = 0;
				return true;
			}
		}
		if (mx >= lX0 && mx < lX1 && my >= listY0 && my < lY1) {
			int i = scroll + (int) ((my - listY0) / ROW_H);
			if (i >= 0 && i < view.size()) {
				if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
					source.toggleBookmark(view.get(i).id());
				} else {
					selected = view.get(i).id();
					path.clear();
					treeScroll = 0;
				}
			}
			return true;
		}
		if (mx >= rX0 && mx < rX1 && my >= rY0 && my < rY1) {
			return clickDetails(mx, my);
		}
		return inside(mx, my);
	}

	private boolean clickDetails(double mx, double my) {
		ForgeFlips.Row root = selectedRow();
		String id = current();
		if (root == null || id == null) {
			return true;
		}
		int x = rX0 + 4;
		int y = rY0 + 3;
		if (!path.isEmpty() && mx >= x && mx < x + 9 && my >= y && my < y + 16) {
			path.remove(path.size() - 1);
			if (path.size() == 1) {
				path.clear();
			}
			treeScroll = 0;
			return true;
		}
		if (path.isEmpty() && my >= y && my < y + 16 && mx >= rX1 - 12) {
			source.toggleBookmark(root.id());
			return true;
		}
		// Recipe / Tree buttons (under the numbers)
		int by = areaY0 - 14;
		if (my >= by && my < by + 12) {
			int bw0 = font.width("Recipe") + 8;
			int bw1 = font.width("Tree") + 8;
			if (mx >= x && mx < x + bw0) {
				treeMode = false;
				return true;
			}
			if (mx >= x + bw0 + 3 && mx < x + bw0 + 3 + bw1) {
				treeMode = true;
				treeScroll = 0;
				return true;
			}
		}
		// A part: show how it's made
		for (int i = 0; i < hitBox.size(); i++) {
			int[] b = hitBox.get(i);
			if (mx >= b[0] && mx < b[2] && my >= b[1] && my < b[3]) {
				String part = hitId.get(i);
				if (!part.equals(id) && source.recipe(part) != null) {
					if (path.isEmpty()) {
						path.add(root.id());
					}
					path.add(part);
					treeMode = false;
					treeScroll = 0;
				}
				return true;
			}
		}
		return true;
	}

	/** Dragging an edge. True = handled. */
	public boolean drag(double mx, double my) {
		if (dragging == 0) {
			return false;
		}
		if (dragging == 1) {
			leftW = (int) Math.round(lX1 - mx);
		} else {
			rightW = (int) Math.round(mx - rX0);
		}
		relayout();
		return true;
	}

	/** Mouse let go: saves the new widths. True = it was a drag. */
	public boolean release() {
		if (dragging == 0) {
			return false;
		}
		dragging = 0;
		source.saveWidths(lX1 - lX0, rX1 - rX0);
		return true;
	}

	public boolean scroll(double mx, double my, double amountScrolled) {
		if (!visible) {
			return false;
		}
		if (mx >= lX0 && mx < lX1 && my >= lY0 && my < lY1) {
			int max = Math.max(0, view.size() - rowsFit());
			scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(amountScrolled) * 2));
			return true;
		}
		if (treeMode && mx >= rX0 && mx < rX1 && my >= areaY0 && my < areaY1) {
			treeScroll = Math.max(0, treeScroll - (int) Math.signum(amountScrolled) * 2);
			return true;
		}
		return inside(mx, my);
	}

	public boolean inside(double mx, double my) {
		if (!visible) {
			return false;
		}
		boolean inTop = topBar && mx >= topX0 && mx < topX1 && my >= topY0 && my < topY1;
		boolean inLeft = mx >= lX0 - 2 && mx < lX1 && my >= lY0 && my < lY1;
		boolean inRight = mx >= rX0 && mx < rX1 + 2 && my >= rY0 && my < rY1;
		return inTop || inLeft || inRight;
	}

	public boolean overAmount(double mx, double my) {
		return amount.visible && mx >= amount.getX() && mx < amount.getX() + amount.getWidth()
				&& my >= amount.getY() && my < amount.getY() + amount.getHeight();
	}

	// ------------------------------------------------------------------ smoke test

	public int shownRows() {
		refreshView();
		return view.size();
	}

	public void selectForTest(String id) {
		selected = id;
		path.clear();
	}

	public void sortForTest(ForgeFlips.Sort s) {
		sort = s;
	}

	/** Clicks into a part of the selected item (as if its slot was clicked). */
	public boolean openPartForTest(String part) {
		ForgeFlips.Row root = selectedRow();
		if (root == null || source.recipe(part) == null) {
			return false;
		}
		path.clear();
		path.add(root.id());
		path.add(part);
		return true;
	}

	public String currentForTest() {
		return current();
	}

	public void treeModeForTest(boolean v) {
		treeMode = v;
	}

	public int leftWidthForTest() {
		return lX1 - lX0;
	}

	public List<String> firstIdsForTest(int n) {
		refreshView();
		List<String> out = new ArrayList<>();
		for (int i = 0; i < n && i < view.size(); i++) {
			out.add(view.get(i).id());
		}
		return out;
	}
}
