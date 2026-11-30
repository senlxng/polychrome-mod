package dev.senlxng.skyblockmod.utilities;

import dev.senlxng.skyblockmod.config.ConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * State of the Slot Locker: which inventory slots are locked, and the check the click mixin asks.
 * Locked slots can't be dropped (Q, Ctrl+Q, dragging out of a window), moved, shift-clicked or
 * swapped. It only ever blocks something you did; it never does anything for you.
 */
public final class SlotLock {
	/** Set by the module while it's on. The mixin looks at this first, so it costs nothing when off. */
	public static volatile boolean enabled;
	public static boolean messages = true;
	private static volatile long mask;
	private static long lastNotice;
	/** How many actions were blocked (smoke test). */
	public static int blocked;

	private SlotLock() {
	}

	public static long mask() {
		return mask;
	}

	public static void setMask(long m) {
		mask = SlotLockRules.clean(m);
	}

	public static boolean locked(int slot) {
		return SlotLockRules.isLocked(mask, slot);
	}

	public static boolean any() {
		return mask != 0;
	}

	/** Locks or unlocks a slot; returns true if it is locked now. */
	public static boolean toggle(int slot) {
		mask = SlotLockRules.toggle(mask, slot);
		ConfigManager.markDirty();
		return locked(slot);
	}

	public static void clear() {
		mask = 0;
		ConfigManager.markDirty();
	}

	/** Asked by the click mixin for every container click. True = stop it. */
	public static boolean blocksInput(int containerId, int slotId, int button, ContainerInput input, Player player) {
		long m = mask;
		if (!enabled || m == 0 || player == null) {
			return false;
		}
		AbstractContainerMenu menu = player.containerMenu;
		if (menu == null || menu.containerId != containerId) {
			return false;
		}
		boolean block;
		if (input == ContainerInput.PICKUP_ALL) {
			block = pickupAllWouldTakeLocked(m, menu, player);
		} else {
			boolean inventory = false;
			int containerSlot = -1;
			if (slotId >= 0 && slotId < menu.slots.size()) {
				Slot s = menu.slots.get(slotId);
				if (s.container instanceof Inventory) {
					inventory = true;
					containerSlot = s.getContainerSlot();
				}
			}
			block = SlotLockRules.blocksClick(m, inventory, containerSlot, input.id(), button);
		}
		if (block) {
			notice("Slot locked (press the lock key over it to unlock)");
		}
		return block;
	}

	/** Double-click gathers every matching item into your hand: not while a locked slot has one. */
	private static boolean pickupAllWouldTakeLocked(long m, AbstractContainerMenu menu, Player player) {
		ItemStack carried = menu.getCarried();
		if (carried.isEmpty()) {
			return false;
		}
		Inventory inv = player.getInventory();
		for (int i = 0; i < SlotLockRules.SLOTS; i++) {
			if (SlotLockRules.isLocked(m, i) && i < inv.getContainerSize()) {
				ItemStack s = inv.getItem(i);
				if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, carried)) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Asked by the drop mixin (Q / Ctrl+Q with no screen open) before the held item is dropped.
	 * True = stop it. The mixin runs while the game reads its keys, before any tick listener.
	 */
	public static boolean blocksDrop(Player player) {
		if (!enabled || mask == 0 || player == null) {
			return false;
		}
		boolean block = SlotLockRules.blocksDrop(mask, player.getInventory().getSelectedSlot());
		if (block) {
			notice("Slot locked: the item can't be dropped");
		}
		return block;
	}

	private static void notice(String text) {
		blocked++;
		long now = System.currentTimeMillis();
		Minecraft mc = Minecraft.getInstance();
		if (messages && mc.player != null && now - lastNotice > 700) {
			lastNotice = now;
			mc.player.sendOverlayMessage(Component.literal(text));
		}
	}
}
