package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.party.Party;
import dev.senlxng.skyblockmod.party.PartyActions;
import dev.senlxng.skyblockmod.party.PartyChat;
import dev.senlxng.skyblockmod.skyblock.LegacyText;
import dev.senlxng.skyblockmod.ui.PartyScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Party Menu (0.5.0-alpha): follows who is in your Hypixel party from the party chat lines
 * ({@link PartyChat}, only reads) and opens a menu with one-click party commands. Every button
 * sends exactly one {@code /p ...} command when clicked, never on its own.
 */
public final class PartyModule extends Module implements MessageListener, TickListener {
	private static final long MIN_GAP_MS = 500;

	private final KeySetting key = add(new KeySetting("key_menu", "Party Menu key",
			"Opens the Party Menu (also: Right Shift menu button, /poly party)", KeySetting.NONE));
	private final BooleanSetting confirm = add(new BooleanSetting("confirm", "Confirm risky actions",
			"Transfer, kick, leave and disband need a second click within 3 seconds", true));

	private static PartyModule instance;
	private final Party party = new Party();
	private boolean wasDown = true;
	private long lastSent;
	private boolean testMode;
	private final List<String> sentForTest = new ArrayList<>();

	public PartyModule() {
		super("party", "Party Menu", "Your party's members, leader and online state, with one-click /p commands",
				Category.PARTY);
		if (instance == null) {
			instance = this;
			// Leaving Hypixel: we can't know the party any more
			ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(instance.party::clear));
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		wasDown = true; // a key already held when turning on doesn't fire
	}

	@Override
	protected void onDisable() {
		party.clear();
	}

	public Party party() {
		return party;
	}

	public boolean confirmRisky() {
		return confirm.get();
	}

	/** Your own name as Hypixel writes it in chat. */
	public static String myName(Minecraft mc) {
		return mc.player != null ? mc.player.getName().getString() : mc.getUser().getName();
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return;
		}
		PartyChat.apply(party, LegacyText.of(message), myName(Minecraft.getInstance()));
	}

	@Override
	public void onTick(Minecraft mc) {
		if (!key.isBound()) {
			return;
		}
		boolean down = mc.player != null && mc.gui.screen() == null && InputConstants.isKeyDown(mc.getWindow(), key.get());
		if (down && !wasDown) {
			mc.gui.setScreen(new PartyScreen(this));
		}
		wasDown = down;
	}

	/**
	 * Sends one party command (a button was clicked). Returns the command sent ("p warp"), or
	 * null if nothing was sent (bad name, or the half-second gap since the last one).
	 */
	public String send(PartyActions.Action action, String name) {
		Minecraft mc = Minecraft.getInstance();
		String cmd = PartyActions.command(action, name);
		long now = System.currentTimeMillis();
		if (cmd == null || mc.player == null || now - lastSent < MIN_GAP_MS) {
			return null;
		}
		lastSent = now;
		if (testMode) {
			sentForTest.add(cmd);
		} else {
			mc.player.connection.sendCommand(cmd);
		}
		return cmd;
	}

	/** Smoke test: commands are recorded instead of sent. */
	public void setTestMode(boolean v) {
		testMode = v;
		sentForTest.clear();
		lastSent = 0;
	}

	public List<String> sentForTest() {
		return sentForTest;
	}
}
