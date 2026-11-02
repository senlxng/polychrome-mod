package dev.senlxng.skyblockmod.ui;

/** An arrow pointing from where you look towards a place: ↑ ahead, → to your right... */
public final class Direction {
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	private Direction() {
	}

	/** @param dx target x minus your x, {@code dz} likewise; {@code yaw} your view yaw in degrees */
	public static String arrow(double dx, double dz, float yaw) {
		float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float rel = targetYaw - yaw;
		rel = (rel % 360 + 540) % 360 - 180; // -180..180
		return ARROWS[Math.floorMod(Math.round(rel / 45f), 8)];
	}
}
