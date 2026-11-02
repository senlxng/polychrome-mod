package dev.senlxng.skyblockmod.utilities;

import net.minecraft.client.renderer.state.LightmapRenderState;

/**
 * Fullbright through Minecraft's own lightmap: the same knobs night vision and the brightness
 * slider use, set only in the per-frame light state. The real Brightness option is never
 * touched (so it can't get stuck at a strange value, and Sodium's own handling still works).
 * Called at the end of the lightmap extraction, after End Visuals.
 */
public final class Fullbright {
	/** 0 = off, 1 = full. Set by the module. */
	public static volatile float strength;
	private static float lastApplied;
	/** What the last frame used (smoke test). */
	public static float lastNightVision;

	private Fullbright() {
	}

	public static void apply(LightmapRenderState state) {
		float s = strength;
		if (s != lastApplied) {
			state.needsUpdate = true; // redraw the lightmap once when it changes
			lastApplied = s;
		}
		if (s <= 0) {
			lastNightVision = state.nightVisionEffectIntensity;
			return;
		}
		state.needsUpdate = true;
		state.nightVisionEffectIntensity = Math.max(state.nightVisionEffectIntensity, s);
		state.brightness = Math.max(state.brightness, s);
		state.darknessEffectScale *= 1 - s; // the Warden-style darkness effect fades too
		lastNightVision = state.nightVisionEffectIntensity;
	}
}
