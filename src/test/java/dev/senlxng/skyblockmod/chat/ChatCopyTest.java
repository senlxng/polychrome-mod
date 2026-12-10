package dev.senlxng.skyblockmod.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.18: what Chat Copy copies. */
class ChatCopyTest {
	@Test
	void copiesPlainText() {
		assertEquals("Party > [MVP+] Steve: hi", ChatCopy.copyText("§9Party §8> §b[MVP§c+§b] Steve§f: hi  "));
		assertEquals("x 120 y 70 z -30", ChatCopy.copyText("x 120 y 70 z -30"));
		assertEquals("", ChatCopy.copyText(null));
	}

	@Test
	void skipsEmptyAndDividers() {
		assertFalse(ChatCopy.worthCopying(""));
		assertFalse(ChatCopy.worthCopying("   "));
		assertFalse(ChatCopy.worthCopying("-----------------------------"));
		assertFalse(ChatCopy.worthCopying("▬▬▬▬▬▬▬▬▬▬"));
		assertTrue(ChatCopy.worthCopying("You found a Hyperion!"));
	}
}
