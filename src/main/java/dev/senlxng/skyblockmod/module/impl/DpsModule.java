package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.combat.CombatText;
import dev.senlxng.skyblockmod.combat.DamageOwnership;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;

/**
 * Damage per second from the damage numbers that pop up when you hit things (each number tag
 * is counted once). Shows the last few seconds and the whole fight; hides when you stop.
 *
 * <p>Hypixel shows every player's damage numbers. With "Only my damage" (on by default) a
 * number only counts when it appears right after one of your own hits, item abilities or
 * arrows, close to where it happened ({@link DamageOwnership}). The attack / use callbacks only
 * watch: they always PASS and never change what the click does.
 */
public final class DpsModule extends Module implements TickListener {
	private static final int CAP = 512;

	private final NumberSetting window = add(new NumberSetting(
			"window", "Window", "DPS over this many recent seconds", 5, 2, 30, 1, " s"));
	private final NumberSetting idle = add(new NumberSetting(
			"idle", "Fight ends after", "A new fight starts after this long without damage", 10, 3, 60, 1, " s"));

	private final BooleanSetting onlyMine = add(new BooleanSetting(
			"only_mine", "Only my damage",
			"Count a damage number only if it pops up right after your own hit, ability or arrow nearby."
					+ " Off = every number near you (also other players')", true));

	private static DpsModule instance;
	private final DamageOwnership own = new DamageOwnership();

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
		if (instance == null) {
			instance = this;
			// Only remember what you did; never changes what happens (always PASS)
			AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
				if (instance.isEnabled() && level.isClientSide() && player == Minecraft.getInstance().player) {
					instance.own.recordHit(now(), target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ());
				}
				return InteractionResult.PASS;
			});
			UseItemCallback.EVENT.register((player, level, hand) -> {
				if (instance.isEnabled() && level.isClientSide() && player == Minecraft.getInstance().player) {
					Item item = player.getItemInHand(hand).getItem();
					// Bows / crossbows / rods: their projectiles are followed instead
					if (!player.getItemInHand(hand).isEmpty() && !(item instanceof BowItem)
							&& !(item instanceof CrossbowItem) && !(item instanceof FishingRodItem)) {
						instance.own.recordAbility(now(), player.getX(), player.getY() + 1, player.getZ());
					}
				}
				return InteractionResult.PASS;
			});
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		seen.clear();
		own.clear();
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
			long now = now();
			boolean mineOnly = onlyMine.get();
			if (mineOnly) {
				// First your projectiles, so an arrow that lands this tick is known before its number
				for (Entity e : mc.level.entitiesForRendering()) {
					if (e instanceof Projectile p && p.getOwner() == mc.player) {
						own.trackProjectile(e.getId(), now, e.getX(), e.getY(), e.getZ());
					}
				}
			}
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ArmorStand && e.hasCustomName() && !seen.contains(e.getId())
						&& e.distanceToSqr(mc.player) < 16 * 16) {
					seen.add(e.getId());
					double d = CombatText.damage(TextUtil.clean(e.getCustomName().getString()));
					if (!Double.isNaN(d) && d > 0 && (!mineOnly || own.isMine(now, e.getX(), e.getY(), e.getZ()))) {
						addDamage(d, now);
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
