package dev.senlxng.skyblockmod.utilities;

/**
 * The rules of the Slot Locker, pure Java. Locked slots are a bit mask over the player
 * inventory's own slot numbers: 0-8 hotbar, 9-35 backpack, 36-39 armor, 40 off-hand.
 */
public final class SlotLockRules {
	/** Click types, as in Minecraft's ContainerInput ids. */
	public static final int PICKUP = 0;
	public static final int QUICK_MOVE = 1;
	public static final int SWAP = 2;
	public static final int CLONE = 3;
	public static final int THROW = 4;
	public static final int QUICK_CRAFT = 5;
	public static final int PICKUP_ALL = 6;

	public static final int SLOTS = 41;

	private SlotLockRules() {
	}

	public static boolean isLocked(long mask, int slot) {
		return slot >= 0 && slot < SLOTS && (mask >>> slot & 1L) != 0;
	}

	public static long toggle(long mask, int slot) {
		return slot >= 0 && slot < SLOTS ? mask ^ (1L << slot) : mask;
	}

	/** Only slots that exist count (a saved mask from a broken file is cleaned). */
	public static long clean(long mask) {
		return mask & ((1L << SLOTS) - 1);
	}

	/** The drop key with no screen open drops the held (selected hotbar) slot: stop it if that is locked. */
	public static boolean blocksDrop(long mask, int selectedHotbarSlot) {
		return isLocked(mask, selectedHotbarSlot);
	}

	/**
	 * Should this container click be stopped? {@code inventorySlot} says the clicked slot is one of
	 * the player's own inventory slots and {@code containerSlot} is its inventory number. For SWAP
	 * the {@code button} is the hotbar slot (0-8, or 40 = off-hand) being swapped with.
	 */
	public static boolean blocksClick(long mask, boolean inventorySlot, int containerSlot, int input, int button) {
		if (mask == 0) {
			return false;
		}
		boolean clickedLocked = inventorySlot && isLocked(mask, containerSlot);
		return switch (input) {
			case PICKUP, QUICK_MOVE, THROW -> clickedLocked;
			case SWAP -> clickedLocked || isLocked(mask, button);
			default -> false; // dragging, cloning: no item leaves a locked slot that way
		};
	}
}
