package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.debug.Capture;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;

/**
 * Saves what Polychrome reads right now (scoreboard, tab list, chat, items, the open menu...)
 * to a text file, for turning real Hypixel text into test samples. With {@code /polychrome
 * capture}, or a key, which also works while a menu is open (so menus can be captured).
 */
public final class CaptureModule extends Module implements TickListener {
	private final KeySetting key = add(new KeySetting(
			"key", "Capture key", "Saves a capture; works inside menus too (the command can't, chat closes them)", KeySetting.NONE));
	private boolean wasDown = true;

	public CaptureModule() {
		super("capture", "Capture",
				"Saves what Polychrome reads to a text file, to help fix things for real Hypixel text", Category.GENERAL);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (!key.isBound()) {
			return;
		}
		boolean down = InputConstants.isKeyDown(mc.getWindow(), key.get());
		if (down && !wasDown) {
			capture(mc);
		}
		wasDown = down;
	}

	/** Makes a capture and says where it went. */
	public static void capture(Minecraft mc) {
		Path file = Capture.capture(mc);
		if (mc.player != null) {
			mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
					.append(Component.literal("Saved " + file.getFileName() + " in config/polychrome/captures")
							.withStyle(ChatFormatting.GRAY)));
		}
	}
}
