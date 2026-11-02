package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.fishing.FishingStats;
import dev.senlxng.skyblockmod.fishing.SeaCreature;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.FishingRodItem;

/**
 * Sea creatures: what you've caught (double hooks count twice), how many catches and how long
 * since your last rare one, an alert when a rare one appears, and a counter of sea creatures
 * alive near you against the cap (so you kill them before new catches stop spawning).
 */
public final class SeaCreaturesModule extends Module implements MessageListener, TickListener {
	private final BooleanSetting rareAlert = add(new BooleanSetting(
			"rare_alert", "Rare catch alert", "Title and ping when you catch a rare sea creature", true));
	private final NumberSetting cap = add(new NumberSetting(
			"cap", "Sea creature cap", "How many of your sea creatures can be alive at once", 20, 5, 60, 1, ""));
	private final BooleanSetting capWarn = add(new BooleanSetting(
			"cap_warn", "Cap warning", "Warn when you're 2 away from the cap", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("sea_creatures", "Sea Creatures", 0f, 0.62f,
			"Sea creatures: 123 (+40 today)", "Since rare: 45 catches · 1h 20m", "Nearby: 12 / 20"));
	private final String[] lines = new String[4];
	private long session;
	private long lastCatch;
	private int nearby;
	private boolean capWarned;
	private int ticks;

	public SeaCreaturesModule() {
		super("sea_creatures", "Sea Creatures", "Catches, time since a rare one, rare alerts and the sea creature cap",
				Category.FISHING);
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
	public void saveData(JsonObject out) {
		out.add("stats", FishingStats.SHARED.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		FishingStats.SHARED.fromJson(in.has("stats") && in.get("stats").isJsonObject() ? in.getAsJsonObject("stats") : null);
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || (!SkyblockContext.onSkyblock() && !testMode)) {
			return;
		}
		String line = TextUtil.clean(message.getString());
		if (line.contains(SeaCreature.DOUBLE_HOOK)) {
			FishingStats.SHARED.doubleHook();
			return;
		}
		SeaCreature c = SeaCreature.fromChat(line);
		if (c == null) {
			return;
		}
		long now = System.currentTimeMillis();
		long before = FishingStats.SHARED.total();
		FishingStats.SHARED.caught(c, now);
		session += FishingStats.SHARED.total() - before;
		lastCatch = now;
		ConfigManager.markDirty();
		if (c.rare && rareAlert.get()) {
			Alerts.alert(c.label + "!", ChatFormatting.GOLD, true, true);
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 20 != 0 || mc.player == null || mc.level == null) {
			return;
		}
		boolean rod = mc.player.getMainHandItem().getItem() instanceof FishingRodItem;
		long now = System.currentTimeMillis();
		boolean active = (SkyblockContext.onSkyblock() || testMode) && (rod || now - lastCatch < 5 * 60_000);
		if (!active) {
			hud.clear();
			return;
		}
		nearby = 0;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof ArmorStand && e.hasCustomName() && e.distanceToSqr(mc.player) < 40 * 40
					&& SeaCreature.fromTag(TextUtil.clean(e.getCustomName().getString())) != null) {
				nearby++;
			}
		}
		int limit = (int) Math.round(cap.get());
		if (nearby >= limit - 2 && capWarn.get() && !capWarned) {
			capWarned = true;
			Alerts.alert("Sea creatures: " + nearby + " / " + limit + ". Kill some!", ChatFormatting.YELLOW, true, true);
		} else if (nearby < limit - 4) {
			capWarned = false;
		}
		FishingStats s = FishingStats.SHARED;
		int n = 0;
		lines[n++] = "Sea creatures: " + TextUtil.formatNumber(s.total()) + (session > 0 ? " (+" + session + " now)" : "");
		long since = s.lastRareAt() > 0 ? now - s.lastRareAt() : -1;
		lines[n++] = "Since rare: " + s.sinceRare() + " catches" + (since >= 0 ? " · " + TextUtil.formatDuration(since / 1000.0) : "");
		lines[n++] = "Nearby: " + nearby + " / " + limit;
		hud.accent = nearby >= limit - 2 ? 0xFFFF5050 : dev.senlxng.skyblockmod.ui.Theme.ACCENT;
		hud.setLines(lines, n, mc.font);
	}

	public int nearbyForTest() {
		return nearby;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}

	/** Box (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}
