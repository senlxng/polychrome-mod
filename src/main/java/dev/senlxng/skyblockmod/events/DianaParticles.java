package dev.senlxng.skyblockmod.events;

/**
 * Tells Diana's particles apart from all the others by their exact numbers (type, count, speed
 * and spread). Pure Java, no allocations: called for particle packets.
 *
 * <p>The numbers are publicly known ones (SkyHanni's open source lists them), not captured by
 * us yet. {@code /polychrome capture} records the particles around you, to check them.
 */
public final class DianaParticles {
	public enum Type {
		ENCHANTED_HIT, CRIT, DRIPPING_LAVA, ENCHANT, OTHER
	}

	public enum Kind {
		NONE,
		/** The spade's trail. */
		TRAIL,
		/** Every burrow has this one, next to the one that tells its type. */
		SPARKLE,
		START, MOB, TREASURE
	}

	private DianaParticles() {
	}

	public static Kind classify(Type type, int count, float speed, float spreadX, float spreadY, float spreadZ) {
		return switch (type) {
			case ENCHANTED_HIT -> is(count, 4, speed, 0.01f) && spread(spreadX, spreadY, spreadZ, 0.5f, 0.1f)
					? Kind.START : Kind.NONE;
			case CRIT -> is(count, 3, speed, 0.01f) && spread(spreadX, spreadY, spreadZ, 0.5f, 0.1f)
					? Kind.MOB : Kind.NONE;
			case ENCHANT -> is(count, 5, speed, 0.05f) && spread(spreadX, spreadY, spreadZ, 0.5f, 0.4f)
					? Kind.SPARKLE : Kind.NONE;
			case DRIPPING_LAVA -> is(count, 2, speed, -0.5f) ? Kind.TRAIL
					: is(count, 2, speed, 0.01f) && spread(spreadX, spreadY, spreadZ, 0.35f, 0.1f)
					? Kind.TREASURE : Kind.NONE;
			case OTHER -> Kind.NONE;
		};
	}

	private static boolean is(int count, int wantCount, float speed, float wantSpeed) {
		return count == wantCount && near(speed, wantSpeed);
	}

	private static boolean spread(float x, float y, float z, float side, float up) {
		return near(x, side) && near(y, up) && near(z, side);
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 0.006f; // equal to two decimals
	}
}
