package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.qol.StorageStore;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Storage overview: every ender chest page and backpack you open is remembered (per profile).
 * /polychrome storage opens a screen with all of them and a search; /polychrome storage
 * &lt;words&gt; says in chat which page holds an item.
 */
public final class StorageModule extends Module implements TickListener {
	private final Map<String, StorageStore> profiles = new HashMap<>();
	/** Item stacks seen this session per page (for real icons); pages from disk use item ids. */
	private final Map<String, List<ItemStack>> stacks = new HashMap<>();
	private int ticks;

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
	public void onTick(Minecraft mc) {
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
		for (Slot s : cs.getMenu().slots) {
			if (s.container instanceof Inventory || !s.hasItem()) {
				continue;
			}
			ItemStack st = s.getItem();
			String id = id(st);
			String name = TextUtil.clean(st.getHoverName().getString());
			if (id.isEmpty() && (name.isBlank() || isButton(name))) {
				continue; // glass panes and page buttons
			}
			items.add(new StorageStore.Item(id, name, st.getCount()));
			copies.add(st.copy());
		}
		store().put(title, items, System.currentTimeMillis());
		stacks.put(title, copies);
		ConfigManager.markDirty();
	}

	private static boolean isButton(String name) {
		return name.equals("Next Page") || name.equals("Previous Page") || name.equals("Go Back") || name.equals("Close")
				|| name.startsWith("Page ") || name.equals("Ender Chest") || name.equals("Backpack");
	}

	static String id(ItemStack st) {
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
