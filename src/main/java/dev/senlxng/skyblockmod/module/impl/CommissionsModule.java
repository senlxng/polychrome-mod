package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.CommissionCounter;
import dev.senlxng.skyblockmod.mining.CommissionGoals;
import dev.senlxng.skyblockmod.mining.CommissionPlaces;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.mining.MiningTab;
import dev.senlxng.skyblockmod.mining.ZoneMap;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Direction;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Commissions from the tab list with progress (percent or a count like "112/250"), how far /
 * which way each commission's area is, a marker over each area you have a commission for, and
 * how many you've finished this session with a quick per-hour rate. Area spots: built in for the
 * Dwarven Mines areas, learned while walking for the rest. Updates as soon as the tab list
 * changes (read every 5 ticks on mining islands).
 */
public final class CommissionsModule extends Module implements TickListener {
	private static final int MAX_LINES = 8;

	private final ChoiceSetting progress = add(new ChoiceSetting("progress", "Show progress as",
			"Percent, or the count (e.g. 112/250)", 0, "Percent", "Count"));
	private final BooleanSetting beam = add(new BooleanSetting(
			"beam", "Area markers", "The name of each unfinished commission's area floating where it is (text only)", true));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Marker colour", "Colour of the commission markers", 0xFF9CFF5A));
	private final BooleanSetting counter = add(new BooleanSetting(
			"counter", "Done counter", "How many commissions you finished this session, and per hour", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("commissions", "Commissions", 0f, 0.62f,
			"Commissions · 12 done · 8.4/hr", "Lava Springs Mithril 45%  120m ↗", "✔ Goblin Slayer"));
	private final ZoneMap zones = new ZoneMap();
	private final CommissionGoals goals = new CommissionGoals();
	private final CommissionCounter done = new CommissionCounter();
	private final List<String> names = new ArrayList<>();
	private final List<String> lore = new ArrayList<>();
	private final java.util.Set<String> marked = new java.util.HashSet<>();
	private int seenVersion = -1;
	private final String[] lines = new String[MAX_LINES];
	private int ticks;

	public CommissionsModule() {
		super("commissions", "Commissions", "Commission progress (percent or count), area markers, distance and a done counter",
				Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		WaypointService.removeSource("commission");
	}

	public ZoneMap zones() {
		return zones;
	}

	public CommissionCounter counter() {
		return done;
	}

	public CommissionGoals goals() {
		return goals;
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("zones", zones.toJson());
		out.add("goals", goals.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		zones.fromJson(in.has("zones") && in.get("zones").isJsonObject() ? in.getAsJsonObject("zones") : null);
		goals.fromJson(in.has("goals") && in.get("goals").isJsonObject() ? in.getAsJsonObject("goals") : null);
	}

	@Override
	public void onTick(Minecraft mc) {
		MiningState.tick();
		if (mc.player == null) {
			return;
		}
		ticks++;
		String island = SkyblockContext.islandName();
		if (ticks % 20 == 0 && SkyblockContext.onSkyblock() && !SkyblockContext.zone().isEmpty()) {
			// Learn every island's zones: commissions use the mining ones, later features others
			zones.learn(island, zoneName(SkyblockContext.zone()), mc.player.getX(), mc.player.getY(), mc.player.getZ());
			if (ticks % 600 == 0 && zones.takeDirty()) {
				ConfigManager.markDirty(); // saved every half minute at most
			}
		}
		MiningTab tab = MiningState.tab();
		if (!MiningState.onMiningIsland() || !tab.commissionsSeen) {
			hud.clear();
			WaypointService.removeSource("commission");
			seenVersion = -1;
			return;
		}
		if (ticks % 10 == 0) {
			learnGoals(mc);
		}
		boolean changed = MiningState.version() != seenVersion;
		if (changed) {
			seenVersion = MiningState.version();
			done.update(tab.commissions, System.currentTimeMillis());
		}
		// Distances and arrows move with you: redraw twice a second, or at once when the tab changed
		if (!changed && ticks % 10 != 0) {
			return;
		}
		boolean count = progress.index() == 1;
		int n = 0;
		lines[n++] = title();
		marked.clear();
		WaypointService.removeSource("commission");
		for (MiningTab.Commission c : tab.commissions) {
			if (n >= MAX_LINES) {
				break;
			}
			if (c.done()) {
				lines[n++] = "✔ " + c.name();
				continue;
			}
			String line = c.name() + " " + goals.progress(c.name(), c.percent(), count,
					SkyblockContext.island() == dev.senlxng.skyblockmod.skyblock.Island.CRYSTAL_HOLLOWS);
			String zone = CommissionPlaces.zoneFor(c.name());
			double[] p = spot(island, zone);
			if (p != null) {
				double dx = p[0] - mc.player.getX();
				double dz = p[2] - mc.player.getZ();
				double d = Math.sqrt(dx * dx + dz * dz);
				line += "  " + Math.round(d) + "m " + Direction.arrow(dx, dz, mc.player.getYRot());
				if (beam.get() && d > 15 && marked.add(zone)) {
					WaypointService.add(new Waypoint(zone, "commission", p[0], p[1], p[2], color.get(), 0, true));
				}
			}
			lines[n++] = line;
		}
		hud.setLines(lines, n, mc.font);
	}

	/** "Commissions · 12 done · 8.4/hr" (just "Commissions" until one is finished). */
	private String title() {
		if (!counter.get() || done.done() == 0) {
			return "Commissions";
		}
		double ph = done.perHour(System.currentTimeMillis());
		return "Commissions · " + done.done() + " done" + (ph >= 0 ? " · " + TextUtil.formatNumber(Math.round(ph * 10) / 10.0) + "/hr" : "");
	}

	/** The built-in Dwarven Mines spot, else the spot learned while walking, else null. */
	private double[] spot(String island, String zone) {
		if (zone == null) {
			return null;
		}
		double[] p = SkyblockContext.island() == dev.senlxng.skyblockmod.skyblock.Island.DWARVEN_MINES
				? CommissionPlaces.dwarvenSpot(zone) : null;
		return p != null ? p : zones.find(island, zone);
	}

	/** In a Commissions menu, learn each commission's goal ("x/y" in the lore). */
	private void learnGoals(Minecraft mc) {
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> scr)
				|| !scr.getTitle().getString().toLowerCase(java.util.Locale.ROOT).contains("commission")) {
			return;
		}
		names.clear();
		for (MiningTab.Commission c : MiningState.tab().commissions) {
			names.add(c.name());
		}
		if (names.isEmpty()) {
			return;
		}
		boolean learned = false;
		for (Slot slot : scr.getMenu().slots) {
			if (slot.container instanceof net.minecraft.world.entity.player.Inventory) {
				continue;
			}
			ItemStack st = slot.getItem();
			ItemLore l = st.isEmpty() ? null : st.get(DataComponents.LORE);
			if (l == null) {
				continue;
			}
			lore.clear();
			for (Component c : l.lines()) {
				lore.add(TextUtil.clean(c.getString()));
			}
			learned |= goals.learn(TextUtil.clean(st.getHoverName().getString()), lore, names);
		}
		if (learned && goals.takeDirty()) {
			ConfigManager.markDirty();
		}
	}

	/** "Lava Springs ൠ x2" style extras are cut off: just the zone's name. */
	static String zoneName(String zone) {
		int i = 0;
		while (i < zone.length() && (Character.isLetterOrDigit(zone.charAt(i)) || " '-".indexOf(zone.charAt(i)) >= 0)) {
			i++;
		}
		return zone.substring(0, i).trim();
	}

	/** Box (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}
