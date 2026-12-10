package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.ItemStacks;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.qol.StorageStore;
import dev.senlxng.skyblockmod.qol.StoragePages;
import dev.senlxng.skyblockmod.ui.StorageGrid;
import dev.senlxng.skyblockmod.ui.StorageOverlay;
import dev.senlxng.skyblockmod.ui.StorageScreen;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Storage overview: every ender chest page and backpack you open is remembered (per profile).
 * /polychrome storage opens a screen with all of them and a search; /polychrome storage
 * &lt;words&gt; says in chat which page holds an item. 0.5.17: the overview shows every page side
 * by side, sized to fit the screen, and an open ender chest page / backpack / the Storage menu
 * shows your other pages next to it (read-only: what you saw last time). 0.5.21: replaced by the big
 * storage view ({@link StorageOverlay}): all pages in a grid on one screen, the open one live, click to open
 * another, like other SkyBlock mods.
 */
public final class StorageModule extends Module implements TickListener, ScreenListener {
	private final BooleanSetting big = add(new BooleanSetting(
			"big_view", "Big storage view", "Ender chest pages, backpacks and the Storage menu fill the screen with all your pages; click one to open it", true));
	private final KeySetting openKey = add(new KeySetting(
			"open_key", "Open key", "Opens the storage overview (all pages side by side) while playing", KeySetting.NONE));
	/** Changes whenever a page's items change (the side view rebuilds then). */
	private int version;
	private boolean keyWasDown;
	private final Map<String, StorageStore> profiles = new HashMap<>();
	/** Item stacks seen this session per page (for real icons); pages from disk use item ids. */
	private final Map<String, List<ItemStack>> stacks = new HashMap<>();
	private int ticks;
	/** Big view setting as last applied (a change re-opens the storage menu's layout). */
	private boolean bigApplied = true;

	public StorageModule() {
		super("storage", "Storage Overview", "Remembers your ender chest and backpacks; /polychrome storage shows and searches them",
				Category.UTILITIES);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public void saveData(JsonObject out) {
		JsonObject o = new JsonObject();
		profiles.forEach((k, v) -> o.add(k, v.toJson()));
		out.add("profiles", o);
	}

	@Override
	public void loadData(JsonObject in) {
		profiles.clear();
		if (in.has("profiles") && in.get("profiles").isJsonObject()) {
			for (var e : in.getAsJsonObject("profiles").entrySet()) {
				StorageStore s = new StorageStore();
				s.fromJson(e.getValue());
				profiles.put(e.getKey(), s);
			}
		}
	}

	public StorageStore store() {
		String p = SkyblockContext.profile();
		return profiles.computeIfAbsent(p == null || p.isEmpty() ? "default" : p, k -> new StorageStore());
	}

	/** Stacks seen this session for a page, or null. */
	public List<ItemStack> stacksFor(String title) {
		return stacks.get(title);
	}

	@Override
	protected void onDisable() {
		if (StorageOverlay.active != null) {
			StorageOverlay.active.detach();
		}
	}

	/** "Normal view" / "Big storage view" buttons. */
	public void setBigView(boolean on) {
		big.set(on);
	}

	@Override
	public void onTick(Minecraft mc) {
		if (big.get() != bigApplied) {
			bigApplied = big.get();
			Screen sc = mc.gui.screen();
			if (sc instanceof AbstractContainerScreen<?> && StoragePages.bigView(TextUtil.clean(sc.getTitle().getString()))) {
				if (!bigApplied && StorageOverlay.active != null) {
					StorageOverlay.active.detach();
				}
				sc.resize(sc.width, sc.height); // lays the menu out again in the other view
			}
		}
		if (openKey.isBound()) {
			boolean down = mc.gui.screen() == null && openKey.isDown(mc.getWindow());
			if (down && !keyWasDown) {
				mc.gui.setScreen(new StorageScreen(this));
			}
			keyWasDown = down;
		}
		if (++ticks % 20 != 0 || !(mc.gui.screen() instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		String title = TextUtil.clean(cs.getTitle().getString());
		if (StorageStore.isStorage(title)) {
			readPage(cs, title);
		}
	}

	/** Remembers what's on this page (also the smoke test's way in). */
	public void readPage(AbstractContainerScreen<?> cs, String title) {
		List<StorageStore.Item> items = new ArrayList<>();
		List<ItemStack> copies = new ArrayList<>();
		int firstRow = -1;
		int lastRow = -1;
		int index = 0;
		for (Slot s : cs.getMenu().slots) {
			if (s.container instanceof Inventory) {
				continue;
			}
			int slot = index++;
			if (s.hasItem()) {
				ItemStack st = s.getItem();
				String id = id(st);
				String name = TextUtil.clean(st.getHoverName().getString());
				if (id.isEmpty() && (name.isBlank() || StoragePages.isButton(name))) {
					continue; // glass panes and page buttons: not storage
				}
				items.add(new StorageStore.Item(id, name, st.getCount(), slot));
				copies.add(st.copy());
			}
			// an item or an empty slot = storage space
			if (firstRow < 0) {
				firstRow = slot / 9;
			}
			lastRow = slot / 9;
		}
		List<StorageStore.Item> before = store().pages().get(title);
		store().put(title, items, firstRow, lastRow, System.currentTimeMillis());
		stacks.put(title, copies);
		if (!items.equals(before)) {
			version++;
			ConfigManager.markDirty();
		}
	}

	/**
	 * Pages for the side-by-side view, the {@code query} matches marked ("" = no search), every
	 * page except {@code skip} (the one that's open; may be null).
	 */
	public List<StorageGrid.Page> gridPages(String query, String skip) {
		return gridPages(query, skip, true);
	}

	/** Same; {@code fold} = leave out pages without a match while searching (the big view keeps them, dimmed). */
	public List<StorageGrid.Page> gridPages(String query, String skip, boolean fold) {
		List<StorageGrid.Page> out = new ArrayList<>();
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		var db = ItemRepository.db();
		for (var e : store().pages().entrySet()) {
			String title = e.getKey();
			if (title.equals(skip)) {
				continue;
			}
			List<StorageStore.Item> items = e.getValue();
			List<ItemStack> seen = stacks.get(title);
			ItemStack[] st = new ItemStack[items.size()];
			boolean[] match = new boolean[items.size()];
			int matches = 0;
			for (int i = 0; i < items.size(); i++) {
				StorageStore.Item it = items.get(i);
				ItemStack s = seen != null && i < seen.size() ? seen.get(i)
						: it.id().isEmpty() ? ItemStack.EMPTY : ItemStacks.forId(db, it.id(), it.count());
				st[i] = s == null || s.isEmpty() ? new ItemStack(Items.PAPER) : s;
				match[i] = !q.isEmpty() && (it.name() + " " + it.id().replace('_', ' ')).toLowerCase(Locale.ROOT).contains(q);
				if (match[i]) {
					matches++;
				}
			}
			if (fold && !q.isEmpty() && matches == 0) {
				continue; // a search folds away pages without a match
			}
			int[] cells = store().cells(title);
			out.add(new StorageGrid.Page(title, matches > 0 ? title + " (" + matches + ")" : title, st,
					java.util.Arrays.copyOfRange(cells, 1, cells.length), cells[0], match, matches));
		}
		return out;
	}

	/** Changes whenever a remembered page changes. */
	public int version() {
		return version;
	}

	// ------------------------------------------------------------------ big storage view

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (!(screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen cs)) {
			return;
		}
		String title = TextUtil.clean(cs.getTitle().getString());
		if (!StoragePages.bigView(title)) {
			return;
		}
		if (title.equalsIgnoreCase("Storage") && store().pages().isEmpty()) {
			return; // nothing remembered yet: the menu itself is the only way to your pages
		}
		if (big.get()) {
			StorageOverlay.attach(mc, cs, title, this);
		} else {
			StorageOverlay.attachToggle(mc, cs, () -> setBigView(true));
		}
	}

	public static String id(ItemStack st) {
		CustomData data = st.get(DataComponents.CUSTOM_DATA);
		return data == null || data.isEmpty() ? "" : data.copyTag().getStringOr("id", "");
	}

	/** Chat lines for /polychrome storage &lt;words&gt;. */
	public List<String> searchReport(String words) {
		List<String> out = new ArrayList<>();
		List<StorageStore.Hit> hits = store().search(words);
		if (store().pages().isEmpty()) {
			out.add("Nothing remembered yet: open your ender chest pages and backpacks once.");
			return out;
		}
		if (hits.isEmpty()) {
			out.add("\"" + words + "\" isn't in the " + store().pages().size() + " pages Polychrome has seen.");
			return out;
		}
		out.add("Found \"" + words + "\":");
		for (int i = 0; i < hits.size() && i < 12; i++) {
			StorageStore.Hit h = hits.get(i);
			out.add("  " + h.page() + ": " + h.item().name() + (h.item().count() > 1 ? " x" + h.item().count() : ""));
		}
		if (hits.size() > 12) {
			out.add("  ... and " + (hits.size() - 12) + " more");
		}
		return out;
	}
}
