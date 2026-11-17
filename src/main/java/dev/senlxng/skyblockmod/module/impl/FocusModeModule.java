package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.visuals.EndVisuals;
import dev.senlxng.skyblockmod.visuals.FocusMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Focus Mode: like End Visuals, but anywhere and on a switch. The world gets darker, mobs and
 * players stay fully lit, and a light screen effect makes it all look a bit glossy and clean.
 * Turn it on in the menu (or with the toggle key).
 */
public final class FocusModeModule extends Module implements TickListener {
	private final NumberSetting world = add(new NumberSetting(
			"world", "World brightness", "How bright the world stays (100% = normal)", 45, 10, 100, 5, "%"));
	private final NumberSetting entities = add(new NumberSetting(
			"entities", "Entity brightness", "How brightly mobs and players are lit, whatever the world light", 100, 0, 100, 10, "%"));
	private final BooleanSetting players = add(new BooleanSetting(
			"players", "Players too", "Light up players as well as mobs", true));
	private final BooleanSetting gloss = add(new BooleanSetting(
			"gloss", "Glossy look", "Soft glow on bright things, crisp edges and a light vignette", true));
	private final KeySetting toggleKey = add(new KeySetting(
			"toggle_key", "Toggle key", "Turns Focus Mode on/off while playing (no screen open)", KeySetting.NONE));

	private boolean keyWasDown;
	private boolean noticeShown;

	public FocusModeModule() {
		super("focus_mode", "Focus Mode", "Darker world, bright mobs and players, a clean glossy look", Category.VISUALS);
	}

	@Override
	protected void onEnable() {
		keyWasDown = false;
		FocusMode.active = true;
	}

	@Override
	protected void onDisable() {
		FocusMode.active = false;
		FocusMode.worldFactor = 1f;
		FocusMode.setEffect(Minecraft.getInstance(), false);
	}

	@Override
	public void onTick(Minecraft mc) {
		// The key only works while the module is on in the menu, so it flips a temporary pause
		if (toggleKey.isBound()) {
			boolean down = mc.gui.screen() == null && InputConstants.isKeyDown(mc.getWindow(), toggleKey.get());
			if (down && !keyWasDown) {
				FocusMode.active = !FocusMode.active;
				if (mc.player != null) {
					mc.player.sendOverlayMessage(Component.literal("Focus Mode " + (FocusMode.active ? "on" : "off"))
							.withStyle(ChatFormatting.GRAY));
				}
			}
			keyWasDown = down;
		}
		float target = FocusMode.active ? (float) (world.get() / 100.0) : 1f;
		FocusMode.worldFactor += (target - FocusMode.worldFactor) * 0.25f; // fades in over ~half a second
		if (Math.abs(target - FocusMode.worldFactor) < 0.005f) {
			FocusMode.worldFactor = target;
		}
		FocusMode.entityLight = (int) Math.round(entities.get() / 100.0 * 15);
		FocusMode.playersToo = players.get();
		boolean shaders = EndVisuals.shadersOn();
		if (mc.level != null) {
			FocusMode.setEffect(mc, FocusMode.active && gloss.get() && !shaders);
		}
		if (FocusMode.active && shaders && !noticeShown && mc.player != null) {
			noticeShown = true;
			mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
					.append(Component.literal("A shader pack is on, so Focus Mode skips its glossy effect"
							+ " (the pack draws the screen itself).").withStyle(ChatFormatting.GRAY)));
		}
	}

	/** Smoke test. */
	public boolean effectShowing() {
		return FocusMode.effectShowing(Minecraft.getInstance());
	}
}
