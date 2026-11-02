package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.QuietLog;
import dev.senlxng.skyblockmod.alchemy.EffectText;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Active effects: Booster Cookie and God Potion time left (plus other effects if you like),
 * read from the tab list footer, the tab list's effect widgets and the /effects menu. Warns
 * a set time before the cookie or God Potion runs out, and when it has.
 */
public final class EffectsModule extends Module implements TickListener {
	private final NumberSetting warnMin = add(new NumberSetting(
			"warn", "Warn before", "Warn this many minutes before a Booster Cookie or God Potion runs out", 30, 1, 1440, 1, " min"));
	private final BooleanSetting showAll = add(new BooleanSetting(
			"all", "List every effect", "Also list potion effects one by one (otherwise just a count)", false));
	private final BooleanSetting always = add(new BooleanSetting(
			"always", "Always show", "Show the box all the time, not only when a cookie or God Potion is running low", false));
	private final BooleanSetting title = add(new BooleanSetting(
			"title", "Big title", "Show the warning in the middle of the screen with a ping", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("effects", "Effects", 0.56f, 0.09f,
			"Cookie 3d 4h", "God Potion 12h 3m", "+5 other effects"));
	private final String[] lines = new String[10];

	/** Effect name -> when it ends (ms). */
	private final Map<String, Long> endsAt = new LinkedHashMap<>();
	private final Map<String, Boolean> warned = new HashMap<>();
	private final Map<String, Double> read = new HashMap<>();
	private final List<String> text = new ArrayList<>();
	private Component lastFooter;
	private int seenTab = -1;
	private int ticks;

	private static final VarHandle FOOTER;

	static {
		VarHandle h = null;
		try {
			h = MethodHandles.privateLookupIn(PlayerTabOverlay.class, MethodHandles.lookup())
					.findVarHandle(PlayerTabOverlay.class, "footer", Component.class);
		} catch (ReflectiveOperationException | RuntimeException e) {
			QuietLog.warnOnce("tab-footer", "Can't read the tab list footer; effects come from widgets and /effects only", e);
		}
		FOOTER = h;
	}

	public EffectsModule() {
		super("effects", "Active Effects", "Booster Cookie and God Potion time left, with a warning before they run out", Category.SKILLS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		lastFooter = null;
		seenTab = -1;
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
		long now = System.currentTimeMillis();
		readFooter(mc, now);
		if (SkyblockContext.tabVersion() != seenTab) {
			seenTab = SkyblockContext.tabVersion();
			readWidgets(now);
		}
		if (mc.gui.screen() instanceof AbstractContainerScreen<?> cs
				&& TextUtil.clean(cs.getTitle().getString()).startsWith("Active Effects")) {
			readMenu(cs, now);
		}
		warnings(now);
		show(mc, now);
	}

	private void readFooter(Minecraft mc, long now) {
		if (FOOTER == null) {
			return;
		}
		Component footer;
		try {
			footer = (Component) FOOTER.get(mc.gui.hud.getTabList());
		} catch (RuntimeException e) {
			return;
		}
		if (footer == null || footer == lastFooter) {
			return;
		}
		lastFooter = footer;
		text.clear();
		for (String l : footer.getString().split("\n")) {
			text.add(TextUtil.clean(l));
		}
		apply(text, now);
	}

	private void readWidgets(long now) {
		text.clear();
		boolean in = false;
		for (int i = 0; i < SkyblockContext.tabCount(); i++) {
			String l = SkyblockContext.tabLine(i);
			if (!SkyblockContext.tabIndented(i)) {
				in = l.startsWith("Active Effects") || l.startsWith("Cookie Buff");
				if (in) {
					text.add(l);
				}
			} else if (in) {
				text.add(l);
			}
		}
		if (!text.isEmpty()) {
			apply(text, now);
		}
	}

	private void readMenu(AbstractContainerScreen<?> cs, long now) {
		List<String> lore = new ArrayList<>();
		for (Slot s : cs.getMenu().slots) {
			if (s.container instanceof Inventory || !s.hasItem()) {
				continue;
			}
			ItemStack st = s.getItem();
			ItemLore l = st.get(DataComponents.LORE);
			if (l == null) {
				continue;
			}
			lore.clear();
			for (Component c : l.lines()) {
				lore.add(TextUtil.clean(c.getString()));
			}
			double sec = EffectText.menuRemaining(lore);
			if (!Double.isNaN(sec)) {
				set(EffectText.normalise(TextUtil.clean(st.getHoverName().getString())), sec, now);
			}
		}
	}

	/** Reads footer/widget-style lines (also the smoke test's way in). */
	public void apply(List<String> source, long now) {
		read.clear();
		EffectText.read(source, read);
		for (var e : read.entrySet()) {
			set(e.getKey(), e.getValue(), now);
		}
	}

	private void set(String name, double sec, long now) {
		if (sec <= 0) {
			endsAt.put(name, now); // not active
		} else {
			endsAt.put(name, now + Math.round(sec * 1000));
		}
	}

	private void warnings(long now) {
		long warnMs = Math.round(warnMin.get() * 60_000);
		for (var e : endsAt.entrySet()) {
			String name = e.getKey();
			if (!EffectText.important(name)) {
				continue;
			}
			long left = e.getValue() - now;
			Boolean done = warned.get(name);
			if (left > warnMs) {
				warned.remove(name); // renewed
			} else if (left > 0 && done == null) {
				warned.put(name, false);
				Alerts.alert(name + " runs out in " + EffectText.format(left / 1000.0) + "!", ChatFormatting.GOLD, title.get(), title.get());
			} else if (left <= 0 && done != Boolean.TRUE && done != null) {
				warned.put(name, true);
				Alerts.alert(name + " has run out!", ChatFormatting.RED, title.get(), title.get());
			}
		}
	}

	private void show(Minecraft mc, long now) {
		int n = 0;
		boolean low = false;
		int others = 0;
		long warnMs = Math.round(warnMin.get() * 60_000);
		for (String key : new String[] {EffectText.COOKIE, EffectText.GOD_POTION}) {
			Long end = endsAt.get(key);
			if (end == null) {
				continue;
			}
			long left = end - now;
			lines[n++] = (key.equals(EffectText.COOKIE) ? "Cookie " : "God Potion ")
					+ (left <= 0 ? "none" : EffectText.format(left / 1000.0));
			low |= left < warnMs;
		}
		for (var e : endsAt.entrySet()) {
			if (EffectText.important(e.getKey()) || e.getValue() <= now) {
				continue;
			}
			if (showAll.get() && n < lines.length) {
				lines[n++] = e.getKey() + " " + EffectText.format((e.getValue() - now) / 1000.0);
			} else {
				others++;
			}
		}
		endsAt.entrySet().removeIf(e -> !EffectText.important(e.getKey()) && e.getValue() <= now);
		if (others > 0 && n < lines.length) {
			lines[n++] = "+" + others + " other effect" + (others == 1 ? "" : "s");
		}
		if (n == 0 || (!always.get() && !low)) {
			hud.clear();
			return;
		}
		hud.accent = low ? 0xFFFFAA00 : Theme.ACCENT;
		hud.setLines(lines, n, mc.font);
	}

	/** Seconds left for an effect, NaN if unknown (smoke test). */
	public double leftForTest(String name) {
		Long end = endsAt.get(name);
		return end == null ? Double.NaN : (end - System.currentTimeMillis()) / 1000.0;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			endsAt.clear();
			warned.clear();
			hud.clear();
		}
	}

	public TextBoxElement hudForTest() {
		return hud;
	}
}
