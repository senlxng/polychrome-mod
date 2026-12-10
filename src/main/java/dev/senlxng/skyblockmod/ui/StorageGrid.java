package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.qol.StorageLayout;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Draws storage pages side by side (0.5.17): every ender chest page and backpack as its own small
 * window with the items where they really are, laid out by {@link StorageLayout} so all of them
 * fit the box (scrolls only when they can't fit even at the smallest size). Used by the storage
 * overview screen and next to an open ender chest / backpack.
 */
public final class StorageGrid {
	/** One page: its menu title ({@code key}), title to show (with the match count when searching), its stacks, each stack's cell (0 = top-left), rows, and search matches. */
	public record Page(String key, String title, ItemStack[] stacks, int[] cells, int rows, boolean[] match, int matches) {
	}

	private static final int[] NO_ROWS = {};

	private List<Page> pages = List.of();
	private StorageLayout layout = StorageLayout.fit(NO_ROWS, 1, 1, 1, 1);
	private int bx;
	private int by;
	private int bw;
	private int bh;
	private boolean alignRight;
	private float scroll;

	/** New pages and box; keeps the scroll where it can. */
	public void set(List<Page> pages, int x, int y, int w, int h, float minScale, float maxScale, boolean alignRight) {
		this.pages = pages;
		this.bx = x;
		this.by = y;
		this.bw = w;
		this.bh = h;
		this.alignRight = alignRight;
		int[] rows = new int[pages.size()];
		for (int i = 0; i < rows.length; i++) {
			rows[i] = pages.get(i).rows();
		}
		layout = StorageLayout.fit(rows, w, h, minScale, maxScale);
		scroll = Math.max(0, Math.min(maxScroll(), scroll));
	}

	public int pageCount() {
		return pages.size();
	}

	public float scale() {
		return layout.scale;
	}

	private float maxScroll() {
		return Math.max(0, layout.height * layout.scale - bh);
	}

	public boolean inside(double mx, double my) {
		return mx >= bx && mx < bx + bw && my >= by && my < by + bh;
	}

	/** Mouse wheel over the box: scrolls when everything doesn't fit. */
	public boolean scroll(double mx, double my, double amount) {
		if (!inside(mx, my) || maxScroll() <= 0) {
			return false;
		}
		scroll = (float) Math.max(0, Math.min(maxScroll(), scroll - amount * 24));
		return true;
	}

	/**
	 * Draws every page; returns the stack under the mouse (for a tooltip) or null.
	 * {@code searching} = a search is typed: matches get an outline, the rest dims.
	 */
	public ItemStack draw(GuiGraphicsExtractor g, Font font, int mx, int my, boolean searching) {
		if (pages.isEmpty()) {
			return null;
		}
		float k = layout.scale;
		float contentW = layout.width * k;
		float ox = alignRight ? bx + bw - contentW : bx + (bw - contentW) / 2f;
		float oy = by - scroll;
		float vx = (mx - ox) / k;
		float vy = (my - oy) / k;
		boolean mouseIn = inside(mx, my);
		ItemStack hover = null;
		g.enableScissor(bx, by, bx + bw, by + bh);
		g.pose().pushMatrix();
		g.pose().translate(ox, oy);
		g.pose().scale(k, k);
		float viewTop = scroll / k;
		float viewBottom = (scroll + bh) / k;
		for (int p = 0; p < pages.size(); p++) {
			Page page = pages.get(p);
			int px = layout.x[p];
			int py = layout.y[p];
			int ph = StorageLayout.pageHeight(page.rows());
			if (py > viewBottom || py + ph < viewTop) {
				continue;
			}
			g.fill(px - 2, py - 1, px + StorageLayout.PAGE_W + 2, py + ph + 2, Theme.PANEL);
			g.outline(px - 2, py - 1, StorageLayout.PAGE_W + 4, ph + 3, page.matches() > 0 ? Theme.ACCENT : Theme.BORDER);
			g.text(font, page.title(), px + 1, py + 1,
					page.matches() > 0 ? Theme.ACCENT : Theme.TEXT, true);
			int top = py + StorageLayout.TITLE;
			for (int r = 0; r < Math.max(1, page.rows()); r++) {
				int cy = top + r * StorageLayout.CELL;
				for (int c = 0; c < StorageLayout.COLS; c++) {
					int cx = px + c * StorageLayout.CELL;
					g.fill(cx, cy, cx + StorageLayout.CELL - 1, cy + StorageLayout.CELL - 1, 0xFF2A2A2A);
				}
			}
			for (int i = 0; i < page.stacks().length; i++) {
				int cell = page.cells()[i];
				int cx = px + (cell % StorageLayout.COLS) * StorageLayout.CELL;
				int cy = top + (cell / StorageLayout.COLS) * StorageLayout.CELL;
				ItemStack st = page.stacks()[i];
				g.item(st, cx + 1, cy + 1);
				g.itemDecorations(font, st, cx + 1, cy + 1);
				if (searching) {
					if (page.match()[i]) {
						g.outline(cx - 1, cy - 1, StorageLayout.CELL + 1, StorageLayout.CELL + 1, Theme.ACCENT);
					} else {
						g.fill(cx, cy, cx + StorageLayout.CELL - 1, cy + StorageLayout.CELL - 1, 0xA0000000);
					}
				}
				if (mouseIn && vx >= cx && vx < cx + StorageLayout.CELL - 1 && vy >= cy && vy < cy + StorageLayout.CELL - 1) {
					hover = st;
				}
			}
		}
		g.pose().popMatrix();
		g.disableScissor();
		return hover;
	}
}
