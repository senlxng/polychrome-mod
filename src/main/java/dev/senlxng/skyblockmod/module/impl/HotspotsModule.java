package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fishing hotspots: a beam over every hotspot you can see (with its bonus, e.g. "+15 Sea
 * Creature Chance"), and a saved list of spots where hotspots appeared, per island, so you
 * know where to look next time ({@code /polychrome hotspots}).
 */
public final class HotspotsModule extends Module implements TickListener {
	private static final int MAX = 200;

	/** A place a hotspot was seen. */
	public record Spot(String island, int x, int y, int z, String bonus, long lastSeen) {
	}

	private final BooleanSetting beams = add(new BooleanSetting(
			"beams", "Beams", "A beam over hotspots near you", true));
	private final BooleanSetting remember = add(new BooleanSetting(
			"remember", "Remember spots", "Save where hotspots show up, for /polychrome hotspots", true));

	private final List<Spot> spots = new ArrayList<>();
	private int ticks;

	public HotspotsModule() {
		super("hotspots", "Fishing Hotspots", "Beams over fishing hotspots and a list of spots they appear at",
				Category.FISHING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		WaypointService.removeSource("hotspot");
	}

	public List<Spot> spots() {
		return Collections.unmodifiableList(spots);
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		for (Spot s : spots) {
			JsonObject o = new JsonObject();
			o.addProperty("island", s.island());
			o.addProperty("x", s.x());
			o.addProperty("y", s.y());
			o.addProperty("z", s.z());
			o.addProperty("bonus", s.bonus());
			o.addProperty("seen", s.lastSeen());
			a.add(o);
		}
		out.add("spots", a);
	}

	@Override
	public void loadData(JsonObject in) {
		spots.clear();
		JsonElement el = in.get("spots");
		if (el != null && el.isJsonArray()) {
			for (JsonElement x : el.getAsJsonArray()) {
				JsonObject o = x.getAsJsonObject();
				spots.add(new Spot(o.get("island").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(),
						o.get("z").getAsInt(), o.get("bonus").getAsString(), o.get("seen").getAsLong()));
			}
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 20 != 0 || mc.level == null || mc.player == null || (!SkyblockContext.onSkyblock() && !testMode)) {
			return;
		}
		String island = SkyblockContext.islandName();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand) || !e.hasCustomName() || e.distanceToSqr(mc.player) > 96 * 96) {
				continue;
			}
			String name = TextUtil.clean(e.getCustomName().getString());
			if (!name.toUpperCase(java.util.Locale.ROOT).contains("HOTSPOT")) {
				continue;
			}
			String bonus = bonusNear(mc, e);
			if (beams.get()) {
				WaypointService.add(new Waypoint("Hotspot" + (bonus.isEmpty() ? "" : " · " + bonus), "hotspot",
						e.getX(), e.getY(), e.getZ(), 0xFFFF8C3C, System.currentTimeMillis() + 5_000));
			}
			if (remember.get()) {
				learn(island, e.getBlockX(), e.getBlockY(), e.getBlockZ(), bonus);
			}
		}
	}

	/** The bonus line floating with the hotspot ("+15 Sea Creature Chance"), or "". */
	private static String bonusNear(Minecraft mc, Entity hotspot) {
		for (Entity o : mc.level.getEntities(hotspot, hotspot.getBoundingBox().inflate(1, 2, 1))) {
			if (o instanceof ArmorStand && o.hasCustomName()) {
				String t = TextUtil.clean(o.getCustomName().getString());
				if (t.startsWith("+")) {
					return t;
				}
			}
		}
		return "";
	}

	private void learn(String island, int x, int y, int z, String bonus) {
		long now = System.currentTimeMillis();
		for (int i = 0; i < spots.size(); i++) {
			Spot s = spots.get(i);
			if (s.island().equals(island) && Math.abs(s.x() - x) < 8 && Math.abs(s.z() - z) < 8) {
				if (now - s.lastSeen() > 60_000) {
					spots.set(i, new Spot(island, s.x(), s.y(), s.z(), bonus.isEmpty() ? s.bonus() : bonus, now));
					ConfigManager.markDirty();
				}
				return;
			}
		}
		if (spots.size() >= MAX) {
			spots.remove(0);
		}
		spots.add(new Spot(island, x, y, z, bonus, now));
		ConfigManager.markDirty();
	}

	public void clearForTest() {
		spots.clear();
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}
}
