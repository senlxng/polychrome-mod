package dev.senlxng.skyblockmod.module;

import java.util.List;

/**
 * Cards shown greyed out in the "Upcoming" tab.
 * To add one, add a line to {@link #LIST}. Remove it when the real module ships.
 */
public final class UpcomingFeatures {
	public record Entry(String name, String description) {
	}

	public static final List<Entry> LIST = List.of();

	private UpcomingFeatures() {
	}
}
