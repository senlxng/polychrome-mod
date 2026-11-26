package dev.senlxng.skyblockmod.forge;

import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.ItemStacks;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Calc;
import dev.senlxng.skyblockmod.ui.Round;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The Forge Helper's three panels: a bar on top (category tabs and the sort button, which opens a
 * small menu of sorts), the list on the left (what to forge, best first) and the details on the
 * right (costs, profit, time and a calculator for how many). Drawn around the Forge menu, or
 * filling {@code /polychrome forge}. When there's no room above the menu, the tabs and sort button
 * go at the top of the left panel. Slightly rounded corners.
 */
public final class ForgeHelperView {
	private static final int BG = 0xE8121216;
	private static final int ROW_H = 12;
	private static final int GREEN = 0xFF55FF7A;
	private static final int RED = 0xFFFF6060;
	private static final int GOLD = 0xFFFFC850;

	public interface Source {
		List<ForgeFlips.Row> rows();

		double purse();

		/** Top raw parts of one item: "12× Enchanted Gold Block  1.2M" (may be empty). */
		List<String> parts(String id);

		/** Quick Forge level used for times (0 = none known). */
		int quickForge();
	}

	private final Source source;
	public final EditBox amount;
	private ForgeFlips.Category cat = ForgeFlips.Category.ALL;
	private ForgeFlips.Sort sort = ForgeFlips.Sort.PROFIT;
	private boolean sortOpen;
	private int scroll;
	private String selected;
	private List<ForgeFlips.Row> view = List.of();
	private List<ForgeFlips.Row> viewOf;
	private ForgeFlips.Category viewCat;
	private ForgeFlips.Sort viewSort;

	// Layout
	private boolean topBar;
	private int topX0, topY0, topX1, topY1;
	private int lX0, lY0, lX1, lY1;
	private int rX0, rY0, rX1, rY1;
	private int listY0;
	private final int[] tabX0 = new int[ForgeFlips.Category.values().length];
	private final int[] tabX1 = new int[tabX0.length];
	private final int[] tabY = new int[tabX0.length];
	private int sortX0, sortX1, sortY;
	private boolean visible = true;

	public ForgeHelperView(Font font, Source source) {
		this.source = source;
		this.amount = new EditBox(font, 0, 0, 60, 12, Component.literal("Amount"));
		amount.setMaxLength(32);
		amount.setValue("1");
		amount.setHint(Component.literal("e.g. 5 or 2*3"));
	}

	public boolean visible() {
		return visible;
	}

	/**
	 * Places the panels around a centre box (the Forge menu; width 0 for the full screen).
	 * Panels narrower than 70 px are left out.
	 */
	public void layout(Font font, int sw, int sh, int cx, int cy, int cw, int ch) {
		topBar = cy >= 26;
		int gap = 4;
		lX0 = gap;
		lX1 = cx - gap;
		rX0 = cx + cw + gap;
		rX1 = sw - gap;
		if (cw == 0) { // full screen: list 55%, details the rest
			lX1 = (int) (sw * 0.55) - gap / 2;
			rX0 = lX1 + gap;
		}
		int top = topBar ? cy : gap;
		lY0 = top;
		rY0 = top;
		lY1 = sh - gap;
		rY1 = sh - gap;
		visible = lX1 - lX0 >= 70;
		topX0 = lX0;
		topX1 = rX1;
		topY0 = gap;
		topY1 = cy - 3;
		// Tabs + sort button: in the top bar, or at the top of the left panel
		int x = topBar ? topX0 + 6 + font.width("Forge Helper") + 10 : lX0 + 4;
		int y = topBar ? topY0 + (topY1 - topY0 - 12) / 2 : lY0 + 14;
		int maxX = topBar ? topX1 - 6 : lX1 - 4;
		String sortText = "Sort: " + sort.label + " ▾";
		sortX1 = maxX;
		sortX0 = maxX - font.width(sortText) - 8;
		int tabsMax = topBar ? sortX0 - 6 : maxX;
		for (int i = 0; i < tabX0.length; i++) {
			int w = font.width(ForgeFlips.Category.values()[i].label) + 8;
			if (x + w > tabsMax && x > (topBar ? topX0 : lX0) + 4) {
				x = topBar ? topX0 + 6 : lX0 + 4;
				y += 14;
			}
			tabX0[i] = x;
			tabX1[i] = x + w;
			tabY[i] = y;
			x += w + 3;
		}
		if (topBar) {
			sortY = topY0 + (topY1 - topY0 - 12) / 2;
			listY0 = lY0 + 14;
		} else {
			sortY = tabY[tabY.length - 1] + 14;
			if (sortX0 < lX0 + 4) {
				sortX0 = lX0 + 4;
			}
			listY0 = sortY + 16;
		}
		amount.setX(rX0 + 52);
		amount.setY(rY0 + 112);
		amount.setWidth(Math.max(30, Math.min(80, rX1 - rX0 - 58)));
		amount.visible = visible && rX1 - rX0 >= 90;
	}

	private void refreshView() {
		List<ForgeFlips.Row> rows = source.rows();
		if (rows != viewOf || cat != viewCat || sort != viewSort) {
			viewOf = rows;
			viewCat = cat;
			viewSort = sort;
			view = ForgeFlips.view(rows, cat, sort, source.purse());
			scroll = Math.max(0, Math.min(scroll, Math.max(0, view.size() - rowsFit())));
		}
	}

	private int rowsFit() {
		return Math.max(1, (lY1 - listY0 - 4) / ROW_H);
	}

	private ForgeFlips.Row selectedRow() {
		for (ForgeFlips.Row r : view) {
			if (r.id().equals(selected)) {
				return r;
			}
		}
		return view.isEmpty() ? null : view.get(0);
	}

	// ------------------------------------------------------------------ drawing

	public void render(GuiGraphicsExtractor g, Font font, int mx, int my) {
		if (!visible) {
			return;
		}
		refreshView();
		if (topBar) {
			Round.fill(g, topX0, topY0, topX1, topY1, BG);
			g.text(font, "Forge Helper", topX0 + 6, topY0 + (topY1 - topY0 - 8) / 2, Theme.ACCENT, true);
		}
		drawList(g, font, mx, my);
		if (rX1 - rX0 >= 90) {
			drawDetails(g, font);
			if (amount.visible) {
				amount.extractRenderState(g, mx, my, 0f); // again, on top of the panel
			}
		}
		drawTabs(g, font, mx, my);
		if (sortOpen) {
			drawSortMenu(g, font, mx, my);
		}
	}

	private void drawTabs(GuiGraphicsExtractor g, Font font, int mx, int my) {
		ForgeFlips.Category[] cats = ForgeFlips.Category.values();
		for (int i = 0; i < cats.length; i++) {
			boolean on = cats[i] == cat;
			boolean hover = mx >= tabX0[i] && mx < tabX1[i] && my >= tabY[i] && my < tabY[i] + 12;
			Round.fill(g, tabX0[i], tabY[i], tabX1[i], tabY[i] + 12, on ? Theme.ACCENT : hover ? 0xFF3A3A44 : 0xFF26262E);
			g.text(font, cats[i].label, tabX0[i] + 4, tabY[i] + 2, on ? 0xFF000000 : Theme.TEXT, false);
		}
		boolean hover = mx >= sortX0 && mx < sortX1 && my >= sortY && my < sortY + 12;
		Round.fill(g, sortX0, sortY, sortX1, sortY + 12, sortOpen || hover ? 0xFF3A3A44 : 0xFF26262E);
		Round.outline(g, sortX0, sortY, sortX1, sortY + 12, Theme.ACCENT);
		g.text(font, "Sort: " + sort.label + " ▾", sortX0 + 4, sortY + 2, Theme.TEXT, false);
	}

	private void drawSortMenu(GuiGraphicsExtractor g, Font font, int mx, int my) {
		ForgeFlips.Sort[] sorts = ForgeFlips.Sort.values();
		int w = 0;
		for (ForgeFlips.Sort s : sorts) {
			w = Math.max(w, font.width(s.label));
		}
		int x0 = Math.max(2, sortX1 - w - 12);
		int y0 = sortY + 14;
		Round.fill(g, x0, y0, sortX1, y0 + sorts.length * 12 + 4, 0xF0181820);
		Round.outline(g, x0, y0, sortX1, y0 + sorts.length * 12 + 4, 0xFF555560);
		for (int i = 0; i < sorts.length; i++) {
			int y = y0 + 2 + i * 12;
			boolean hover = mx >= x0 && mx < sortX1 && my >= y && my < y + 12;
			if (hover) {
				g.fill(x0 + 2, y, sortX1 - 2, y + 12, 0xFF3A3A44);
			}
			g.text(font, sorts[i].label, x0 + 6, y + 2, sorts[i] == sort ? Theme.ACCENT : Theme.TEXT, false);
		}
	}

	private void drawList(GuiGraphicsExtractor g, Font font, int mx, int my) {
		Round.fill(g, lX0, lY0, lX1, lY1, BG);
		g.text(font, topBar ? "What to forge" : "Forge Helper", lX0 + 4, lY0 + 3, topBar ? Theme.TEXT_DIM : Theme.ACCENT, true);
		if (view.isEmpty()) {
			String msg = source.rows().isEmpty() ? "Loading recipes and prices…" : "Nothing here";
			g.text(font, msg, lX0 + 4, listY0 + 4, Theme.TEXT_DIM, false);
			return;
		}
		ForgeFlips.Row sel = selectedRow();
		int fit = rowsFit();
		var pose = g.pose();
		for (int i = 0; i < fit && scroll + i < view.size(); i++) {
			ForgeFlips.Row r = view.get(scroll + i);
			int y = listY0 + i * ROW_H;
			boolean hover = mx >= lX0 && mx < lX1 && my >= y && my < y + ROW_H;
			if (r == sel) {
				g.fill(lX0 + 2, y, lX1 - 2, y + ROW_H, 0x60E85CC8);
			} else if (hover) {
				g.fill(lX0 + 2, y, lX1 - 2, y + ROW_H, 0x30FFFFFF);
			}
			pose.pushMatrix();
			pose.translate(lX0 + 3, y + 1);
			pose.scale(0.625f, 0.625f);
			g.item(ItemStacks.forId(ItemRepository.db(), r.id(), 1), 0, 0);
			pose.popMatrix();
			String value = r.priced() ? (r.profit() >= 0 ? "+" : "-") + TextUtil.formatCompact(Math.abs(r.profit()))
					+ (r.loading() ? "…" : "") : "?";
			int vw = font.width(value);
			int nameW = lX1 - lX0 - 20 - vw - 6;
			g.text(font, font.plainSubstrByWidth(r.name(), Math.max(10, nameW)), lX0 + 15, y + 2, Theme.TEXT, false);
			g.text(font, value, lX1 - 4 - vw, y + 2, !r.priced() ? Theme.TEXT_DIM : r.profit() >= 0 ? GREEN : RED, false);
		}
		if (view.size() > fit) {
			int track = lY1 - listY0 - 4;
			int bar = Math.max(8, track * fit / view.size());
			int by = listY0 + (track - bar) * scroll / Math.max(1, view.size() - fit);
			g.fill(lX1 - 2, by, lX1 - 1, by + bar, 0x80FFFFFF);
		}
	}

	private void drawDetails(GuiGraphicsExtractor g, Font font) {
		Round.fill(g, rX0, rY0, rX1, rY1, BG);
		ForgeFlips.Row r = selectedRow();
		if (r == null) {
			g.text(font, "Pick an item on the left", rX0 + 4, rY0 + 4, Theme.TEXT_DIM, false);
			return;
		}
		int x = rX0 + 4;
		int w = rX1 - rX0 - 8;
		g.item(ItemStacks.forId(ItemRepository.db(), r.id(), 1), x, rY0 + 3);
		g.text(font, font.plainSubstrByWidth(r.name(), w - 20), x + 20, rY0 + 7, Theme.TEXT, true);
		int y = rY0 + 24;
		String more = r.loading() ? "…" : "";
		y = line(g, font, "Raw cost", money(r.rawCost()) + more, GOLD, x, y, w);
		y = line(g, font, "Buy parts", money(r.buyPartsCost()), GOLD, x, y, w);
		y = line(g, font, "Sells", money(r.sell()), GOLD, x, y, w);
		y = line(g, font, "Profit", r.priced() ? signed(r.profit()) + more : "?", r.profit() >= 0 ? GREEN : RED, x, y, w);
		double cut = ForgeFlips.quickForgeCut(source.quickForge());
		y = line(g, font, "Forge time", ForgeFlips.time(r.seconds()), Theme.TEXT, x, y, w);
		if (cut > 0) {
			// The time without the perk, and how much Quick Forge takes off
			long base = Math.round(r.seconds() / (1 - cut));
			g.text(font, font.plainSubstrByWidth(ForgeFlips.time(base) + " -" + Math.round(cut * 100) + "% Quick Forge", w),
					x + 4, y, 0xFF8AD0FF, false);
			y += 11;
		}
		y = line(g, font, "Per hour", Double.isNaN(r.perHour()) ? "?" : signed(r.perHour()), Theme.TEXT, x, y, w);
		if (r.unpriced() > 0) {
			g.text(font, r.unpriced() + " part" + (r.unpriced() == 1 ? "" : "s") + " without a price", x, y, RED, false);
		} else if (r.loading()) {
			g.text(font, "… still loading recipes", x, y, Theme.TEXT_DIM, false);
		}
		// Calculator: how many
		g.text(font, "How many:", x, rY0 + 114, Theme.TEXT_DIM, false);
		double n = Calc.eval(amount.getValue());
		y = rY0 + 130;
		if (!Double.isNaN(n) && n > 0) {
			n = Math.floor(n);
			y = line(g, font, "Total cost", money(r.rawCost() * n), GOLD, x, y, w);
			y = line(g, font, "Total profit", r.priced() ? signed(r.profit() * n) : "?", r.profit() >= 0 ? GREEN : RED, x, y, w);
			y = line(g, font, "Time, 1 slot", ForgeFlips.time((long) (r.seconds() * n)), Theme.TEXT, x, y, w);
			double purse = source.purse();
			if (!Double.isNaN(purse) && r.rawCost() > 0) {
				y = line(g, font, "You can afford", TextUtil.formatNumber(Math.floor(purse / r.rawCost())), Theme.TEXT, x, y, w);
			}
		} else {
			g.text(font, "Type a number or a sum", x, y, Theme.TEXT_DIM, false);
			y += 11;
		}
		// What it's made of
		y += 4;
		List<String> parts = source.parts(r.id());
		if (!parts.isEmpty() && y + 10 < rY1) {
			g.text(font, "Made from (raw):", x, y, Theme.TEXT_DIM, false);
			y += 10;
			for (String p : parts) {
				if (y + 9 > rY1) {
					break;
				}
				g.text(font, font.plainSubstrByWidth(p, w), x, y, 0xFFD0D0D0, false);
				y += 10;
			}
		}
	}

	private static int line(GuiGraphicsExtractor g, Font font, String label, String value, int color, int x, int y, int w) {
		g.text(font, label, x, y, Theme.TEXT_DIM, false);
		g.text(font, value, x + w - font.width(value), y, color, false);
		return y + 11;
	}

	private static String money(double v) {
		return Double.isNaN(v) ? "?" : PriceFormat.coins(v, true);
	}

	private static String signed(double v) {
		return (v >= 0 ? "+" : "-") + PriceFormat.coins(Math.abs(v), true);
	}

	// ------------------------------------------------------------------ input

	/** A click. True = it was on the helper (the menu behind doesn't get it). */
	public boolean click(double mx, double my, int button) {
		if (!visible) {
			return false;
		}
		if (sortOpen) {
			ForgeFlips.Sort[] sorts = ForgeFlips.Sort.values();
			int y0 = sortY + 16;
			for (int i = 0; i < sorts.length; i++) {
				int y = y0 + i * 12;
				if (my >= y && my < y + 12 && mx <= sortX1 && mx >= sortX1 - 140) {
					sort = sorts[i];
					sortOpen = false;
					scroll = 0;
					return true;
				}
			}
			sortOpen = false;
			if (inside(mx, my)) {
				return true;
			}
		}
		if (mx >= sortX0 && mx < sortX1 && my >= sortY && my < sortY + 12) {
			sortOpen = true;
			return true;
		}
		ForgeFlips.Category[] cats = ForgeFlips.Category.values();
		for (int i = 0; i < cats.length; i++) {
			if (mx >= tabX0[i] && mx < tabX1[i] && my >= tabY[i] && my < tabY[i] + 12) {
				cat = cats[i];
				scroll = 0;
				return true;
			}
		}
		if (mx >= lX0 && mx < lX1 && my >= listY0 && my < lY1) {
			int i = scroll + (int) ((my - listY0) / ROW_H);
			if (i >= 0 && i < view.size()) {
				selected = view.get(i).id();
			}
			return true;
		}
		return inside(mx, my);
	}

	public boolean scroll(double mx, double my, double amountScrolled) {
		if (!visible || !(mx >= lX0 && mx < lX1 && my >= lY0 && my < lY1)) {
			return inside(mx, my);
		}
		int max = Math.max(0, view.size() - rowsFit());
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(amountScrolled) * 2));
		return true;
	}

	public boolean inside(double mx, double my) {
		if (!visible) {
			return false;
		}
		boolean inTop = topBar && mx >= topX0 && mx < topX1 && my >= topY0 && my < topY1;
		boolean inLeft = mx >= lX0 && mx < lX1 && my >= lY0 && my < lY1;
		boolean inRight = rX1 - rX0 >= 90 && mx >= rX0 && mx < rX1 && my >= rY0 && my < rY1;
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
	}

	public void sortForTest(ForgeFlips.Sort s) {
		sort = s;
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
