package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.module.impl.StorageModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * Storage overview: every remembered ender chest page and backpack side by side, each in its own
 * small window with the items where they really are, sized so they all fit the screen (0.5.17;
 * it scrolls only when even the smallest size can't fit). Type to search: matches light up, the
 * rest dims, pages without a match fold away. Hover an item for its tooltip.
 */
public final class StorageScreen extends Screen {
	private final StorageModule module;
	private final StorageGrid grid = new StorageGrid();
	private EditBox search;
	private String query = "";

	public StorageScreen(StorageModule module) {
		super(Component.literal("Storage overview"));
		this.module = module;
	}

	@Override
	protected void init() {
		int w = Math.min(220, width - 16);
		search = new EditBox(font, (width - w) / 2, 6, w, 14, Component.literal("Search storage"));
		search.setHint(Component.literal("Search your storage"));
		search.setValue(query);
		search.setResponder(t -> {
			query = t.trim().toLowerCase(Locale.ROOT);
			build();
		});
		addRenderableWidget(search);
		setInitialFocus(search);
		build();
	}

	private void build() {
		grid.set(module.gridPages(query, null), 8, 26, width - 16, height - 32, 0.5f, 1.5f, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		g.fill(0, 0, width, height, 0xB0000000);
		super.extractRenderState(g, mx, my, pt);
		if (grid.pageCount() == 0) {
			String msg = module.store().pages().isEmpty() ? "Open your ender chest pages and backpacks once"
					: "Nothing matches \"" + query + "\"";
			g.centeredText(font, msg, width / 2, height / 2, Theme.TEXT_DIM);
			return;
		}
		ItemStack hover = grid.draw(g, font, mx, my, !query.isEmpty());
		if (hover != null) {
			g.setComponentTooltipForNextFrame(font, Screen.getTooltipFromItem(minecraft, hover), mx, my);
		}
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		return grid.scroll(mx, my, sy) || super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Pages shown after the search (smoke test). */
	public int pagesShownForTest() {
		return grid.pageCount();
	}

	public void searchForTest(String text) {
		search.setValue(text);
	}
}
