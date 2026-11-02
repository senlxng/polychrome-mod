package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.ItemStacks;
import dev.senlxng.skyblockmod.module.impl.StorageModule;
import dev.senlxng.skyblockmod.qol.StorageStore;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Storage overview: every remembered ender chest page and backpack, one block each with its
 * items. Type to search: matches light up, the rest dims, pages without a match fold away.
 * Hover an item for its tooltip; scroll with the mouse wheel.
 */
public final class StorageScreen extends Screen {
	private static final int CELL = 18;
	private static final int COLS = 9;
	private static final int TITLE_H = 12;
	private static final int GAP = 6;

	private final StorageModule module;
	private EditBox search;
	private String query = "";
	private float scroll;
	private int contentH;
	private int px;
	private int py;
	private int pw;
	private int ph;

	/** One page to draw: title, stacks, and which match the search. */
	private record Page(String title, List<ItemStack> stacks, boolean[] match, int matches) {
	}

	private final List<Page> pages = new ArrayList<>();

	public StorageScreen(StorageModule module) {
		super(Component.literal("Storage overview"));
		this.module = module;
	}

	@Override
	protected void init() {
		pw = COLS * CELL + 16;
		ph = Math.min(height - 20, 280);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		search = new EditBox(font, px + 6, py + 6, pw - 12, 14, Component.literal("Search storage"));
		search.setHint(Component.literal("Search your storage"));
		search.setValue(query);
		search.setResponder(t -> {
			query = t.trim().toLowerCase(Locale.ROOT);
			scroll = 0;
			build();
		});
		addRenderableWidget(search);
		setInitialFocus(search);
		build();
	}

	private void build() {
		pages.clear();
		contentH = 0;
		var db = ItemRepository.db();
		for (var e : module.store().pages().entrySet()) {
			List<ItemStack> stacks = module.stacksFor(e.getKey());
			if (stacks == null) {
				stacks = new ArrayList<>();
				for (StorageStore.Item it : e.getValue()) {
					ItemStack st = it.id().isEmpty() ? new ItemStack(Items.PAPER) : ItemStacks.forId(db, it.id(), it.count());
					stacks.add(st.isEmpty() ? new ItemStack(Items.PAPER) : st);
				}
			}
			boolean[] match = new boolean[stacks.size()];
			int matches = 0;
			for (int i = 0; i < stacks.size() && i < e.getValue().size(); i++) {
				StorageStore.Item it = e.getValue().get(i);
				match[i] = !query.isEmpty() && (it.name() + " " + it.id().replace('_', ' ')).toLowerCase(Locale.ROOT).contains(query);
				if (match[i]) {
					matches++;
				}
			}
			if (!query.isEmpty() && matches == 0) {
				continue; // fold pages without a match
			}
			pages.add(new Page(e.getKey(), stacks, match, matches));
			contentH += TITLE_H + rows(stacks.size()) * CELL + GAP;
		}
	}

	private static int rows(int n) {
		return Math.max(1, (n + COLS - 1) / COLS);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		g.fill(0, 0, width, height, 0x90000000);
		g.fill(px, py, px + pw, py + ph, Theme.PANEL);
		g.outline(px, py, pw, ph, Theme.BORDER);
		super.extractRenderState(g, mx, my, pt);
		int top = py + 26;
		int bottom = py + ph - 6;
		if (pages.isEmpty()) {
			String msg = module.store().pages().isEmpty() ? "Open your ender chest and backpacks once"
					: "Nothing matches \"" + query + "\"";
			g.centeredText(font, msg, px + pw / 2, top + 20, Theme.TEXT_DIM);
			return;
		}
		g.enableScissor(px + 1, top, px + pw - 1, bottom);
		int y = top - Math.round(scroll);
		ItemStack hover = null;
		for (Page p : pages) {
			g.text(font, p.title() + (p.matches() > 0 ? "  (" + p.matches() + ")" : ""), px + 8, y + 2, Theme.ACCENT, true);
			y += TITLE_H;
			for (int i = 0; i < p.stacks().size(); i++) {
				int x = px + 8 + (i % COLS) * CELL;
				int sy = y + (i / COLS) * CELL;
				if (sy + CELL < top || sy > bottom) {
					continue;
				}
				g.fill(x, sy, x + CELL - 1, sy + CELL - 1, 0xFF2A2A2A);
				ItemStack st = p.stacks().get(i);
				g.item(st, x + 1, sy + 1);
				g.itemDecorations(font, st, x + 1, sy + 1);
				if (!query.isEmpty()) {
					if (i < p.match().length && p.match()[i]) {
						g.outline(x - 1, sy - 1, CELL + 1, CELL + 1, Theme.ACCENT);
					} else {
						g.fill(x, sy, x + CELL - 1, sy + CELL - 1, 0xA0000000);
					}
				}
				if (mx >= x && mx < x + CELL - 1 && my >= sy && my < sy + CELL - 1 && my >= top && my < bottom) {
					hover = st;
				}
			}
			y += rows(p.stacks().size()) * CELL + GAP;
		}
		g.disableScissor();
		if (hover != null) {
			g.setComponentTooltipForNextFrame(font, Screen.getTooltipFromItem(minecraft, hover), mx, my);
		}
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		int view = ph - 32;
		scroll = (float) Math.max(0, Math.min(Math.max(0, contentH - view), scroll - sy * 24));
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Pages shown after the search (smoke test). */
	public int pagesShownForTest() {
		return pages.size();
	}

	public void searchForTest(String text) {
		search.setValue(text);
	}
}
