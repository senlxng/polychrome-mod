package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.dungeon.DungeonText;
import dev.senlxng.skyblockmod.highlight.MobGlow;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Blaze;

import java.util.ArrayList;
import java.util.List;

/**
 * Dungeon puzzle answers (it only shows the answer; you do the puzzle):
 * <ul>
 *   <li><b>Three Weirdos</b>: the one telling the truth has the reward; their name goes in chat
 *       and the box, with a marker over them.</li>
 *   <li><b>Blaze</b>: the blazes in health order; the next one glows green, the one after
 *       yellow (lowest first, or highest first: setting).</li>
 * </ul>
 */
public final class PuzzlesModule extends Module implements MessageListener, TickListener {
	private final BooleanSetting weirdos = add(new BooleanSetting(
			"weirdos", "Three Weirdos", "Say which weirdo's chest has the reward", true));
	private final BooleanSetting blaze = add(new BooleanSetting(
			"blaze", "Blaze order", "Make the next blaze to hit glow", true));
	private final ChoiceSetting blazeOrder = add(new ChoiceSetting(
			"blaze_order", "Blaze start", "Which blaze comes first", 0, "Lowest health first", "Highest health first"));

	private final TextBoxElement hud = addHud(new TextBoxElement("puzzles", "Puzzles", 0.5f, 0.2f,
			"Weirdos: open Rosetta's chest", "Blaze: 4 left"));
	private final String[] lines = new String[2];
	private String weirdoAnswer;
	private int blazesLeft = -1;
	private final List<Entity> blazes = new ArrayList<>();
	private final List<Double> health = new ArrayList<>();
	private final Int2ObjectOpenHashMap<Integer> marks = new Int2ObjectOpenHashMap<>();
	private int ticks;

	public PuzzlesModule() {
		super("puzzles", "Puzzle Helper", "Answers for Three Weirdos and the Blaze puzzle (you solve it)", Category.DUNGEONS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		marks.clear();
		MobGlow.setExtra(marks);
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || !weirdos.get() || (!SkyblockContext.inDungeon() && !testMode)) {
			return;
		}
		String who = DungeonText.weirdo(TextUtil.clean(message.getString()));
		if (who == null || who.equals(weirdoAnswer)) {
			return;
		}
		weirdoAnswer = who;
		Alerts.chat("Three Weirdos: open " + who + "'s chest", ChatFormatting.GREEN);
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.player != null) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ArmorStand && e.hasCustomName() && e.distanceToSqr(mc.player) < 30 * 30
						&& TextUtil.clean(e.getCustomName().getString()).equals(who)) {
					WaypointService.add(new Waypoint(who + "'s chest", "puzzle", e.getX(), e.getY() - 1, e.getZ(),
							0xFF50FF78, System.currentTimeMillis() + 120_000));
				}
			}
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 10 != 0 || mc.level == null || mc.player == null) {
			return;
		}
		if (!SkyblockContext.inDungeon() && !testMode) {
			if (weirdoAnswer != null || blazesLeft >= 0 || !marks.isEmpty()) {
				weirdoAnswer = null;
				blazesLeft = -1;
				marks.clear();
				MobGlow.setExtra(marks);
				hud.clear();
			}
			return;
		}
		if (blaze.get()) {
			blazeOrder(mc);
		}
		int n = 0;
		if (weirdoAnswer != null) {
			lines[n++] = "Weirdos: open " + weirdoAnswer + "'s chest";
		}
		if (blazesLeft > 0) {
			lines[n++] = "Blaze: " + blazesLeft + " left";
		}
		if (n == 0) {
			hud.clear();
		} else {
			hud.setLines(lines, n, mc.font);
		}
	}

	/** Finds blaze health tags near you, sorts them, and marks the next two blazes. */
	private void blazeOrder(Minecraft mc) {
		blazes.clear();
		health.clear();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand) || !e.hasCustomName() || e.distanceToSqr(mc.player) > 32 * 32) {
				continue;
			}
			double hp = DungeonText.blazeHealth(TextUtil.clean(e.getCustomName().getString()));
			if (Double.isNaN(hp) || hp <= 0) {
				continue;
			}
			Entity b = blazeUnder(mc, e);
			if (b != null) {
				int at = 0;
				boolean high = blazeOrder.index() == 1;
				while (at < health.size() && (high ? health.get(at) >= hp : health.get(at) <= hp)) {
					at++;
				}
				blazes.add(at, b);
				health.add(at, hp);
			}
		}
		marks.clear();
		if (blazes.size() >= 2) { // a single blaze isn't the puzzle
			marks.put(blazes.get(0).getId(), (Integer) 0xFF30FF60);
			marks.put(blazes.get(1).getId(), (Integer) 0xFFFFE030);
			blazesLeft = blazes.size();
		} else {
			blazesLeft = blazes.isEmpty() ? -1 : blazes.size();
		}
		MobGlow.setExtra(marks);
	}

	private static Entity blazeUnder(Minecraft mc, Entity stand) {
		Entity best = null;
		double bestSq = 3 * 3;
		for (Entity e : mc.level.getEntities(stand, stand.getBoundingBox().inflate(1.5, 3, 1.5))) {
			if (e instanceof Blaze) {
				double d = e.distanceToSqr(stand);
				if (d < bestSq) {
					bestSq = d;
					best = e;
				}
			}
		}
		return best;
	}

	public String weirdoForTest() {
		return weirdoAnswer;
	}

	public int blazesForTest() {
		return blazesLeft;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}
}
