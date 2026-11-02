package dev.senlxng.skyblockmod.module.listener;

import net.minecraft.network.chat.Component;

/** Called for every game message: chat lines and action bar text (above the hotbar). */
public interface MessageListener {
	/**
	 * @param message   the message as received
	 * @param actionBar true for the action bar, false for a chat line
	 */
	void onGameMessage(Component message, boolean actionBar);
}
