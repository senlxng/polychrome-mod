package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.client.Minecraft;

/**
 * Crystal Hollows waypoints for this lobby (every lobby's map is different). Walking into a
 * special place (Mines of Divan, Jungle Temple, Goblin Queen's Den...) marks it
 * automatically; {@code /polychrome ch add <name>} marks your spot; party-shared spots stay
 * too. All go when you leave the lobby. Share one with {@code /polychrome share <name>}.
 */
public final class CrystalHollowsModule extends Module implements TickListener {
	public static final String SOURCE = "ch";
	static final String[] PLACES = {"Mines of Divan", "Jungle Temple", "Goblin Queen's Den", "Lost Precursor City",
			"Khazad-dûm", "Fairy Grotto", "Dragon's Lair", "Goblin King's Lair", "Crystal Nucleus"};

	private final BooleanSetting auto = add(new BooleanSetting(
			"auto", "Mark places I find", "Add a waypoint when you walk into a special place", true));
	private final ColorSetting color = add(new ColorSetting(
			"color", "Colour", "Colour of Crystal Hollows waypoints", 0xFFE070FF));

	private String server = "";
	private String lastZone = "";
	private int ticks;

	public CrystalHollowsModule() {
		super("crystal_hollows", "Crystal Hollows", "Waypoints for places in this lobby: found, added or shared",
				Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	/** Adds a waypoint here for this lobby (command). */
	public void addHere(Minecraft mc, String name) {
		if (mc.player != null) {
			var p = mc.player.blockPosition();
			WaypointService.add(new Waypoint(name, SOURCE, p.getX(), p.getY(), p.getZ(), color.get(), 0));
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 10 != 0 || mc.player == null) {
			return;
		}
		if (SkyblockContext.island() != Island.CRYSTAL_HOLLOWS && !testMode) {
			lastZone = "";
			return;
		}
		String srv = SkyblockContext.server();
		if (!srv.equals(server)) {
			server = srv; // a new lobby: its places are somewhere else
			WaypointService.removeSource(SOURCE);
		}
		String zone = SkyblockContext.zone();
		if (zone.equals(lastZone)) {
			return;
		}
		lastZone = zone;
		if (!auto.get()) {
			return;
		}
		for (String place : PLACES) {
			if (zone.startsWith(place)) {
				boolean known = WaypointService.all().stream()
						.anyMatch(w -> w.source.equals(SOURCE) && w.name.equalsIgnoreCase(place));
				if (!known) {
					addHere(mc, place);
				}
			}
		}
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}
}
