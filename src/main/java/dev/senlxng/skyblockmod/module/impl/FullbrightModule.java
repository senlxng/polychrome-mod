package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.utilities.Fullbright;
import dev.senlxng.skyblockmod.visuals.EndVisuals;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * M11: see in the dark. Brightens Minecraft's lightmap (like night vision) without changing
 * the Brightness option. A key flips it on and off while the module is enabled.
 */
public final class FullbrightModule extends Module implements TickListener {
	private final BooleanSetting active = add(new BooleanSetting(
			"active", "On", "Whether it's brightening right now (the toggle key flips this)", true));
	private final NumberSetting strength = add(new NumberSetting(
			"strength", "Strength", "How bright dark places get", 100, 10, 100, 5, "%"));
	private final KeySetting toggleKey = add(new KeySetting(
			"toggle_key", "Toggle key", "Turns the brightening on/off while playing (no screen open)", KeySetting.NONE));

	private boolean keyWasDown;
	private boolean noticeShown;

	public FullbrightModule() {
		super("fullbright", "Fullbright",
				"See in dark caves and at night, without touching the Brightness option", Category.UTILITIES);
	}

	@Override
	protected void onEnable() {
		keyWasDown = false;
	}

	@Override
	protected void onDisable() {
		Fullbright.strength = 0;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (toggleKey.isBound()) {
			boolean down = mc.gui.screen() == null && InputConstants.isKeyDown(mc.getWindow(), toggleKey.get());
			if (down && !keyWasDown) {
				active.set(!active.get());
				if (mc.player != null) {
					mc.player.sendOverlayMessage(Component.literal("Fullbright " + (active.get() ? "on" : "off"))
							.withStyle(ChatFormatting.GRAY));
				}
			}
			keyWasDown = down;
		}
		Fullbright.strength = active.get() ? (float) (strength.get() / 100.0) : 0f;
		// Shader packs light the world themselves; our lightmap change has no effect there
		if (active.get() && !noticeShown && mc.player != null && EndVisuals.shadersOn()) {
			noticeShown = true;
			mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
					.append(Component.literal("A shader pack is on, so Fullbright has no visible effect"
							+ " (shaders do their own lighting).").withStyle(ChatFormatting.GRAY)));
		}
	}

	/** Smoke test. */
	public void setActive(boolean value) {
		active.set(value);
	}
}
