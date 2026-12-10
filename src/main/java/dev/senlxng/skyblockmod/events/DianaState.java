package dev.senlxng.skyblockmod.events;

import dev.senlxng.skyblockmod.skyblock.LegacyText;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;

import java.util.Locale;

/**
 * What Diana's event looks like from here: reads the particle packets the mixin hands over
 * (only while {@link #listening}: in the Hub with a spade on your hotbar) into the trail guess
 * and the burrow list, remembers the block you last dug at, and keeps the last particles for
 * {@code /polychrome capture}. Main thread only, no allocations per packet.
 */
public final class DianaState {
	/** How long after using the spade its trail is read. */
	public static final long TRAIL_MS = 3_000;
	/** Trail particles this far apart in time belong to different trails. */
	private static final long NEW_TRAIL_MS = 500;
	/** The block you dug at still counts this long (the chat line comes a moment later). */
	private static final long DIG_MS = 5_000;

	/** Read by the mixin first, so nothing happens when you aren't doing Diana. */
	public static volatile boolean listening;
	public static final DianaGuess TRAIL = new DianaGuess();
	public static final DianaBurrows BURROWS = new DianaBurrows();
	public static final DianaEvent EVENT = new DianaEvent();

	private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();
	private static double ox;
	private static double oy;
	private static double oz;
	private static float useYaw;
	private static float usePitch;
	private static long usedAt;
	private static long lastTrailAt;
	private static int digX;
	private static int digY;
	private static int digZ;
	private static long digAt;

	private static final Ring AFTER_USE = new Ring(300);
	private static final Ring NEAR = new Ring(200);

	private DianaState() {
	}

	// ------------------------------------------------------------------ what you do

	/** You used (right-clicked with) the spade, standing here. */
	public static void used(double x, double y, double z, float yaw, float pitch, long now) {
		if (TRAIL.count() == 0 || now - lastTrailAt > NEW_TRAIL_MS) {
			TRAIL.clear();
			ox = x;
			oy = y;
			oz = z;
			useYaw = yaw;
			usePitch = pitch;
		} // else: clicked again while a trail is still coming in; it isn't a new one (cooldown)
		usedAt = now;
	}

	public static boolean trailOpen(long now) {
		return usedAt != 0 && now - usedAt < TRAIL_MS;
	}

	/** You left-clicked this block with the spade. */
	public static void digging(int x, int y, int z, long now) {
		digX = x;
		digY = y;
		digZ = z;
		digAt = now;
	}

	/** Whether {@link #digX()}... is the block you dug at just now. */
	public static boolean dugJustNow(long now) {
		return digAt != 0 && now - digAt < DIG_MS;
	}

	public static int digX() {
		return digX;
	}

	public static int digY() {
		return digY;
	}

	public static int digZ() {
		return digZ;
	}

	/** New lobby or island: nothing we know about places is true any more. */
	public static void clearPlaces() {
		TRAIL.clear();
		BURROWS.clear();
		EVENT.newLobby();
		usedAt = 0;
		digAt = 0;
	}

	/** Any of the three spades. */
	public static boolean isSpade(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		String id = data == null || data.isEmpty() ? "" : data.copyTag().getStringOr("id", "");
		if (!id.isEmpty()) {
			return id.equals("ANCESTRAL_SPADE") || id.equals("ARCHAIC_SPADE") || id.equals("DEIFIC_SPADE");
		}
		String name = stack.getHoverName().getString();
		return name.contains("Ancestral Spade") || name.contains("Archaic Spade") || name.contains("Deific Spade");
	}

	// ------------------------------------------------------------------ particles

	/** One particle packet (from the mixin). */
	public static void particle(ClientboundLevelParticlesPacket p) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		long now = System.currentTimeMillis();
		ParticleType<?> t = p.getParticle().getType();
		DianaParticles.Type type = t == ParticleTypes.ENCHANTED_HIT ? DianaParticles.Type.ENCHANTED_HIT
				: t == ParticleTypes.CRIT ? DianaParticles.Type.CRIT
				: t == ParticleTypes.DRIPPING_LAVA ? DianaParticles.Type.DRIPPING_LAVA
				: t == ParticleTypes.ENCHANT ? DianaParticles.Type.ENCHANT : DianaParticles.Type.OTHER;
		boolean open = trailOpen(now);
		if (open) {
			AFTER_USE.add(p, now);
		} else if ((type != DianaParticles.Type.OTHER || t == ParticleTypes.DUST)
				&& mc.player.distanceToSqr(p.getX(), p.getY(), p.getZ()) < 8 * 8) {
			NEAR.add(p, now);
		}
		DianaParticles.Kind kind = DianaParticles.classify(type, p.getCount(), p.getMaxSpeed(),
				p.getXDist(), p.getYDist(), p.getZDist());
		if (kind == DianaParticles.Kind.NONE) {
			return;
		}
		if (kind == DianaParticles.Kind.TRAIL) {
			if (open && TRAIL.add(p.getX(), p.getY(), p.getZ(), ox, oy, oz)) {
				lastTrailAt = now;
			}
			return;
		}
		// Burrow particles are in the air right above its grass block
		int x = (int) Math.floor(p.getX());
		int y = (int) Math.floor(p.getY()) - 1;
		int z = (int) Math.floor(p.getZ());
		if (!isGrass(mc, x, y, z)) {
			if (!isGrass(mc, x, ++y, z)) {
				return; // not a burrow (they're only on grass): crits, an enchanting table...
			}
		}
		BURROWS.seen(kind, x, y, z, now);
	}

	private static boolean isGrass(Minecraft mc, int x, int y, int z) {
		return mc.level.getBlockState(POS.set(x, y, z)).is(Blocks.GRASS_BLOCK);
	}

	// ------------------------------------------------------------------ capture

	/** The last particles, kept as they came (the packet's own values). */
	private static final class Ring {
		final ParticleOptions[] what;
		final double[] pos;
		final float[] num;
		final int[] count;
		final long[] at;
		int next;

		Ring(int size) {
			what = new ParticleOptions[size];
			pos = new double[size * 3];
			num = new float[size * 4];
			count = new int[size];
			at = new long[size];
		}

		void add(ClientboundLevelParticlesPacket p, long now) {
			int i = next;
			what[i] = p.getParticle();
			pos[i * 3] = p.getX();
			pos[i * 3 + 1] = p.getY();
			pos[i * 3 + 2] = p.getZ();
			num[i * 4] = p.getMaxSpeed();
			num[i * 4 + 1] = p.getXDist();
			num[i * 4 + 2] = p.getYDist();
			num[i * 4 + 3] = p.getZDist();
			count[i] = p.getCount();
			at[i] = now;
			next = (i + 1) % what.length;
		}

		void write(StringBuilder b, long now) {
			boolean any = false;
			for (int k = 0; k < what.length; k++) {
				int i = (next + k) % what.length;
				if (what[i] == null) {
					continue;
				}
				any = true;
				b.append(String.format(Locale.ROOT, "-%d ms  %s  @ %.3f %.3f %.3f  count %d  speed %.3f  spread %.3f %.3f %.3f",
						now - at[i], BuiltInRegistries.PARTICLE_TYPE.getKey(what[i].getType()), pos[i * 3], pos[i * 3 + 1],
						pos[i * 3 + 2], count[i], num[i * 4], num[i * 4 + 1], num[i * 4 + 2], num[i * 4 + 3]));
				if (what[i] instanceof DustParticleOptions dust) {
					var c = dust.getColor();
					b.append(String.format(Locale.ROOT, "  colour %.2f %.2f %.2f", c.x, c.y, c.z));
				}
				b.append('\n');
			}
			if (!any) {
				b.append("(none)\n");
			}
		}

		void clear() {
			java.util.Arrays.fill(what, null);
			next = 0;
		}
	}

	/** For {@code /polychrome capture}: the last particles seen while doing Diana. */
	public static void describe(StringBuilder b, Minecraft mc) {
		long now = System.currentTimeMillis();
		b.append("reading particles: ").append(listening).append(", trail points: ").append(TRAIL.count())
				.append(", burrows: ").append(BURROWS.confirmedCount()).append('\n');
		for (DianaBurrows.Burrow r : BURROWS.all()) {
			b.append("  ").append(r.confirmed() ? r.type.label : "(not sure yet)").append(" at ")
					.append(r.x).append(' ').append(r.y).append(' ').append(r.z).append('\n');
		}
		if (BURROWS.hasGuess()) {
			b.append("guess: ").append(BURROWS.guessX()).append(' ').append(BURROWS.guessY()).append(' ')
					.append(BURROWS.guessZ()).append('\n');
		}
		if (mc.player != null) {
			b.append(String.format(Locale.ROOT, "you: %.2f %.2f %.2f, holding %s%n", mc.player.getX(), mc.player.getY(),
					mc.player.getZ(), LegacyText.of(mc.player.getMainHandItem().getHoverName())));
		}
		if (usedAt != 0) {
			b.append(String.format(Locale.ROOT, "spade used %d ms ago (trail started for you at %.2f %.2f %.2f, yaw %.1f, pitch %.1f)%n",
					now - usedAt, ox, oy, oz, useYaw, usePitch));
		}
		b.append("-- all particles within 3 s after using the spade\n");
		AFTER_USE.write(b, now);
		b.append("-- burrow-like and dust particles within 8 blocks\n");
		NEAR.write(b, now);
	}

	/** Turned off: stop reading and forget everything. */
	public static void stop() {
		listening = false;
		clearPlaces();
		AFTER_USE.clear();
		NEAR.clear();
	}
}
