package dev.senlxng.skyblockmod.waypoint;

/** A place to mark in the world. Temporary ones (shared, found by a feature) expire. */
public final class Waypoint {
	public final String name;
	/** Who made it: "party", "inquisitor", "pest"... One feature can replace all of its own. */
	public final String source;
	public final double x;
	public final double y;
	public final double z;
	public final int color;
	/** System.currentTimeMillis() when it disappears; 0 = never. */
	public final long expiresAt;
	/** Only the name and distance (no box, no beam): for big areas, like a commission's zone. */
	public final boolean textOnly;
	/** Not an exact block but "around here": a flat 3x3 outline on the ground instead of a block. */
	public final boolean area;

	public Waypoint(String name, String source, double x, double y, double z, int color, long expiresAt) {
		this(name, source, x, y, z, color, expiresAt, false);
	}

	public Waypoint(String name, String source, double x, double y, double z, int color, long expiresAt,
			boolean textOnly) {
		this(name, source, x, y, z, color, expiresAt, textOnly, false);
	}

	public Waypoint(String name, String source, double x, double y, double z, int color, long expiresAt,
			boolean textOnly, boolean area) {
		this.textOnly = textOnly;
		this.area = area;
		this.name = name;
		this.source = source;
		this.x = x;
		this.y = y;
		this.z = z;
		this.color = color;
		this.expiresAt = expiresAt;
	}

	public boolean expired(long now) {
		return expiresAt > 0 && now >= expiresAt;
	}
}
