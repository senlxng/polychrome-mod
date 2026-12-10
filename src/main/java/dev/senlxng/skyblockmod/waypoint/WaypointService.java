package dev.senlxng.skyblockmod.waypoint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Temporary waypoints any feature can add (party-shared spots, Inquisitors, later pests and
 * burrows). The Waypoints module draws them together with your saved ones. They are
 * forgotten when you change island. Main thread only. Pure Java.
 */
public final class WaypointService {
	public static final int MAX = 64;
	private static final List<Waypoint> LIST = new ArrayList<>();
	private static final List<Waypoint> VIEW = Collections.unmodifiableList(LIST);
	private static int version;

	private WaypointService() {
	}

	public static List<Waypoint> all() {
		return VIEW;
	}

	/** Changes every time the list changes (so drawers can rebuild cached text). */
	public static int version() {
		return version;
	}

	/** Adds a waypoint; one with the same name and source is replaced. The oldest goes when full. */
	public static void add(Waypoint w) {
		for (int i = 0; i < LIST.size(); i++) {
			Waypoint o = LIST.get(i);
			if (o.source.equals(w.source) && o.name.equalsIgnoreCase(w.name)) {
				LIST.remove(i);
				break;
			}
		}
		if (LIST.size() >= MAX) {
			LIST.remove(0);
		}
		LIST.add(w);
		version++;
	}

	/**
	 * Replaces everything from {@code source} with these in one go. Unlike {@link #add}, two of
	 * them may have the same name (e.g. two "Mob burrow"s).
	 */
	public static void replaceSource(String source, List<Waypoint> waypoints) {
		boolean changed = LIST.removeIf(w -> w.source.equals(source));
		for (Waypoint w : waypoints) {
			if (LIST.size() >= MAX) {
				LIST.remove(0);
			}
			LIST.add(w);
			changed = true;
		}
		if (changed) {
			version++;
		}
	}

	public static void removeSource(String source) {
		if (LIST.removeIf(w -> w.source.equals(source))) {
			version++;
		}
	}

	public static boolean remove(String name) {
		boolean removed = LIST.removeIf(w -> w.name.equalsIgnoreCase(name));
		if (removed) {
			version++;
		}
		return removed;
	}

	/** Drops expired ones. Cheap when nothing expired. */
	public static void tick(long now) {
		for (int i = LIST.size() - 1; i >= 0; i--) {
			if (LIST.get(i).expired(now)) {
				LIST.remove(i);
				version++;
			}
		}
	}

	public static void clear() {
		if (!LIST.isEmpty()) {
			LIST.clear();
			version++;
		}
	}
}
