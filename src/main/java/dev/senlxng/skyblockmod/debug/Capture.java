package dev.senlxng.skyblockmod.debug;

import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.QuietLog;
import dev.senlxng.skyblockmod.dungeon.DungeonMap;
import dev.senlxng.skyblockmod.skyblock.LegacyText;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * {@code /polychrome capture} (or the capture key): writes everything Polychrome reads right
 * now into a text file, so real Hypixel text can become test samples. Colour codes are kept
 * ("§6"). The file stays on your computer; Polychrome never sends it anywhere.
 */
public final class Capture {
	private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
	private static final VarHandle BOSS_EVENTS;

	static {
		VarHandle h = null;
		try {
			h = MethodHandles.privateLookupIn(BossHealthOverlay.class, MethodHandles.lookup())
					.findVarHandle(BossHealthOverlay.class, "events", Map.class);
		} catch (ReflectiveOperationException | RuntimeException ignored) {
			// no boss bars in captures then
		}
		BOSS_EVENTS = h;
	}

	private Capture() {
	}

	/** Builds the capture on the game thread, writes it on a background thread; returns the file. */
	public static Path capture(Minecraft mc) {
		String text = build(mc);
		Path dir = FabricLoader.getInstance().getConfigDir().resolve(Polychrome.MOD_ID).resolve("captures");
		Path file = dir.resolve("capture-" + LocalDateTime.now().format(FILE_TIME) + ".txt");
		Thread t = new Thread(() -> {
			try {
				Files.createDirectories(dir);
				Files.writeString(file, text, StandardCharsets.UTF_8);
			} catch (Exception e) {
				QuietLog.warnOnce("capture", "Could not write " + file, e);
			}
		}, "Polychrome-Capture");
		t.setDaemon(true);
		t.start();
		return file;
	}

	public static String build(Minecraft mc) {
		StringBuilder b = new StringBuilder(8192);
		b.append("Polychrome capture, ").append(LocalDateTime.now()).append(", ")
				.append(Polychrome.NAME).append(' ').append(Polychrome.VERSION).append('\n');
		b.append("Contains your recent game messages and what's on screen. Look it over before sharing.\n");

		section(b, "Context");
		b.append("on Hypixel: ").append(SkyblockContext.onHypixel())
				.append(", on SkyBlock: ").append(SkyblockContext.onSkyblock())
				.append(", island: ").append(SkyblockContext.island()).append(" (").append(SkyblockContext.islandName()).append(")")
				.append(", zone: ").append(SkyblockContext.zone())
				.append(", in dungeon: ").append(SkyblockContext.inDungeon()).append('\n');
		b.append("objective: ").append(SkyblockContext.objective())
				.append(" | slayer: ").append(SkyblockContext.slayerBoss()).append(" ").append(SkyblockContext.slayerProgress()).append('\n');
		b.append("dungeon secrets/crypts/rooms (tab): ").append(SkyblockContext.dungeonSecrets()).append(" / ")
				.append(SkyblockContext.dungeonCrypts()).append(" / ").append(SkyblockContext.dungeonRooms()).append('\n');

		section(b, "Sidebar");
		b.append("title: ").append(SkyblockContext.sidebarTitle()).append('\n');
		for (int i = 0; i < SkyblockContext.sidebarCount(); i++) {
			b.append(SkyblockContext.sidebarLine(i)).append('\n');
		}

		section(b, "Tab list");
		if (mc.getConnection() != null) {
			List<PlayerInfo> players = new ArrayList<>(mc.getConnection().getListedOnlinePlayers());
			players.sort(Comparator.comparing(p -> p.getProfile().name()));
			for (PlayerInfo p : players) {
				if (p.getTabListDisplayName() != null) {
					b.append(LegacyText.of(p.getTabListDisplayName())).append('\n');
				}
			}
		}

		section(b, "Action bar (last)");
		Component bar = CaptureLog.actionBar();
		b.append(bar == null ? "(none yet)" : LegacyText.of(bar)).append('\n');

		section(b, "Game messages (last " + CaptureLog.MAX_CHAT + ", oldest first)");
		for (Component c : CaptureLog.chat()) {
			b.append(LegacyText.of(c).replace("\n", "\\n")).append('\n');
		}

		section(b, "Boss bars");
		if (BOSS_EVENTS != null) {
			@SuppressWarnings("unchecked")
			Map<UUID, LerpingBossEvent> events = (Map<UUID, LerpingBossEvent>) BOSS_EVENTS.get(mc.gui.hud.getBossOverlay());
			for (LerpingBossEvent e : events.values()) {
				b.append(LegacyText.of(e.getName())).append("  (").append(Math.round(e.getProgress() * 100)).append("%, ")
						.append(e.getColor()).append(")\n");
			}
		}

		if (mc.player != null && mc.level != null) {
			section(b, "Name tags within 32 blocks (armor stands)");
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ArmorStand && e.hasCustomName() && e.distanceToSqr(mc.player) < 32 * 32) {
					b.append(LegacyText.of(e.getCustomName()))
							.append(String.format(java.util.Locale.ROOT, "   @ %.1f %.1f %.1f", e.getX(), e.getY(), e.getZ())).append('\n');
				}
			}

			section(b, "Diana particles (only recorded in the Hub with a spade on your hotbar)");
			dev.senlxng.skyblockmod.events.DianaState.describe(b, mc);

			section(b, "Held item");
			item(b, mc.player.getMainHandItem(), true);

			Screen screen = mc.gui.screen();
			section(b, "Open menu");
			if (screen instanceof AbstractContainerScreen<?> c) {
				b.append("title: ").append(LegacyText.of(screen.getTitle())).append('\n');
				for (Slot slot : c.getMenu().slots) {
					if (slot.container instanceof Inventory || slot.getItem().isEmpty()) {
						continue;
					}
					b.append("-- slot ").append(slot.index).append('\n');
					item(b, slot.getItem(), false);
				}
			} else {
				b.append(screen == null ? "(none)" : "(" + screen.getClass().getSimpleName() + ", not a menu)").append('\n');
			}

			section(b, "Dungeon map (slot 9)");
			ItemStack map = mc.player.getInventory().getItem(8);
			MapItemSavedData data = map.is(Items.FILLED_MAP) ? MapItem.getSavedData(map, mc.level) : null;
			if (data == null) {
				b.append("(no map)\n");
			} else {
				int[] counts = new int[256];
				for (byte v : data.colors) {
					counts[v & 0xFF]++;
				}
				b.append("colour byte: pixel count  ");
				for (int i = 0; i < 256; i++) {
					if (counts[i] > 0) {
						b.append(i).append(": ").append(counts[i]).append("  ");
					}
				}
				b.append('\n');
				DungeonMap.Layout l = DungeonMap.parse(data.colors);
				b.append(l == null ? "no layout found (no entrance room)"
						: "layout: room " + l.roomSize + ", offset " + l.offX + "," + l.offY + ", grid " + l.usedCols + "x"
								+ l.usedRows + ", rooms " + l.groups + ", cleared " + l.clearedRooms()).append('\n');
			}
		}
		return b.toString();
	}

	private static void item(StringBuilder b, ItemStack stack, boolean fullData) {
		if (stack.isEmpty()) {
			b.append("(empty)\n");
			return;
		}
		b.append("name: ").append(LegacyText.of(stack.getHoverName())).append("  x").append(stack.getCount()).append('\n');
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore != null) {
			for (Component line : lore.lines()) {
				b.append("  | ").append(LegacyText.of(line)).append('\n');
			}
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data != null && !data.isEmpty()) {
			String snbt = data.copyTag().toString();
			if (!fullData && snbt.length() > 400) {
				snbt = snbt.substring(0, 400) + "...";
			}
			b.append("  custom_data: ").append(snbt).append('\n');
		}
	}

	private static void section(StringBuilder b, String name) {
		b.append("\n=== ").append(name).append(" ===\n");
	}
}
