package dev.senlxng.skyblockmod.visuals;

import dev.senlxng.skyblockmod.Polychrome;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import org.joml.Vector3f;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Shared state between the End Visuals module and its two mixins. The module sets the
 * values once per tick; the mixins only read them. When inactive the mixins return after
 * one boolean check, so the cost is effectively zero outside the End.
 *
 * <ul>
 *   <li><b>Darker world</b>: scales the lightmap's sky and ambient light (block light a little
 *       less, so torches and the boosted mobs stand out). The game's own lightmap shader does
 *       the rest; the gamma/brightness option is never touched.</li>
 *   <li><b>Pink mobs</b>: raises a mob's light level and adds a glowing colour layer
 *       ({@link GlowLayer}). Normal depth-tested drawing: no outline, nothing through walls.</li>
 * </ul>
 */
public final class EndVisuals {
	/** Marks a mob's render state for the tint (set every frame, so it's never stale). */
	public static final RenderStateDataKey<Boolean> TINTED = RenderStateDataKey.create(() -> "polychrome:end_tint");

	// Written by the module (main thread), read while rendering (main thread)
	public static boolean active;
	public static boolean tintMobs;
	public static boolean allMobs;
	/** Current world light multiplier 0..1 (eased towards the target by the module). */
	public static float worldFactor = 1f;
	/** Glow colour already scaled by strength (0 = no glow). */
	public static int glowColor;
	/** Minimum block light (0..15) for tinted mobs. */
	public static int mobLight = 15;
	/** Mobs tinted since the module last looked (debug overlay / smoke test). */
	public static int tintedCount;

	private static final Vector3f AMBIENT = new Vector3f();
	private static float lastAppliedFactor = 1f;

	private EndVisuals() {
	}

	// ---- Lightmap (called at the end of LightmapRenderStateExtractor.extract) ----

	public static void darken(LightmapRenderState state) {
		float f = active ? worldFactor : 1f;
		if (f != lastAppliedFactor) {
			state.needsUpdate = true; // redraw the 16x16 lightmap when our factor moves
			lastAppliedFactor = f;
		}
		if (f >= 0.999f) {
			return;
		}
		state.needsUpdate = true;
		state.skyFactor *= f;
		state.blockFactor *= 0.5f + 0.5f * f;
		AMBIENT.set(state.ambientColor).mul(f);
		state.ambientColor = AMBIENT;
	}

	// ---- Mobs (called from LivingEntityRenderer) ----

	public static void markMob(LivingEntity entity, LivingEntityRenderState state) {
		boolean tinted = active && tintMobs && entity instanceof Mob && (allMobs || entity instanceof Enemy);
		state.setData(TINTED, tinted ? Boolean.TRUE : Boolean.FALSE);
		if (!tinted) {
			return;
		}
		int light = state.lightCoords;
		int block = (light >>> 4) & 0xF;
		int sky = (light >>> 20) & 0xF;
		if (block < mobLight) {
			state.lightCoords = (mobLight << 4) | (sky << 20);
		}
		tintedCount++;
	}

	// ---- Iris ----

	private static MethodHandle irisInUse;
	private static boolean irisChecked;

	private static boolean shadersCached;
	private static boolean shadersChecked;
	private static long shadersCheckedAt;

	/** True if Iris is installed and a shader pack is on. Asked at most once a second. */
	public static boolean shadersOn() {
		long now = System.nanoTime();
		if (!shadersChecked || now - shadersCheckedAt > 1_000_000_000L) {
			shadersChecked = true;
			shadersCheckedAt = now;
			shadersCached = askIris();
		}
		return shadersCached;
	}

	/** Looked up by reflection, so Polychrome doesn't depend on Iris. */
	private static boolean askIris() {
		if (!irisChecked) {
			irisChecked = true;
			try {
				Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
				Object instance = api.getMethod("getInstance").invoke(null);
				irisInUse = MethodHandles.publicLookup()
						.findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class))
						.bindTo(instance);
			} catch (ClassNotFoundException e) {
				irisInUse = null; // Iris not installed
			} catch (Throwable t) {
				Polychrome.LOGGER.warn("Iris is installed but its API didn't answer; assuming shaders are off", t);
				irisInUse = null;
			}
		}
		if (irisInUse == null) {
			return false;
		}
		try {
			return (boolean) irisInUse.invoke();
		} catch (Throwable t) {
			return false;
		}
	}
}
