package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.minecraft.client.Minecraft;

/**
 * M11: keys for SkyBlock menus. Pressing a key sends that one command, exactly what typing
 * it in chat would send. One press = one command: no repeats, chains or timers, and at most
 * one command every half second. All keys start unbound.
 */
public final class CommandHotkeysModule extends Module implements TickListener {
	private static final long MIN_GAP_MS = 500;

	/** Display name and command (without the slash). */
	private static final String[][] COMMANDS = {
			{"Wardrobe", "wardrobe"},
			{"Pets", "pets"},
			{"Storage", "storage"},
			{"Equipment", "equipment"},
			{"Bazaar", "bz"},
			{"SkyBlock menu", "sbmenu"},
	};

	private final KeySetting[] keys = new KeySetting[COMMANDS.length];
	private final boolean[] wasDown = new boolean[COMMANDS.length];
	private final BooleanSetting skyblockOnly;
	private long lastSent;

	public CommandHotkeysModule() {
		super("command_hotkeys", "Command Hotkeys",
				"Keys that open Wardrobe, Pets, Storage and other SkyBlock menus (one command per press)", Category.UTILITIES);
		for (int i = 0; i < COMMANDS.length; i++) {
			keys[i] = add(new KeySetting("key_" + COMMANDS[i][1], COMMANDS[i][0],
					"Sends /" + COMMANDS[i][1] + " when pressed (no screen open)", KeySetting.NONE));
		}
		skyblockOnly = add(new BooleanSetting("skyblock_only", "Only on SkyBlock",
				"Ignore the keys outside SkyBlock", true));
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		java.util.Arrays.fill(wasDown, true); // a key already held when turning on doesn't fire
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean canSend = mc.player != null && mc.gui.screen() == null
				&& (!skyblockOnly.get() || SkyblockContext.onSkyblock());
		for (int i = 0; i < keys.length; i++) {
			if (!keys[i].isBound()) {
				continue;
			}
			boolean down = canSend && InputConstants.isKeyDown(mc.getWindow(), keys[i].get());
			if (down && !wasDown[i]) {
				send(mc, i);
			}
			wasDown[i] = down;
		}
	}

	/** Sends command {@code i} if the half-second gap has passed. True if it was sent. */
	private boolean send(Minecraft mc, int i) {
		long now = System.currentTimeMillis();
		if (now - lastSent < MIN_GAP_MS || mc.player == null) {
			return false;
		}
		lastSent = now;
		mc.player.connection.sendCommand(COMMANDS[i][1]);
		return true;
	}

	/** Smoke test: the same path a key press takes. */
	public boolean pressForTest(Minecraft mc, int i) {
		return send(mc, i);
	}

	public static String commandForTest(int i) {
		return COMMANDS[i][1];
	}
}
