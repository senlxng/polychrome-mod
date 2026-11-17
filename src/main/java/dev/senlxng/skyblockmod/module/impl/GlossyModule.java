package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.visuals.EndVisuals;
import dev.senlxng.skyblockmod.visuals.Glossy;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Glossy Look: a clean, polished world. Surfaces are smoothed and slightly reflect what's
 * around them (more at shallow angles, like real gloss). Your hand, HUD and menus stay as they
 * are. The drawing lives in {@link Glossy}, {@code GameRendererMixin} and {@code post/glossy.fsh}.
 */
public final class GlossyModule extends Module implements TickListener {
	private static final String[] NAMES = {"glossy_subtle", "glossy_glossy", "glossy_mirror"};
	/** [depth range 0..1 ? 1 : 0][strength] */
	private static final Identifier[][] EFFECTS = new Identifier[2][3];

	static {
		for (int k = 0; k < 3; k++) {
			EFFECTS[0][k] = Identifier.fromNamespaceAndPath("polychrome", NAMES[k]);
			EFFECTS[1][k] = Identifier.fromNamespaceAndPath("polychrome", NAMES[k] + "_z01");
		}
	}

	/** Which depth range the graphics device uses (asked once; the shader must match it). */
	private int depthMode = -1;

	private final ChoiceSetting strength = add(new ChoiceSetting(
			"strength", "Shine", "How smooth and reflective surfaces are", 1, "Subtle", "Glossy", "Mirror"));

	private boolean noticeShown;

	public GlossyModule() {
		super("glossy", "Glossy Look", "Clean, smooth surfaces that slightly reflect the world around them", Category.VISUALS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		Glossy.effect = null;
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean shaders = EndVisuals.shadersOn();
		if (depthMode < 0) {
			depthMode = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? 1 : 0;
		}
		Glossy.effect = shaders ? null : EFFECTS[depthMode][strength.index()];
		if (shaders && !noticeShown && mc.player != null) {
			noticeShown = true;
			mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
					.append(Component.literal("A shader pack is on, so the Glossy Look is off (the pack draws the world itself).")
							.withStyle(ChatFormatting.GRAY)));
		}
	}

	/** Smoke test. */
	public void setStrengthForTest(int index) {
		strength.setIndex(index);
		if (depthMode < 0) {
			depthMode = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? 1 : 0;
		}
		Glossy.effect = EFFECTS[depthMode][index];
	}
}
