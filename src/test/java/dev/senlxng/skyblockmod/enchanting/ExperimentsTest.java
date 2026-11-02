package dev.senlxng.skyblockmod.enchanting;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExperimentsTest {
	@Test
	void kinds() {
		assertEquals(Experiments.Kind.CHRONOMATRON, Experiments.kind("Chronomatron (High)"));
		assertEquals(Experiments.Kind.SUPERPAIRS, Experiments.kind("Superpairs (Transcendent)"));
		assertNull(Experiments.kind("Experimentation Table"));
		assertTrue(Experiments.showing("Remember the pattern!"));
	}

	@Test
	void resetTimes() {
		assertEquals(4 * 3600 + 12 * 60, Experiments.resetIn(List.of("Superpairs", "Resets in: 4h 12m")));
		assertEquals(86_400 + 3600, Experiments.resetIn(List.of("Experiments on cooldown! Available in 1d 1h")));
		assertTrue(Double.isNaN(Experiments.resetIn(List.of("Click to play!"))));
	}

	@Test
	void chronomatron() {
		Experiments.Chrono c = new Experiments.Chrono();
		c.observe(true, -1);
		c.observe(true, 10);
		c.observe(true, 10); // still the same light
		c.observe(true, -1);
		c.observe(true, 12);
		c.observe(true, 10);
		c.observe(false, -1);
		assertEquals(List.of(10, 12, 10), c.order());
		assertEquals(10, c.next());
		c.click(10);
		assertEquals(12, c.next());
		c.click(12);
		c.click(10);
		assertEquals(-1, c.next());
		c.observe(true, 14); // next round: shown again from the start
		assertEquals(List.of(14), c.order());
	}

	@Test
	void ultrasequencer() {
		Experiments.Ultra u = new Experiments.Ultra();
		u.observe(true);
		u.number(20, 2);
		u.number(13, 1);
		u.observe(false);
		assertEquals(13, u.next());
		u.click();
		assertEquals(20, u.next());
		u.click();
		assertEquals(-1, u.next());
	}

	@Test
	void superpairs() {
		Experiments.Pairs p = new Experiments.Pairs();
		p.reveal(1, "Sharpness V");
		p.reveal(5, "Titanic Experience Bottle");
		p.reveal(9, "Sharpness V");
		List<Integer> pairs = p.knownPairs();
		assertEquals(2, pairs.size());
		assertTrue(pairs.contains(1) && pairs.contains(9));
		p.gone(1);
		assertTrue(p.knownPairs().isEmpty());
		assertEquals("Titanic Experience Bottle", p.at(5));
	}
}
