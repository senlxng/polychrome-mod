package dev.senlxng.skyblockmod.highlight;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;

/**
 * Shared "make this mob glow in a colour" state, used by Mob Highlights (Ice Walkers, rare
 * mobs, slayer minibosses, your own list) and drawn by {@code visuals.GlowLayer}.
 *
 * <p>A module fills the table (entity id -> colour) a few times a second; the renderer only
 * looks it up. Drawing is the normal depth-tested model pass, so walls still hide the mob.
 * Colours are boxed once when the table is built, so the per-frame lookup allocates nothing.
 */
public final class MobGlow {
	public static final RenderStateDataKey<Integer> COLOR = RenderStateDataKey.create(() -> "polychrome:mob_glow");
	public static final Integer NONE = 0;

	private static Int2ObjectOpenHashMap<Integer> colors = new Int2ObjectOpenHashMap<>();
	private static Int2ObjectOpenHashMap<Integer> spare = new Int2ObjectOpenHashMap<>();
	/** A second, small table other features fill directly (e.g. the next blaze in the blaze puzzle). */
	private static final Int2ObjectOpenHashMap<Integer> EXTRA = new Int2ObjectOpenHashMap<>();
	/** Party Highlights (0.5.1): party members / Diana mobs drawn in one flat colour. */
	private static final Int2ObjectOpenHashMap<Integer> PARTY = new Int2ObjectOpenHashMap<>();
	/**
	 * Party Highlights' opt-in "through walls" mode: Minecraft's own glowing outline (0xRRGGBB),
	 * which shows through blocks. Empty unless the user turned that setting on.
	 */
	private static final it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap OUTLINE = new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();
	/** True while at least one mob is in the table (the mixin checks this first). */
	public static boolean active;
	/** Mobs drawn with a highlight since the module last looked (smoke test / debug). */
	public static int drawnCount;

	private MobGlow() {
	}

	/** Start building a new table; fill it with {@link #put}, then call {@link #publish}. */
	public static Int2ObjectOpenHashMap<Integer> begin() {
		spare.clear();
		return spare;
	}

	/** Swaps the newly built table in (main thread, between frames). */
	public static void publish() {
		Int2ObjectOpenHashMap<Integer> old = colors;
		colors = spare;
		spare = old;
		updateActive();
	}

	private static void updateActive() {
		active = !colors.isEmpty() || !EXTRA.isEmpty() || !PARTY.isEmpty() || !OUTLINE.isEmpty();
	}

	/**
	 * Replaces Party Highlights' marks (main thread): {@code fill} = flat colour (depth-tested),
	 * {@code outline} = glowing outline through walls (only filled when the user allowed it).
	 */
	public static void setParty(Int2ObjectOpenHashMap<Integer> fill, it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap outline) {
		PARTY.clear();
		PARTY.putAll(fill);
		OUTLINE.clear();
		OUTLINE.putAll(outline);
		updateActive();
	}

	/** The through-walls outline colour set for this entity id, or 0 (smoke test). */
	public static int outlineOf(int entityId) {
		return OUTLINE.get(entityId);
	}

	/** Replaces the extra marks (main thread). Empty map clears them. */
	public static void setExtra(Int2ObjectOpenHashMap<Integer> marks) {
		EXTRA.clear();
		EXTRA.putAll(marks);
		updateActive();
	}

	public static void clear() {
		colors.clear();
		spare.clear();
		updateActive();
	}

	/** Colour for this entity id, or 0. */
	public static int colorOf(int entityId) {
		Integer c = colors.get(entityId);
		return c == null ? 0 : c;
	}

	/** Called from the living entity renderer mixin for every mob, every frame. */
	public static void mark(LivingEntity entity, LivingEntityRenderState state) {
		Integer c = null;
		if (active) {
			c = colors.get(entity.getId());
			if (c == null && !EXTRA.isEmpty()) {
				c = EXTRA.get(entity.getId());
			}
			if (c == null && !PARTY.isEmpty()) {
				c = PARTY.get(entity.getId());
			}
			if (!OUTLINE.isEmpty()) {
				int o = OUTLINE.get(entity.getId());
				if (o != 0) {
					state.outlineColor = o & 0xFFFFFF; // vanilla glowing outline: drawn through blocks
				}
			}
		}
		state.setData(COLOR, c == null ? NONE : c);
	}
}
