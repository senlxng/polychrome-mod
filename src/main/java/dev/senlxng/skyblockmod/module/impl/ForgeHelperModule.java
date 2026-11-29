package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.forge.ForgeFlips;
import dev.senlxng.skyblockmod.forge.ForgeHelperView;
import dev.senlxng.skyblockmod.itemlist.CraftCost;
import dev.senlxng.skyblockmod.itemlist.ItemListOverlay;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.RawCraftCost;
import dev.senlxng.skyblockmod.itemlist.Recipe;
import dev.senlxng.skyblockmod.itemlist.SkyItem;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.ContainerAccess;
import dev.senlxng.skyblockmod.ui.ForgeScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Forge Helper: which Forge item is best to make from raw materials and sell. Around the Forge
 * menu (and in {@code /polychrome forge}): tabs and a sort button on top (max profit, profit per
 * hour, what you can afford, shortest / longest, cheapest), the list on the left, and on the right
 * the selected item's raw cost, the cost of buying its direct parts, what it sells for, profit,
 * forge time (with your Quick Forge level) and a calculator for how many to make.
 *
 * <p>Raw cost breaks every crafted / forged part down to raw materials ({@link RawCraftCost}).
 * Recipes come from the NEU repo, prices from Item Prices. Forge items seen in Forge menus are
 * learned and added. Only shows numbers; never clicks or starts a forge.
 */
public final class ForgeHelperModule extends Module implements TickListener, ScreenListener {
	private final BooleanSetting inMenu = add(new BooleanSetting(
			"in_menu", "Around the Forge menu", "Show the helper's panels around the Forge menu", true));
	private final dev.senlxng.skyblockmod.module.setting.ChoiceSetting quickForge = add(
			new dev.senlxng.skyblockmod.module.setting.ChoiceSetting("quick_forge", "Quick Forge",
					"Forge times with the HOTM perk that makes the Forge faster (-30% when maxed)", 0,
					"From my HOTM (else maxed)", "Maxed (-30%)", "Off"));
	private final BooleanSetting hideList = add(new BooleanSetting(
			"hide_item_list", "Hide the item list there", "The item list makes room for the helper in the Forge menu", true));

	private final Set<String> learned = new LinkedHashSet<>();
	private final Set<String> checking = new LinkedHashSet<>();
	private List<ForgeFlips.Row> rows = List.of();
	private final Map<String, List<dev.senlxng.skyblockmod.forge.RecipeTree.Line>> treeCache = new HashMap<>();
	private final Map<String, double[]> costCache = new HashMap<>();
	private final Set<String> bookmarks = new LinkedHashSet<>();
	private boolean onlyCanMake;
	private int leftWidth = 120;
	private int rightWidth = 136;
	private int pricesSeen = -1;
	private int ticks;
	private ForgeHelperView overlay;
	private Screen overlayScreen;
	private ForgeHelperView screenView;

	private final ForgeHelperView.Source source = new ForgeHelperView.Source() {
		@Override
		public List<ForgeFlips.Row> rows() {
			return rows;
		}

		@Override
		public double purse() {
			return SkyblockContext.purse();
		}

		@Override
		public int quickForge() {
			return quickForgeLevel();
		}

		@Override
		public int hotmTier() {
			return ModuleManager.byId("hotm") instanceof HotmModule h && h.isEnabled() ? h.treeForTest().tier : -1;
		}

		@Override
		public Set<String> bookmarks() {
			return bookmarks;
		}

		@Override
		public void toggleBookmark(String id) {
			if (!bookmarks.remove(id)) {
				bookmarks.add(id);
			}
			ConfigManager.markDirty();
		}

		@Override
		public boolean onlyCanMake() {
			return onlyCanMake;
		}

		@Override
		public void setOnlyCanMake(boolean v) {
			onlyCanMake = v;
			ConfigManager.markDirty();
		}

		@Override
		public Recipe recipe(String id) {
			return dev.senlxng.skyblockmod.forge.RecipeTree.recipeFor(id, ForgeHelperModule::recipes, ItemValue::buyById);
		}

		@Override
		public List<dev.senlxng.skyblockmod.forge.RecipeTree.Line> tree(String id) {
			return treeCache.computeIfAbsent(id, k ->
					dev.senlxng.skyblockmod.forge.RecipeTree.of(k, ForgeHelperModule::recipes, ItemValue::buyById));
		}

		@Override
		public double[] costs(String id) {
			return costCache.computeIfAbsent(id, k -> {
				RawCraftCost.Result r = RawCraftCost.of(k, ForgeHelperModule::recipes, ItemValue::buyById, false);
				return new double[] {r == null || r.parts().isEmpty() ? Double.NaN : r.cost(), ItemValue.buyById(k)};
			});
		}

		@Override
		public int leftWidth() {
			return leftWidth;
		}

		@Override
		public int rightWidth() {
			return rightWidth;
		}

		@Override
		public void saveWidths(int left, int right) {
			leftWidth = left;
			rightWidth = right;
			ConfigManager.markDirty();
		}
	};

	public ForgeHelperModule() {
		super("forge_helper", "Forge Helper", "What's most profitable to forge from raw materials, sorted, with a calculator",
				Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		if (ItemListOverlay.hiddenOn == overlayScreen) {
			ItemListOverlay.hiddenOn = null;
		}
		overlay = null;
		overlayScreen = null;
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		learned.forEach(a::add);
		out.add("learned", a);
		JsonArray b = new JsonArray();
		bookmarks.forEach(b::add);
		out.add("bookmarks", b);
		out.addProperty("only_can_make", onlyCanMake);
		out.addProperty("left_width", leftWidth);
		out.addProperty("right_width", rightWidth);
	}

	@Override
	public void loadData(JsonObject in) {
		learned.clear();
		if (in.has("learned") && in.get("learned").isJsonArray()) {
			for (JsonElement e : in.getAsJsonArray("learned")) {
				learned.add(e.getAsString());
			}
		}
		bookmarks.clear();
		if (in.has("bookmarks") && in.get("bookmarks").isJsonArray()) {
			for (JsonElement e : in.getAsJsonArray("bookmarks")) {
				bookmarks.add(e.getAsString());
			}
		}
		onlyCanMake = in.has("only_can_make") && in.get("only_can_make").getAsBoolean();
		leftWidth = in.has("left_width") ? in.get("left_width").getAsInt() : 120;
		rightWidth = in.has("right_width") ? in.get("right_width").getAsInt() : 136;
	}

	static boolean isForgeMenu(Screen s) {
		if (!(s instanceof AbstractContainerScreen<?>)) {
			return false;
		}
		String t = s.getTitle().getString();
		return t.contains("Forge") || t.equals("Refine Ore") || t.equals("Item Casting");
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (!inMenu.get() || !isForgeMenu(screen)) {
			return;
		}
		AbstractContainerScreen<?> cs = (AbstractContainerScreen<?>) screen;
		ForgeHelperView v = overlay != null && overlayScreen == screen ? overlay : new ForgeHelperView(mc.font, source);
		overlay = v;
		overlayScreen = screen;
		if (hideList.get()) {
			ItemListOverlay.hiddenOn = screen;
		}
		v.layout(mc.font, width, height, ContainerAccess.leftPos(cs), ContainerAccess.topPos(cs),
				ContainerAccess.imageWidth(cs), ContainerAccess.imageHeight(cs));
		Screens.getWidgets(screen).add(v.amount);
		ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> {
			if (!isEnabled()) {
				return;
			}
			boolean ownTip = v.render(g, mc.font, mx, my);
			// The menu's own item tooltip was drawn before the panels: draw it again, on top
			var hovered = ContainerAccess.hoveredSlot(cs);
			if (!ownTip && v.visible() && hovered != null && hovered.hasItem() && cs.getMenu().getCarried().isEmpty()) {
				dev.senlxng.skyblockmod.ui.TooltipNow.item(g, mc.font, hovered.getItem(), mx, my);
			}
		});
		ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> {
			if (!isEnabled()) {
				return true;
			}
			if (v.overAmount(e.x(), e.y())) {
				s.setFocused(v.amount);
				v.amount.setFocused(true);
				v.amount.mouseClicked(e, false);
				return false;
			}
			if (v.amount.isFocused()) {
				v.amount.setFocused(false);
				s.setFocused(null);
			}
			return !v.click(e.x(), e.y(), e.button());
		});
		ScreenMouseEvents.allowMouseDrag(screen).register((s, e, dx, dy) -> !(isEnabled() && v.drag(e.x(), e.y())));
		ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> !(isEnabled() && v.release()));
		ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, sx, sy) ->
				!(isEnabled() && v.scroll(mx, my, sy != 0 ? sy : sx)));
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> {
			if (!isEnabled() || !v.amount.isFocused()) {
				return true;
			}
			if (e.isEscape() || e.key() == InputConstants.KEY_RETURN) {
				v.amount.setFocused(false);
				s.setFocused(null);
			} else {
				v.amount.keyPressed(e); // typing must not trigger inventory keys (E, Q, 1-9)
			}
			return false;
		});
		ScreenEvents.remove(screen).register(s -> {
			if (ItemListOverlay.hiddenOn == s) {
				ItemListOverlay.hiddenOn = null;
			}
		});
	}

	/** Opens the helper on its own (/polychrome forge). */
	public void openScreen(Minecraft mc) {
		screenView = new ForgeHelperView(mc.font, source);
		ticks = 19;
		mc.gui.setScreen(new ForgeScreen(screenView));
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean inForge = overlayScreen != null && mc.gui.screen() == overlayScreen;
		boolean inScreen = mc.gui.screen() instanceof ForgeScreen;
		if (!inForge && !inScreen) {
			if (overlayScreen != null && mc.gui.screen() != overlayScreen) {
				overlay = null;
				overlayScreen = null;
			}
			return;
		}
		if (inForge && ++ticks % 10 == 0) {
			learnFromMenu((AbstractContainerScreen<?>) overlayScreen);
		}
		if (inScreen) {
			ticks++;
		}
		if (ticks % 20 == 0 || PriceService.version() != pricesSeen) {
			pricesSeen = PriceService.version();
			rebuild();
		}
	}

	/** Items in Forge menus that have a forge recipe are added to the list. */
	private void learnFromMenu(AbstractContainerScreen<?> cs) {
		for (Slot slot : cs.getMenu().slots) {
			if (slot.container instanceof Inventory || !slot.hasItem()) {
				continue;
			}
			String id = id(slot.getItem());
			if (id != null && !ForgeFlips.KNOWN.contains(id) && !learned.contains(id) && checking.size() < 64) {
				checking.add(id);
			}
		}
		for (var it = checking.iterator(); it.hasNext(); ) {
			String id = it.next();
			ItemRepository.NeuResult r = ItemRepository.neu(id);
			if (r.status() == ItemRepository.Status.LOADING) {
				continue;
			}
			it.remove();
			if (r.status() == ItemRepository.Status.READY && forgeRecipe(r) != null && learned.add(id)) {
				ConfigManager.markDirty();
			}
		}
	}

	private static String id(ItemStack st) {
		CustomData data = st.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return null;
		}
		String id = data.copyTag().getStringOr("id", "");
		return id.isEmpty() ? null : id;
	}

	private static Recipe forgeRecipe(ItemRepository.NeuResult r) {
		for (Recipe rec : r.item().recipes()) {
			if ("forge".equals(rec.type())) {
				return rec;
			}
		}
		return null;
	}

	private static List<Recipe> recipes(String id) {
		ItemRepository.NeuResult r = ItemRepository.neu(id);
		return switch (r.status()) {
			case LOADING -> null;
			case READY -> r.item().recipes();
			default -> List.of();
		};
	}

	/** Works every known forge item out again (twice a second at most while the helper shows). */
	private void rebuild() {
		List<ForgeFlips.Row> out = new ArrayList<>();
		int qf = quickForgeLevel();
		List<String> ids = new ArrayList<>(ForgeFlips.KNOWN);
		for (String l : learned) {
			if (!ids.contains(l)) {
				ids.add(l);
			}
		}
		for (String id : ids) {
			ItemRepository.NeuResult r = ItemRepository.neu(id);
			if (r.status() != ItemRepository.Status.READY) {
				continue;
			}
			Recipe forge = forgeRecipe(r);
			if (forge == null) {
				continue;
			}
			RawCraftCost.Result raw = RawCraftCost.of(id, ForgeHelperModule::recipes, ItemValue::buyById, false);
			if (raw == null) {
				continue;
			}
			CraftCost.Result direct = CraftCost.of(forge, ItemValue::buyById);
			double buyParts = direct.unpriced() > 0 ? Double.NaN : direct.cost() / Math.max(1, forge.outputCount());
			SkyItem item = ItemRepository.db().byId(id);
			String name = item == null ? id : TextUtil.clean(item.name);
			// While some deeper recipes are still downloading, the cost so far is shown with "…"
			out.add(new ForgeFlips.Row(id, name, ForgeFlips.categoryOf(id), raw.parts().isEmpty() ? Double.NaN : raw.cost(),
					buyParts, ItemValue.sellById(id), ForgeFlips.withQuickForge(forge.durationSeconds(), qf), raw.unpriced(),
					raw.loading(), ForgeFlips.hotmNeeded(r.item().craftText())));
		}
		rows = out; // a new list: the view re-sorts
		treeCache.clear();
		costCache.clear();
	}


	/**
	 * The Quick Forge level the times use: your level from the HOTM menu (maxed, 20, until the
	 * menu has been read), always maxed, or none, by the setting.
	 */
	int quickForgeLevel() {
		return switch (quickForge.index()) {
			case 1 -> 20;
			case 2 -> 0;
			default -> {
				if (ModuleManager.byId("hotm") instanceof HotmModule h && h.isEnabled()) {
					var s = h.treeForTest().perks().get("quick forge");
					if (s != null) {
						yield s.level;
					}
				}
				yield 20;
			}
		};
	}

	// ------------------------------------------------------------------ smoke test

	public ForgeHelperView overlayForTest() {
		return overlay;
	}

	public int rowCount() {
		return rows.size();
	}

	public void rebuildNowForTest() {
		rebuild();
	}
}
