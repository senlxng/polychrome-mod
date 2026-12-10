package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.bossbar.BossBarElement;
import dev.senlxng.skyblockmod.bossbar.BossTag;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.LegacyText;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Map;
import java.util.UUID;

/**
 * M12: the boss bar at the top of the screen, restyled and movable. Shows the boss bars the
 * server sends (dungeon bosses etc., same as vanilla) and, for slayer bosses, the health from
 * the boss's name tag ("☠ Revenant Horror 1.2M❤"), which vanilla has no bar for. The vanilla
 * bar is hidden while this module is on.
 */
public final class BossBarModule extends Module implements TickListener {
	private static final double SCAN_RANGE_SQ = 40 * 40;
	private static BossBarModule instance;

	/** BossHealthOverlay keeps its bars in a private map; read it directly (no mixin needed). */
	private static final VarHandle EVENTS;

	static {
		VarHandle h = null;
		try {
			h = MethodHandles.privateLookupIn(BossHealthOverlay.class, MethodHandles.lookup())
					.findVarHandle(BossHealthOverlay.class, "events", Map.class);
		} catch (ReflectiveOperationException | RuntimeException e) {
			Polychrome.LOGGER.warn("Boss Bar: can't read the boss bars, only slayer bosses will show", e);
		}
		EVENTS = h;
	}

	private final BooleanSetting serverBars = add(new BooleanSetting(
			"server_bars", "Boss bars", "Show the boss bars Hypixel sends (dungeon bosses and others)", true));
	private final BooleanSetting slayer = add(new BooleanSetting(
			"slayer", "Slayer boss health", "A bar for your slayer boss, from its name tag", true));
	private final BooleanSetting numbers = add(new BooleanSetting(
			"numbers", "Numbers", "Show health numbers (or % when only the bar is known)", true));
	private final BooleanSetting bossColors = add(new BooleanSetting(
			"boss_colors", "Boss colours", "Use each bar's own colour (off: always the colour below)", true));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Bar colour", "Colour of the bars (slayer bars always use it)", 0xFFFF5555));
	private final NumberSetting width = add(new NumberSetting(
			"width", "Width", "Width of the bars", 182, 100, 320, 2, " px"));

	private final BossBarElement hud = addHud(new BossBarElement());

	// The slayer boss we're following: its name tag stand, and the most health it has shown
	private int bossTagId = -1;
	private double bossMax;
	private int tickCounter;

	public BossBarModule() {
		super("boss_bar", "Boss Bar", "A cleaner, movable boss bar, with slayer boss health", Category.HUD);
		if (instance == null) {
			instance = this;
			HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, vanilla -> (g, delta) -> {
				if (instance == null || !instance.isEnabled()) {
					vanilla.extractRenderState(g, delta);
				}
			});
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.setCount(0);
		bossTagId = -1;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			hud.setCount(0);
			return;
		}
		tickCounter++;
		hud.barWidth = width.getInt();
		int n = 0;
		if (slayer.get()) {
			// Slayer bosses only exist during a slayer quest: no quest, no scan
			boolean quest = !SkyblockContext.slayerBoss().isEmpty();
			if ((quest && (tickCounter % 10 == 0 || bossTagId < 0)) || (!quest && bossTagId >= 0 && tickCounter % 10 == 0)) {
				findBoss(mc);
			}
			n = slayerBar(mc, n);
		} else {
			bossTagId = -1;
		}
		if (serverBars.get() && EVENTS != null) {
			n = serverBars(mc, n);
		}
		hud.setCount(n);
	}

	/** Picks the boss tag that belongs to us (shared lookup, see SlayerBoss). */
	private void findBoss(Minecraft mc) {
		int id = dev.senlxng.skyblockmod.bossbar.SlayerBoss.current(mc);
		if (id != bossTagId) {
			bossTagId = id;
			bossMax = 0;
		}
	}

	private int slayerBar(Minecraft mc, int n) {
		if (bossTagId < 0) {
			return n;
		}
		Entity e = mc.level.getEntity(bossTagId);
		Component tag = e == null ? null : e.getCustomName();
		if (tag != lastTag) { // the name tag object only changes when the health does: parse it once
			lastTag = tag;
			lastParsed = tag == null ? null : BossTag.parse(tag.getString());
		}
		BossTag.Parsed p = lastParsed;
		if (p == null) {
			bossTagId = -1; // boss died or despawned
			return n;
		}
		if (p.health() <= bossMax && p == shownParsed && numbers.get() == shownNumbers) {
			hud.set(n, shownLabel, (float) (p.health() / bossMax), color.get(), mc.font);
			return n + 1;
		}
		bossMax = Math.max(bossMax, p.health());
		dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.SLAYER_TAG);
		String label = "§c" + p.name();
		if (numbers.get()) {
			label += "  §f" + TextUtil.formatCompact(p.health()) + "§7 / " + TextUtil.formatCompact(bossMax) + " §c❤";
		}
		shownParsed = p;
		shownNumbers = numbers.get();
		shownLabel = label;
		hud.set(n, label, (float) (p.health() / bossMax), color.get(), mc.font);
		return n + 1;
	}

	private Component lastTag;
	private BossTag.Parsed lastParsed;
	private BossTag.Parsed shownParsed;
	private boolean shownNumbers;
	private String shownLabel = "";

	/** Per bar: the name object and whole percent the label was built for, and the label. */
	private record Label(Component name, int percent, boolean numbers, String text) {
	}

	private final Map<UUID, Label> labels = new java.util.HashMap<>();

	@SuppressWarnings("unchecked")
	private int serverBars(Minecraft mc, int n) {
		Map<UUID, LerpingBossEvent> events = (Map<UUID, LerpingBossEvent>) EVENTS.get(mc.gui.hud.getBossOverlay());
		if (events.isEmpty()) {
			labels.clear();
			return n;
		}
		dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.BOSS_BAR);
		for (LerpingBossEvent ev : events.values()) {
			if (n >= BossBarElement.MAX) {
				break;
			}
			// The label text only changes when the name or the whole percent does: reuse it
			int percent = Math.round(ev.getProgress() * 100);
			Label l = labels.get(ev.getId());
			if (l == null || l.name() != ev.getName() || l.percent() != percent || l.numbers() != numbers.get()) {
				String text = LegacyText.of(ev.getName()) + (numbers.get() ? "  §7" + percent + "%" : "");
				l = new Label(ev.getName(), percent, numbers.get(), text);
				labels.put(ev.getId(), l);
			}
			hud.set(n, l.text(), ev.getProgress(), bossColors.get() ? colorOf(ev.getColor()) : color.get(), mc.font);
			n++;
		}
		if (labels.size() > events.size() + 8) {
			labels.keySet().retainAll(events.keySet()); // forget bars that are gone
		}
		return n;
	}

	private static int colorOf(BossEvent.BossBarColor c) {
		return switch (c) {
			case PINK -> 0xFFFF6EC7;
			case BLUE -> 0xFF55AAFF;
			case RED -> 0xFFFF5555;
			case GREEN -> 0xFF55FF55;
			case YELLOW -> 0xFFFFDD55;
			case PURPLE -> 0xFFAA55FF;
			case WHITE -> 0xFFE0E0E0;
		};
	}

	/** Bars on screen right now (smoke test). */
	public int barCount() {
		return hud.count();
	}

	/** Most health seen on the followed slayer boss (smoke test). */
	public double bossMax() {
		return bossMax;
	}
}
