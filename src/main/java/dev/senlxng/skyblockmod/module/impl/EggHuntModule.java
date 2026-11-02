package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.events.EggSpots;
import dev.senlxng.skyblockmod.events.EventText;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Egg hunt (Hoppity's Hunt): every time you find a chocolate egg, the spot is remembered for
 * that island. When a new egg appears, the spots you know on your island show as waypoints
 * (places) for 20 minutes; the one where you find it goes away. Spots are learned, not
 * copied from anywhere, so the list grows as you play.
 */
public final class EggHuntModule extends Module implements MessageListener {
	private static final long SHOW_MS = 20 * 60_000;

	private final EggSpots spots = new EggSpots();

	public EggHuntModule() {
		super("egg_hunt", "Egg Hunt Spots", "Remembers where you found Hoppity eggs and marks those spots when eggs appear",
				Category.EVENTS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		WaypointService.removeSource("egg");
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("spots", spots.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		spots.fromJson(in.get("spots"));
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return;
		}
		String s = message.getString();
		if (!s.contains("HOPPITY")) {
			return; // cheap early exit
		}
		String[] egg = EventText.egg(TextUtil.clean(s));
		if (egg == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		String island = SkyblockContext.islandName();
		if (egg[1].equals("appeared")) {
			show(island);
		} else if (mc.player != null) {
			found(island, mc.player.getX(), mc.player.getY(), mc.player.getZ());
		}
	}

	/** Marks every known spot on this island (also the smoke test's way in). Returns how many. */
	public int show(String island) {
		WaypointService.removeSource("egg");
		List<EggSpots.Spot> list = spots.on(island);
		long until = System.currentTimeMillis() + SHOW_MS;
		for (int i = 0; i < list.size() && i < 30; i++) {
			EggSpots.Spot p = list.get(i);
			WaypointService.add(new Waypoint("Egg spot " + (i + 1), "egg", p.x(), p.y(), p.z(), 0xFFFFD27F, until));
		}
		return list.size();
	}

	/** You found an egg here: remember the spot, hide its marker. */
	public void found(String island, double x, double y, double z) {
		boolean added = spots.add(island, x, y, z);
		for (Waypoint w : List.copyOf(WaypointService.all())) {
			double dx = w.x - x;
			double dy = w.y - y;
			double dz = w.z - z;
			if (w.source.equals("egg") && dx * dx + dy * dy + dz * dz < 25) {
				WaypointService.remove(w.name);
			}
		}
		if (added) {
			ConfigManager.markDirty();
			Alerts.chat("Egg spot saved (" + spots.on(island).size() + " known on " + island + ")", ChatFormatting.GRAY);
		}
	}

	public EggSpots spotsForTest() {
		return spots;
	}
}
