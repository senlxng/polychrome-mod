package dev.senlxng.skyblockmod.pets;

/**
 * The pet you have out, as last seen in the Pets menu (its held item isn't in the tab list).
 * Written by Pet Score, read by Pet Tracker. Main thread only.
 */
public final class PetState {
	private static String name = "";
	private static String heldItem = "";
	private static String type = "";
	private static int rarity = -1;

	private PetState() {
	}

	public static void setActive(String petName, String petType, int petRarity, String held) {
		name = petName == null ? "" : petName;
		type = petType == null ? "" : petType;
		rarity = petRarity;
		heldItem = held == null ? "" : held;
	}

	/** Held item name for this pet if we know it, else "". */
	public static String heldItemFor(String petName) {
		return petName != null && petName.equalsIgnoreCase(name) ? heldItem : "";
	}

	/** Rarity of this pet from the Pets menu, -1 if unknown. */
	public static int rarityFor(String petName) {
		return petName != null && petName.equalsIgnoreCase(name) ? rarity : -1;
	}

	public static String type() {
		return type;
	}

	public static void clear() {
		setActive("", "", -1, "");
	}
}
