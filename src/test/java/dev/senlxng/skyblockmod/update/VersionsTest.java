package dev.senlxng.skyblockmod.update;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.20: Updater version maths and the swap at quit. */
class VersionsTest {
	@Test
	void readsJarNames() {
		assertEquals("0.5.19-alpha", Versions.versionOf("polychrome-0.5.19-alpha+26.2.jar", "26.2"));
		assertEquals("0.1.0", Versions.versionOf("polychrome-0.1.0+26.2.jar", "26.2"));
		assertNull(Versions.versionOf("polychrome-0.5.19-alpha+26.1.jar", "26.2"), "other Minecraft");
		assertNull(Versions.versionOf("polychrome-0.5.19-alpha+26.2-sources.jar", "26.2"));
		assertNull(Versions.versionOf("fabric-api-0.161.0+26.2.jar", "26.2"));
	}

	@Test
	void comparesNumberByNumber() {
		assertTrue(Versions.compare("0.5.10-alpha", "0.5.9-alpha") > 0);
		assertTrue(Versions.compare("0.5.19-alpha", "0.5.19-alpha+26.2") == 0);
		assertTrue(Versions.compare("0.6.0-beta", "0.6.0-alpha") > 0);
		assertTrue(Versions.compare("1.0.0", "1.0.0-beta") > 0);
		assertTrue(Versions.compare("0.1.0", "0.5.0-alpha") < 0);
		Versions.Jar n = Versions.newest(List.of("polychrome-0.5.9-alpha+26.2.jar", "polychrome-0.5.20-alpha+26.2.jar",
				"polychrome-0.5.3-alpha+26.2.jar", "notes.txt"), "26.2");
		assertEquals("0.5.20-alpha", n.version());
		assertEquals("polychrome-0.5.20-alpha+26.2.jar", n.fileName());
		assertNull(Versions.newest(List.of("x.jar"), "26.2"));
	}

	@Test
	void swapAtQuit(@TempDir Path mods) throws Exception {
		Path old = Files.writeString(mods.resolve("polychrome-0.5.19-alpha+26.2.jar"), "old");
		Path pending = Files.writeString(mods.resolve("polychrome-0.5.20-alpha+26.2.jar.new"), "new");
		Path target = mods.resolve("polychrome-0.5.20-alpha+26.2.jar");
		Updater.swap(pending, target, old);
		assertEquals("new", Files.readString(target));
		assertFalse(Files.exists(old), "the old jar is gone");
		assertFalse(Files.exists(pending));
	}
}
