package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.enchanting.Experiments;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.ui.ContainerAccess;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Experimentation Table: outlines the slot to click next in Chronomatron and Ultrasequencer,
 * and in Superpairs remembers what each flipped card was (shown in its tooltip) and outlines
 * pairs you've already seen, in matching colours. It never clicks. Also remembers when the
 * table resets (from its menu) and tells you when experiments are ready again.
 */
public final class ExperimentsModule extends Module implements ScreenListener, TickListener, TooltipListener {
	private static final int[] PAIR_COLORS = {0xFF50FF78, 0xFF40C8FF, 0xFFFFC21A, 0xFFFF6EC7, 0xFFB050FF, 0xFFFF5050};

	private final BooleanSetting solvers = add(new BooleanSetting(
			"solvers", "Experiment helpers", "Outline the next slot / known pairs (you click)", true));
	private final BooleanSetting reminder = add(new BooleanSetting(
			"reminder", "Ready reminder", "Say in chat when experiments are ready again", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("experiments", "Experiments", 1f, 0.3f,
			"Experiments ready in 4h 12m"));
	private final Experiments.Chrono chrono = new Experiments.Chrono();
	private final Experiments.Ultra ultra = new Experiments.Ultra();
	private final Experiments.Pairs pairs = new Experiments.Pairs();
	private final List<String> lore = new ArrayList<>();
	private final String[] lines = new String[1];
	private final Map<Item, Integer> typeCount = new HashMap<>();
	private Experiments.Kind kind;
	private AbstractContainerScreen<?> screen;
	private long readyAt;
	private boolean reminded = true;
	private int ticks;

	public ExperimentsModule() {
		super("experiments", "Experiments", "Experiment helpers (highlight only) and when the table resets",
				Category.ENCHANTING);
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
		out.addProperty("ready_at", readyAt);
	}

	@Override
	public void loadData(JsonObject in) {
		readyAt = in.has("ready_at") ? in.get("ready_at").getAsLong() : 0;
		reminded = readyAt <= System.currentTimeMillis();
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen s, int width, int height) {
		if (!(s instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		Experiments.Kind k = Experiments.kind(TextUtil.clean(s.getTitle().getString()));
		if (k == null) {
			return;
		}
		if (k != kind || screen != cs) {
			pairs.reset();
		}
		kind = k;
		screen = cs;
		ScreenEvents.afterExtract(s).register((x, g, mx, my, pt) -> render(cs, g));
		ScreenMouseEvents.allowMouseClick(s).register((x, e) -> {
			Slot hovered = ContainerAccess.hoveredSlot(cs);
			if (hovered != null && !(hovered.container instanceof Inventory)) {
				if (kind == Experiments.Kind.CHRONOMATRON) {
					chrono.click(hovered.index);
				} else if (kind == Experiments.Kind.ULTRASEQUENCER) {
					ultra.click();
				}
			}
			return true; // only watching, never blocking
		});
	}

	@Override
	public void onTick(Minecraft mc) {
		ticks++;
		if (mc.gui.screen() instanceof AbstractContainerScreen<?> cs && cs == screen && kind != null) {
			observe(cs);
		} else if (mc.gui.screen() instanceof AbstractContainerScreen<?> cs && ticks % 10 == 0) {
			readTable(cs);
		}
		if (ticks % 20 == 0) {
			reminderTick(mc);
		}
	}

	/** Looks at the experiment menu once per tick. */
	public void observe(AbstractContainerScreen<?> cs) {
		boolean showing = false;
		typeCount.clear();
		List<Slot> grid = new ArrayList<>();
		for (Slot s : cs.getMenu().slots) {
			if (s.container instanceof Inventory) {
				continue;
			}
			ItemStack st = s.getItem();
			String name = st.isEmpty() ? "" : TextUtil.clean(st.getHoverName().getString());
			if (Experiments.showing(name)) {
				showing = true;
			}
			if (st.isEmpty() || name.isBlank() || name.startsWith("Timer") || name.contains("Remember")) {
				continue; // border panes and the clock
			}
			grid.add(s);
			typeCount.merge(st.getItem(), 1, Integer::sum);
		}
		switch (kind) {
			case CHRONOMATRON -> {
				int lit = -1;
				for (Slot s : grid) {
					ItemStack st = s.getItem();
					boolean glint = Boolean.TRUE.equals(st.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
					if (glint || (typeCount.size() > 1 && typeCount.get(st.getItem()) <= 3 && grid.size() > 6)) {
						lit = s.index;
						break;
					}
				}
				chrono.observe(showing, lit);
			}
			case ULTRASEQUENCER -> {
				ultra.observe(showing);
				if (showing) {
					for (Slot s : grid) {
						String name = TextUtil.clean(s.getItem().getHoverName().getString());
						int n = name.matches("\\d+") ? Integer.parseInt(name) : 0;
						ultra.number(s.index, n);
					}
				}
			}
			case SUPERPAIRS -> {
				for (Slot s : grid) {
					String name = TextUtil.clean(s.getItem().getHoverName().getString());
					String id = s.getItem().getItem().toString();
					boolean hidden = id.contains("stained_glass") || name.contains("Click any button") || name.equals("?");
					if (!hidden) {
						pairs.reveal(s.index, name);
					}
				}
			}
			default -> {
			}
		}
	}

	private void render(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
		if (!isEnabled() || !solvers.get() || kind == null) {
			return;
		}
		int left = ContainerAccess.leftPos(cs);
		int top = ContainerAccess.topPos(cs);
		List<Slot> slots = cs.getMenu().slots;
		if (kind == Experiments.Kind.SUPERPAIRS) {
			List<Integer> p = pairs.knownPairs();
			for (int i = 0; i + 1 < p.size(); i += 2) {
				int c = PAIR_COLORS[(i / 2) % PAIR_COLORS.length];
				outline(g, slots, p.get(i), left, top, c);
				outline(g, slots, p.get(i + 1), left, top, c);
			}
			return;
		}
		int next = kind == Experiments.Kind.CHRONOMATRON ? chrono.next() : ultra.next();
		if (next >= 0) {
			outline(g, slots, next, left, top, 0xFF50FF78);
		}
	}

	private static void outline(GuiGraphicsExtractor g, List<Slot> slots, int index, int left, int top, int color) {
		if (index < 0 || index >= slots.size()) {
			return;
		}
		Slot s = slots.get(index);
		g.fill(left + s.x, top + s.y, left + s.x + 16, top + s.y + 16, (color & 0xFFFFFF) | 0x50000000);
		g.outline(left + s.x - 1, top + s.y - 1, 18, 18, color);
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		if (kind != Experiments.Kind.SUPERPAIRS || !solvers.get() || screen == null
				|| Minecraft.getInstance().gui.screen() != screen) {
			return;
		}
		Slot hovered = ContainerAccess.hoveredSlot(screen);
		if (hovered != null && hovered.getItem() == stack) {
			String was = pairs.at(hovered.index);
			if (was != null && !TextUtil.clean(stack.getHoverName().getString()).equals(was)) {
				lines.add(Component.literal("Was: " + was).withStyle(ChatFormatting.AQUA));
			}
		}
	}

	/** In the Experimentation Table menu: "Resets in: 4h 12m" sets when they're ready. */
	private void readTable(AbstractContainerScreen<?> cs) {
		if (!TextUtil.clean(cs.getTitle().getString()).contains("Experimentation Table")) {
			return;
		}
		for (Slot s : cs.getMenu().slots) {
			ItemLore l = s.getItem().get(DataComponents.LORE);
			if (l == null || s.container instanceof Inventory) {
				continue;
			}
			lore.clear();
			for (Component c : l.lines()) {
				lore.add(TextUtil.clean(c.getString()));
			}
			double sec = Experiments.resetIn(lore);
			if (!Double.isNaN(sec) && sec > 0) {
				setReadyIn(sec);
				return;
			}
		}
	}

	/** Experiments are ready in this many seconds (menu reader and smoke test). */
	public void setReadyIn(double seconds) {
		long at = System.currentTimeMillis() + Math.round(seconds * 1000);
		if (Math.abs(at - readyAt) > 60_000) {
			readyAt = at;
			reminded = false;
			ConfigManager.markDirty();
		}
	}

	private void reminderTick(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (readyAt > 0 && now >= readyAt && !reminded) {
			reminded = true;
			if (reminder.get()) {
				Alerts.chat("Experiments are ready again!", ChatFormatting.LIGHT_PURPLE);
			}
		}
		boolean island = SkyblockContext.island() == Island.PRIVATE_ISLAND || testMode;
		if (readyAt <= 0 || !island) {
			hud.clear();
			return;
		}
		lines[0] = now >= readyAt ? "Experiments ready!" : "Experiments ready in " + TextUtil.formatDuration((readyAt - now) / 1000.0);
		hud.setLines(lines, 1, mc.font);
	}

	public Experiments.Chrono chronoForTest() {
		return chrono;
	}

	public Experiments.Pairs pairsForTest() {
		return pairs;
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
