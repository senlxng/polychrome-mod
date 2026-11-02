package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.CommissionPlaces;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.mining.MiningTab;
import dev.senlxng.skyblockmod.mining.ZoneMap;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Direction;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.client.Minecraft;

/**
 * Commissions from the tab list with progress, and how far / which way the place for each
 * one is. Places are learned: as you walk, each scoreboard zone ("Lava Springs") remembers
 * where it is, so after visiting a zone once its commissions get a distance and an arrow.
 * Optionally a beam over the nearest unfinished commission's place.
 */
public final class CommissionsModule extends Module implements TickListener {
	private static final int MAX_LINES = 8;

	private final BooleanSetting beam = add(new BooleanSetting(
			"beam", "Beam to nearest", "A beam over the place of the nearest unfinished commission", true));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Beam colour", "Colour of the commission beam", 0xFF9CFF5A));

	private final TextBoxElement hud = addHud(new TextBoxElement("commissions", "Commissions", 0f, 0.62f,
			"Commissions", "Lava Springs Mithril 45%  120m ↗", "✔ Goblin Slayer"));
	private final ZoneMap zones = new ZoneMap();
	private final String[] lines = new String[MAX_LINES];
	private int ticks;

	public CommissionsModule() {
		super("commissions", "Commissions", "Commission progress with distance and direction to each place",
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

	@Override
	public void saveData(JsonObject out) {
		out.add("zones", zones.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		zones.fromJson(in.has("zones") && in.get("zones").isJsonObject() ? in.getAsJsonObject("zones") : null);
	}

	@Override
	public void onTick(Minecraft mc) {
		MiningState.tick();
		if (++ticks % 10 != 0 || mc.player == null) {
			return;
		}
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
			return;
		}
		int n = 0;
		lines[n++] = "Commissions";
		double bestD = Double.MAX_VALUE;
		double[] bestP = null;
		String bestName = null;
		for (MiningTab.Commission c : tab.commissions) {
			if (n >= MAX_LINES) {
				break;
			}
			if (c.done()) {
				lines[n++] = "✔ " + c.name();
				continue;
			}
			String line = c.name() + " " + TextUtil.formatNumber(c.percent()) + "%";
			String zone = CommissionPlaces.zoneFor(c.name());
			double[] p = zone == null ? null : zones.find(island, zone);
			if (p != null) {
				double dx = p[0] - mc.player.getX();
				double dz = p[2] - mc.player.getZ();
				double d = Math.sqrt(dx * dx + dz * dz);
				line += "  " + Math.round(d) + "m " + Direction.arrow(dx, dz, mc.player.getYRot());
				if (d < bestD) {
					bestD = d;
					bestP = p;
					bestName = zone;
				}
			} else if (zone != null) {
				line += "  (visit " + zone + " once)";
			}
			lines[n++] = line;
		}
		hud.setLines(lines, n, mc.font);
		WaypointService.removeSource("commission");
		if (beam.get() && bestP != null && bestD > 15) {
			WaypointService.add(new Waypoint(bestName, "commission", bestP[0], bestP[1], bestP[2], color.get(), 0));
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
