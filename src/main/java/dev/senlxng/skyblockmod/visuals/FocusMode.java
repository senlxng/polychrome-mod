package dev.senlxng.skyblockmod.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Focus Mode: the world goes darker, every mob and player stays fully lit, and a light screen
 * effect ({@code assets/polychrome/shaders/post/focus.fsh}) adds a soft gloss, crisp edges and
 * a calm vignette. Entities are drawn normally (depth-tested): nothing shows through walls.
 *
 * <p>The module sets these values once per tick; the mixins only read them. Off = one boolean
 * check per lightmap update and per entity.
 */
public final class FocusMode {
	public static final Identifier EFFECT = Identifier.fromNamespaceAndPath("polychrome", "focus");

	/** Set by the module. */
	public static boolean active;
	public static boolean playersToo = true;
	/** World light multiplier 0..1, eased by the module so turning it on fades. */
	public static float worldFactor = 1f;
	/** Block light (0..15) every entity is drawn with at least. */
	public static int entityLight = 15;

	/** Entities lit since the module last looked (smoke test). */
	public static int litCount;

	private static final Vector3f AMBIENT = new Vector3f();
	private static float lastApplied = 1f;

	private FocusMode() {
	}

	/** Called at the end of the lightmap extraction (after End Visuals, before Fullbright). */
	public static void darken(LightmapRenderState state) {
		float f = active ? worldFactor : 1f;
		if (f != lastApplied) {
			state.needsUpdate = true;
			lastApplied = f;
		}
		if (f >= 0.999f) {
			return;
		}
		state.needsUpdate = true;
		state.skyFactor *= f;
		state.blockFactor *= 0.35f + 0.65f * f; // torches dim a bit less, so caves stay readable
		AMBIENT.set(state.ambientColor).mul(f);
		state.ambientColor = AMBIENT;
	}

	/** Called for every living entity being drawn. */
	public static void mark(LivingEntity entity, LivingEntityRenderState state) {
		if (!active || entity instanceof ArmorStand || (!playersToo && entity instanceof Player)) {
			return; // armour stands are Hypixel's name tags and holograms: leave them alone
		}
		int light = state.lightCoords;
		int block = (light >>> 4) & 0xF;
		int sky = (light >>> 20) & 0xF;
		if (block < entityLight || sky < entityLight) {
			state.lightCoords = (Math.max(block, entityLight) << 4) | (Math.max(sky, entityLight) << 20);
		}
		litCount++;
	}

	// ---- the screen effect (shared slot, see ScreenEffect) ----

	public static void setEffect(Minecraft mc, boolean on) {
		ScreenEffect.focus = on ? EFFECT : null;
		ScreenEffect.apply(mc);
	}

	public static boolean effectShowing(Minecraft mc) {
		return ScreenEffect.showing(mc, EFFECT);
	}
}
