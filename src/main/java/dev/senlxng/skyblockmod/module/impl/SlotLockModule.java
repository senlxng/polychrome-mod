package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.HudListener;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.ui.ContainerAccess;
import dev.senlxng.skyblockmod.utilities.SlotLock;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * Slot Locker: hover a slot of your inventory and press the lock key (L) to lock it. A locked
 * slot has a padlock on it, and the item in it can't be dropped (Q, Ctrl+Q, or dragging it out of
 * the window), moved, shift-clicked or swapped, so a mis-click can't lose it. Press the key on it
 * again to unlock. It only blocks things you do yourself; it never clicks for you.
 */
public final class SlotLockModule extends Module implements ScreenListener, TickListener, HudListener {
	private static final int KEY_L = 76;
	private static final int GOLD = 0xFFFFC832;
	private static final int GOLD_DARK = 0xFF8A6A10;

	private final KeySetting key = add(new KeySetting(
			"key", "Lock key", "Press over a slot in your inventory to lock or unlock it", KEY_L));
	private final BooleanSetting messages = add(new BooleanSetting(
			"messages", "Show a message", "Show \"Slot locked\" above the hotbar when an action is blocked", true));
	private final BooleanSetting hotbar = add(new BooleanSetting(
			"hotbar", "Padlocks on the hotbar", "Draw the padlock on locked hotbar slots while playing", true));

	public SlotLockModule() {
		super("slot_lock", "Slot Locker",
				"Lock inventory slots so their items can't be dropped or moved (press L over a slot)", Category.UTILITIES);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		SlotLock.enabled = true;
	}

	@Override
	protected void onDisable() {
		SlotLock.enabled = false;
	}

	@Override
	public void saveData(JsonObject out) {
		out.addProperty("locked", SlotLock.mask());
	}

	@Override
	public void loadData(JsonObject in) {
		if (in.has("locked") && in.get("locked").isJsonPrimitive()) {
			try {
				SlotLock.setMask(in.get("locked").getAsLong());
			} catch (NumberFormatException ignored) {
				// broken value: start with nothing locked
			}
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		SlotLock.messages = messages.get();
		SlotLock.tick(mc);
	}

	// ------------------------------------------------------------------ inventory screens

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (!(screen instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> {
			if (!key.isBound() || e.key() != key.get() || typing(cs)) {
				return true;
			}
			Slot hovered = ContainerAccess.hoveredSlot(cs);
			if (hovered == null || !(hovered.container instanceof Inventory)) {
				return true;
			}
			SlotLock.toggle(hovered.getContainerSlot());
			return false;
		});
		ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> drawLocks(cs, g));
	}

	/** Typing in a text box (the item list search, an anvil's name): the key is a letter there. */
	private static boolean typing(AbstractContainerScreen<?> cs) {
		return cs.getFocused() instanceof EditBox box && box.isFocused();
	}

	private void drawLocks(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		if (!SlotLock.any()) {
			return;
		}
		int left = ContainerAccess.leftPos(screen);
		int top = ContainerAccess.topPos(screen);
		List<Slot> slots = screen.getMenu().slots;
		for (int i = 0; i < slots.size(); i++) {
			Slot slot = slots.get(i);
			if (slot.container instanceof Inventory && slot.isActive() && SlotLock.locked(slot.getContainerSlot())) {
				int x = left + slot.x;
				int y = top + slot.y;
				g.fill(x, y, x + 16, y + 16, 0x66000000);
				padlock(g, x + 9, y + 1);
			}
		}
	}

	// ------------------------------------------------------------------ hotbar

	@Override
	public void onHud(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (!hotbar.get() || (SlotLock.mask() & 0x1FFL) == 0) {
			return;
		}
		int x0 = g.guiWidth() / 2 - 91 + 3;
		int y0 = g.guiHeight() - 19;
		for (int i = 0; i < 9; i++) {
			if (SlotLock.locked(i)) {
				padlock(g, x0 + i * 20 + 9, y0 + 1);
			}
		}
	}

	/** A small padlock, 6 wide and 9 tall, with its top-left corner at (x, y). */
	private static void padlock(GuiGraphicsExtractor g, int x, int y) {
		g.fill(x + 1, y, x + 5, y + 1, GOLD); // shackle
		g.fill(x + 1, y + 1, x + 2, y + 4, GOLD);
		g.fill(x + 4, y + 1, x + 5, y + 4, GOLD);
		g.fill(x, y + 3, x + 6, y + 9, GOLD_DARK); // body with a dark edge
		g.fill(x + 1, y + 4, x + 5, y + 8, GOLD);
		g.fill(x + 2, y + 5, x + 4, y + 7, GOLD_DARK); // keyhole
	}
}
