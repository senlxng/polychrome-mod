package dev.senlxng.skyblockmod.module.listener;

import net.minecraft.network.chat.Component;

/**
 * Lets a module hide or restyle incoming game messages. Every {@link MessageListener} has
 * already seen the original message when these run, so hiding a line never breaks a tracker.
 */
public interface ChatFilterListener {
	/** True to hide the message. */
	boolean hideMessage(Component message, boolean actionBar);

	/** Returns the message to show (the same object for no change). Only for messages not hidden. */
	default Component formatMessage(Component message, boolean actionBar) {
		return message;
	}
}
