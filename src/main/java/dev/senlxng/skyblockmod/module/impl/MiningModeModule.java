package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.mining.MiningModeColors;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.visuals.FlatBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Map;

/**
 * Mining Mode: Hard Stone (the stone texture) becomes one flat colour and every gemstone (stained
 * glass + panes) one flat colour of its own, so gems stand out. A key flips it on and off; by
 * default only on the mining islands. Instant: {@link FlatBlocks} repaints the block atlas.
 * Only how blocks look changes (no blocks are shown through walls).
 */
public final class MiningModeModule extends Module implements TickListener {
	private final BooleanSetting active = add(new BooleanSetting(
			"active", "On", "Whether Mining Mode is showing right now (the toggle key flips this)", true));
	private final KeySetting toggleKey = add(new KeySetting(
			"toggle_key", "Toggle key", "Turns Mining Mode on/off while playing (no screen open)", KeySetting.NONE));
	private final BooleanSetting miningOnly = add(new BooleanSetting(
			"mining_only", "Only while mining",
			"Only in the Dwarven Mines, Glacite Tunnels, Crystal Hollows and Mineshafts (stone looks normal elsewhere)", true));
	private final BooleanSetting hardStone = add(new BooleanSetting(
			"hard_stone", "Hard Stone", "Paint Hard Stone (stone) one flat colour", true));
	private final ColorSetting stoneColor = add(new ColorSetting(
			"stone_color", "Hard Stone colour", "The one colour Hard Stone becomes", 0xFF555555));
	private final BooleanSetting gems = add(new BooleanSetting(
			"gems", "Gemstones", "Paint each gemstone one flat colour of its own (Ruby red, Sapphire light blue, ...)", true));

	private boolean keyWasDown;
	private boolean testMode;

	public MiningModeModule() {
		super("mining_mode", "Mining Mode",
				"Hard Stone in one flat colour and each gemstone in its own flat colour, toggled with a key",
				Category.MINING);
	}

	@Override
	protected void onEnable() {
		keyWasDown = false;
	}

	@Override
	protected void onDisable() {
		FlatBlocks.apply(Minecraft.getInstance(), Map.of(), 0);
	}

	@Override
	public void onTick(Minecraft mc) {
		if (toggleKey.isBound()) {
			boolean down = mc.gui.screen() == null && toggleKey.isDown(mc.getWindow());
			if (down && !keyWasDown) {
				active.set(!active.get());
				if (mc.player != null) {
					mc.player.sendOverlayMessage(Component.literal("Mining Mode " + (active.get() ? "on" : "off"))
							.withStyle(ChatFormatting.GRAY));
				}
			}
			keyWasDown = down;
		}
		boolean here = active.get() && (!miningOnly.get() || MiningState.onMiningIsland() || testMode);
		boolean stone = here && hardStone.get();
		boolean gem = here && gems.get();
		int key = MiningModeColors.key(stone, stoneColor.get(), gem);
		if (!FlatBlocks.upToDate(mc, key)) {
			FlatBlocks.apply(mc, MiningModeColors.build(stone, stoneColor.get(), gem), key);
		}
	}

	/** Smoke test: counts as a mining island. */
	public void setTestMode(boolean v) {
		testMode = v;
	}
}
