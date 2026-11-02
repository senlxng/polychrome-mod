package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.FishingHook;

/**
 * Bobber timer and bite cue: how long your bobber has been in the water or lava, and a
 * title + ping when Hypixel's "!!!" appears over it (a fish bit). You still reel in yourself;
 * it never clicks.
 */
public final class BobberModule extends Module implements TickListener {
	private final BooleanSetting biteTitle = add(new BooleanSetting(
			"bite_title", "Bite title", "Show \"!!!\" in the middle of the screen when a fish bites", true));
	private final BooleanSetting biteSound = add(new BooleanSetting(
			"bite_sound", "Bite ping", "Play a ping when a fish bites", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("bobber", "Bobber", 0.5f, 0.6f, "Bobber 12.3s"));
	private final String[] lines = new String[1];
	private int hookId = -1;
	private long inLiquidAt = -1;
	private boolean bitten;
	private int bites;
	private int ticks;
	private long shownTenths = -1;

	public BobberModule() {
		super("bobber", "Bobber Timer", "Time your bobber has been in, and a title + ping when a fish bites", Category.FISHING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.player == null || mc.level == null || ++ticks % 2 != 0) {
			return; // 10 checks a second is plenty
		}
		FishingHook hook = mc.player.fishing;
		if (hook == null || hook.isRemoved() || (!SkyblockContext.onSkyblock() && !testMode)) {
			hookId = -1;
			inLiquidAt = -1;
			bitten = false;
			hud.clear();
			return;
		}
		long now = System.nanoTime() / 1_000_000;
		if (hook.getId() != hookId) {
			hookId = hook.getId();
			inLiquidAt = -1;
			bitten = false;
		}
		if (inLiquidAt < 0 && (hook.isInWater() || hook.isInLava() || testMode)) {
			inLiquidAt = now;
		}
		boolean bite = false;
		for (Entity e : mc.level.getEntities(hook, hook.getBoundingBox().inflate(1, 3, 1))) {
			if (e instanceof ArmorStand && e.hasCustomName() && TextUtil.clean(e.getCustomName().getString()).contains("!!!")) {
				bite = true;
				break;
			}
		}
		if (bite && !bitten) {
			bites++;
			if (biteTitle.get()) {
				Alerts.titleOnly("!!!", ChatFormatting.RED, biteSound.get());
			} else if (biteSound.get() && mc.player != null) {
				mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.5f);
			}
		}
		bitten = bite;
		long tenths = inLiquidAt < 0 ? -2 : (now - inLiquidAt) / 100 * 2 + (bite ? 1 : 0);
		if (tenths == shownTenths && hud.hasContent()) {
			return; // same text as now
		}
		shownTenths = tenths;
		long t = (now - inLiquidAt) / 100;
		lines[0] = inLiquidAt < 0 ? "Bobber: casting" : "Bobber " + t / 10 + "." + t % 10 + "s" + (bite ? "  !!!" : "");
		hud.accent = bite ? 0xFFFF5050 : dev.senlxng.skyblockmod.ui.Theme.ACCENT;
		hud.setLines(lines, 1, mc.font);
	}

	public int bitesForTest() {
		return bites;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}
}
