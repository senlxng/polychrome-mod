package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.render.RegionMesh;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalcTest {
	@Test
	void sums() {
		assertEquals(320, Calc.eval("64*5"), 1e-9);
		assertEquals(14, Calc.eval("2+3*4"), 1e-9);
		assertEquals(20, Calc.eval("(2+3)*4"), 1e-9);
		assertEquals(500_000, Calc.eval("1.5m/3"), 1e-6);
		assertEquals(25_600, Calc.eval("12k + 800 * 17"), 1e-6);
		assertEquals(1024, Calc.eval("2^10"), 1e-9);
		assertEquals(-3, Calc.eval("-5 + 2"), 1e-9);
		assertEquals(320, Calc.eval("5 x 64"), 1e-9);
		assertEquals(320, Calc.eval("5s"), 1e-9); // a stack is 64
		assertEquals(2_500, Calc.eval("1,250*2"), 1e-9);
		assertEquals(30, Calc.eval("200 * 15%"), 1e-9);
		assertEquals(1, Calc.eval("10 % 3"), 1e-9);
		assertEquals(10, Calc.eval("20÷2"), 1e-9);
		assertTrue(Double.isNaN(Calc.eval("Hyperion")));
		assertTrue(Double.isNaN(Calc.eval("@sword")));
		assertTrue(Double.isNaN(Calc.eval("(1+2")));
		assertTrue(Double.isNaN(Calc.eval("1/0")));
		assertTrue(Double.isNaN(Calc.eval("")));
	}

	@Test
	void onlySumsShowAnAnswer() {
		assertTrue(Calc.isSum("64*5"));
		assertTrue(Calc.isSum("1.5m"));
		assertFalse(Calc.isSum("64"));
		assertFalse(Calc.isSum("enchanted diamond"));
		assertFalse(Calc.isSum("-5"));
		assertEquals("1,500,000", Calc.format(1.5e6));
		assertEquals("3.33", Calc.format(10 / 3.0));
		assertEquals("320", Calc.plain(320));
		assertEquals("0.33", Calc.plain(1 / 3.0));
	}

	@Test
	void equalsPutsTheAnswerIn() {
		assertEquals("320", dev.senlxng.skyblockmod.module.impl.CalculatorModuleAccess.answer("64*5="));
		assertEquals(null, dev.senlxng.skyblockmod.module.impl.CalculatorModuleAccess.answer("64*5"));
		assertEquals(null, dev.senlxng.skyblockmod.module.impl.CalculatorModuleAccess.answer("abc="));
	}

	@Test
	void patchOutlines() {
		RegionMesh one = new RegionMesh();
		one.add(0, 0, 0, 0xFF0000, 0b111111);
		one.build();
		assertEquals(6, one.faces);
		assertEquals(24, one.edges); // each edge from both of its faces
		// Two touching blocks of one colour: no line where their top / sides carry on
		RegionMesh two = new RegionMesh();
		two.add(0, 0, 0, 0xFF0000, 0b101111); // the east side touches the other block
		two.add(1, 0, 0, 0xFF0000, 0b011111); // the west side touches the first
		two.build();
		assertEquals(10, two.faces);
		assertEquals(32, two.edges);
		// Different colours are separate patches: every edge drawn
		RegionMesh mixed = new RegionMesh();
		mixed.add(0, 0, 0, 0xFF0000, 0b101111);
		mixed.add(1, 0, 0, 0x00FF00, 0b011111);
		mixed.build();
		assertEquals(40, mixed.edges);
		// A top edge on the east of block 0 at y = 1 runs along z
		RegionMesh flat = new RegionMesh();
		flat.add(0, 0, 0, 1, 0b000010); // only the top touches air
		flat.build();
		assertEquals(1, flat.faces);
		assertEquals(4, flat.edges);
		for (int i = 0; i < flat.edges; i++) {
			assertEquals(1, flat.e[i * 6 + 1]);
			assertEquals(1, flat.e[i * 6 + 4]);
		}
	}
}
