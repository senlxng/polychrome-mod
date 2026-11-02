package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.alchemy.BrewTimers;
import dev.senlxng.skyblockmod.hud.BarBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Brewing timers: when you open a brewing stand that is brewing, its time left is remembered
 * (per stand), counted down in a box, and you get an alert when it's done. Reads the brewing
 * stand menu's own brew timer; opening a finished stand clears it.
 */
public final class BrewingModule extends Module implements ScreenListener, TickListener {
	private final BooleanSetting title = add(new BooleanSetting(
			"title", "Big title", "Show the done alert in the middle of the screen with a ping", true));
	private final BooleanSetting everywhere = add(new BooleanSetting(
			"everywhere", "Show everywhere", "Keep the box on screen away from your island too (the done alert works everywhere)", false));

	private final BarBoxElement hud = addHud(new BarBoxElement("brewing", "Brewing", 0.62f, 0.6f,
			"Brewing", "Stand 12, 70, -4   0:45", "Stand 14, 70, -4   ready"));
	private final BrewTimers brews = new BrewTimers();
	private final List<BrewTimers.Brew> finished = new ArrayList<>();
	private BrewingStandScreen open;
	private BlockPos openPos;
	private int ticks;

	public BrewingModule() {
		super("brewing", "Brewing Timers", "Time left on your brewing stands and an alert when a brew is done", Category.SKILLS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		open = null;
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("brews", brews.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		brews.fromJson(in.get("brews"));
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen s, int width, int height) {
		if (s instanceof BrewingStandScreen b && b != open) {
			open = b;
			openPos = lookedAt(mc);
		}
	}

	private static BlockPos lookedAt(Minecraft mc) {
		HitResult hit = mc.hitResult;
		if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
			return bh.getBlockPos();
		}
		return mc.player == null ? BlockPos.ZERO : mc.player.blockPosition();
	}

	@Override
	public void onTick(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (open != null && mc.gui.screen() == open && openPos != null) {
			int brewTicks = open.getMenu().getBrewingTicks();
			observe(openPos, brewTicks / 20.0, now);
		} else if (open != null && mc.gui.screen() != open) {
			open = null;
		}
		if (++ticks % 20 != 0) {
			return;
		}
		finished.clear();
		brews.tick(now, finished);
		for (BrewTimers.Brew b : finished) {
			Alerts.alert("Brew done at " + b.x + ", " + b.y + ", " + b.z + "!", ChatFormatting.LIGHT_PURPLE, title.get(), title.get());
		}
		if (finished.size() > 0) {
			dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
		}
		boolean show = !brews.all().isEmpty() && (SkyblockContext.onSkyblock() || testMode)
				&& (everywhere.get() || testMode || SkyblockContext.island() == dev.senlxng.skyblockmod.skyblock.Island.PRIVATE_ISLAND);
		if (!show) {
			hud.clear();
			return;
		}
		hud.begin();
		hud.line("Brewing", brews.all().size() > 4 ? brews.all().size() + " stands" : null);
		int shown = 0;
		for (BrewTimers.Brew b : brews.all()) {
			if (shown++ >= 4) {
				break;
			}
			String label = "Stand " + b.x + ", " + b.y + ", " + b.z;
			if (b.done) {
				hud.line(label, "ready");
			} else {
				hud.bar(label, mmss(b.secondsLeft(now)), b.progress(now));
			}
		}
		hud.end(mc.font);
	}

	/** One reading of a stand's menu (also the smoke test's way in). */
	public void observe(BlockPos pos, double secondsLeft, long now) {
		BrewTimers.Brew before = brews.find(BrewTimers.key(pos.getX(), pos.getY(), pos.getZ()));
		int size = brews.all().size();
		brews.observe(pos.getX(), pos.getY(), pos.getZ(), secondsLeft, now);
		if (before == null && brews.all().size() != size) {
			dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
		}
	}

	private static String mmss(double sec) {
		long s = Math.round(sec);
		return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			brews.clear();
			hud.clear();
		}
	}

	public BrewTimers brewsForTest() {
		return brews;
	}

	public BarBoxElement hudForTest() {
		return hud;
	}
}
