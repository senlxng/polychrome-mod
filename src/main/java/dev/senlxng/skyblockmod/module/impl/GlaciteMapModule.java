package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.mining.GlaciteGrid;
import dev.senlxng.skyblockmod.mining.GlaciteMapElement;
import dev.senlxng.skyblockmod.mining.OreBlocks;
import dev.senlxng.skyblockmod.mining.OreKind;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.QuietLog;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Glacite Map: a map on the HUD of the ores and gemstones in the Dwarven Base Camp and the
 * Glacite Tunnels (Onyx, Aquamarine, Citrine, Peridot, Glacite, Tungsten, Umber). It fills in as
 * you walk: the area around you is swept one slice per tick, and only blocks that touch air (the
 * tunnel walls you can mine) count. The tunnels don't move, so the map is kept between lobbies
 * ({@code config/polychrome/glacite_map.bin.gz}); a column you see again without ore is cleared.
 */
public final class GlaciteMapModule extends Module implements TickListener {
	private static final Identifier TEX = Identifier.fromNamespaceAndPath(Polychrome.MOD_ID, "glacite_map");
	private static final int Y_HALF = 12;
	private static final int PX = GlaciteMapElement.PX;
	private static final int OPEN_COLOR = 0xFF3A4656;

	private final ChoiceSetting zoom = add(new ChoiceSetting(
			"zoom", "Zoom", "How much of the tunnels the map shows", 1, "Close (64 blocks)", "Normal (128 blocks)", "Far (256 blocks)"));
	private final NumberSetting range = add(new NumberSetting(
			"range", "Scan range", "How far around you the map fills in", 40, 16, 64, 4, " blocks"));
	private final BooleanSetting tunnelsOnly = add(new BooleanSetting(
			"tunnels_only", "Only in the Base Camp and Glacite Tunnels",
			"Show the map only in the Base Camp and the Glacite Tunnels, not in the rest of the Dwarven Mines", false));

	private final BooleanSetting anywhere = add(new BooleanSetting(
			"anywhere", "Show on every island", "Draw the map on any island (to try it out; it only fills in where there are ores)", false));

	private final GlaciteMapElement hud = addHud(new GlaciteMapElement());
	private final GlaciteGrid grid = new GlaciteGrid();
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private final BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
	private DynamicTexture texture;
	private int sliceX;
	private int cx;
	private int cy;
	private int cz;
	private int r;
	private int drawnVersion = -1;
	private int drawnX = Integer.MIN_VALUE;
	private int drawnZ;
	private int drawnZoom = -1;
	private boolean loaded;
	private int ticks;
	private boolean testMode;
	private boolean hinted;

	public GlaciteMapModule() {
		super("glacite_map", "Glacite Map", "A map of the ores and gemstones in the Base Camp and Glacite Tunnels",
				Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		if (!loaded) {
			loaded = true;
			load();
		}
	}

	@Override
	protected void onDisable() {
		hud.active = false;
		save();
	}

	/** True on the Dwarven Mines island (the Glacite Tunnels are part of it). */
	private static boolean inMines() {
		Island i = SkyblockContext.island();
		if (i == Island.DWARVEN_MINES) {
			return true;
		}
		String name = SkyblockContext.islandName().toLowerCase(java.util.Locale.ROOT);
		return i == Island.UNKNOWN && (name.contains("dwarven") || name.contains("glacite"));
	}

	private boolean active() {
		if (testMode || anywhere.get()) {
			return true;
		}
		if (!inMines()) {
			return false;
		}
		// The zone names in the tunnels vary (Glacite Walkway, Fossil Research Center, ...), so by default
		// the map works on the whole Dwarven Mines island; the setting narrows it down.
		String z = SkyblockContext.zone();
		return !tunnelsOnly.get() || z.contains("Glacite") || z.contains("Base Camp") || z.contains("Fossil");
	}

	/** What /polychrome glacitemap prints: why the map is (not) showing. */
	public java.util.List<String> status() {
		java.util.List<String> out = new java.util.ArrayList<>();
		out.add("Glacite Map is " + (isEnabled() ? "ON" : "OFF (turn it on in the menu: Mining tab)") + ".");
		out.add("Island: " + SkyblockContext.island().displayName + " (tab says \"" + SkyblockContext.islandName()
				+ "\"), zone: \"" + SkyblockContext.zone() + "\".");
		boolean on = active();
		out.add(on ? "It is drawn now (right side of the screen; /polychrome hud moves it). Ore columns known: " + grid.count()
				+ ", tunnel columns seen: " + (grid.seen() - grid.count()) + "."
				: "It is hidden here: it only shows in the Dwarven Mines island (Base Camp + Glacite Tunnels)"
						+ (tunnelsOnly.get() ? ", and \"Only in the Base Camp and Glacite Tunnels\" is on for this zone" : "")
						+ ". Turn on \"Show on every island\" in its settings to try it elsewhere.");
		return out;
	}

	@Override
	public void onTick(Minecraft mc) {
		ClientLevel level = mc.level;
		boolean on = level != null && mc.player != null && active();
		hud.active = on;
		if (on && !hinted && !testMode) {
			hinted = true; // once per game start: say where the map is, so it isn't missed
			mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
					"[Polychrome] Glacite Map is on (right side of your screen, /polychrome hud moves it). It fills in as you walk. /polychrome glacitemap explains it.")
					.withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
		}
		if (ticks % 20 == 0) {
			hud.known = grid.count();
		}
		if (++ticks % 1200 == 0) {
			save(); // a minute at most of new map is lost if the game crashes
		}
		if (!on) {
			sliceX = 0;
			return;
		}
		if (sliceX == 0) {
			BlockPos p = mc.player.blockPosition();
			cx = p.getX();
			cy = p.getY();
			cz = p.getZ();
			r = (int) Math.round(range.get());
		}
		scanSlice(level, cx - r + sliceX);
		if (++sliceX > r * 2) {
			sliceX = 0;
		}
		if (ticks % 10 == 0) {
			redraw(mc);
		}
	}

	/** One column of x: for each z, the best ore seen in the height band around you. */
	private void scanSlice(ClientLevel level, int x) {
		for (int z = cz - r; z <= cz + r; z++) {
			if (!GlaciteGrid.inside(x, z) || !level.hasChunk(x >> 4, z >> 4)) {
				continue; // not loaded: keep what the map knows
			}
			OreKind best = null;
			// Where you can walk (air at your feet or head height): the tunnels, drawn dark
			boolean open = level.getBlockState(pos.set(x, cy, z)).isAir() || level.getBlockState(pos.set(x, cy + 1, z)).isAir();
			for (int y = cy - Y_HALF; y <= cy + Y_HALF; y++) {
				OreKind o = OreBlocks.of(level.getBlockState(pos.set(x, y, z)).getBlock());
				if (o != null && (best == null || o.ordinal() < best.ordinal()) && touchesAir(level, x, y, z)) {
					best = o; // gemstones come first in OreKind, so a gem beats the ore around it
				}
			}
			grid.set(x, z, best, open);
		}
	}

	private boolean touchesAir(ClientLevel level, int x, int y, int z) {
		return level.getBlockState(near.set(x + 1, y, z)).isAir() || level.getBlockState(near.set(x - 1, y, z)).isAir()
				|| level.getBlockState(near.set(x, y + 1, z)).isAir() || level.getBlockState(near.set(x, y - 1, z)).isAir()
				|| level.getBlockState(near.set(x, y, z + 1)).isAir() || level.getBlockState(near.set(x, y, z - 1)).isAir();
	}

	/** Repaints the texture when the map or your position (or the zoom) changed. */
	private void redraw(Minecraft mc) {
		int px = mc.player.getBlockX();
		int pz = mc.player.getBlockZ();
		int zi = zoom.index();
		if (texture != null && grid.version() == drawnVersion && px == drawnX && pz == drawnZ && zi == drawnZoom) {
			return;
		}
		if (texture == null) {
			texture = new DynamicTexture(() -> "polychrome glacite map", PX, PX, true);
			mc.getTextureManager().register(TEX, texture);
			hud.texture = TEX;
		}
		drawnVersion = grid.version();
		drawnX = px;
		drawnZ = pz;
		drawnZoom = zi;
		float step = zi == 0 ? 0.5f : zi == 1 ? 1f : 2f;
		var img = texture.getPixels();
		if (img == null) {
			return;
		}
		for (int y = 0; y < PX; y++) {
			int wz = pz + (int) Math.floor((y - PX / 2) * step);
			for (int x = 0; x < PX; x++) {
				int wx = px + (int) Math.floor((x - PX / 2) * step);
				OreKind k = grid.get(wx, wz);
				img.setPixel(x, y, k != null ? k.color : grid.isOpen(wx, wz) ? OPEN_COLOR : 0);
			}
		}
		texture.upload();
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve(Polychrome.MOD_ID).resolve("glacite_map.bin.gz");
	}

	private void load() {
		Path f = file();
		try {
			if (Files.exists(f) && !grid.fromGzip(Files.readAllBytes(f))) {
				QuietLog.warnOnce("glacite-map-load", "Ignoring a Glacite Map file of the wrong size", null);
			}
		} catch (Exception e) {
			QuietLog.warnOnce("glacite-map-load", "Could not read the Glacite Map", e);
		}
		grid.takeDirty();
	}

	/** Saves in the background if something changed (the packing is done here, quickly). */
	private void save() {
		if (!grid.takeDirty()) {
			return;
		}
		byte[] data;
		try {
			data = grid.toGzip();
		} catch (Exception e) {
			QuietLog.warnOnce("glacite-map-save", "Could not pack the Glacite Map", e);
			return;
		}
		Path f = file();
		Thread t = new Thread(() -> {
			try {
				Files.createDirectories(f.getParent());
				Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
				Files.write(tmp, data);
				Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (Exception e) {
				QuietLog.warnOnce("glacite-map-save", "Could not save the Glacite Map", e);
			}
		}, "Polychrome Glacite Map save");
		t.setDaemon(true);
		t.start();
	}

	/** Clears what the map remembers (/polychrome glacitemap clear). */
	public void clear() {
		grid.clear();
		save();
	}

	public int knownColumns() {
		return grid.count();
	}

	public GlaciteMapElement hudForTest() {
		return hud;
	}

	public void setTestMode(boolean v) {
		testMode = v;
	}
}
