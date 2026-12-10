package dev.senlxng.skyblockmod.profile;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileCompareTest {
	@Test
	void sameProfileHasNoDifferences() throws IOException {
		ProfileData a = ProfileData.parse("a", "abc123", null, ProfileDataTest.profiles(), null);
		ProfileData b = ProfileData.parse("b", "abc123", null, ProfileDataTest.profiles(), null);
		assertTrue(ProfileCompare.compare(a, b, id -> 100).isEmpty());
	}

	@Test
	void hiddenPartsLeftOutAndBiggestFirst() throws IOException {
		ProfileData full = ProfileData.parse("a", "abc123", null, ProfileDataTest.profiles(), null);
		ProfileData empty = ProfileData.parse("b", "abc123", null, ProfileDataTest.profiles(), "p1");
		List<ProfileCompare.Diff> d = ProfileCompare.compare(empty, full, id -> 100);
		assertFalse(d.isEmpty());
		assertTrue(d.stream().noneMatch(x -> x.group() == ProfileCompare.Group.SKILLS)); // one side hidden
		assertTrue(d.stream().noneMatch(x -> x.label().equals("Bank")));
		assertTrue(d.stream().anyMatch(x -> x.label().equals("Pets") && x.theyAreAhead()));
		for (int i = 1; i < d.size(); i++) {
			assertTrue(d.get(i - 1).gap() >= d.get(i).gap());
		}
	}

	@Test
	void gapAndCompact() {
		assertEquals(0, ProfileCompare.gap(5, 5), 1e-9);
		assertEquals(1, ProfileCompare.gap(0, 7), 1e-9);
		assertEquals(0.5, ProfileCompare.gap(10, 5), 1e-9);
		assertEquals("1.2M", ProfileCompare.compact(1_234_567));
		assertEquals("950", ProfileCompare.compact(950));
		assertEquals("12k", ProfileCompare.compact(12_345));
	}
}
