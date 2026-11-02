package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.combat.CombatText;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

/**
 * Damage per second from the damage numbers that pop up when you hit things (each number tag
 * is counted once). Shows the last few seconds and the whole fight; hides when you stop.
 */
public final class DpsModule extends Module implements TickListener {
	private static final int CAP = 512;

	private final NumberSetting window = add(new NumberSetting(
			"window", "Window", "DPS over this many recent seconds", 5, 2, 30, 1, " s"));
	private final NumberSetting idle = add(new NumberSetting(
			"idle", "Fight ends after", "A new fight starts after this long without damage", 10, 3, 60, 1, " s"));

	private final TextBoxElement hud = addHud(new TextBoxElement("dps", "DPS", 0.5f, 0.68f,
			"DPS 1.23M · fight 12.3M in 0:10"));
	private final IntOpenHashSet seen = new IntOpenHashSet();
	private final long[] at = new long[CAP];
	private final double[] amount = new double[CAP];
	private int head;
	private int size;
	private double fightTotal;
	private long fightStart;
	private long lastHit;
	private final String[] lines = new String[1];
	private int ticks;

	public DpsModule() {
		super("dps", "DPS", "Damage per second from your damage numbers", Category.COMBAT);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		seen.clear();
		size = 0;
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	/** Counts one damage number (also used by the smoke test). */
	public void addDamage(double dmg, long now) {
		if (now - lastHit > idle.get() * 1000) {
			fightTotal = 0;
			fightStart = now;
		}
		lastHit = now;
		fightTotal += dmg;
		at[head] = now;
		amount[head] = dmg;
		head = (head + 1) % CAP;
		size = Math.min(CAP, size + 1);
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 2 != 0 || mc.level == null || mc.player == null) {
			return;
		}
		if (SkyblockContext.onSkyblock() || testMode) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ArmorStand && e.hasCustomName() && !seen.contains(e.getId())
						&& e.distanceToSqr(mc.player) < 16 * 16) {
					seen.add(e.getId());
					double d = CombatText.damage(TextUtil.clean(e.getCustomName().getString()));
					if (!Double.isNaN(d) && d > 0) {
						addDamage(d, now());
					}
				}
			}
			if (seen.size() > 4000) {
				seen.clear(); // old ids; a stand seen again just counts once more at worst
			}
		}
		if (ticks % 10 != 0) {
			return;
		}
		long now = now();
		if (lastHit == 0 || now - lastHit > idle.get() * 1000) {
			hud.clear();
			return;
		}
		long win = Math.round(window.get() * 1000);
		double sum = 0;
		long oldest = now;
		for (int i = 1; i <= size; i++) {
			int idx = (head - i + CAP) % CAP;
			if (now - at[idx] > win) {
				break;
			}
			sum += amount[idx];
			oldest = at[idx];
		}
		double span = Math.max(1000, Math.min(win, now - Math.min(oldest, fightStart) + 500)) / 1000.0;
		long fightS = (lastHit - fightStart) / 1000;
		lines[0] = "DPS " + TextUtil.formatCompact(sum / span) + " · fight " + TextUtil.formatCompact(fightTotal)
				+ " in " + fightS / 60 + ":" + (fightS % 60 < 10 ? "0" : "") + fightS % 60;
		hud.setLines(lines, 1, mc.font);
	}

	public double fightTotal() {
		return fightTotal;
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
