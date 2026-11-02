package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.hud.BarBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.pets.PetLevels;
import dev.senlxng.skyblockmod.pets.PetProgress;
import dev.senlxng.skyblockmod.pets.PetState;
import dev.senlxng.skyblockmod.pets.PetText;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.skyblock.XpRate;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pet box: your pet and level (tab list "Pet:" widget), its XP per hour, and how long until
 * the next level and max level at that rate. Rarity comes from the name colour or, failing
 * that, from how much XP the level needs. Held item from the Pets menu (see Pet Score).
 */
public final class PetTrackerModule extends Module implements TickListener, MessageListener {
	private final NumberSetting idle = add(new NumberSetting(
			"idle", "Pause after", "Stop the clock when the pet gains no XP for this long", 60, 10, 600, 10, " s"));
	private final BooleanSetting onlyGaining = add(new BooleanSetting(
			"gaining", "Only while gaining XP", "Hide the box when your pet isn't levelling", false));

	private final BarBoxElement hud = addHud(new BarBoxElement("pet", "Pet", 0f, 0.15f,
			"Pet · [Lvl 87] Ender Dragon", "XP 12.3k/726.7k (1.7%)   2h 10m", "1.2M XP/h · max in 45h 10m", "Item: Tier Boost"));
	private final XpRate rate = new XpRate();
	private final PetProgress progress = new PetProgress();
	private final List<String> widgetLines = new ArrayList<>();
	private PetText.Widget pet;
	private int rarity = -1;
	private int seenTab = -1;
	private int ticks;

	public PetTrackerModule() {
		super("pet_tracker", "Pet Tracker", "Your pet's level, XP per hour and time to the next and max level", Category.SKILLS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		seenTab = -1;
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return;
		}
		String s = message.getString();
		if (s.indexOf("your") < 0) {
			return; // cheap early exit
		}
		String summoned = PetText.summoned(TextUtil.clean(s));
		if (summoned != null) {
			if (summoned.isEmpty()) {
				pet = null;
			} else if (pet == null || !summoned.equalsIgnoreCase(pet.name)) {
				pet = new PetText.Widget();
				pet.name = summoned;
				rarity = -1;
			}
			rate.reset();
			progress.reset();
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 20 != 0) {
			return;
		}
		if (!SkyblockContext.onSkyblock() && !testMode) {
			hud.clear();
			return;
		}
		long t = System.nanoTime() / 1_000_000;
		if (SkyblockContext.tabVersion() != seenTab) {
			seenTab = SkyblockContext.tabVersion();
			readTab(t);
		}
		show(mc, t);
	}

	private void readTab(long t) {
		widgetLines.clear();
		String title = null;
		int nameRaw = -1;
		for (int i = 0; i < SkyblockContext.tabCount(); i++) {
			String l = SkyblockContext.tabLine(i);
			if (!SkyblockContext.tabIndented(i) && (l.equals("Pet:") || l.startsWith("Pet: "))) {
				title = l;
				nameRaw = i;
				for (int j = i + 1; j < SkyblockContext.tabCount() && SkyblockContext.tabIndented(j); j++) {
					widgetLines.add(SkyblockContext.tabLine(j));
					if (nameRaw == i && SkyblockContext.tabLine(j).contains("[Lvl")) {
						nameRaw = j;
					}
				}
				break;
			}
		}
		if (title == null) {
			return; // no Pet widget: keep what chat told us
		}
		PetText.Widget w = PetText.widget(title, widgetLines);
		if (w == null) {
			if (widgetLines.stream().anyMatch(l -> l.toLowerCase(Locale.ROOT).contains("no pet"))) {
				pet = null;
			}
			return;
		}
		int r = PetText.rarityInRaw(SkyblockContext.tabRaw(nameRaw));
		if (r < 0) {
			r = PetLevels.rarityFromNeeded(w.level, w.needed);
		}
		if (r < 0) {
			r = PetState.rarityFor(w.name);
		}
		if (pet == null || !w.name.equals(pet.name)) {
			rate.reset();
		}
		double gain = progress.observe(w.name, w.level, w.xp, w.needed);
		if (gain > 0) {
			rate.add(t, gain, Math.round(idle.get() * 1000));
		}
		pet = w;
		rarity = r;
	}

	private void show(Minecraft mc, long t) {
		long idleMs = Math.round(idle.get() * 1000);
		boolean gaining = rate.sessionXp() > 0 && !rate.idle(t, idleMs);
		if (pet == null || (onlyGaining.get() && !gaining)) {
			hud.clear();
			return;
		}
		int max = PetLevels.maxLevel(pet.name);
		hud.begin();
		hud.line("Pet · " + (pet.level > 0 ? "[Lvl " + pet.level + "] " : "") + pet.name, null);
		double ph = rate.perHour(10 * 60_000);
		if (pet.max || pet.level >= max) {
			hud.line("Max level", null);
		} else if (!Double.isNaN(pet.xp) && pet.needed > 0) {
			double left = pet.needed - pet.xp;
			String eta = Double.isNaN(ph) || ph <= 0 ? null : TextUtil.formatDuration(left / ph * 3600);
			hud.bar(String.format(Locale.ROOT, "XP %s/%s (%.1f%%)", TextUtil.formatCompact(pet.xp),
					TextUtil.formatCompact(pet.needed), pet.xp / pet.needed * 100), eta, pet.xp / pet.needed);
			double toMax = PetLevels.toReach(pet.level, pet.xp, rarity, max, max);
			String rateText = Double.isNaN(ph) ? (rate.sessionXp() > 0 ? "XP/h ..." : "No XP yet")
					: TextUtil.formatCompact(ph) + " XP/h" + (rate.idle(t, idleMs) ? " (paused)" : "");
			hud.line(rateText + (Double.isNaN(toMax) || Double.isNaN(ph) || ph <= 0 ? ""
					: " · max in " + TextUtil.formatDuration(toMax / ph * 3600)), null);
		}
		String item = PetState.heldItemFor(pet.name);
		if (!item.isEmpty()) {
			hud.line("Item: " + item, null);
		}
		hud.end(mc.font);
	}

	public void resetForTest() {
		pet = null;
		rarity = -1;
		rate.reset();
		progress.reset();
		seenTab = -1;
		hud.clear();
	}

	/** Re-reads the tab list now (smoke test). */
	public void readNowForTest(long t) {
		seenTab = SkyblockContext.tabVersion();
		readTab(t);
		show(Minecraft.getInstance(), t);
	}

	public double sessionXpForTest() {
		return rate.sessionXp();
	}

	public int rarityForTest() {
		return rarity;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			resetForTest();
		}
	}

	public BarBoxElement hudForTest() {
		return hud;
	}
}
