package dev.senlxng.skyblockmod.highlight;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Hypixel puts mob names on armor stands floating over the mob; this finds the mob under one. */
public final class NameTags {
	private NameTags() {
	}

	/** The mob the name stand floats over: closest sideways, with the stand a bit above its head. */
	public static LivingEntity mobUnder(Entity stand, List<LivingEntity> mobs) {
		LivingEntity best = null;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0; i < mobs.size(); i++) {
			LivingEntity m = mobs.get(i);
			double dx = m.getX() - stand.getX();
			double dz = m.getZ() - stand.getZ();
			double side = dx * dx + dz * dz;
			double dy = stand.getY() - m.getY();
			double h = m.getBbHeight();
			if (side > 1.2 * 1.2 || dy < -0.5 || dy > h + 3.0) {
				continue;
			}
			double score = side + Math.abs(dy - h) * 0.25;
			if (score < bestScore) {
				bestScore = score;
				best = m;
			}
		}
		return best;
	}
}
