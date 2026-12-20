package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.itemlist.ItemListOverlay;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Spec 4.3: a searchable list of every SkyBlock item next to inventories and chests.
 * Click an item for its price and recipe. The toggle key (default O) hides or shows it.
 */
public final class ItemListModule extends Module implements TickListener, ScreenListener {
	private static final int KEY_O = com.mojang.blaze3d.platform.InputConstants.KEY_O;

	private final BooleanSetting visible = add(new BooleanSetting(
			"visible", "Show list", "Show the list next to inventories (the toggle key flips this)", true));
	private final KeySetting toggleKey = add(new KeySetting(
			"toggle_key", "Toggle key", "Shows or hides the list while an inventory is open", KEY_O));
	/** Highest value = "as wide as there is room for". */
	public static final int MAX_COLUMNS = 40;
	public static final int MIN_COLUMNS = 5;

	private final NumberSetting width = add(new NumberSetting(
			"width", "List width", "How many columns of items. You can also drag the list's left edge."
					+ " It never covers the inventory; the highest value fills all free space.",
			MAX_COLUMNS, MIN_COLUMNS, MAX_COLUMNS, 1, " columns"));
	private final dev.senlxng.skyblockmod.module.setting.ChoiceSetting visibility = add(new dev.senlxng.skyblockmod.module.setting.ChoiceSetting(
			"visibility", "When to show", "Always; only while you search (click the search box); or when the mouse"
					+ " touches the right edge of the screen", 0, "Always", "Only while searching", "Right screen edge"));
	private final NumberSetting iconScale = add(new NumberSetting(
			"icon_scale", "Icon Scale", "Bigger item icons (handy on small screens); fewer fit in the list", 1, 1, 2, 0.25, "x"));
	private final BooleanSetting fullTooltips = add(new BooleanSetting(
			"full_tooltips", "Full tooltips", "Hovering an item shows its in-game description"
					+ " (downloaded from the NEU item repo the first time, then cached)", true));
	private final BooleanSetting rarityBackgrounds = add(new BooleanSetting(
			"rarity_backgrounds", "Rarity colours", "Tint each slot with the item's rarity colour", true));

	private final BooleanSetting hideMenu = add(new BooleanSetting(
			"hide_menu", "Hide menu while searching", "While you type in the search box, the chest or inventory"
					+ " behind is covered so the list is easy to read", true));
	private final KeySetting compareKey = add(new KeySetting(
			"compare_key", "Compare key", "Press on one item, then on another (in the list or any menu)"
					+ " to compare their stats and value side by side", com.mojang.blaze3d.platform.InputConstants.KEY_C));

	public ItemListModule() {
		super("item_list", "Item List",
				"Every SkyBlock item next to your inventory, with search, prices and recipes", Category.ITEMS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		ItemRepository.start();
	}

	@Override
	protected void onDisable() {
		ItemRepository.stop();
		ItemListOverlay.reset();
	}

	@Override
	public void onTick(Minecraft mc) {
		ItemRepository.tick();
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		ItemListOverlay.attach(mc, screen, this);
	}

	public boolean listVisible() {
		return visible.get();
	}

	public void toggleListVisible() {
		visible.set(!visible.get());
	}

	public int visibilityMode() {
		return visibility.index();
	}

	public double iconScale() {
		return iconScale.get();
	}

	public int toggleKey() {
		return toggleKey.get();
	}

	public int widthColumns() {
		return width.getInt();
	}

	public void setWidthColumns(int columns) {
		width.set(columns);
	}

	public boolean fullTooltips() {
		return fullTooltips.get();
	}

	public boolean hideMenuWhileSearching() {
		return hideMenu.get();
	}

	public int compareKey() {
		return compareKey.isBound() ? compareKey.get() : -2;
	}

	public boolean rarityBackgrounds() {
		return rarityBackgrounds.get();
	}
}
