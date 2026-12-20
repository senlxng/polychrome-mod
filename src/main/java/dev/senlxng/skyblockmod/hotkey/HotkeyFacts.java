package dev.senlxng.skyblockmod.hotkey;

/**
 * What a hotkey rule can ask about the game. The live version reads the client; tests use a fake.
 * Texts are plain (no § codes); matching lower-cases them.
 */
public interface HotkeyFacts {
	boolean onSkyblock();

	/** Island display name ("Dwarven Mines"), "" if unknown. */
	String island();

	/** Area from the sidebar ("Royal Mines"), "" if unknown. */
	String area();

	/** Name + SkyBlock id of the held item ("Titanium Drill DR-X555 TITANIUM_DRILL_2"), "" for empty hand. */
	String held();

	/** True while this key (SDL scancode, Minecraft 26.3+) is held. */
	boolean keyDown(int key);

	boolean sneaking();

	boolean inParty();

	boolean slayerActive();

	/** Health in percent, 0..100. */
	float healthPercent();

	/** Title of the open menu, or null when no menu is open. */
	String menuTitle();

	/** True if any sidebar line contains {@code lower} (already lower case). */
	boolean sidebarHas(String lower);

	/** True if any tab list line contains {@code lower} (already lower case). */
	boolean tabHas(String lower);
}
