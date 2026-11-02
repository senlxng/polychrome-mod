package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.itemfind.ItemQuery;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.ContainerAccess;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Highlights items you're looking for in any open menu, chest, backpack or your inventory.
 * Set it with {@code /polychrome find <words>} (commas for several: "hyperion, wither"),
 * clear it with {@code /polychrome find}. Name and lore are searched.
 *
 * <p>Each slot remembers the item it last checked, so the text is only read again when the
 * item changes (Hypixel sends new item objects when a menu updates).
 */
public final class ItemFinderModule extends Module implements ScreenListener {
	private static final int MAX_SLOTS = 200;

	private final ColorSetting color = add(new ColorSetting(
			"color", "Colour", "Colour of the highlight", 0xFF3CE6FF));
	private final BooleanSetting searchLore = add(new BooleanSetting(
			"lore", "Search lore", "Also match words in the item's description", true));
	private final BooleanSetting follow = add(new BooleanSetting(
			"follow", "Follow the item list search", "What you type in the item list's search box lights up in your inventory and chests too", true));
	private final BooleanSetting dimOthers = add(new BooleanSetting(
			"dim", "Dim the rest", "Darken items that don't match", false));

	private ItemQuery query = new ItemQuery("");
	/** The item list search, as a query (rebuilt when its text changes). */
	private ItemQuery listQuery = new ItemQuery("");
	private int version;
	private final ItemStack[] checked = new ItemStack[MAX_SLOTS];
	private final boolean[] hit = new boolean[MAX_SLOTS];
	private final int[] checkedVersion = new int[MAX_SLOTS];
	private final List<String> lore = new ArrayList<>();
	private int lastMatches;

	public ItemFinderModule() {
		super("item_finder", "Item Finder",
				"Highlights items matching /polychrome find <words> in menus and your inventory", Category.ITEMS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		java.util.Arrays.fill(checked, null);
	}

	public String queryText() {
		return query.text();
	}

	public void setQuery(String text) {
		query = new ItemQuery(text);
		version++;
		ConfigManager.markDirty();
	}

	@Override
	public void saveData(JsonObject out) {
		out.addProperty("query", query.text());
	}

	@Override
	public void loadData(JsonObject in) {
		query = new ItemQuery(in.has("query") ? in.get("query").getAsString() : "");
		version++;
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (screen instanceof AbstractContainerScreen<?> cs) {
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> render(cs, g));
		}
	}

	private void render(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		ItemQuery q = active();
		if (!isEnabled() || q.isEmpty()) {
			lastMatches = 0;
			return;
		}
		int left = ContainerAccess.leftPos(screen);
		int top = ContainerAccess.topPos(screen);
		int c = color.get() | 0xFF000000;
		int fill = (c & 0x00FFFFFF) | 0x50000000;
		boolean dim = dimOthers.get();
		int matches = 0;
		List<Slot> slots = screen.getMenu().slots;
		for (int i = 0; i < slots.size() && i < MAX_SLOTS; i++) {
			Slot slot = slots.get(i);
			if (!slot.isActive()) {
				continue;
			}
			ItemStack stack = slot.getItem();
			boolean match = !stack.isEmpty() && matches(i, stack);
			int x = left + slot.x;
			int y = top + slot.y;
			if (match) {
				matches++;
				g.fill(x, y, x + 16, y + 16, fill);
				g.outline(x - 1, y - 1, 18, 18, c);
			} else if (dim && !stack.isEmpty()) {
				g.fill(x, y, x + 16, y + 16, 0xA0000000);
			}
		}
		lastMatches = matches;
	}

	private boolean matches(int i, ItemStack stack) {
		if (checked[i] == stack && checkedVersion[i] == version) {
			return hit[i];
		}
		checked[i] = stack;
		checkedVersion[i] = version;
		hit[i] = test(stack);
		return hit[i];
	}

	/**
	 * The search in use: /polychrome find when you've set one, else the item list's search box
	 * while it has text (and that setting is on; "@" filters only apply to the item list).
	 */
	private ItemQuery active() {
		if (!query.isEmpty()) {
			return query;
		}
		String t = follow.get() ? dev.senlxng.skyblockmod.itemlist.ItemListOverlay.query().trim() : "";
		if (t.isEmpty() || t.startsWith("@")) {
			if (!listQuery.isEmpty()) {
				listQuery = new ItemQuery("");
				version++;
			}
			return query;
		}
		if (!t.equals(listQuery.text())) {
			listQuery = new ItemQuery(t);
			version++;
		}
		return listQuery;
	}

	/** True if the stack matches the current search (name, and lore if that setting is on). */
	public boolean test(ItemStack stack) {
		lore.clear();
		if (searchLore.get()) {
			ItemLore l = stack.get(DataComponents.LORE);
			if (l != null) {
				for (Component line : l.lines()) {
					lore.add(TextUtil.clean(line.getString()));
				}
			}
		}
		return active().matches(TextUtil.clean(stack.getHoverName().getString()), lore);
	}

	/** Matching slots the last time a menu was drawn (smoke test). */
	public int lastMatches() {
		return lastMatches;
	}
}
