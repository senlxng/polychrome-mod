package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.dungeon.ProfileService;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.npc.NpcNames;
import dev.senlxng.skyblockmod.profile.PlayerActions;
import dev.senlxng.skyblockmod.profile.ProfileData;
import dev.senlxng.skyblockmod.ui.PlayerInteractionsScreen;
import dev.senlxng.skyblockmod.ui.ProfileScreen;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Profile Viewer (0.5.23-alpha): {@code /pv <name>} shows another player's SkyBlock gear, stats
 * and money from Hypixel's API (your own key, {@code /polychrome apikey}). Right-clicking a real
 * player opens Hypixel's menu as usual; Polychrome adds a "Player Interactions" button on top
 * of it, with one-click commands (each click sends exactly one command, nothing by itself).
 */
public final class ProfileViewerModule extends Module implements ScreenListener {
	private static final long CACHE_MS = 5 * 60_000;
	private static final long MENU_AFTER_CLICK_MS = 3000;
	private static final long MIN_GAP_MS = 500;

	private final BooleanSetting button = add(new BooleanSetting("interactions_button", "Player Interactions button",
			"Adds a button to the menu that opens when you right-click a player", true));

	/** One lookup: loading until {@link #data} or {@link #error} is set. */
	public static final class Entry {
		public final String name;
		public volatile ProfileService.Raw raw;
		public volatile ProfileData data;
		public volatile String error;
		/** Without a key: recent auctions / bids from Coflnet (null = loading or not asked). */
		public volatile java.util.List<dev.senlxng.skyblockmod.profile.PublicTrades.Trade> auctions;
		public volatile java.util.List<dev.senlxng.skyblockmod.profile.PublicTrades.Trade> bids;
		public volatile String publicName;
		public volatile String publicError;
		public final long at = System.currentTimeMillis();
		/** Profile id -> its Garden; a key with null = loading. */
		public final Map<String, dev.senlxng.skyblockmod.profile.ProfileGarden> gardens = new HashMap<>();

		Entry(String name) {
			this.name = name;
		}

		public boolean loading() {
			return data == null && error == null;
		}
	}

	private static ProfileViewerModule instance;
	private final Map<String, Entry> cache = new HashMap<>();
	private String clickedName;
	private long clickedAt;
	private long lastSent;
	private boolean testMode;
	private final List<String> sentForTest = new ArrayList<>();

	public ProfileViewerModule() {
		super("profile_viewer", "Profile Viewer", "/pv <name>: anyone's gear, stats and money; Player Interactions "
				+ "button when you right-click a player", Category.PARTY);
		if (instance == null) {
			instance = this;
			UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
				if (level.isClientSide() && instance.isEnabled() && entity instanceof Player p && p != player
						&& !NpcNames.isNpcUuid(p.getUUID())) {
					instance.clickedName = p.getGameProfile().name();
					instance.clickedAt = System.currentTimeMillis();
				}
				return InteractionResult.PASS;
			});
		}
	}

	public static ProfileViewerModule get() {
		return instance;
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	/** Opens the viewer for {@code name} (empty = you). */
	public void open(String name) {
		open(name, 0);
	}

	/** Opens the viewer on a tab ({@link ProfileScreen#COMPARE_TAB} for Compare); also starts your own lookup there. */
	public void open(String name, int tab) {
		Minecraft mc = Minecraft.getInstance();
		String n = name == null || name.isBlank() ? mc.getUser().getName() : name.trim();
		mc.execute(() -> {
			if (tab == ProfileScreen.COMPARE_TAB) {
				lookup(mc.getUser().getName(), false);
			}
			mc.gui.setScreen(new ProfileScreen(this, lookup(n, false), tab));
		});
	}

	/** Cached lookup (5 min), or a new one; {@code again} forces a new one. Main thread. */
	public Entry lookup(String name, boolean again) {
		String k = name.toLowerCase(Locale.ROOT);
		Entry e = cache.get(k);
		if (e != null && !again && (e.loading() || System.currentTimeMillis() - e.at < CACHE_MS)) {
			return e;
		}
		Entry fresh = new Entry(name);
		cache.put(k, fresh);
		if (!ProfileService.hasKey()) {
			ProfileService.fetchPublic(name, pr -> {
				var a = dev.senlxng.skyblockmod.profile.PublicTrades.parse(pr.auctions());
				var b = dev.senlxng.skyblockmod.profile.PublicTrades.parse(pr.bids());
				Minecraft.getInstance().execute(() -> {
					fresh.publicName = pr.name();
					fresh.publicError = pr.error();
					fresh.auctions = a;
					fresh.bids = b;
				});
			});
		}
		ProfileService.fetchRaw(name, raw -> {
			ProfileData d = raw.profiles() == null ? null
					: ProfileData.parse(raw.name(), raw.uuid(), raw.player(), raw.profiles(), null);
			Minecraft.getInstance().execute(() -> {
				fresh.raw = raw;
				if (d != null && d.profile != null) {
					fresh.data = d;
				} else {
					fresh.error = raw.error() != null ? raw.error()
							: d != null ? raw.name() + " has no SkyBlock profiles" : "Could not read the profile";
				}
			});
		});
		return fresh;
	}

	/** The Garden of the profile shown; null while loading (starts the lookup once). Main thread. */
	public dev.senlxng.skyblockmod.profile.ProfileGarden garden(Entry e) {
		ProfileData d = e.data;
		if (d == null || d.profile == null) {
			return null;
		}
		String id = d.profile.id();
		if (!e.gardens.containsKey(id)) {
			e.gardens.put(id, null);
			ProfileService.fetchGarden(id, body -> {
				var g = dev.senlxng.skyblockmod.profile.ProfileGarden.parse(body);
				Minecraft.getInstance().execute(() -> e.gardens.put(id, g));
			});
		}
		return e.gardens.get(id);
	}

	/** Same answer, another of the player's profiles. */
	public ProfileData switchProfile(Entry e, String profileId) {
		ProfileService.Raw r = e.raw;
		if (r == null || r.profiles() == null) {
			return e.data;
		}
		ProfileData d = ProfileData.parse(r.name(), r.uuid(), r.player(), r.profiles(), profileId);
		if (d.profile != null) {
			e.data = d;
		}
		return e.data;
	}

	/** Runs a Player Interactions button: one command at most. Returns what happened, for a note. */
	public String run(PlayerActions.Action a, String name) {
		Minecraft mc = Minecraft.getInstance();
		if (a == PlayerActions.Action.VIEW) {
			open(name);
			return "";
		}
		if (a == PlayerActions.Action.COMPARE) {
			open(name, ProfileScreen.COMPARE_TAB);
			return "";
		}
		if (a == PlayerActions.Action.COPY) {
			mc.keyboardHandler.setClipboard(name);
			return "Copied " + name;
		}
		String cmd = PlayerActions.command(a, name);
		long now = System.currentTimeMillis();
		if (cmd == null || mc.player == null || now - lastSent < MIN_GAP_MS) {
			return cmd == null ? "Not a valid name" : "";
		}
		lastSent = now;
		if (testMode) {
			sentForTest.add(cmd);
		} else {
			mc.player.connection.sendCommand(cmd);
		}
		return "Sent /" + cmd;
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (!button.get() || !(screen instanceof AbstractContainerScreen<?>) || clickedName == null
				|| System.currentTimeMillis() - clickedAt > MENU_AFTER_CLICK_MS) {
			return;
		}
		String name = clickedName;
		clickedAt = System.currentTimeMillis(); // a page change inside the same menu keeps the button
		net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(
				Button.builder(Component.literal("Player Interactions"),
								b -> mc.gui.setScreen(new PlayerInteractionsScreen(this, name, screen)))
						.bounds(width / 2 - 60, 4, 120, 16).build());
	}

	/** Smoke test: pretend you just right-clicked {@code name}. */
	public void clickedForTest(String name) {
		clickedName = name;
		clickedAt = System.currentTimeMillis();
	}

	/** Smoke test: commands are recorded instead of sent. */
	public void setTestMode(boolean v) {
		testMode = v;
		sentForTest.clear();
		lastSent = 0;
	}

	public List<String> sentForTest() {
		return sentForTest;
	}

	/** Smoke test: a finished lookup. */
	public Entry putForTest(String name, String uuid, String profilesJson) {
		Entry e = new Entry(name);
		e.raw = new ProfileService.Raw(name, uuid, null, profilesJson, null);
		e.data = ProfileData.parse(name, uuid, null, profilesJson, null);
		cache.put(name.toLowerCase(Locale.ROOT), e);
		return e;
	}
}
