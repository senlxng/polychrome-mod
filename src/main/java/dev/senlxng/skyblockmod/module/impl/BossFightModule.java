package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.bossbar.BossTag;
import dev.senlxng.skyblockmod.bossbar.SlayerBoss;
import dev.senlxng.skyblockmod.combat.BossMechanics;
import dev.senlxng.skyblockmod.combat.KillTimes;
import dev.senlxng.skyblockmod.config.ConfigManager;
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
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;

/**
 * Your slayer boss fight: how long it's been going, your best time for that boss and tier,
 * how fast its health drops (and so roughly when it dies), and tips from the tags floating
 * over it (Voidgloom hit shield, Inferno attunement, Riftstalker Twinclaws). Urgent ones and
 * a Voidgloom beacon near you get a title and a ping. It only reads; it never acts.
 */
public final class BossFightModule extends Module implements TickListener {
	private static final int MAX_LINES = 5;

	private final BooleanSetting warnings = add(new BooleanSetting(
			"warnings", "Attack warnings", "Title and ping for urgent boss attacks (Twinclaws, Voidgloom beacon)", true));
	private final BooleanSetting tips = add(new BooleanSetting(
			"tips", "Mechanic tips", "Show shield hits, attunement and other boss tags in the box", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("boss_fight", "Boss Fight", 0.5f, 0.3f,
			"Revenant Horror IV · 0:42 (best 0:31)", "Health -340k/s · ~0:15 left", "Shield: 15 hits"));
	private final KillTimes best = new KillTimes();
	private final String[] lines = new String[MAX_LINES];
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private int bossId = -1;
	private String bossName;
	private long spawnAt;
	private double maxHealth;
	private double lastHealth;
	private long hpAt;
	private double hpRate = Double.NaN;
	private String lastUrgent = "";
	private long lastUrgentAt;
	private boolean beaconWarned;
	private int ticks;
	private boolean testMode;

	public BossFightModule() {
		super("boss_fight", "Boss Fight", "Fight timer and best time, boss health per second, attack warnings and tips",
				Category.SLAYER);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		bossId = -1;
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("best", best.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		best.fromJson(in.has("best") && in.get("best").isJsonObject() ? in.getAsJsonObject("best") : null);
	}

	public KillTimes bestTimes() {
		return best;
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 5 != 0 || mc.level == null || mc.player == null) {
			return;
		}
		boolean quest = !SkyblockContext.slayerBoss().isEmpty() || testMode;
		if (!quest && bossId < 0) {
			hud.clear();
			return;
		}
		if (bossId < 0 || ticks % 20 == 0) {
			int id = SlayerBoss.current(mc);
			if (id != bossId && id >= 0) {
				start(id);
			}
		}
		Entity tag = bossId < 0 ? null : mc.level.getEntity(bossId);
		BossTag.Parsed p = tag == null || !tag.hasCustomName() ? null : BossTag.parse(tag.getCustomName().getString());
		long now = now();
		if (p == null) {
			if (bossId >= 0) {
				end(now);
			}
			hud.clear();
			return;
		}
		health(p.health(), now);
		int n = 0;
		long bestMs = best.best(bossName);
		lines[n++] = bossName + " · " + clock(now - spawnAt) + (bestMs > 0 ? " (best " + clock(bestMs) + ")" : "");
		if (!Double.isNaN(hpRate) && hpRate > 0) {
			lines[n++] = "Health -" + TextUtil.formatCompact(hpRate) + "/s · ~" + clock((long) (p.health() / hpRate * 1000)) + " left";
		}
		n = mechanics(mc, tag, n);
		hud.setLines(lines, n, mc.font);
	}

	private void start(int id) {
		bossId = id;
		String quest = SkyblockContext.slayerBoss();
		bossName = quest.isEmpty() ? "Boss" : quest;
		spawnAt = now();
		maxHealth = 0;
		lastHealth = Double.NaN;
		hpRate = Double.NaN;
		beaconWarned = false;
	}

	private void health(double hp, long now) {
		if (bossName.equals("Boss")) {
			String quest = SkyblockContext.slayerBoss();
			if (!quest.isEmpty()) {
				bossName = quest;
			}
		}
		maxHealth = Math.max(maxHealth, hp);
		if (!Double.isNaN(lastHealth) && now > hpAt) {
			double rate = (lastHealth - hp) / ((now - hpAt) / 1000.0);
			hpRate = Double.isNaN(hpRate) ? rate : hpRate * 0.7 + rate * 0.3; // smoothed
		}
		lastHealth = hp;
		hpAt = now;
	}

	/** The boss tag is gone: if it was nearly dead, that's a kill. */
	private void end(long now) {
		if (maxHealth > 0 && lastHealth <= maxHealth * 0.15) {
			long took = now - spawnAt;
			if (best.record(bossName, took)) {
				Alerts.chat(bossName + " killed in " + clock(took) + " (new best!)", ChatFormatting.GREEN);
				ConfigManager.markDirty();
			} else {
				Alerts.chat(bossName + " killed in " + clock(took) + " (best " + clock(best.best(bossName)) + ")", ChatFormatting.GRAY);
			}
		}
		bossId = -1;
	}

	private int mechanics(Minecraft mc, Entity tag, int n) {
		if (tips.get()) {
			for (Entity o : mc.level.getEntities(tag, tag.getBoundingBox().inflate(1.5, 3.5, 1.5))) {
				if (n >= MAX_LINES || !(o instanceof ArmorStand) || !o.hasCustomName()) {
					continue;
				}
				BossMechanics.Tip tip = BossMechanics.tip(TextUtil.clean(o.getCustomName().getString()));
				if (tip != null) {
					lines[n++] = tip.text();
					urgent(tip);
				}
			}
		}
		if (bossName.contains("Voidgloom") && ticks % 10 == 0 && n < MAX_LINES) {
			double d = nearestBeacon(mc);
			if (d >= 0) {
				lines[n++] = "Beacon " + Math.round(d) + "m away!";
				if (!beaconWarned) {
					beaconWarned = true;
					urgent(new BossMechanics.Tip("Beacon! Break it", true));
				}
			} else {
				beaconWarned = false;
			}
		}
		return n;
	}

	private void urgent(BossMechanics.Tip tip) {
		long now = now();
		if (!tip.urgent() || !warnings.get() || (tip.text().equals(lastUrgent) && now - lastUrgentAt < 5000)) {
			return;
		}
		lastUrgent = tip.text();
		lastUrgentAt = now;
		Alerts.alert(tip.text(), ChatFormatting.RED, true, true);
	}

	/** Distance to the nearest beacon block within 10 blocks, or -1. */
	private double nearestBeacon(Minecraft mc) {
		BlockPos c = mc.player.blockPosition();
		double bestSq = -1;
		for (int x = -10; x <= 10; x++) {
			for (int y = -4; y <= 4; y++) {
				for (int z = -10; z <= 10; z++) {
					if (mc.level.getBlockState(pos.set(c.getX() + x, c.getY() + y, c.getZ() + z)).is(Blocks.BEACON)) {
						double d = x * x + y * y + z * z;
						if (bestSq < 0 || d < bestSq) {
							bestSq = d;
						}
					}
				}
			}
		}
		return bestSq < 0 ? -1 : Math.sqrt(bestSq);
	}

	private static String clock(long ms) {
		long s = Math.max(0, ms / 1000);
		return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
	}

	public void setTestMode(boolean v) {
		testMode = v;
	}

	/** Box (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}
