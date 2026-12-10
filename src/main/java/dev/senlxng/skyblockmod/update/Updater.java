package dev.senlxng.skyblockmod.update;

import dev.senlxng.skyblockmod.QuietLog;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * In-game updates from this Mac's build folder (0.5.20). {@link #check} finds the newest
 * {@code polychrome-<version>+26.2.jar} in {@code ~/polychrome/build/libs}. {@link #stage} copies it
 * next to the running jar as {@code <name>.jar.new} (Fabric only loads ".jar", and the running jar
 * is never written to: overwriting it crashed the game before); when the game quits, a shutdown
 * hook renames it to ".jar" and deletes the old jar, so the next start runs the new version.
 */
public final class Updater {
	public static final String MC = "26.2";
	private static final String PENDING = ".new";

	/** What a check found. */
	public enum Status { UP_TO_DATE, NEWER, NO_FOLDER, DEV, STAGED }

	public record Result(Status status, String current, String newest, Path jar) {
	}

	private static volatile String staged;
	private static boolean hooked;

	private Updater() {
	}

	/** Where new builds come from. */
	public static Path buildFolder() {
		return Path.of(System.getProperty("user.home"), "polychrome", "build", "libs");
	}

	/** The running version ("0.5.19-alpha"). */
	public static String currentVersion() {
		return FabricLoader.getInstance().getModContainer("polychrome")
				.map(c -> Versions.strip(c.getMetadata().getVersion().getFriendlyString())).orElse("0");
	}

	/** The jar the game loaded Polychrome from, or null when it isn't a jar (running from the dev setup). */
	public static Path runningJar() {
		Optional<ModContainer> c = FabricLoader.getInstance().getModContainer("polychrome");
		if (c.isEmpty()) {
			return null;
		}
		for (Path p : c.get().getOrigin().getPaths()) {
			if (p.getFileName() != null && p.getFileName().toString().endsWith(".jar") && Files.isRegularFile(p)) {
				return p;
			}
		}
		return null;
	}

	/** Looks in the build folder (file listing only; call off the main thread). */
	public static Result check() {
		String current = currentVersion();
		if (staged != null) {
			return new Result(Status.STAGED, current, staged, null);
		}
		Path folder = buildFolder();
		if (!Files.isDirectory(folder)) {
			return new Result(Status.NO_FOLDER, current, null, null);
		}
		List<String> names = new ArrayList<>();
		try (DirectoryStream<Path> ds = Files.newDirectoryStream(folder, "polychrome-*.jar")) {
			for (Path p : ds) {
				names.add(p.getFileName().toString());
			}
		} catch (IOException e) {
			QuietLog.warnOnce("updater-list", "Updater couldn't read " + folder, e);
			return new Result(Status.NO_FOLDER, current, null, null);
		}
		Versions.Jar newest = Versions.newest(names, MC);
		if (newest == null || Versions.compare(newest.version(), current) <= 0) {
			return new Result(Status.UP_TO_DATE, current, newest == null ? null : newest.version(), null);
		}
		if (runningJar() == null) {
			return new Result(Status.DEV, current, newest.version(), folder.resolve(newest.fileName()));
		}
		return new Result(Status.NEWER, current, newest.version(), folder.resolve(newest.fileName()));
	}

	/**
	 * Copies {@code jar} next to the running jar as ".jar.new" and arranges the swap for when the
	 * game quits. Returns null when done, else why not.
	 */
	public static synchronized String stage(Path jar, String version) {
		Path running = runningJar();
		if (running == null) {
			return "this game doesn't run Polychrome from a jar (development setup)";
		}
		Path mods = running.getParent();
		Path target = mods.resolve(jar.getFileName().toString());
		Path pending = mods.resolve(jar.getFileName().toString() + PENDING);
		try {
			Path tmp = mods.resolve(jar.getFileName().toString() + ".part");
			Files.copy(jar, tmp, StandardCopyOption.REPLACE_EXISTING);
			Files.move(tmp, pending, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			QuietLog.warnOnce("updater-copy", "Updater couldn't copy " + jar, e);
			return "copying failed (" + e.getMessage() + ")";
		}
		staged = version;
		if (!hooked) {
			hooked = true;
			Runtime.getRuntime().addShutdownHook(new Thread(() -> swap(pending, target, running), "Polychrome updater"));
		}
		return null;
	}

	/** At quit: the new jar takes its real name, the old one goes. */
	static void swap(Path pending, Path target, Path old) {
		try {
			if (Files.exists(pending)) {
				Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
				if (!old.equals(target)) {
					Files.deleteIfExists(old);
				}
			}
		} catch (IOException e) {
			System.err.println("[Polychrome] update swap failed: " + e);
		}
	}

	/**
	 * At start: a ".jar.new" left over (the game crashed before the swap) is finished now; it is used
	 * from the next start. Returns the version finished, or null.
	 */
	public static String finishLeftover() {
		Path running = runningJar();
		if (running == null) {
			return null;
		}
		try (DirectoryStream<Path> ds = Files.newDirectoryStream(running.getParent(), "polychrome-*.jar" + PENDING)) {
			for (Path p : ds) {
				String name = p.getFileName().toString();
				String jarName = name.substring(0, name.length() - PENDING.length());
				String v = Versions.versionOf(jarName, MC);
				if (v != null && Versions.compare(v, currentVersion()) > 0) {
					swap(p, p.resolveSibling(jarName), running);
					return v;
				}
				Files.deleteIfExists(p); // an old leftover
			}
		} catch (IOException e) {
			QuietLog.warnOnce("updater-leftover", "Updater couldn't finish an earlier update", e);
		}
		return null;
	}

	/** The version waiting for a restart, or null. */
	public static String staged() {
		return staged;
	}
}
