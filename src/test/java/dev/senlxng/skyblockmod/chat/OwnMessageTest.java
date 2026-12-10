package dev.senlxng.skyblockmod.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OwnMessageTest {
	@Test
	void findsMyLines() {
		assertTrue(OwnMessage.isMine("[MVP+] Steve: hi", "Steve"));
		assertTrue(OwnMessage.isMine("[245] [VIP] steve: hi", "Steve"));
		assertTrue(OwnMessage.isMine("Party > [MVP++] Steve: go", "Steve"));
		assertTrue(OwnMessage.isMine("Guild > Steve [Officer]: hey", "Steve"));
		assertTrue(OwnMessage.isMine("Co-op > Steve: sold it", "Steve"));
	}

	@Test
	void ignoresOthersAndMentions() {
		assertFalse(OwnMessage.isMine("[MVP+] Alex: hi Steve", "Steve"));
		assertFalse(OwnMessage.isMine("Party > Alex: Steve: come", "Steve"));
		assertFalse(OwnMessage.isMine("From [VIP] Steve: hi", "Steve"));
		assertFalse(OwnMessage.isMine("Steves joined the lobby!", "Steve"));
		assertFalse(OwnMessage.isMine("[MVP+] Steve2: hi", "Steve"));
	}
}
