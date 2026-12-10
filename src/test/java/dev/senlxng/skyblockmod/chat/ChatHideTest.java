package dev.senlxng.skyblockmod.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.19: hiding repetitive chat messages. */
class ChatHideTest {
	@Test
	void likeThisOnlyNumbersChange() {
		String rule = ChatHide.likeRule("You found 3 Mithril Powder! (x2) [Hint?]");
		assertEquals("regex:^You found [\\d,.]+ Mithril Powder! \\(x[\\d,.]+\\) \\[Hint\\?\\]$", rule);
		ChatRules r = new ChatRules();
		assertNull(r.add(rule), "a valid rule");
		assertNotNull(r.match("You found 1,234.5 Mithril Powder! (x10) [Hint?]"));
		assertNull(r.match("You found 3 Gemstone Powder! (x2) [Hint?]"), "other words: not hidden");
		assertNull(r.match("Party > You found 3 Mithril Powder! (x2) [Hint?]"), "whole line only");
		assertEquals("regex:^Sentence ends at [\\d,.]+\\.$", ChatHide.likeRule("Sentence ends at 5."));
		assertEquals("You found # Mithril Powder! (x#) [Hint?]", ChatHide.pretty(rule), "readable in lists");
		assertEquals("regex:dirt", ChatHide.pretty("regex:dirt"));
	}

	@Test
	void buttonsForgetOldMessages() {
		ChatHide.Buttons b = new ChatHide.Buttons();
		int first = b.offer("regex:^a$", "a");
		assertEquals("regex:^a$", b.rule(first));
		assertEquals("a", b.sample(first));
		for (int i = 0; i < ChatHide.Buttons.SIZE; i++) {
			b.offer("x", "x");
		}
		assertNull(b.rule(first), "too old");
		assertNull(b.rule(99_999), "never offered");
	}

	@Test
	void repeatsWithinTheWindow() {
		ChatHide.Repeats r = new ChatHide.Repeats();
		assertFalse(r.repeated("This chest is locked", 0, 10_000));
		assertTrue(r.repeated("This chest is locked", 5_000, 10_000));
		assertTrue(r.repeated("This chest is locked", 9_000, 10_000));
		assertFalse(r.repeated("Something else", 9_000, 10_000));
		assertFalse(r.repeated("This chest is locked", 20_000, 10_000), "shown again after a pause");
	}
}
