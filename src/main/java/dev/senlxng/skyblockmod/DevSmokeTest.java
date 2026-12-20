package dev.senlxng.skyblockmod;

import com.mojang.authlib.GameProfile;
import dev.senlxng.skyblockmod.hud.HudElement;
import dev.senlxng.skyblockmod.hud.SkillHudElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.impl.CooldownsModule;
import dev.senlxng.skyblockmod.module.impl.SessionModule;
import dev.senlxng.skyblockmod.module.impl.StorageModule;
import dev.senlxng.skyblockmod.module.impl.TabListModule;
import dev.senlxng.skyblockmod.module.impl.ReduceMotionModule;
import dev.senlxng.skyblockmod.module.impl.SlayerRingModule;
import dev.senlxng.skyblockmod.module.impl.RiftModule;
import dev.senlxng.skyblockmod.module.impl.KuudraModule;
import dev.senlxng.skyblockmod.module.impl.EventCalendarModule;
import dev.senlxng.skyblockmod.module.impl.DianaModule;
import dev.senlxng.skyblockmod.module.impl.EggHuntModule;
import dev.senlxng.skyblockmod.module.impl.CraftFlipModule;
import dev.senlxng.skyblockmod.module.impl.RawCraftCostModule;
import dev.senlxng.skyblockmod.module.impl.CommissionBlocksModule;
import dev.senlxng.skyblockmod.module.impl.MiningRoutesModule;
import dev.senlxng.skyblockmod.module.impl.HotkeyRulesModule;
import dev.senlxng.skyblockmod.module.impl.HotmModule;
import dev.senlxng.skyblockmod.module.impl.ForgeHelperModule;
import dev.senlxng.skyblockmod.module.impl.HideSnowModule;
import dev.senlxng.skyblockmod.module.impl.MiningModeModule;
import dev.senlxng.skyblockmod.module.impl.SnipesModule;
import dev.senlxng.skyblockmod.module.impl.NetWorthModule;
import dev.senlxng.skyblockmod.module.impl.MinionModule;
import dev.senlxng.skyblockmod.module.impl.TradeModule;
import dev.senlxng.skyblockmod.module.impl.BrewingModule;
import dev.senlxng.skyblockmod.module.impl.EffectsModule;
import dev.senlxng.skyblockmod.module.impl.PetTrackerModule;
import dev.senlxng.skyblockmod.module.impl.PetScoreModule;
import dev.senlxng.skyblockmod.module.impl.CarpentryModule;
import dev.senlxng.skyblockmod.module.impl.RunesModule;
import dev.senlxng.skyblockmod.module.impl.BazaarOrdersModule;
import dev.senlxng.skyblockmod.module.impl.BossBarModule;
import dev.senlxng.skyblockmod.module.impl.CommandHotkeysModule;
import dev.senlxng.skyblockmod.module.impl.DungeonMapModule;
import dev.senlxng.skyblockmod.module.impl.DungeonProfitModule;
import dev.senlxng.skyblockmod.module.impl.DungeonSecretsModule;
import dev.senlxng.skyblockmod.dungeon.DungeonRun;
import dev.senlxng.skyblockmod.dungeon.DungeonState;
import dev.senlxng.skyblockmod.module.impl.ScoreboardModule;
import dev.senlxng.skyblockmod.module.impl.SlayerTrackerModule;
import dev.senlxng.skyblockmod.module.impl.EndVisualsModule;
import dev.senlxng.skyblockmod.module.impl.FullbrightModule;
import dev.senlxng.skyblockmod.utilities.Fullbright;
import dev.senlxng.skyblockmod.utilities.Zoom;
import dev.senlxng.skyblockmod.module.impl.ItemInfoModule;
import dev.senlxng.skyblockmod.module.impl.ItemListModule;
import dev.senlxng.skyblockmod.module.impl.ItemPricesModule;
import dev.senlxng.skyblockmod.module.impl.NpcHighlightModule;
import dev.senlxng.skyblockmod.module.impl.ChatModule;
import dev.senlxng.skyblockmod.module.impl.ComposterModule;
import dev.senlxng.skyblockmod.module.impl.EnchantValueModule;
import dev.senlxng.skyblockmod.module.impl.ExperimentsModule;
import dev.senlxng.skyblockmod.module.impl.ForagingTrackerModule;
import dev.senlxng.skyblockmod.module.impl.TreeTimersModule;
import dev.senlxng.skyblockmod.module.impl.BobberModule;
import dev.senlxng.skyblockmod.module.impl.HotspotsModule;
import dev.senlxng.skyblockmod.module.impl.SeaCreaturesModule;
import dev.senlxng.skyblockmod.module.impl.TrophyFishModule;
import dev.senlxng.skyblockmod.module.impl.CroesusModule;
import dev.senlxng.skyblockmod.module.impl.DungeonSplitsModule;
import dev.senlxng.skyblockmod.module.impl.PuzzleSolversModule;
import dev.senlxng.skyblockmod.module.impl.PuzzlesModule;
import dev.senlxng.skyblockmod.module.impl.TeammatesModule;
import dev.senlxng.skyblockmod.module.impl.BestiaryModule;
import dev.senlxng.skyblockmod.module.impl.BossFightModule;
import dev.senlxng.skyblockmod.module.impl.DpsModule;
import dev.senlxng.skyblockmod.module.impl.DropLogModule;
import dev.senlxng.skyblockmod.module.impl.CommissionsModule;
import dev.senlxng.skyblockmod.module.impl.FossilModule;
import dev.senlxng.skyblockmod.module.impl.GemstoneModule;
import dev.senlxng.skyblockmod.module.impl.MiningEventsModule;
import dev.senlxng.skyblockmod.module.impl.PickaxeModule;
import dev.senlxng.skyblockmod.module.impl.PowderModule;
import dev.senlxng.skyblockmod.module.impl.FarmingFortuneModule;
import dev.senlxng.skyblockmod.module.impl.FarmingTrackerModule;
import dev.senlxng.skyblockmod.module.impl.JacobModule;
import dev.senlxng.skyblockmod.module.impl.PestsModule;
import dev.senlxng.skyblockmod.module.impl.VisitorsModule;
import dev.senlxng.skyblockmod.module.impl.ItemFinderModule;
import dev.senlxng.skyblockmod.module.impl.MobHighlightModule;
import dev.senlxng.skyblockmod.module.impl.SafeguardsModule;
import dev.senlxng.skyblockmod.module.impl.WaypointsModule;
import dev.senlxng.skyblockmod.module.impl.QuestTrackerModule;
import dev.senlxng.skyblockmod.npc.NpcLocations;
import dev.senlxng.skyblockmod.visuals.EndVisuals;
import dev.senlxng.skyblockmod.price.PriceKeys;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.HudEditScreen;
import dev.senlxng.skyblockmod.ui.MenuScreen;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import dev.senlxng.skyblockmod.itemlist.ItemListOverlay;
import dev.senlxng.skyblockmod.itemlist.ItemStacks;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Screenshot;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Developer check, OFF unless the game is started with -Dpolychrome.smoketest=true
 * (see the runSmokeTest task in build.gradle). Opens each menu view, saves a screenshot
 * of each to run/screenshots, feeds the SkyBlock reader a fake Hypixel-style scoreboard,
 * then closes the game. Lets us check things without clicking.
 */
final class DevSmokeTest {
	static final boolean ENABLED = Boolean.getBoolean("polychrome.smoketest");

	private static int ticks = -1;
	private static int step;
	private static int feedLeft;
	private static boolean waitingForWorld;
	private static int recipeWaits;
	private static int tooltipWaits;
	private static int dragBefore;
	private static int dragTarget;
	private static boolean dragOk;
	private static float zoomFov;
	private static Objective testObjective;
	private static net.minecraft.world.phys.Vec3 backPos;
	private static java.nio.file.Path capturePath;
	private static final List<dev.senlxng.skyblockmod.module.Module> dragHidden = new ArrayList<>();
	private static int waitStart;
	private static double feedXp;

	private DevSmokeTest() {
	}

	static void tick(Minecraft mc) {
		if (ticks < 0) {
			// Wait until loading is done (any screen, e.g. title or first-launch welcome)
			if (mc.gui.overlay() != null || mc.gui.screen() == null) {
				return;
			}
			ticks = 0;
			mc.options.pauseOnLostFocus = false; // the test must keep running if the window loses focus
			// The "Move with W, A, S and D" popup would cover the top-right of every screenshot
			mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
		}
		ticks++;
		if (waitingForWorld) {
			if (mc.level != null && mc.player != null && mc.gui.screen() == null) {
				waitingForWorld = false;
				Polychrome.LOGGER.info("[smoketest] test world loaded");
			} else if (mc.gui.screen() instanceof CreateWorldScreen cws && ticks % 40 == 0) {
				// 26.3 prepares the world in the background; Create only works once that is done, so press it again
				clickButton(cws, "selectWorld.create");
			} else if (mc.level == null && mc.gui.screen() instanceof ConfirmScreen confirm && ticks % 40 == 0) {
				// e.g. the "this is a test world" warning: press the first button (Yes / Proceed)
				for (var child : confirm.children()) {
					if (child instanceof Button b) {
						Polychrome.LOGGER.info("[smoketest] confirming '{}'", b.getMessage().getString());
						b.onPress(new net.minecraft.client.input.KeyEvent(0, 0, 0));
						break;
					}
				}
			} else if (ticks - waitStart > 20 * 120) {
				Polychrome.LOGGER.info("[smoketest] world FAIL: not loaded after 2 minutes (screen {})", mc.gui.screen());
				mc.stop();
			}
			return;
		}
		if (feedLeft > 0) {
			// One fake action bar message per second; menu steps wait meanwhile
			if (ticks % 20 == 0) {
				feedXp += 100;
				ModuleManager.fireGameMessage(Component.literal(
						"§c1,234/1,234❤     §3+100 Farming (" + (long) feedXp + "/2M)     §b500/500✎ Mana"), true);
				feedLeft--;
			}
			return;
		}
		if (ticks % 40 != 0) {
			return;
		}
		switch (step++) {
			case 0 -> mc.gui.setScreen(new MenuScreen(Category.GENERAL, null));
			case 1 -> shoot(mc, "general");
			case 2 -> mc.gui.setScreen(new MenuScreen(Category.UPCOMING, null));
			case 3 -> shoot(mc, "upcoming");
			// Categories with several modules: check the cards fit
			case 4 -> mc.gui.setScreen(new MenuScreen(Category.ITEMS, null));
			case 5 -> {
				shoot(mc, "menu-items");
				if (mc.gui.screen() instanceof MenuScreen menu) {
					// Search finds modules by setting names, nicknames and commands, best match first
					List<String> hits = menu.searchForTest("missing enchants");
					List<String> cookie = menu.searchForTest("cookie");
					List<String> always = menu.searchForTest("always show");
					String why = menu.firstReasonForTest();
					List<String> pets = menu.searchForTest("/polychrome pets");
					String cmd = menu.firstReasonForTest();
					List<String> typo = menu.searchForTest("dungon map");
					boolean ok = !hits.isEmpty() && hits.get(0).equals("Item Info")
							&& !cookie.isEmpty() && cookie.get(0).equals("Active Effects")
							&& !always.isEmpty() && "Setting: Always show".equals(why)
							&& !pets.isEmpty() && pets.get(0).equals("Pet Helper") && "Command: /polychrome pets".equals(cmd)
							&& !typo.isEmpty() && typo.get(0).equals("Dungeon Map");
					Polychrome.LOGGER.info("[smoketest] menu search {}: 'missing enchants' -> {}, 'cookie' -> {}, 'always show' -> {} ({}), '/polychrome pets' -> {} ({}), 'dungon map' -> {}",
							ok ? "PASS" : "FAIL", hits, cookie, always, why, pets, cmd, typo);
					menu.searchForTest("pet");
				}
			}
			case 6 -> {
				shoot(mc, "menu-search");
				mc.gui.setScreen(new MenuScreen(Category.HUD, null));
			}
			case 7 -> shoot(mc, "menu-hud");
			case 8 -> mc.gui.setScreen(new MenuScreen(Category.DUNGEONS, null));
			case 9 -> shoot(mc, "menu-dungeons");
			case 10 -> mc.gui.setScreen(new MenuScreen(Category.UTILITIES, null));
			case 11 -> shoot(mc, "menu-utilities");
			case 12 -> {
				ModuleManager.byId("debug_overlay").setEnabled(true);
				mc.gui.setScreen(new MenuScreen(Category.GENERAL, ModuleManager.byId("debug_overlay")));
			}
			case 13 -> {
				shoot(mc, "settings");
				if (mc.gui.screen() instanceof MenuScreen menu) {
					// Reset to defaults: flip a switch, click Reset twice, it's back
					var b = ModuleManager.byId("debug_overlay").settings().stream()
							.filter(st -> st instanceof dev.senlxng.skyblockmod.module.setting.BooleanSetting)
							.map(st -> (dev.senlxng.skyblockmod.module.setting.BooleanSetting) st).findFirst().orElse(null);
					boolean before = b != null && b.get();
					if (b != null) {
						b.toggle();
					}
					menu.clickResetForTest();
					boolean armedOnly = b != null && b.get() != before; // one click doesn't reset yet
					menu.clickResetForTest();
					boolean ok = b != null && armedOnly && b.get() == before;
					Polychrome.LOGGER.info("[smoketest] settings reset {}: first click kept it {}, second reset it {}",
							ok ? "PASS" : "FAIL", armedOnly, b != null && b.get() == before);
					menu.openPopupForTest(3); // Debug Overlay's accent colour
				}
			}
			case 14 -> {
				shoot(mc, "color-picker");
				mc.gui.setScreen(new MenuScreen(Category.VISUALS, ModuleManager.byId("end_visuals")));
			}
			case 15 -> {
				if (mc.gui.screen() instanceof MenuScreen menu) {
					menu.openPopupForTest(5); // End Visuals' "Which mobs" dropdown
				}
			}
			case 16 -> shoot(mc, "dropdown");
			case 17 -> {
				checkContext();
				// A finished objective arriving in chat (Hypixel sends title and text as two lines)
				ModuleManager.fireGameMessage(Component.literal("§6§l  OBJECTIVE COMPLETE\n§f  Visit the Village"), false);
				feedXp = 1_000_000;
				feedLeft = 9; // ~9 s of farming at 100 XP/s
			}
			case 18 -> {
				checkSkill();
				checkQuests();
				// Other boxes may share the corner of the box we drag: turn them off meanwhile
				dragHidden.clear();
				for (var m : ModuleManager.all()) {
					if (m.isEnabled() && !m.huds().isEmpty() && !m.id.equals("debug_overlay")) {
						dragHidden.add(m);
						m.setEnabled(false);
					}
				}
				// The Debug Overlay's second box could line up with the one we drag: park it in a corner
				var dbg = ModuleManager.byId("debug_overlay").huds();
				for (int i = 1; i < dbg.size(); i++) {
					HudElement h = dbg.get(i);
					int gw = mc.getWindow().getGuiScaledWidth();
					int gh = mc.getWindow().getGuiScaledHeight();
					h.setScreenPos(gw, gh, gw, gh, !h.hasContent());
				}
				mc.gui.setScreen(new HudEditScreen(null));
			}
			case 19 -> shoot(mc, "hud-edit");
			case 20 -> checkDrag(mc);
			case 21 -> mc.gui.setScreen(new TooltipScreen(checkPrices()));
			case 22 -> shoot(mc, "tooltip");
			case 23 -> {
				// Items can only be created inside a world, so make a flat test world
				ModuleManager.byId("debug_overlay").setEnabled(false);
				CreateWorldScreen.testWorld(mc, () -> { });
			}
			case 24 -> {
				clickButton(mc.gui.screen(), "selectWorld.create");
				waitingForWorld = true;
				waitStart = ticks;
			}
			case 25 -> {
				ModuleManager.setProfiling(true); // measure every module from here on
				checkRealItems();
				// The test world starts in creative, and the item list skips the creative inventory
				mc.player.connection.sendCommand("gamemode survival");
			}
			case 26 -> mc.gui.setScreen(new InventoryScreen(mc.player));
			case 27 -> {
				// Open it a second time: the first open includes one-time class loading
				mc.gui.setScreen(null);
				mc.gui.setScreen(new InventoryScreen(mc.player));
			}
			case 28 -> {
				Polychrome.LOGGER.info("[smoketest] item list attach took {} µs, {} items loaded",
						ItemListOverlay.lastAttachNanos / 1000, ItemRepository.db().size());
				shoot(mc, "item-list");
			}
			case 29 -> {
				ItemListOverlay o = ItemListOverlay.current();
				if (o != null) {
					o.setQuery("@legendary sword");
				}
			}
			case 30 -> {
				Polychrome.LOGGER.info("[smoketest] search '@legendary sword': {} results", ItemListOverlay.resultCount());
				shoot(mc, "item-search");
				ItemListOverlay.openInfo("ENCHANTED_LAPIS_LAZULI");
			}
			case 31 -> { } // give the recipe a moment to download
			case 32 -> {
				ItemRepository.NeuResult neu = ItemRepository.neu("ENCHANTED_LAPIS_LAZULI");
				if (neu.status() == ItemRepository.Status.LOADING && recipeWaits++ < 10) {
					step--; // still downloading: check again in 2 s
					return;
				}
				boolean ok = neu.status() == ItemRepository.Status.READY && !neu.item().recipes().isEmpty();
				// M24: the recipe shows what it costs to craft and what the result sells for (live prices)
				String cost = ok ? ItemListOverlay.costText(neu.item().recipes().get(0), "ENCHANTED_LAPIS_LAZULI") : null;
				Polychrome.LOGGER.info("[smoketest] craft cost {}: {}", cost != null && cost.contains("Cost") && cost.contains("Sells")
						? "PASS" : "FAIL", cost == null ? "none" : cost.replaceAll("§.", ""));
				Polychrome.LOGGER.info("[smoketest] recipe {}: status {}, {} recipes", ok ? "PASS" : "FAIL",
						neu.status(), neu.item() == null ? 0 : neu.item().recipes().size());
				shoot(mc, "item-info");
				logCosts(mc, "inventory + item list open");
			}
			case 33 -> {
				// M9: drag the list's left edge like a real mouse: press, frames, move, frames, release
				ItemListOverlay o = ItemListOverlay.current();
				if (o != null) {
					o.setQuery("hyperion");
					dragBefore = o.columns();
					dragTarget = Math.max(ItemListModule.MIN_COLUMNS, o.maxColumns() - 1);
					dragOk = o.dragPressForTest();
				}
			}
			case 34 -> {
				ItemListOverlay o = ItemListOverlay.current();
				// Still dragging after 40 ticks of frames? (a frame used to cancel it)
				dragOk &= o != null && o.dragging() && o.dragMoveForTest(dragTarget);
			}
			case 35 -> {
				ItemListOverlay o = ItemListOverlay.current();
				ItemListModule list = (ItemListModule) ModuleManager.byId("item_list");
				if (o == null) {
					Polychrome.LOGGER.info("[smoketest] item list resize FAIL: no item list open");
					return;
				}
				boolean stillHeld = o.dragging();
				boolean released = o.dragReleaseForTest();
				boolean narrowOk = dragOk && stillHeld && released && o.columns() == dragTarget
						&& list.widthColumns() == dragTarget;
				boolean fillOk = o.dragEdgeForTest(o.maxColumns()) && list.widthColumns() == ItemListModule.MAX_COLUMNS;
				o.dragEdgeForTest(dragTarget); // narrow again for the screenshot
				boolean ok = narrowOk && fillOk && o.columns() == dragTarget;
				Polychrome.LOGGER.info("[smoketest] item list resize {}: {} -> {} columns (room for {}), held over frames {}, saved {}, drag to the end saves 40: {}",
						ok ? "PASS" : "FAIL", dragBefore, o.columns(), o.maxColumns(), stillHeld, list.widthColumns(), fillOk);
			}
			case 36 -> {
				shoot(mc, "item-list-narrow");
				ItemListOverlay.hoverForTest(0); // rest the "mouse" on the first result
			}
			case 37 -> {
				String id = ItemListOverlay.resultId(0);
				ItemRepository.NeuResult neu = id == null ? null : ItemRepository.peekNeu(id);
				if ((neu == null || neu.status() == ItemRepository.Status.LOADING) && tooltipWaits++ < 10) {
					step--; // still downloading: check again in 2 s
					return;
				}
				ItemStack full = id == null ? ItemStack.EMPTY : ItemStacks.full(ItemRepository.db(), id);
				var lore = full.get(net.minecraft.core.component.DataComponents.LORE);
				int lines = lore == null ? 0 : lore.lines().size();
				boolean ok = lines > 3;
				Polychrome.LOGGER.info("[smoketest] item list tooltip {}: {} has {} description lines (NEU {})",
						ok ? "PASS" : "FAIL", id, lines, neu == null ? "none" : neu.status());
				// Shift = whole stack: bazaar items are shown as 64, gear as 1
				var db = ItemRepository.db();
				int diamond = ItemStacks.asStack(ItemStacks.full(db, "ENCHANTED_DIAMOND"), "ENCHANTED_DIAMOND").getCount();
				int hype = ItemStacks.asStack(ItemStacks.full(db, "HYPERION"), "HYPERION").getCount();
				Polychrome.LOGGER.info("[smoketest] item list stack price {}: Enchanted Diamond ×{}, Hyperion ×{}",
						diamond == 64 && hype == 1 ? "PASS" : "FAIL", diamond, hype);
				shoot(mc, "item-tooltip");
				ItemListOverlay.hoverForTest(-1);
				((ItemListModule) ModuleManager.byId("item_list")).setWidthColumns(ItemListModule.MAX_COLUMNS);
			}
			case 38 -> {
				// M10: a Hyperion-like item with Hypixel-style data, checked through the real module
				ItemInfoModule info = (ItemInfoModule) ModuleManager.byId("item_info");
				ItemStack sword = testSword();
				List<String> plain = info.tooltipTextFor(sword);
				info.setShowMissing(true);
				List<String> withMissing = info.tooltipTextFor(sword);
				boolean ok = plain.size() == 1 && plain.get(0).startsWith("Enchants: Ult Wise 5")
						&& withMissing.stream().anyMatch(l -> l.startsWith("Missing: ") && l.contains("Crit"));
				Polychrome.LOGGER.info("[smoketest] item info tooltip {}: {} | with missing: {}",
						ok ? "PASS" : "FAIL", plain, withMissing);
				mc.gui.setScreen(null);
				info.setSkyblockOnly(false); // the test world isn't SkyBlock
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), sword);
			}
			case 39 -> {
				ItemInfoModule info = (ItemInfoModule) ModuleManager.byId("item_info");
				Polychrome.LOGGER.info("[smoketest] held item box {}", info.boxShown() ? "PASS" : "FAIL: not shown");
				shoot(mc, "held-item");
				info.setShowMissing(false);
				info.setSkyblockOnly(true);
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), ItemStack.EMPTY);
			}
			case 40 -> {
				// M11 Fullbright: midnight first, to see a difference
				mc.player.connection.sendCommand("time set midnight");
			}
			case 41 -> {
				shoot(mc, "night-off");
				FullbrightModule fb = (FullbrightModule) ModuleManager.byId("fullbright");
				fb.setEnabled(true);
				fb.setActive(true);
			}
			case 42 -> {
				boolean ok = Fullbright.lastNightVision >= 0.99f;
				Polychrome.LOGGER.info("[smoketest] fullbright {}: night vision in the lightmap {}", ok ? "PASS" : "FAIL",
						Fullbright.lastNightVision);
				shoot(mc, "night-fullbright");
				ModuleManager.byId("fullbright").setEnabled(false);
				mc.player.connection.sendCommand("time set day");
				// Zoom: pretend the key is held
				zoomFov = mc.gameRenderer.mainCamera().getFov();
				Zoom.holdForTest(true);
			}
			case 43 -> {
				float fov = mc.gameRenderer.mainCamera().getFov();
				boolean ok = Zoom.current() > 3.9 && fov < zoomFov / 3.5f;
				Polychrome.LOGGER.info("[smoketest] zoom {}: fov {} -> {} (zoom {}×)", ok ? "PASS" : "FAIL",
						zoomFov, fov, String.format(java.util.Locale.ROOT, "%.2f", Zoom.current()));
				shoot(mc, "zoom");
				Zoom.holdForTest(false);
			}
			case 44 -> {
				float fov = mc.gameRenderer.mainCamera().getFov();
				Polychrome.LOGGER.info("[smoketest] zoom release {}: fov back to {}", Math.abs(fov - zoomFov) < 0.5f ? "PASS" : "FAIL", fov);
				// Command hotkeys: one press sends one command, a second press right after is ignored
				CommandHotkeysModule keys = (CommandHotkeysModule) ModuleManager.byId("command_hotkeys");
				boolean first = keys.pressForTest(mc, 0);
				boolean second = keys.pressForTest(mc, 1);
				Polychrome.LOGGER.info("[smoketest] command hotkeys {}: sent /{} = {}, second press within 0.5 s blocked = {}",
						first && !second ? "PASS" : "FAIL", CommandHotkeysModule.commandForTest(0), first, !second);
			}
			case 45 -> ModuleManager.failForTest(ModuleManager.byId("zoom")); // a module that "throws"
			case 46 -> {
				// M22: the "failed" module is off and listed, then back on
				boolean failedOk = !ModuleManager.byId("zoom").isEnabled() && ModuleManager.failedModules().contains("Zoom");
				Polychrome.LOGGER.info("[smoketest] module error notice {}: zoom on={}, listed={}", failedOk ? "PASS" : "FAIL",
						ModuleManager.byId("zoom").isEnabled(), ModuleManager.failedModules());
				ModuleManager.byId("zoom").setEnabled(true);
				// M12: a Hypixel-style sidebar on the world's own scoreboard, a server boss bar,
				// and a slayer boss name tag with "Spawned by" under it
				testObjective = fillSidebar(mc.level.getScoreboard());
				String me = mc.player.getName().getString();
				String stand = "{Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,Tags:[\"pcboss\",\"%s\"],CustomName:\"%s\"}";
				mc.player.connection.sendCommand("summon armor_stand ^ ^1.5 ^4 " + String.format(stand, "pcbosstag", "☠ Revenant Horror 2M❤"));
				mc.player.connection.sendCommand("summon armor_stand ^ ^1.2 ^4 " + String.format(stand, "pcowner", "Spawned by: " + me));
				mc.player.connection.sendCommand("bossbar add polychrome:test \"Test Boss\"");
				mc.player.connection.sendCommand("bossbar set polychrome:test players @a");
				mc.player.connection.sendCommand("bossbar set polychrome:test value 40");
				mc.player.connection.sendCommand("bossbar set polychrome:test color purple");
			}
			case 47 -> { } // the context, scoreboard and boss scan read every 10 ticks
			case 48 -> {
				ScoreboardModule board = (ScoreboardModule) ModuleManager.byId("scoreboard");
				List<String> lines = board.plainLines();
				boolean sbOk = board.showing() && lines.contains("Quest") && lines.contains("» Talk to the Banker")
						&& !lines.contains("Objective") && !lines.contains("www.hypixel.net");
				Polychrome.LOGGER.info("[smoketest] scoreboard {}: showing={}, lines={}", sbOk ? "PASS" : "FAIL",
						board.showing(), lines);
				BossBarModule boss = (BossBarModule) ModuleManager.byId("boss_bar");
				Polychrome.LOGGER.info("[smoketest] boss bar {}: {} bars (slayer + server), boss max {}",
						boss.barCount() == 2 && boss.bossMax() == 2_000_000 ? "PASS" : "FAIL", boss.barCount(), boss.bossMax());
				// The boss takes damage: same tag, lower health
				mc.player.connection.sendCommand("data merge entity @e[tag=pcbosstag,limit=1] {CustomName:\"☠ Revenant Horror 1.2M❤\"}");
			}
			case 49 -> {
				BossBarModule boss = (BossBarModule) ModuleManager.byId("boss_bar");
				Polychrome.LOGGER.info("[smoketest] boss bar damage {}: max stays {}, bars {}",
						boss.bossMax() == 2_000_000 && boss.barCount() == 2 ? "PASS" : "FAIL", boss.bossMax(), boss.barCount());
				shoot(mc, "scoreboard-bossbar");
				// Clean up
				Scoreboard sb = mc.level.getScoreboard();
				sb.removeObjective(testObjective);
				for (PlayerTeam t : new ArrayList<>(sb.getPlayerTeams())) {
					if (t.getName().startsWith("line_")) {
						sb.removePlayerTeam(t);
					}
				}
				mc.player.connection.sendCommand("bossbar remove polychrome:test");
				mc.player.connection.sendCommand("kill @e[tag=pcboss]");
			}
			case 50 -> {
				// M13: orders from chat, then the Manage Orders menu replaces them
				BazaarOrdersModule bz = (BazaarOrdersModule) ModuleManager.byId("bazaar_orders");
				bz.clearForTest();
				bz.setSkyblockOnly(false);
				ModuleManager.fireGameMessage(Component.literal("§6[Bazaar] §r§7Buy Order Setup! §r§a64§r§7x §r§fEnchanted Diamond §r§7for §r§683,776 coins§r§7."), false);
				ModuleManager.fireGameMessage(Component.literal("§6[Bazaar] §r§7Buy Order Setup! §r§a10§r§7x §r§fEnchanted Diamond §r§7for §r§610 coins§r§7."), false);
				ModuleManager.fireGameMessage(Component.literal("§6[Bazaar] §r§7Your §r§aBuy Order §r§7for §r§a64§r§7x §r§fEnchanted Diamond §r§7was filled!"), false);
				List<String> lines = bz.windowLinesForTest();
				boolean ok = bz.ordersForTest().size() == 2 && bz.ordersForTest().get(0).isFilled()
						&& lines.stream().anyMatch(l -> l.contains("Filled")) && lines.stream().anyMatch(l -> l.contains("Outbid"))
						&& lines.stream().anyMatch(l -> l.startsWith("To claim: 64 items"));
				Polychrome.LOGGER.info("[smoketest] bazaar orders chat {}: {}", ok ? "PASS" : "FAIL", lines);
				// The Manage Orders menu, as Hypixel would send it
				SimpleContainer box = new SimpleContainer(27);
				box.setItem(10, orderItem(net.minecraft.world.item.Items.DIAMOND, "§a§lBUY §fEnchanted Diamond",
						"§7Order amount: §a64§7x", "§7Filled: §632§7/64 §e50%", "§7Price per unit: §61,309.0 coins"));
				box.setItem(11, orderItem(net.minecraft.world.item.Items.GOLD_INGOT, "§6§lSELL §aEnchanted Gold",
						"§7Offer amount: §a160§7x", "§7Price per unit: §6880.0 coins"));
				box.setItem(22, orderItem(net.minecraft.world.item.Items.ARROW, "§aGo Back", "§7To Bazaar"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(99, mc.player.getInventory(), box),
						mc.player.getInventory(), Component.literal("Your Bazaar Orders")));
			}
			case 51 -> {
				BazaarOrdersModule bz = (BazaarOrdersModule) ModuleManager.byId("bazaar_orders");
				var list = bz.ordersForTest();
				boolean menuOk = list.size() == 2 && list.get(0).filled() == 32 && list.get(1).type().name().equals("SELL");
				boolean button = mc.gui.screen() != null && Screens.getWidgets(mc.gui.screen()).stream()
						.anyMatch(w -> w instanceof Button b && b.getMessage().getString().startsWith("Orders:"));
				Polychrome.LOGGER.info("[smoketest] bazaar orders menu {}: {} orders, button in menu {}, lines {}",
						menuOk && button ? "PASS" : "FAIL", list.size(), button, bz.windowLinesForTest());
				shoot(mc, "bazaar-orders");
			}
			case 52 -> {
				mc.gui.setScreen(null);
				BazaarOrdersModule bz = (BazaarOrdersModule) ModuleManager.byId("bazaar_orders");
				bz.clearForTest();
				bz.setSkyblockOnly(true);
			}
			case 53 -> {
				// M14: a Revenant IV quest for 2 minutes, two kills, drops priced from the real bazaar
				SlayerTrackerModule slayer = (SlayerTrackerModule) ModuleManager.byId("slayer_tracker");
				var t = slayer.trackerForTest();
				t.resetSession();
				long now = System.nanoTime() / 1_000_000;
				for (int i = 0; i < 24; i++) {
					t.tick("Revenant Horror IV", now - 120_000 + i * 5_000L, 5_000);
				}
				slayer.chatForTest("§a§l  SLAYER QUEST COMPLETE!");
				slayer.chatForTest("§9§lRARE DROP! §r§7(§r§9Foul Flesh§r§7) §r§b(+213% ✯ Magic Find)");
				slayer.chatForTest("§a§l  SLAYER QUEST COMPLETE!");
				slayer.chatForTest("RARE DROP! 2x Foul Flesh (+150% ✯ Magic Find)");
				slayer.chatForTest("   §5➜ §cZombie Slayer LVL 6 §5- §7Next LVL in §d50,000 XP§7!");
				var s = t.stats(dev.senlxng.skyblockmod.slayer.SlayerType.ZOMBIE, false);
				List<String> lines = slayer.linesForTest();
				boolean ok = s.kills == 2 && s.xp == 1000 && s.cost == 100_000 && s.dropCount == 3 && s.dropValue > 0
						&& lines.get(0).equals("Slayer · Revenant Horror IV") && lines.get(1).contains("/h")
						&& lines.contains("Level 6 · next in 50,000 XP (~100 bosses)");
				Polychrome.LOGGER.info("[smoketest] slayer tracker {}: {}", ok ? "PASS" : "FAIL", lines);
				slayer.showForTest(true);
			}
			case 54 -> {
				shoot(mc, "slayer");
				SlayerTrackerModule slayer = (SlayerTrackerModule) ModuleManager.byId("slayer_tracker");
				slayer.showForTest(false);
				slayer.resetAll(); // leave no test numbers in the config
			}
			case 55 -> {
				// M15: the sample dungeon map in a real map item in the last hotbar slot
				var data = net.minecraft.world.level.saveddata.maps.MapItemSavedData.createForClient((byte) 0, true, mc.level.dimension());
				byte[] sample = dev.senlxng.skyblockmod.dungeon.DungeonMapSample.build();
				System.arraycopy(sample, 0, data.colors, 0, sample.length);
				var id = new net.minecraft.world.level.saveddata.maps.MapId(31337);
				mc.level.overrideMapData(id, data);
				ItemStack map = new ItemStack(net.minecraft.world.item.Items.FILLED_MAP);
				map.set(net.minecraft.core.component.DataComponents.MAP_ID, id);
				mc.player.getInventory().setItem(8, map);
				((DungeonMapModule) ModuleManager.byId("dungeon_map")).setDungeonOnly(false);
			}
			case 56 -> {
				DungeonMapModule dm = (DungeonMapModule) ModuleManager.byId("dungeon_map");
				var l = dm.layoutForTest();
				List<String> hover = l == null ? List.of() : dm.hoverLines(l, 0, 1);
				boolean ok = l != null && l.groups == 6 && l.clearedRooms() == 2
						&& hover.size() == 3 && hover.get(0).endsWith("Puzzle") && hover.get(2).endsWith("All secrets found");
				Polychrome.LOGGER.info("[smoketest] dungeon map {}: rooms {}, cleared {}, hover on (0,1) {}", ok ? "PASS" : "FAIL",
						l == null ? -1 : l.groups, l == null ? -1 : l.clearedRooms(), hover);
				shoot(mc, "dungeon-map");
				mc.player.getInventory().setItem(8, ItemStack.EMPTY);
				dm.setDungeonOnly(true);
			}
			case 57 -> {
				// M16: a small "room" in the dungeon grid's first cell (middle at -185, -185)
				DungeonState.setTestDungeon(true);
				DungeonSecretsModule sec = (DungeonSecretsModule) ModuleManager.byId("dungeon_secrets");
				sec.setEnabled(true);
				sec.clearForTest();
				backPos = mc.player.position();
				var c = mc.player.connection;
				c.sendCommand("fill -200 64 -200 -170 64 -170 stone");
				c.sendCommand("setblock -185 66 -185 gold_block");
				c.sendCommand("setblock -185 67 -185 diamond_block");
				buildFeatures(mc, 0);
				c.sendCommand("setblock -183 65 -185 chest");
				c.sendCommand("tp @s -185 65 -191 0 20");
			}
			case 58 -> {
				DungeonSecretsModule sec = (DungeonSecretsModule) ModuleManager.byId("dungeon_secrets");
				var cell = sec.cellForTest(0, 0);
				// M19: with Dungeon Secrets off, the map still gets the room's count from the action bar
				sec.setEnabled(false);
				ModuleManager.fireGameMessage(Component.literal("§c1,234/1,234❤     §70§7/§73 Secrets     §b500/500✎ Mana"), true);
				int roomKey = DungeonState.layout() != null ? DungeonRun.roomKey(DungeonState.layout(), 0, 0) : 0;
				boolean countsOk = DungeonRun.CURRENT.found(roomKey) == 0 && DungeonRun.CURRENT.total(roomKey) == 3;
				Polychrome.LOGGER.info("[smoketest] secret counts without Dungeon Secrets {}: room {} = {}/{}",
						countsOk ? "PASS" : "FAIL", roomKey, DungeonRun.CURRENT.found(roomKey), DungeonRun.CURRENT.total(roomKey));
				sec.setEnabled(true);
				// Open the chest, then the room's count goes up
				sec.useBlockForTest(new net.minecraft.core.BlockPos(-183, 65, -185));
				ModuleManager.fireGameMessage(Component.literal("§c1,234/1,234❤     §70§7/§73 Secrets     §b500/500✎ Mana"), true);
				ModuleManager.fireGameMessage(Component.literal("§c1,234/1,234❤     §a1§7/§a3 Secrets     §b500/500✎ Mana"), true);
				boolean ok = cell != null && cell.rotation() == 0 && cell.cell().secrets.size() == 1
						&& cell.cell().secrets.get(0).kind() == dev.senlxng.skyblockmod.dungeon.SecretStore.Kind.CHEST
						&& cell.cell().total == 3 && sec.markerPositionsForTest().isEmpty(); // collected this run
				Polychrome.LOGGER.info("[smoketest] secret learning {}: room recognised {}, secrets {}, total {}", ok ? "PASS" : "FAIL",
						cell != null, cell == null ? 0 : cell.cell().secrets.size(), cell == null ? -1 : cell.cell().total);
				// Next run: the same room turned a quarter turn, chest moved with it (the new run
				// starts next step, once the server has rebuilt it; real rooms don't change mid-run)
				mc.player.connection.sendCommand("setblock -183 65 -185 air");
				buildFeatures(mc, 1);
				mc.player.connection.sendCommand("setblock -185 65 -183 chest");
			}
			case 59 -> ((DungeonSecretsModule) ModuleManager.byId("dungeon_secrets")).newRunForTest(); // recognised again within 10 ticks
			case 60 -> {
				DungeonSecretsModule sec = (DungeonSecretsModule) ModuleManager.byId("dungeon_secrets");
				var cell = sec.cellForTest(0, 0);
				var markers = sec.markerPositionsForTest();
				boolean ok = cell != null && cell.rotation() == 1 && markers.size() == 1
						&& java.util.Arrays.equals(markers.get(0), new int[] {-185, 65, -183});
				ok &= sec.lastDrawn == 1;
				Polychrome.LOGGER.info("[smoketest] secret markers {}: turned {}, markers {}, drawn last frame {}", ok ? "PASS" : "FAIL",
						cell == null ? -1 : cell.rotation(), markers.stream().map(java.util.Arrays::toString).toList(), sec.lastDrawn);
				shoot(mc, "secrets");
				// A reward chest menu, as Hypixel sends it
				SimpleContainer box = new SimpleContainer(27);
				ItemStack recomb = new ItemStack(net.minecraft.world.item.Items.PLAYER_HEAD);
				CompoundTag tag = new CompoundTag();
				tag.putString("id", "RECOMBOBULATOR_3000");
				recomb.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
				recomb.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("§6Recombobulator 3000"));
				box.setItem(11, recomb);
				box.setItem(12, orderItem(net.minecraft.world.item.Items.PAPER, "§dWither Essence §8x20"));
				box.setItem(31 - 9, orderItem(net.minecraft.world.item.Items.CHEST, "§aOpen Reward Chest",
						"§7Cost", "§6100,000 Coins", "", "§eClick to open!"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(98, mc.player.getInventory(), box),
						mc.player.getInventory(), Component.literal("Gold Chest")));
			}
			case 61 -> {
				DungeonProfitModule profit = (DungeonProfitModule) ModuleManager.byId("run_profit");
				var best = DungeonRun.CURRENT.bestChest();
				boolean ok = best != null && best.name().equals("Gold Chest") && best.cost() == 100_000 && best.value() > 0
						&& best.items() == 2;
				Polychrome.LOGGER.info("[smoketest] run profit {}: {} -> {}", ok ? "PASS" : "FAIL", best, profit.linesForTest());
				// M18: a capture with this menu open has its title, items and custom data
				String cap = dev.senlxng.skyblockmod.debug.Capture.build(mc);
				boolean capOk = cap.contains("title: ") && cap.contains("Gold Chest") && cap.contains("RECOMBOBULATOR_3000")
						&& cap.contains("Wither Essence") && cap.contains("100,000 Coins") && cap.contains("=== Sidebar ===");
				capturePath = dev.senlxng.skyblockmod.debug.Capture.capture(mc);
				Polychrome.LOGGER.info("[smoketest] capture {}: {} characters, menu included {}", capOk ? "PASS" : "FAIL",
						cap.length(), cap.contains("Gold Chest"));
				mc.gui.setScreen(null);
			}
			case 62 -> {
				shoot(mc, "run-profit");
				boolean written = capturePath != null && java.nio.file.Files.exists(capturePath);
				Polychrome.LOGGER.info("[smoketest] capture file {}: {}", written ? "PASS" : "FAIL", capturePath);
				try {
					if (written) {
						java.nio.file.Files.delete(capturePath); // keep the dev folder clean
					}
				} catch (java.io.IOException ignored) {
					// not important
				}
				DungeonState.setTestDungeon(false); // leaving the dungeon ends the run
			}
			case 63 -> {
				DungeonProfitModule profit = (DungeonProfitModule) ModuleManager.byId("run_profit");
				Polychrome.LOGGER.info("[smoketest] run history {}: {} run(s)", profit.historySizeForTest() == 1 ? "PASS" : "FAIL",
						profit.historySizeForTest());
				// Clean up: no test data left in the config
				profit.clearHistoryForTest();
				DungeonSecretsModule sec = (DungeonSecretsModule) ModuleManager.byId("dungeon_secrets");
				sec.clearForTest();
				sec.setEnabled(false);
				DungeonRun.CURRENT.reset();
				mc.player.connection.sendCommand(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", backPos.x, backPos.y, backPos.z));
			}
			case 64 -> {
				mc.gui.setScreen(null);
				NpcHighlightModule npc = (NpcHighlightModule) ModuleManager.byId("npc_highlight");
				npc.setEnabled(true);
				npc.setSkyblockOnly(false); // the test world isn't SkyBlock
				npc.setLabels(true);
				// Look straight ahead, then place things relative to where we look (^ coordinates)
				// Face exactly south, so the ^-relative wall below is a straight box between us and Hidden Guy
				mc.player.connection.sendCommand("tp @s ~ ~ ~ 0 0");
			}
			case 65 -> {
				String npcTags = "{NoAI:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b}";
				String stand = "{CustomNameVisible:1b,Invisible:1b,Marker:1b,NoGravity:1b,CustomName:\"%s\"}";
				mc.player.connection.sendCommand("summon villager ^ ^ ^5 " + npcTags);
				mc.player.connection.sendCommand("summon armor_stand ^ ^2.3 ^5 " + String.format(stand, "Banker"));
				mc.player.connection.sendCommand("fill ^1 ^-1 ^5 ^6 ^4 ^6 stone");
				mc.player.connection.sendCommand("summon villager ^3 ^ ^9 " + npcTags);
				mc.player.connection.sendCommand("summon armor_stand ^3 ^2.3 ^9 " + String.format(stand, "Hidden Guy"));
				mc.player.connection.sendCommand("po waypoint add Test Spot"); // the short alias (0.1.1)
			}
			case 66 -> { } // wait for a scan and a line-of-sight check
			case 67 -> {
				checkNpcs();
				shoot(mc, "npc");
			}
			case 68 -> {
				// End Visuals: go to the End (creative so the fall doesn't matter)
				((EndVisualsModule) ModuleManager.byId("end_visuals")).setAnyEnd(true);
				ModuleManager.byId("npc_highlight").setEnabled(false);
				mc.player.connection.sendCommand("gamemode creative");
				mc.player.connection.sendCommand("execute in minecraft:the_end run tp @s 100 80 0 90 10");
			}
			case 69 -> { } // fall onto the island (creative: no damage)
			case 70 -> { } // let the End chunks load
			case 71 -> {
				// Relative to where the player stands and looks, so they're on the ground in view
				mc.player.connection.sendCommand("execute at @s run summon enderman ^-1 ^ ^4 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
				mc.player.connection.sendCommand("execute at @s run summon enderman ^1.5 ^ ^5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
				ModuleManager.byId("end_visuals").setEnabled(false);
			}
			case 72 -> shoot(mc, "end-off");
			case 73 -> ModuleManager.byId("end_visuals").setEnabled(true);
			case 74 -> { } // let the darkness ease in
			case 75 -> {
				EndVisualsModule end = (EndVisualsModule) ModuleManager.byId("end_visuals");
				boolean shaders = EndVisuals.shadersOn();
				// With a shader pack on: pink mobs stay, darkening is skipped, one notice
				boolean ok = shaders
						? EndVisuals.active && EndVisuals.worldFactor > 0.99f && end.noticeShown() && end.lastTinted() > 0
						: EndVisuals.active && EndVisuals.worldFactor < 0.6f && end.lastTinted() > 0;
				Polychrome.LOGGER.info("[smoketest] end visuals {}: shaders={}, in End={}, world light={}%, mobs tinted last tick={}, notice={}",
						ok ? "PASS" : "FAIL", shaders, mc.level.dimension() == net.minecraft.world.level.Level.END,
						Math.round(EndVisuals.worldFactor * 100), end.lastTinted(), end.noticeShown());
				shoot(mc, "end-on");
				logCosts(mc, "in the End, everything on");
			}
			case 76 -> {
				// With shaders on: also see what "Try anyway" looks like
				if (EndVisuals.shadersOn()) {
					((EndVisualsModule) ModuleManager.byId("end_visuals")).setShaderMode(1);
				}
			}
			case 77 -> { } // let it ease in
			case 78 -> {
				if (EndVisuals.shadersOn()) {
					EndVisualsModule end = (EndVisualsModule) ModuleManager.byId("end_visuals");
					Polychrome.LOGGER.info("[smoketest] end visuals with shaders (darken anyway): active={}, world light={}%, mobs tinted={}",
							EndVisuals.active, Math.round(EndVisuals.worldFactor * 100), end.lastTinted());
					shoot(mc, "end-shaders-try");
					end.setShaderMode(0);
				}
			}
			case 79 -> {
				// Mob Highlights: an Ice Walker and a Golden Goblin (name stands over plain zombies)
				mc.gui.setScreen(null);
				((MobHighlightModule) ModuleManager.byId("mob_highlight")).setAnyIslandForTest(true);
				String mob = "{NoAI:1b,Silent:1b,PersistenceRequired:1b}";
				String stand = "{CustomNameVisible:1b,Invisible:1b,Marker:1b,NoGravity:1b,CustomName:\"%s\"}";
				mc.player.connection.sendCommand("execute at @s run summon zombie ^-1.5 ^ ^4 " + mob);
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^-1.5 ^2.1 ^4 "
						+ String.format(stand, "[Lv45] Ice Walker 600/600❤"));
				mc.player.connection.sendCommand("execute at @s run summon zombie ^1.5 ^ ^4.5 " + mob);
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^1.5 ^2.1 ^4.5 "
						+ String.format(stand, "[Lv100] Golden Goblin 1.2k❤"));
				dev.senlxng.skyblockmod.highlight.MobGlow.drawnCount = 0;
			}
			case 80 -> dev.senlxng.skyblockmod.highlight.MobGlow.drawnCount = 0; // wait for a scan
			case 81 -> {
				MobHighlightModule mh = (MobHighlightModule) ModuleManager.byId("mob_highlight");
				int drawn = dev.senlxng.skyblockmod.highlight.MobGlow.drawnCount;
				boolean ok = mh.count(MobHighlightModule.ICE_WALKER) == 1 && mh.count(MobHighlightModule.RARE) == 1 && drawn > 0;
				Polychrome.LOGGER.info("[smoketest] mob highlight {}: ice walkers={}, rare={}, glow layers drawn={}",
						ok ? "PASS" : "FAIL", mh.count(MobHighlightModule.ICE_WALKER), mh.count(MobHighlightModule.RARE), drawn);
				shoot(mc, "mob-highlight");
				logCosts(mc, "mob highlights");
				// Chat filters: readers see every line, filters hide some
				boolean hidZero = !ModuleManager.allowGameMessage(Component.literal(
						"§aSince you've been away you earned §60 coins §aas interest in your personal bank account!"), false);
				boolean keptTen = ModuleManager.allowGameMessage(Component.literal(
						"Since you've been away you earned 10 coins as interest in your personal bank account!"), false);
				ChatModule chat = (ChatModule) ModuleManager.byId("chat");
				chat.rules().add("polychrome test line");
				boolean hidCustom = !ModuleManager.allowGameMessage(Component.literal("This is a Polychrome TEST line"), false);
				chat.rules().remove("polychrome test line");
				boolean keptAfter = ModuleManager.allowGameMessage(Component.literal("This is a Polychrome TEST line"), false);
				chat.setTimestampsForTest(1);
				String stamped = ModuleManager.formatGameMessage(Component.literal("hello"), false).getString();
				chat.setTimestampsForTest(0);
				boolean okChat = hidZero && keptTen && hidCustom && keptAfter && stamped.matches("\\[\\d\\d:\\d\\d\\] hello( ⧉ ✖)?");
				Polychrome.LOGGER.info("[smoketest] chat filters {}: 0-interest hidden={}, 10 kept={}, own rule hid={}, removed={}, timestamp='{}'",
						okChat ? "PASS" : "FAIL", hidZero, keptTen, hidCustom, keptAfter, stamped);
			}
			case 82 -> {
				// Waypoints: a party member shares an Inquisitor 16 blocks ahead, behind a stone wall
				ModuleManager.byId("mob_highlight").setEnabled(false);
				var look = mc.player.getLookAngle();
				var p = mc.player.blockPosition();
				int tx = p.getX() + (int) Math.round(look.x * 16);
				int tz = p.getZ() + (int) Math.round(look.z * 16);
				mc.player.connection.sendCommand("execute at @s run fill ^-4 ^-1 ^7 ^4 ^6 ^7 stone");
				ModuleManager.allowGameMessage(Component.literal("§9Party §8> §b[MVP§c+§b] Tester§f: x: " + tx + ", y: "
						+ p.getY() + ", z: " + tz + " Inquisitor"), false);
				((WaypointsModule) ModuleManager.byId("waypoints")).refreshNowForTest();
			}
			case 83 -> { } // let it show
			case 84 -> {
				WaypointsModule wp = (WaypointsModule) ModuleManager.byId("waypoints");
				boolean inq = dev.senlxng.skyblockmod.waypoint.WaypointService.all().stream()
						.anyMatch(w -> w.source.equals("inquisitor") && w.name.equals("Tester: Inquisitor")
								// since 0.5.1 Party Alerts (on by default) turns Diana mob shares into its own gold beacon
								|| w.source.equals(dev.senlxng.skyblockmod.module.impl.PartyAlertsModule.SOURCE)
								&& w.name.equals("Tester's Minos Inquisitor"));
				boolean ok = wp.isEnabled() && wp.shownCount() >= 1 && inq;
				Polychrome.LOGGER.info("[smoketest] waypoints {}: shown={}, inquisitor waypoint={}, still on={}",
						ok ? "PASS" : "FAIL", wp.shownCount(), inq, wp.isEnabled());
				shoot(mc, "waypoint-through-wall");
				logCosts(mc, "waypoints");
				// Safeguards: a minion menu with Inferno Minion Fuel in it
				SimpleContainer box = new SimpleContainer(54);
				box.setItem(19, orderItem(net.minecraft.world.item.Items.BLAZE_POWDER, "§5Inferno Minion Fuel", "§7Fuel"));
				box.setItem(21, orderItem(net.minecraft.world.item.Items.COBBLESTONE, "§fCobblestone §8x64"));
				box.setItem(53, orderItem(net.minecraft.world.item.Items.BEDROCK, "§aPickup Minion"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(97, mc.player.getInventory(), box),
						mc.player.getInventory(), Component.literal("Cobblestone Minion IX")));
				((ItemFinderModule) ModuleManager.byId("item_finder")).setQuery("inferno");
			}
			case 85 -> {
				SafeguardsModule sg = (SafeguardsModule) ModuleManager.byId("safeguards");
				if (mc.gui.screen() instanceof ContainerScreen cs) {
					var slots = cs.getMenu().slots;
					boolean fuel = sg.blocks(cs, slots.get(19), false);
					boolean pickup = sg.blocks(cs, slots.get(53), false);
					boolean other = sg.blocks(cs, slots.get(21), false);
					// The real path: Fabric's click event with the mouse over the fuel
					dev.senlxng.skyblockmod.ui.ContainerAccess.setHoveredSlotForTest(cs, slots.get(19));
					boolean allowed = net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(cs).invoker()
							.allowMouseClick(cs, new MouseButtonEvent(0, 0, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)));
					dev.senlxng.skyblockmod.ui.ContainerAccess.setHoveredSlotForTest(cs, null);
					boolean ok = fuel && pickup && !other && !allowed;
					Polychrome.LOGGER.info("[smoketest] safeguards {}: fuel blocked={}, pickup blocked={}, cobblestone blocked={}, click allowed={}",
							ok ? "PASS" : "FAIL", fuel, pickup, other, allowed);
				} else {
					Polychrome.LOGGER.info("[smoketest] safeguards FAIL: minion menu not open");
				}
				ItemFinderModule finder = (ItemFinderModule) ModuleManager.byId("item_finder");
				Polychrome.LOGGER.info("[smoketest] item finder {}: {} slot(s) highlighted for 'inferno'",
						finder.lastMatches() == 1 ? "PASS" : "FAIL", finder.lastMatches());
				shoot(mc, "minion-safeguard");
				finder.setQuery("");
				// Party Finder: a listed party with a Mage and an Archer
				SimpleContainer pf = new SimpleContainer(27);
				pf.setItem(10, orderItem(net.minecraft.world.item.Items.PLAYER_HEAD, "§aSteve's Party", "§7Dungeon: §bThe Catacombs",
						"§7Floor: §bFloor VII", "", "§f§7Members:", " §bSteve§f: §eMage§b (§e42§b)", " §balex_99§f: §eArcher§b (§e38§b)",
						" §7Empty", " §7Empty", " §7Empty", "", "§eClick to join!"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(96, mc.player.getInventory(), pf),
						mc.player.getInventory(), Component.literal("Party Finder")));
			}
			case 86 -> {
				List<Component> lines = new ArrayList<>();
				if (mc.gui.screen() instanceof ContainerScreen cs) {
					ModuleManager.fireTooltip(cs.getMenu().slots.get(10).getItem(), lines);
				}
				boolean ok = lines.stream().anyMatch(l -> l.getString().equals("Missing: Berserk, Healer, Tank"));
				Polychrome.LOGGER.info("[smoketest] party finder {}: {}", ok ? "PASS" : "FAIL",
						lines.stream().map(Component::getString).toList());
				mc.gui.setScreen(null);
				((MobHighlightModule) ModuleManager.byId("mob_highlight")).setAnyIslandForTest(false);
				ModuleManager.byId("mob_highlight").setEnabled(true);
				dev.senlxng.skyblockmod.waypoint.WaypointService.clear();
			}
			case 87 -> {
				// Garden (Phase 2): a Garden scoreboard + tab list, a hoe with a crop counter in hand
				testObjective = gardenSidebar(mc.level.getScoreboard());
				SkyblockContext.setTabForTest("§b§lArea: §7Garden", " Server: §8mini45CD", " Profile: §aApple",
						"§e§lPests:", " Alive: §c5", " Infested Plots: §b3§f, §b4§f, §b5§f, §b12",
						"§a§lComposter:", " Organic Matter: §e0", " Fuel: §220k", " Time Left: §cINACTIVE", " Stored Compost: §a4",
						"§b§lVisitors: §f(3)", " §fLiam", " §aJacob", " §9Duke",
						"§e§lJacob's Contest:", " §e○ §fWheat", " §e○ §fCarrot", " §e○ §fCactus",
						"§6§lStats:", " Farming Fortune: §6☘1,234");
				FarmingTrackerModule farm = (FarmingTrackerModule) ModuleManager.byId("farming_tracker");
				farm.setMilestoneForTest(dev.senlxng.skyblockmod.garden.Crop.WHEAT, 15, 40_000, 50_000);
				gardenCounter = 1000;
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), testHoe(gardenCounter));
			}
			case 88, 89, 90, 91 -> {
				gardenCounter += 400; // farming: the tool's counter goes up
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), testHoe(gardenCounter));
				if (step == 89) { // step was already advanced: this is case 88, now on SkyBlock in the Garden
					ModuleManager.allowGameMessage(Component.literal("§6§lYUCK! §6ൠ Pest §7has appeared in §aPlot §7- §b4§7!"), false);
					ModuleManager.allowGameMessage(Component.literal("§8+§23 Garden Experience"), false);
				}
			}
			case 92 -> {
				boolean inGarden = dev.senlxng.skyblockmod.garden.GardenState.inGarden();
				var gs = new int[] {dev.senlxng.skyblockmod.garden.GardenState.pests(3), dev.senlxng.skyblockmod.garden.GardenState.pests(4),
						dev.senlxng.skyblockmod.garden.GardenState.pests(5), dev.senlxng.skyblockmod.garden.GardenState.pests(12)};
				long pestBeams = dev.senlxng.skyblockmod.waypoint.WaypointService.all().stream().filter(w -> w.source.equals("pest")).count();
				PestsModule pests = (PestsModule) ModuleManager.byId("pests");
				boolean pestsOk = inGarden && gs[0] == 1 && gs[1] == 2 && gs[2] == 2 && gs[3] == 1 && pestBeams == 4
						&& pests.hudForTest().hasContent();
				Polychrome.LOGGER.info("[smoketest] garden pests {}: in garden={}, plots 3/4/5/12 = {}, beams={}, total={}",
						pestsOk ? "PASS" : "FAIL", inGarden, java.util.Arrays.toString(gs), pestBeams,
						dev.senlxng.skyblockmod.garden.GardenState.pestsTotal());
				FarmingTrackerModule farm = (FarmingTrackerModule) ModuleManager.byId("farming_tracker");
				var box = farm.boxForTest();
				StringBuilder farmText = new StringBuilder();
				for (int i = 0; i < box.lineCount(); i++) {
					farmText.append(box.lineText(i)).append(" / ");
				}
				String ft = farmText.toString();
				boolean farmOk = ft.contains("Farming · Wheat") && ft.contains("+1,600") && ft.contains("Milestone 15")
						&& ft.contains("/h") && farm.anglesForTest().hasContent();
				Polychrome.LOGGER.info("[smoketest] farming tracker {}: {}", farmOk ? "PASS" : "FAIL", ft);
				ComposterModule comp = (ComposterModule) ModuleManager.byId("composter");
				var alerts = dev.senlxng.skyblockmod.ui.Alerts.recent();
				boolean compOk = comp.hudForTest().hasContent() && alerts.stream().anyMatch(a -> a.startsWith("Composter is empty"));
				boolean pestAlert = alerts.stream().anyMatch(a -> a.contains("Pest in Plot 4"));
				Polychrome.LOGGER.info("[smoketest] composter {}: box={}, alerts={}", compOk ? "PASS" : "FAIL",
						comp.hudForTest().hasContent(), alerts);
				Polychrome.LOGGER.info("[smoketest] pest alert {}", pestAlert ? "PASS" : "FAIL");
				JacobModule jacob = (JacobModule) ModuleManager.byId("jacob");
				boolean jacobOk = jacob.hudForTest().hasContent()
						&& jacob.records().best(dev.senlxng.skyblockmod.garden.Crop.WHEAT) == 123_456;
				Polychrome.LOGGER.info("[smoketest] jacob {}: best wheat={}", jacobOk ? "PASS" : "FAIL",
						jacob.records().best(dev.senlxng.skyblockmod.garden.Crop.WHEAT));
				var offer = dev.senlxng.skyblockmod.garden.VisitorOffer.parse(List.of("Items Required:", " Enchanted Hay Bale x2",
						"", "Rewards:", " +12 Copper", " +3 Garden Experience"));
				List<String> visit = VisitorsModule.describe(offer).stream().map(Component::getString).toList();
				boolean visitOk = visit.stream().anyMatch(l -> l.startsWith("Cost: ")) && visit.stream().anyMatch(l -> l.startsWith("Copper: 12"));
				Polychrome.LOGGER.info("[smoketest] visitor offer {}: {}", visitOk ? "PASS" : "FAIL", visit);
				logCosts(mc, "garden");
			}
			case 93 -> {
				FarmingFortuneModule ff = (FarmingFortuneModule) ModuleManager.byId("farming_fortune");
				var h = ff.hudForTest();
				boolean ffOk = h.hasContent();
				Polychrome.LOGGER.info("[smoketest] farming fortune {}", ffOk ? "PASS" : "FAIL");
				shoot(mc, "garden");
				// Clean up: real tab list again, no test records left in the config
				Scoreboard sb = mc.level.getScoreboard();
				sb.removeObjective(testObjective);
				for (PlayerTeam t : new ArrayList<>(sb.getPlayerTeams())) {
					if (t.getName().startsWith("garden_")) {
						sb.removePlayerTeam(t);
					}
				}
				SkyblockContext.setTabForTest();
				((JacobModule) ModuleManager.byId("jacob")).records().clear();
				FarmingTrackerModule farm = (FarmingTrackerModule) ModuleManager.byId("farming_tracker");
				farm.setMilestoneForTest(dev.senlxng.skyblockmod.garden.Crop.WHEAT, -1, Double.NaN, Double.NaN);
				farm.resetSession();
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), ItemStack.EMPTY);
				dev.senlxng.skyblockmod.garden.GardenState.clearPests();
				dev.senlxng.skyblockmod.waypoint.WaypointService.clear();
			}
			case 94 -> {
				// Mining (Phase 3): Crystal Hollows sidebar + tab, red gemstone glass, a drill, a pickaxe ability
				testObjective = testSidebar(mc.level.getScoreboard(), "mining", new String[] {"§707/31/26 §8m45CD", " ",
						" §7⏣ §6Mines of Divan", "  ", "Purse: §61,234,567", "   ", "§bEvent: §l2X POWDER", "Remaining: §a12m 3s",
						"    ", "§ewww.hypixel.net"});
				miningPowder = 100_000;
				setMiningTab();
				((GemstoneModule) ModuleManager.byId("gemstones")).setTestMode(true);
				((PickaxeModule) ModuleManager.byId("pickaxe")).setTestMode(true);
				mc.player.connection.sendCommand("execute at @s run fill ^-1 ^ ^3 ^1 ^1 ^3 red_stained_glass");
				ItemStack drill = orderItem(net.minecraft.world.item.Items.PRISMARINE_SHARD, "§5Titanium Drill DR-X555",
						"§7Breaking Power 9", "§7Fuel: §2200§8/3k", "§7Fuel Tank: §aTitanium-Infused Fuel Tank",
						"§7Drill Engine: §cNot Installed", "§7Upgrade Module: §aGoblin Omelette");
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), drill);
			}
			case 95, 96, 97, 98 -> {
				miningPowder += 1500; // mining: the Powders widget goes up
				if (step == 98) {
					miningGoblinDone = true; // 0.5.2: a commission finishes -> the done counter goes up
				}
				setMiningTab();
				if (step == 96) { // this is case 95: SkyBlock is detected by now
					ModuleManager.allowGameMessage(Component.literal("§aYou used your §6Mining Speed Boost §aPickaxe Ability!"), false);
					// 0.5.2: clicking too early: Hypixel's "on cooldown" line is hidden
					cooldownHidden = !ModuleManager.allowGameMessage(Component.literal("§cThis ability is on cooldown for 12s."), false);
				}
			}
			case 99 -> {
				CommissionsModule com = (CommissionsModule) ModuleManager.byId("commissions");
				boolean zone = com.zones().find("Crystal Hollows", "Mines of Divan") != null;
				boolean chWp = dev.senlxng.skyblockmod.waypoint.WaypointService.all().stream()
						.anyMatch(w -> w.source.equals("ch") && w.name.equals("Mines of Divan"));
				String ev = ((MiningEventsModule) ModuleManager.byId("mining_events")).eventForTest();
				int gems = ((GemstoneModule) ModuleManager.byId("gemstones")).shownCount();
				var alerts = dev.senlxng.skyblockmod.ui.Alerts.recent();
				boolean ok = com.hudForTest().hasContent() && zone && chWp && "2x Powder".equals(ev) && gems >= 3
						&& ((PowderModule) ModuleManager.byId("powder")).hudForTest().hasContent()
						&& ((PickaxeModule) ModuleManager.byId("pickaxe")).hudForTest().hasContent()
						&& alerts.stream().anyMatch(a -> a.startsWith("Drill fuel low"))
						&& alerts.stream().anyMatch(a -> a.startsWith("2x Powder started"));
				Polychrome.LOGGER.info("[smoketest] mining {}: commissions box={}, zone learned={}, CH waypoint={}, event={}, gem blocks={}, alerts={}",
						ok ? "PASS" : "FAIL", com.hudForTest().hasContent(), zone, chWp, ev, gems, alerts);
				int comDone = com.counter().done();
				String comTitle = com.hudForTest().lineForTest(0);
				Polychrome.LOGGER.info("[smoketest] commissions 0.5.2 {}: done counter {} ('{}'), cooldown line hidden {}",
						comDone == 1 && comTitle.startsWith("Commissions · 1 done") && cooldownHidden ? "PASS" : "FAIL",
						comDone, comTitle.split("\n")[0], cooldownHidden);
				com.counter().reset();
				miningGoblinDone = false;
				// 0.5.3: "Count" works without opening the menu (wiki numbers); in the Hollows Goblin Slayer is 13
				String countLine = com.goals().progress("Goblin Slayer", 45, true, true);
				Polychrome.LOGGER.info("[smoketest] commissions count {}: Goblin Slayer 45% -> '{}', Mithril Miner 50% -> '{}'",
						"5/13".equals(countLine) && "175/350".equals(com.goals().progress("Mithril Miner", 50, true)) ? "PASS" : "FAIL",
						countLine, com.goals().progress("Mithril Miner", 50, true));
				shoot(mc, "mining");
				logCosts(mc, "mining");
				// The Fossil Excavator: all dirt, one fossil piece found, the cell right of it dug empty
				SimpleContainer box = new SimpleContainer(54);
				for (int i = 0; i < 54; i++) {
					box.setItem(i, orderItem(net.minecraft.world.item.Items.DIRT, "§6Dirt"));
				}
				box.setItem(22, orderItem(net.minecraft.world.item.Items.BONE, "§fFossil"));
				box.setItem(23, orderItem(net.minecraft.world.item.Items.GLASS_PANE, "§7Excavated"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(95, mc.player.getInventory(), box),
						mc.player.getInventory(), Component.literal("Fossil Excavator")));
			}
			case 100 -> {
				int best = -1;
				if (mc.gui.screen() instanceof ContainerScreen cs) {
					best = ((FossilModule) ModuleManager.byId("fossil")).solve(cs);
				}
				int r = best / 9;
				int c = best % 9;
				boolean ok = best >= 0 && Math.abs(r - 2) + Math.abs(c - 4) == 1 && best != 23;
				Polychrome.LOGGER.info("[smoketest] fossil helper {}: suggests cell {} (piece at 22)", ok ? "PASS" : "FAIL", best);
				shoot(mc, "fossil");
				mc.gui.setScreen(null);
				// Clean up
				Scoreboard sb = mc.level.getScoreboard();
				sb.removeObjective(testObjective);
				for (PlayerTeam t : new ArrayList<>(sb.getPlayerTeams())) {
					if (t.getName().startsWith("mining_")) {
						sb.removePlayerTeam(t);
					}
				}
				SkyblockContext.setTabForTest();
				((GemstoneModule) ModuleManager.byId("gemstones")).setTestMode(false);
				((PickaxeModule) ModuleManager.byId("pickaxe")).setTestMode(false);
				((PowderModule) ModuleManager.byId("powder")).reset();
				((CommissionsModule) ModuleManager.byId("commissions")).zones().fromJson(null);
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), ItemStack.EMPTY);
				dev.senlxng.skyblockmod.waypoint.WaypointService.clear();
			}
			case 101 -> {
				// Combat (Phase 4): my slayer boss with a shield tag, damage numbers, a rare drop, a bestiary mob
				String me = mc.player.getName().getString();
				String stand = "{Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,Tags:[\"pccombat\",\"%s\"],CustomName:\"%s\"}";
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^ ^1.5 ^4 " + String.format(stand, "pcboss2", "☠ Revenant Horror 2M❤"));
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^ ^1.2 ^4 " + String.format(stand, "pcowner2", "Spawned by: " + me));
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^ ^1.8 ^4 " + String.format(stand, "pcshield", "15 Hits"));
				// "I hit" a mob where I stand (through the real Fabric attack event DPS listens to), then
				// three of my numbers 3 blocks ahead and one other player's number 9 blocks ahead
				net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.invoker().interact(
						mc.player, mc.level, net.minecraft.world.InteractionHand.MAIN_HAND, mc.player, null);
				for (int i = 0; i < 3; i++) {
					mc.player.connection.sendCommand("execute at @s run summon armor_stand ^" + (i - 1) + " ^1 ^3 "
							+ String.format(stand, "pcdmg", "✧12,345✧"));
				}
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^ ^1 ^9 "
						+ String.format(stand, "pcdmg", "✧99,999✧"));
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^2 ^0.5 ^2 " + String.format(stand, "pcbest", "[Lv1] Zombie 100❤"));
				((BossFightModule) ModuleManager.byId("boss_fight")).setTestMode(true);
				((DpsModule) ModuleManager.byId("dps")).setTestMode(true);
				((DropLogModule) ModuleManager.byId("drop_log")).setTestMode(true);
				BestiaryModule best = (BestiaryModule) ModuleManager.byId("bestiary");
				best.setTestMode(true);
				best.bestiary().set("Zombie", 5, 3);
				((SlayerTrackerModule) ModuleManager.byId("slayer_tracker")).setRng(dev.senlxng.skyblockmod.slayer.SlayerType.ZOMBIE, 12_345, 50_000);
				ModuleManager.allowGameMessage(Component.literal("§d§lCRAZY RARE DROP! §7(§fScythe Blade§7) §b(+120 ✯ Magic Find)"), false);
			}
			case 102 -> {
				mc.player.connection.sendCommand("data merge entity @e[tag=pcboss2,limit=1] {CustomName:\"☠ Revenant Horror 1.2M❤\"}");
				mc.player.connection.sendCommand("kill @e[tag=pcbest]"); // the zombie dies next to us
			}
			case 103 -> mc.player.connection.sendCommand("data merge entity @e[tag=pcboss2,limit=1] {CustomName:\"☠ Revenant Horror 100k❤\"}");
			case 104 -> {
				BossFightModule fight = (BossFightModule) ModuleManager.byId("boss_fight");
				DpsModule dps = (DpsModule) ModuleManager.byId("dps");
				DropLogModule drops = (DropLogModule) ModuleManager.byId("drop_log");
				var bp = ((BestiaryModule) ModuleManager.byId("bestiary")).bestiary().get("Zombie");
				boolean dropOk = !drops.log().isEmpty() && drops.log().get(drops.log().size() - 1).item().equals("Scythe Blade");
				boolean ok = fight.hudForTest().hasContent() && dps.fightTotal() >= 37_035 && dps.fightTotal() < 99_999 && dps.hudForTest().hasContent()
						&& dropOk && drops.hudForTest().hasContent() && bp.left == 2;
				Polychrome.LOGGER.info("[smoketest] combat {}: boss box={}, dps total={} (mine only, other player's 99,999 skipped), drop logged={}, bestiary left={}",
						ok ? "PASS" : "FAIL", fight.hudForTest().hasContent(), dps.fightTotal(), dropOk, bp.left);
				shoot(mc, "combat");
				logCosts(mc, "combat");
				mc.player.connection.sendCommand("kill @e[tag=pccombat]"); // the boss dies at 5% health
			}
			case 105 -> {
				BossFightModule fight = (BossFightModule) ModuleManager.byId("boss_fight");
				long t = fight.bestTimes().best("Boss");
				Polychrome.LOGGER.info("[smoketest] boss kill time {}: {} ms", t > 0 ? "PASS" : "FAIL", t);
				// Clean up test data
				fight.bestTimes().fromJson(null);
				fight.setTestMode(false);
				((DpsModule) ModuleManager.byId("dps")).setTestMode(false);
				DropLogModule drops = (DropLogModule) ModuleManager.byId("drop_log");
				drops.clear();
				drops.setTestMode(false);
				BestiaryModule best = (BestiaryModule) ModuleManager.byId("bestiary");
				best.bestiary().fromJson(null);
				best.setTestMode(false);
				((SlayerTrackerModule) ModuleManager.byId("slayer_tracker")).setRng(dev.senlxng.skyblockmod.slayer.SlayerType.ZOMBIE,
						Double.NaN, Double.NaN);
			}
			case 106 -> {
				// Dungeons (Phase 5): a run's chat, a teammate on the scoreboard, Three Weirdos, the blaze puzzle
				((DungeonSplitsModule) ModuleManager.byId("dungeon_splits")).setTestMode(true, "F7");
				((TeammatesModule) ModuleManager.byId("teammates")).setTestMode(true);
				((PuzzlesModule) ModuleManager.byId("puzzles")).setTestMode(true);
				testObjective = testSidebar(mc.level.getScoreboard(), "dungeon", new String[] {"§707/31/26 §8m45CD", " ",
						"§e[M] §aSteve §a10,000§c❤", "§e[H] §aAlex §a8,000§c❤", "  ", "§ewww.hypixel.net"});
				ModuleManager.allowGameMessage(Component.literal("§aStarting in 1 second."), false);
				String stand = "{Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,Tags:[\"pcdungeon\"],CustomName:\"%s\"}";
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^-3 ^2 ^5 " + String.format(stand, "Rosetta"));
				String blaze = "{NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"pcdungeon\"]}";
				String[] hp = {"300/2,000", "1,000/2,000", "2,000/2,000"};
				for (int i = 0; i < 3; i++) {
					mc.player.connection.sendCommand("execute at @s run summon blaze ^" + (i - 1) * 2 + " ^ ^6 " + blaze);
					mc.player.connection.sendCommand("execute at @s run summon armor_stand ^" + (i - 1) * 2 + " ^2 ^6 "
							+ String.format(stand, "[Lv15] Blaze " + hp[i] + "❤"));
				}
				dev.senlxng.skyblockmod.highlight.MobGlow.drawnCount = 0;
			}
			case 107 -> {
				ModuleManager.allowGameMessage(Component.literal("§cThe §c§lBLOOD DOOR§c has been opened!"), false);
				mc.level.getScoreboard().getPlayerTeam("dungeon_2").setPlayerPrefix(Component.literal("§e[M] §aSteve §c1,000§c❤"));
				ModuleManager.allowGameMessage(Component.literal("§e[NPC] §cRosetta§f: My chest has the reward and I'm telling the truth!"), false);
			}
			case 108 -> {
				ModuleManager.allowGameMessage(Component.literal("§c[BOSS] The Watcher§r§f: You have proven yourself. You may pass."), false);
				ModuleManager.allowGameMessage(Component.literal("§4[BOSS] Maxor§r§c: WELL WELL WELL LOOK WHO'S HERE!"), false);
				ModuleManager.allowGameMessage(Component.literal(" §c☠ §7Alex was killed by Lost Adventurer and became a ghost§7."), false);
			}
			case 109 -> {
				ModuleManager.allowGameMessage(Component.literal("§8                    > §e§lEXTRA STATS §8<"), false);
				DungeonSplitsModule sp = (DungeonSplitsModule) ModuleManager.byId("dungeon_splits");
				PuzzlesModule pz = (PuzzlesModule) ModuleManager.byId("puzzles");
				var alerts = dev.senlxng.skyblockmod.ui.Alerts.recent();
				boolean splitsOk = sp.splits().ended() && sp.splits().best("F7", 4) > 0;
				boolean mates = alerts.stream().anyMatch(a -> a.startsWith("Steve is low"))
						&& alerts.stream().anyMatch(a -> a.equals("Alex died!"));
				boolean summary = alerts.stream().anyMatch(a -> a.startsWith("Run F7"));
				boolean weirdo = "Rosetta".equals(pz.weirdoForTest()) && dev.senlxng.skyblockmod.waypoint.WaypointService.all()
						.stream().anyMatch(w -> w.source.equals("puzzle"));
				int glow = dev.senlxng.skyblockmod.highlight.MobGlow.drawnCount;
				boolean blazeOk = pz.blazesForTest() == 3 && glow > 0;
				double profit = CroesusModule.profitForTest(List.of("Wither Essence x20"), 0);
				boolean ok = splitsOk && mates && summary && weirdo && blazeOk && profit > 0;
				Polychrome.LOGGER.info("[smoketest] dungeons {}: splits={}, teammate alerts={}, summary={}, weirdos={}, blazes={} (glow {}), chest profit={}, alerts={}",
						ok ? "PASS" : "FAIL", splitsOk, mates, summary, weirdo, pz.blazesForTest(), glow, profit, alerts);
				shoot(mc, "dungeon-puzzles");
				logCosts(mc, "dungeons");
			}
			case 110 -> {
				// Clean up
				mc.player.connection.sendCommand("kill @e[tag=pcdungeon]");
				Scoreboard sb = mc.level.getScoreboard();
				sb.removeObjective(testObjective);
				for (PlayerTeam t : new ArrayList<>(sb.getPlayerTeams())) {
					if (t.getName().startsWith("dungeon_")) {
						sb.removePlayerTeam(t);
					}
				}
				DungeonSplitsModule sp = (DungeonSplitsModule) ModuleManager.byId("dungeon_splits");
				sp.splits().fromJson(null);
				sp.splits().reset();
				sp.setTestMode(false, "");
				((TeammatesModule) ModuleManager.byId("teammates")).setTestMode(false);
				((PuzzlesModule) ModuleManager.byId("puzzles")).setTestMode(false);
				dev.senlxng.skyblockmod.waypoint.WaypointService.clear();
			}
			case 111 -> {
				// Fishing (Phase 6): catches, a trophy fish, sea creatures nearby, a hotspot, then a real cast
				((SeaCreaturesModule) ModuleManager.byId("sea_creatures")).setTestMode(true);
				((TrophyFishModule) ModuleManager.byId("trophy_fish")).setTestMode(true);
				((BobberModule) ModuleManager.byId("bobber")).setTestMode(true);
				((HotspotsModule) ModuleManager.byId("hotspots")).setTestMode(true);
				dev.senlxng.skyblockmod.fishing.FishingStats.SHARED.fromJson(null);
				mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with fishing_rod");
				for (String line : new String[] {"§aYou caught a Sea Walker.", "§b§lIt's a Double Hook!", "§aA Squid appeared.",
						"§cYou have angered a legendary creature... Lord Jawbus has arrived.",
						"§6§lTROPHY FISH! §bYou caught a §9Gusher §8§lBRONZE§b."}) {
					ModuleManager.allowGameMessage(Component.literal(line), false);
				}
				String stand = "{Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,Tags:[\"pcfish\"],CustomName:\"%s\"}";
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^-2 ^1 ^5 " + String.format(stand, "[Lv45] Sea Walker 600❤"));
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^2 ^1 ^5 " + String.format(stand, "[Lv45] Sea Walker 600❤"));
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^4 ^1 ^10 " + String.format(stand, "HOTSPOT"));
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^4 ^0.7 ^10 " + String.format(stand, "+15 Sea Creature Chance"));
			}
			case 112 -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND); // cast
			case 113 -> mc.player.connection.sendCommand("execute at @e[type=fishing_bobber,limit=1] run summon armor_stand ~ ~0.5 ~ "
					+ "{Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,Tags:[\"pcfish\"],CustomName:\"!!!\"}");
			case 114 -> {
				var st = dev.senlxng.skyblockmod.fishing.FishingStats.SHARED;
				SeaCreaturesModule sea = (SeaCreaturesModule) ModuleManager.byId("sea_creatures");
				boolean counts = st.total() == 4 && st.sinceRare() == 0 && st.lastRareAt() > 0;
				boolean trophy = st.trophies(dev.senlxng.skyblockmod.fishing.TrophyFish.GUSHER, 0) == 1
						&& ((TrophyFishModule) ModuleManager.byId("trophy_fish")).hudForTest().hasContent();
				boolean hotspot = dev.senlxng.skyblockmod.waypoint.WaypointService.all().stream().anyMatch(w -> w.source.equals("hotspot"))
						&& !((HotspotsModule) ModuleManager.byId("hotspots")).spots().isEmpty();
				int bites = ((BobberModule) ModuleManager.byId("bobber")).bitesForTest();
				var alerts = dev.senlxng.skyblockmod.ui.Alerts.recent();
				boolean ok = counts && trophy && sea.nearbyForTest() == 2 && hotspot && bites >= 1
						&& alerts.stream().anyMatch(a -> a.equals("Lord Jawbus!"));
				Polychrome.LOGGER.info("[smoketest] fishing {}: counts={} (total {}), trophy={}, nearby={}, hotspot={}, bites={}, hook={}",
						ok ? "PASS" : "FAIL", counts, st.total(), trophy, sea.nearbyForTest(), hotspot, bites, mc.player.fishing != null);
				shoot(mc, "fishing");
				logCosts(mc, "fishing");
				// Clean up
				mc.player.connection.sendCommand("kill @e[tag=pcfish]");
				mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with air");
				st.fromJson(null);
				((HotspotsModule) ModuleManager.byId("hotspots")).clearForTest();
				((SeaCreaturesModule) ModuleManager.byId("sea_creatures")).setTestMode(false);
				((TrophyFishModule) ModuleManager.byId("trophy_fish")).setTestMode(false);
				((BobberModule) ModuleManager.byId("bobber")).setTestMode(false);
				((HotspotsModule) ModuleManager.byId("hotspots")).setTestMode(false);
				dev.senlxng.skyblockmod.waypoint.WaypointService.clear();
			}
			case 115 -> {
				// Foraging (Phase 7): an axe with a cooldown, a log right in front of the crosshair, logs coming in
				((ForagingTrackerModule) ModuleManager.byId("foraging_tracker")).setTestMode(true);
				((TreeTimersModule) ModuleManager.byId("tree_timers")).setTestMode(true);
				mc.player.connection.sendCommand("tp @s ~ ~ ~ 0 0");
				mc.player.connection.sendCommand("execute at @s run setblock ^ ^1 ^2 oak_log");
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), orderItem(net.minecraft.world.item.Items.IRON_AXE,
						"§9Treecapitator", "§7Foraging Fortune: §a+45", "§7Cooldown: §a2s"));
				mc.player.connection.sendCommand("give @s oak_log 10");
			}
			case 116 -> {
				mc.player.connection.sendCommand("execute at @s run setblock ^ ^1 ^2 air"); // chopped
				mc.player.connection.sendCommand("give @s oak_log 10");
			}
			case 117 -> {
				foragingLabel = ((TreeTimersModule) ModuleManager.byId("tree_timers")).shownForTest();
				mc.player.connection.sendCommand("execute at @s run setblock ^ ^1 ^2 oak_log"); // grew back
				mc.player.connection.sendCommand("give @s oak_log 10");
			}
			case 118 -> mc.player.connection.sendCommand("give @s oak_log 10");
			case 119 -> {
				ForagingTrackerModule ft = (ForagingTrackerModule) ModuleManager.byId("foraging_tracker");
				long regrow = dev.senlxng.skyblockmod.foraging.ChopWatcher.REGROW.expected(SkyblockContext.islandName());
				int chops = dev.senlxng.skyblockmod.foraging.ChopWatcher.chops();
				boolean ok = ft.logsForTest() >= 30 && chops >= 1 && foragingLabel >= 1 && regrow > 0 && ft.hudForTest().hasContent();
				Polychrome.LOGGER.info("[smoketest] foraging {}: logs={}, chops={}, label shown={}, learned regrow={} ms, box={}",
						ok ? "PASS" : "FAIL", ft.logsForTest(), chops, foragingLabel, regrow, ft.hudForTest().hasContent());
				shoot(mc, "foraging");
				logCosts(mc, "foraging");
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), ItemStack.EMPTY);
				mc.player.connection.sendCommand("clear @s oak_log");
				mc.player.connection.sendCommand("execute at @s run setblock ^ ^1 ^2 air");
				dev.senlxng.skyblockmod.foraging.ChopWatcher.clear();
				dev.senlxng.skyblockmod.foraging.ChopWatcher.REGROW.fromJson(null);
				ft.setTestMode(false);
				((TreeTimersModule) ModuleManager.byId("tree_timers")).setTestMode(false);
			}
			case 120 -> {
				// Enchanting (Phase 8): a Superpairs board with two Sharpness V already flipped
				ExperimentsModule ex = (ExperimentsModule) ModuleManager.byId("experiments");
				ex.setTestMode(true);
				ex.setReadyIn(3600);
				SimpleContainer box = new SimpleContainer(54);
				for (int i = 0; i < 54; i++) {
					box.setItem(i, orderItem(net.minecraft.world.item.Items.GLASS_PANE, "?"));
				}
				box.setItem(10, orderItem(net.minecraft.world.item.Items.ENCHANTED_BOOK, "§9Sharpness V"));
				box.setItem(16, orderItem(net.minecraft.world.item.Items.ENCHANTED_BOOK, "§9Sharpness V"));
				box.setItem(20, orderItem(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE, "§aTitanic Experience Bottle"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(94, mc.player.getInventory(), box),
						mc.player.getInventory(), Component.literal("Superpairs (Transcendent)")));
			}
			case 121 -> {
				ExperimentsModule ex = (ExperimentsModule) ModuleManager.byId("experiments");
				enchantPairs = ex.pairsForTest().knownPairs().size();
				shoot(mc, "experiments");
				// Chronomatron: the clock says remember; one slot lights up (glowstone among stone)
				chronoBox = new SimpleContainer(54);
				for (int i = 10; i <= 16; i++) {
					chronoBox.setItem(i, orderItem(net.minecraft.world.item.Items.STONE, "§7Note"));
				}
				chronoBox.setItem(49, orderItem(net.minecraft.world.item.Items.CLOCK, "§aRemember the pattern!"));
				chronoBox.setItem(12, orderItem(net.minecraft.world.item.Items.GLOWSTONE, "§eNote"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(93, mc.player.getInventory(), chronoBox),
						mc.player.getInventory(), Component.literal("Chronomatron (High)")));
			}
			case 122 -> {
				chronoBox.setItem(12, orderItem(net.minecraft.world.item.Items.STONE, "§7Note"));
				chronoBox.setItem(15, orderItem(net.minecraft.world.item.Items.GLOWSTONE, "§eNote")); // second note
			}
			case 123 -> {
				chronoBox.setItem(15, orderItem(net.minecraft.world.item.Items.STONE, "§7Note"));
				chronoBox.setItem(49, orderItem(net.minecraft.world.item.Items.CLOCK, "§aTimer: 10s")); // your turn
			}
			case 124 -> {
				ExperimentsModule ex = (ExperimentsModule) ModuleManager.byId("experiments");
				var order = ex.chronoForTest().order();
				int next = ex.chronoForTest().next();
				String worth = ((EnchantValueModule) ModuleManager.byId("enchant_value")).lineFor(testSword());
				boolean ok = enchantPairs == 2 && order.equals(List.of(12, 15)) && next == 12
						&& worth.startsWith("Enchants worth: ") && ex.hudForTest().hasContent();
				Polychrome.LOGGER.info("[smoketest] enchanting {}: superpairs pairs={}, chronomatron order={} next={}, sword='{}', timer box={}",
						ok ? "PASS" : "FAIL", enchantPairs, order, next, worth, ex.hudForTest().hasContent());
				shoot(mc, "chronomatron");
				mc.gui.setScreen(null);
				ex.setTestMode(false);
				ex.loadData(new com.google.gson.JsonObject()); // forget the test reset time
			}
			case 125 -> {
				// Skills (Phase 9): brews, effects, a pet in the tab list, the Pets menu, a learned craft, runes
				long now = System.currentTimeMillis();
				BrewingModule brew = (BrewingModule) ModuleManager.byId("brewing");
				brew.setTestMode(true);
				BlockPos me = mc.player.blockPosition();
				brew.observe(me.offset(2, 0, 0), 1.5, now); // finishes before the next step
				brew.observe(me.offset(-2, 0, 0), 600, now);
				brew.observe(me.offset(-2, 0, 0), 450, now + 150_000); // re-opened later: 450 of 600 s left
				EffectsModule eff = (EffectsModule) ModuleManager.byId("effects");
				eff.setTestMode(true);
				eff.apply(List.of("Active Effects", "You have 3 active effects. Use \"/effects\" to see them!",
						"God Potion: 20m", "Speed V 12:34", "", "Cookie Buff", "3d 4h 12m"), now);
				PetTrackerModule pt = (PetTrackerModule) ModuleManager.byId("pet_tracker");
				pt.setTestMode(true);
				petT0 = System.nanoTime() / 1_000_000;
				setPetTab(12_345.6);
				pt.readNowForTest(petT0);
				PetScoreModule ps = (PetScoreModule) ModuleManager.byId("pet_score");
				petScoreBefore = ps.scoreForTest().toJson();
				ps.scoreForTest().clear();
				SimpleContainer pets = new SimpleContainer(54);
				pets.setItem(10, skyblockItem(net.minecraft.world.item.Items.DRAGON_HEAD, 1, "§7[Lvl 87] §6Ender Dragon", "PET",
						"{\"type\":\"ENDER_DRAGON\",\"tier\":\"LEGENDARY\",\"exp\":9000000,\"active\":true,\"heldItem\":\"PET_ITEM_TIER_BOOST\"}", null));
				pets.setItem(11, skyblockItem(net.minecraft.world.item.Items.HONEYCOMB, 1, "§7[Lvl 100] §fBee", "PET",
						"{\"type\":\"BEE\",\"tier\":\"COMMON\",\"exp\":6000000}", null));
				pets.setItem(12, skyblockItem(net.minecraft.world.item.Items.FEATHER, 1, "§7[Lvl 50] §9Griffin", "PET",
						"{\"type\":\"GRIFFIN\",\"tier\":\"RARE\",\"exp\":200000}", null));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(95, mc.player.getInventory(), pets),
						mc.player.getInventory(), Component.literal("Pets")));
				CarpentryModule carp = (CarpentryModule) ModuleManager.byId("carpentry");
				carp.xpForTest().crafted("ENCHANTED_OAK_LOG", 1, now);
				carp.learned(10, now + 200);
				carp.report(); // starts loading the recipe
			}
			case 126 -> {
				PetScoreModule ps = (PetScoreModule) ModuleManager.byId("pet_score");
				petScore = ps.scoreForTest().total();
				petGain = ps.linesFor(skyblockItem(net.minecraft.world.item.Items.STONE, 1, "§7[Lvl 1] §5Rock", "PET",
						"{\"type\":\"ROCK\",\"tier\":\"EPIC\",\"exp\":0}", null));
				shoot(mc, "pets-menu");
				mc.gui.setScreen(null);
				// Three more tab readings 10 s apart (fake clock): +10k pet XP each
				PetTrackerModule pt = (PetTrackerModule) ModuleManager.byId("pet_tracker");
				for (int i = 1; i <= 3; i++) {
					setPetTab(12_345.6 + i * 10_000);
					pt.readNowForTest(petT0 + i * 10_000L);
				}
			}
			case 127 -> {
				BrewingModule brew = (BrewingModule) ModuleManager.byId("brewing");
				EffectsModule eff = (EffectsModule) ModuleManager.byId("effects");
				PetTrackerModule pt = (PetTrackerModule) ModuleManager.byId("pet_tracker");
				CarpentryModule carp = (CarpentryModule) ModuleManager.byId("carpentry");
				RunesModule runes = (RunesModule) ModuleManager.byId("runes");
				var alerts = dev.senlxng.skyblockmod.ui.Alerts.recent();
				boolean brewOk = alerts.stream().anyMatch(a -> a.startsWith("Brew done at")) && brew.brewsForTest().all().size() == 2
						&& brew.hudForTest().lineCount() == 3;
				boolean effOk = alerts.stream().anyMatch(a -> a.startsWith("God Potion runs out in"))
						&& eff.leftForTest(dev.senlxng.skyblockmod.alchemy.EffectText.COOKIE) > 3 * 86_400 && eff.hudForTest().hasContent();
				String petLine = pt.hudForTest().lineText(0);
				boolean petOk = pt.sessionXpForTest() == 30_000 && pt.rarityForTest() == 4 && petLine.contains("Ender Dragon")
						&& pt.hudForTest().lineText(2).contains("XP/h") && pt.hudForTest().lineText(3).startsWith("Item: ");
				boolean scoreOk = petScore == 10 && petGain.stream().anyMatch(l -> l.startsWith("Pet score: +4"));
				boolean carpOk = carp.xpForTest().xpFor("ENCHANTED_OAK_LOG") == 10;
				List<String> runeLines = runes.linesFor(runeItem("RUNE", "ZAP", 1));
				List<String> gearLines = runes.linesFor(runeItem("HYPERION", "ZAP", 3));
				boolean runeOk = runeLines.stream().anyMatch(l -> l.startsWith("Fuse 2× I → II"))
						&& gearLines.size() == 1 && gearLines.get(0).startsWith("Rune: Zap III");
				boolean ok = brewOk && effOk && petOk && scoreOk && carpOk && runeOk;
				Polychrome.LOGGER.info("[smoketest] skills {}: brewing={} effects={} pet={} ('{}' | '{}' | '{}') score={} {} carpentry={} {} runes={} {} {}",
						ok ? "PASS" : "FAIL", brewOk, effOk, petOk, petLine, pt.hudForTest().lineText(1), pt.hudForTest().lineText(2),
						petScore, petGain, carpOk, carp.report(), runeOk, runeLines, gearLines);
				shoot(mc, "skills");
				logCosts(mc, "skills");
				// Hypixel's crafting menu, to show the Carpentry list next to it
				SimpleContainer craft = new SimpleContainer(54);
				craft.setItem(23, skyblockItem(net.minecraft.world.item.Items.OAK_LOG, 1, "§aEnchanted Oak Log", "ENCHANTED_OAK_LOG", null, null));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(96, mc.player.getInventory(), craft),
						mc.player.getInventory(), Component.literal("Craft Item")));
			}
			case 128 -> {
				CarpentryModule carp = (CarpentryModule) ModuleManager.byId("carpentry");
				Polychrome.LOGGER.info("[smoketest]   carpentry box: '{}'", carp.hudForTest().hasContent() ? "shown" : "empty");
				shoot(mc, "carpentry");
				mc.gui.setScreen(null);
				carp.clearLearned();
				((BrewingModule) ModuleManager.byId("brewing")).setTestMode(false);
				((EffectsModule) ModuleManager.byId("effects")).setTestMode(false);
				((PetTrackerModule) ModuleManager.byId("pet_tracker")).setTestMode(false);
				((PetScoreModule) ModuleManager.byId("pet_score")).scoreForTest().fromJson(petScoreBefore);
				dev.senlxng.skyblockmod.pets.PetState.clear();
				SkyblockContext.setTabForTest();
				dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
			}
			case 129 -> {
				// Economy (Phase 10): a trade where they offer 100k for a Hyperion, a snipe, net worth, a craft flip
				SimpleContainer trade = new SimpleContainer(27);
				trade.setItem(0, skyblockItem(net.minecraft.world.item.Items.IRON_SWORD, 1, "§6Hyperion", "HYPERION", null, null));
				trade.setItem(5, orderItem(net.minecraft.world.item.Items.GOLD_NUGGET, "§6100k coins"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(97, mc.player.getInventory(), trade),
						mc.player.getInventory(), Component.literal("You                  Steve")));
				SnipesModule sn = (SnipesModule) ModuleManager.byId("snipes");
				sn.resetForTest();
				((MinionModule) ModuleManager.byId("minions")).clearForTest(); // no readings left from earlier runs
				econSnipes = sn.check(Map.of("HYPERION", 1e8), Map.of("HYPERION", 1e9), System.currentTimeMillis());
				((CraftFlipModule) ModuleManager.byId("craft_flips")).offer("ENCHANTED_DIAMOND");
				// 0.5.4: Raw Craft Cost starts loading the diamond recipes (Enchanted Diamond -> Diamond -> ...)
				((RawCraftCostModule) ModuleManager.byId("raw_craft_cost")).linesFor(skyblockItem(
						net.minecraft.world.item.Items.DIAMOND, 1, "§aEnchanted Diamond", "ENCHANTED_DIAMOND", null, null), true);
			}
			case 130 -> {
				TradeModule tm = (TradeModule) ModuleManager.byId("trade");
				econTrade = tm.verdictForTest().name();
				shoot(mc, "trade");
				NetWorthModule nw = (NetWorthModule) ModuleManager.byId("networth");
				if (mc.gui.screen() instanceof ContainerScreen cs) {
					nw.readPage(cs, "Ender Chest (1/9)"); // value this page as if it were storage
				}
				econNetWorth = nw.report(mc);
				// A minion: 14 s per action, Enchanted Lava Bucket (+25%) and a Flycatcher (+20%), 192 cobblestone stored
				SimpleContainer minion = new SimpleContainer(54);
				minion.setItem(4, orderItem(net.minecraft.world.item.Items.PLAYER_HEAD, "§aCobblestone Minion XI",
						"§7Time Between Actions: §a14s", "§7Max Storage: §e960"));
				minion.setItem(19, orderItem(net.minecraft.world.item.Items.LAVA_BUCKET, "§aEnchanted Lava Bucket"));
				minion.setItem(37, orderItem(net.minecraft.world.item.Items.SPIDER_EYE, "§9Flycatcher"));
				for (int i = 21; i <= 23; i++) {
					ItemStack cobble = orderItem(net.minecraft.world.item.Items.COBBLESTONE, "§fCobblestone");
					cobble.setCount(64);
					minion.setItem(i, cobble);
				}
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(98, mc.player.getInventory(), minion),
						mc.player.getInventory(), Component.literal("Cobblestone Minion XI")));
			}
			case 131 -> {
				MinionModule mm = (MinionModule) ModuleManager.byId("minions");
				CraftFlipModule cf = (CraftFlipModule) ModuleManager.byId("craft_flips");
				String flipLine = cf.lineFor(skyblockItem(net.minecraft.world.item.Items.DIAMOND, 1, "§aEnchanted Diamond",
						"ENCHANTED_DIAMOND", null, null));
				List<Component> priceLines = ((ItemPricesModule) ModuleManager.byId("item_prices"))
						.linesFor(PriceKeys.build("ENCHANTED_DIAMOND", null, null, -1, null, 0, null, 0), 1, false);
				boolean npc = priceLines.stream().anyMatch(c -> c.getString().startsWith("NPC sell"));
				var alerts = dev.senlxng.skyblockmod.ui.Alerts.recent();
				boolean snipeOk = econSnipes == 1 && alerts.stream().anyMatch(a -> a.startsWith("Snipe: "));
				boolean tradeOk = "LOWBALL".equals(econTrade);
				boolean nwOk = !econNetWorth.isEmpty() && econNetWorth.get(0).startsWith("Net worth: ")
						&& econNetWorth.stream().anyMatch(l -> l.trim().startsWith("Storage: "));
				boolean minionOk = mm.profitForTest() > 0 && mm.boxForTest().hasContent();
				boolean flipOk = flipLine.startsWith("Craft: ");
				boolean ok = snipeOk && tradeOk && nwOk && minionOk && flipOk && npc;
				List<String> raw = ((RawCraftCostModule) ModuleManager.byId("raw_craft_cost")).linesFor(skyblockItem(
						net.minecraft.world.item.Items.DIAMOND, 1, "§aEnchanted Diamond", "ENCHANTED_DIAMOND", null, null), true);
				boolean rawOk = !raw.isEmpty() && raw.get(0).startsWith("Raw craft cost: ")
						&& (raw.get(0).contains("working") || raw.stream().anyMatch(l -> l.contains("× ")))
						&& raw.stream().noneMatch(l -> l.contains("Block of")); // diamonds aren't made from blocks
				Polychrome.LOGGER.info("[smoketest] raw craft cost {}: {}", rawOk ? "PASS" : "FAIL", raw);
				Polychrome.LOGGER.info("[smoketest] economy {}: snipe={} trade={} networth={} minion profit/day={} flip='{}' npc line={} | {}",
						ok ? "PASS" : "FAIL", snipeOk, econTrade, econNetWorth, mm.profitForTest(), flipLine, npc, alerts);
				shoot(mc, "minion");
				logCosts(mc, "economy");
				mc.gui.setScreen(null);
				((NetWorthModule) ModuleManager.byId("networth")).clearForTest();
				((MinionModule) ModuleManager.byId("minions")).clearForTest();
				((SnipesModule) ModuleManager.byId("snipes")).resetForTest();
				dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
			}
			case 132 -> {
				// Events (Phase 11): Rift timer, a Kuudra run, the calendar + mayor, a Diana trail, an egg spot
				long t0 = System.nanoTime() / 1_000_000;
				RiftModule rift = (RiftModule) ModuleManager.byId("rift");
				rift.setTestMode(true);
				rift.feedForTest(90, 1000, t0);
				rift.feedForTest(90, 1100, t0 + 10_000);
				rift.feedForTest(90, 1250, t0 + 20_000);
				KuudraModule ku = (KuudraModule) ModuleManager.byId("kuudra");
				ku.setTestMode(true);
				kuudraProfitsBefore = ku.profitCount();
				ModuleManager.allowGameMessage(Component.literal("§e[NPC] §cElle§f: Okay adventurers, I will go and fish up Kuudra!"), false);
				ModuleManager.allowGameMessage(Component.literal("§aSteve §erecovered one of Elle's supplies! (3/6)"), false);
				ModuleManager.allowGameMessage(Component.literal("§e[NPC] §cElle§f: OMG! Great work collecting my supplies!"), false);
				((EventCalendarModule) ModuleManager.byId("calendar")).setTestMode(true);
				dev.senlxng.skyblockmod.events.ElectionService.setForTest(dev.senlxng.skyblockmod.events.Election.parse(
						"{\"mayor\":{\"name\":\"Marina\",\"perks\":[{\"name\":\"Fishing Festival\",\"description\":\"x\"}],"
								+ "\"minister\":{\"name\":\"Finnegan\",\"perk\":{\"name\":\"Pelt-pocalypse\",\"description\":\"y\"}}}}"));
				// Diana: a spade in hand; grass where the trail will end and for a burrow of each type
				((DianaModule) ModuleManager.byId("diana")).setTestMode(true);
				dianaX = mc.player.getBlockX();
				dianaY = mc.player.getBlockY();
				dianaZ = mc.player.getBlockZ();
				dianaSlot = mc.player.getInventory().getSelectedSlot();
				mc.player.getInventory().setSelectedSlot(7);
				mc.player.connection.sendCommand("item replace entity @s hotbar.7 with golden_shovel[custom_data={id:\"DEIFIC_SPADE\"}]");
				for (int[] d : new int[][] {{20, 6}, {3, 0}, {3, 2}, {3, 4}}) {
					String at = (int) (dianaX + d[0]) + " ";
					mc.player.connection.sendCommand("setblock " + at + (int) (dianaY - 1) + " " + (int) (dianaZ + d[1]) + " grass_block");
					mc.player.connection.sendCommand("setblock " + at + (int) dianaY + " " + (int) (dianaZ + d[1]) + " air");
				}
				EggHuntModule eh = (EggHuntModule) ModuleManager.byId("egg_hunt");
				eh.found(SkyblockContext.islandName(), dianaX + 3, dianaY, dianaZ + 3);
				ModuleManager.allowGameMessage(Component.literal("§d§lHOPPITY'S HUNT §dA §6Chocolate Lunch Egg §dhas appeared!"), false);
			}
			case 133 -> {
				// Diana: use the spade (real click path), then a quarter of its trail and the burrow
				// particles through the game's own packet handler (and so the mixin)
				mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
				dianaTrail(mc, dianaX + 20.5, dianaY, dianaZ + 6.5, 25, 100);
				dianaYaw = mc.player.getYRot();
				dianaPitch = mc.player.getXRot();
				mc.player.setYRot(-80); // look at the markers for the screenshot
				mc.player.setXRot(18);
				mc.gui.hud.getChat().clearMessages(false);
				for (int i = 0; i < 3; i++) {
					var sparkle = net.minecraft.core.particles.ParticleTypes.ENCHANT;
					dianaPacket(mc, sparkle, dianaX + 3.5, dianaY, dianaZ + 0.5, 5, 0.05f, 0.5f, 0.4f);
					dianaPacket(mc, net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT, dianaX + 3.5, dianaY, dianaZ + 0.5, 4, 0.01f, 0.5f, 0.1f);
					dianaPacket(mc, sparkle, dianaX + 3.5, dianaY, dianaZ + 2.5, 5, 0.05f, 0.5f, 0.4f);
					dianaPacket(mc, net.minecraft.core.particles.ParticleTypes.CRIT, dianaX + 3.5, dianaY, dianaZ + 2.5, 3, 0.01f, 0.5f, 0.1f);
					dianaPacket(mc, sparkle, dianaX + 3.5, dianaY, dianaZ + 4.5, 5, 0.05f, 0.5f, 0.4f);
					dianaPacket(mc, net.minecraft.core.particles.ParticleTypes.DRIPPING_LAVA, dianaX + 3.5, dianaY, dianaZ + 4.5, 2, 0.01f, 0.35f, 0.1f);
				}
				ModuleManager.allowGameMessage(Component.literal("§e[NPC] §cElle§f: Phew! The Ballista is finally ready! It should be strong enough to tank Kuudra's blows now!"), false);
				ModuleManager.allowGameMessage(Component.literal("§c§lKUUDRA DOWN!"), false);
			}
			case 134 -> {
				var ds = dev.senlxng.skyblockmod.events.DianaState.BURROWS;
				String dianaText = "listening=" + dev.senlxng.skyblockmod.events.DianaState.listening + " trail="
						+ dev.senlxng.skyblockmod.events.DianaState.TRAIL.count() + " guess=" + (ds.hasGuess()
						? ds.guessX() + "," + ds.guessY() + "," + ds.guessZ() : "none") + " vs " + (int) (dianaX + 20) + ","
						+ (int) (dianaY - 1) + "," + (int) (dianaZ + 6) + " waypoints=" + dianaWaypoints() + " box='"
						+ ((DianaModule) ModuleManager.byId("diana")).hudForTest().lineForTest(0) + "'";
				String dianaCapture = dev.senlxng.skyblockmod.debug.Capture.build(mc);
				boolean dianaOk = ds.hasGuess() && ds.guessX() == (int) (dianaX + 20) && ds.guessY() == (int) (dianaY - 1)
						&& ds.guessZ() == (int) (dianaZ + 6) && ds.confirmedCount() == 3
						&& dianaWaypoints().equals("[Burrow guess, Mob burrow, Next: Start burrow, Treasure burrow]")
						&& ((DianaModule) ModuleManager.byId("diana")).hudForTest().lineForTest(0).startsWith("Next: Start burrow")
						&& dianaCapture.contains("minecraft:dripping_lava") && dianaCapture.contains("speed -0.500");
				RiftModule rift = (RiftModule) ModuleManager.byId("rift");
				String riftLine = rift.hudForTest().hasContent() ? rift.hudForTest().lineForTest(0) + " | " + rift.hudForTest().lineForTest(1) : "";
				boolean riftOk = riftLine.contains("left") && riftLine.contains("/h");
				KuudraModule ku = (KuudraModule) ModuleManager.byId("kuudra");
				var alerts = dev.senlxng.skyblockmod.ui.Alerts.recent();
				boolean kuudraOk = ku.phaseForTest().equals("DONE") && ku.suppliesForTest() == 3
						&& alerts.stream().anyMatch(a -> a.startsWith("Kuudra") && a.contains("done in"));
				EventCalendarModule cal = (EventCalendarModule) ModuleManager.byId("calendar");
				int calLines = cal.hudForTest().lineCountForTest();
				boolean calOk = calLines >= 3 && cal.hudForTest().lineForTest(calLines - 1).startsWith("Mayor Marina");
				long eggMarks = dev.senlxng.skyblockmod.waypoint.WaypointService.all().stream().filter(w -> w.source.equals("egg")).count();
				boolean eggOk = eggMarks >= 1;
				boolean ok = dianaOk && riftOk && kuudraOk && calOk && eggOk;
				Polychrome.LOGGER.info("[smoketest] events {}: diana={} ({}) rift={} '{}' kuudra={} ({}, {} supplies) calendar={} ({} lines) eggs={} ({} marks) | {}",
						ok ? "PASS" : "FAIL", dianaOk, dianaText,
						riftOk, riftLine, kuudraOk, ku.phaseForTest(), ku.suppliesForTest(), calOk, calLines, eggOk, eggMarks, alerts);
				shoot(mc, "events");
				logCosts(mc, "events");
				// Diana: dig out the start burrow (chat in someone's name must do nothing)
				ModuleManager.allowGameMessage(Component.literal("§2Guild > §aBob§f: You dug out a Griffin Burrow! (3/4)"), false);
				dianaBefore = ds.confirmedCount();
				dev.senlxng.skyblockmod.events.DianaState.digging((int) (dianaX + 3), (int) (dianaY - 1), (int) dianaZ, System.currentTimeMillis());
				ModuleManager.allowGameMessage(Component.literal("§eYou dug out a Griffin Burrow! §7(1/4)"), false);
				// Kuudra reward chest: 500 Crimson Essence, opening costs 1M coins
				SimpleContainer chest = new SimpleContainer(54);
				chest.setItem(11, orderItem(net.minecraft.world.item.Items.NETHER_WART, "§dCrimson Essence §8x500"));
				chest.setItem(31, orderItem(net.minecraft.world.item.Items.CHEST, "§aOpen Reward Chest", "§7Cost", "§61,000,000 Coins", ""));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(99, mc.player.getInventory(), chest),
						mc.player.getInventory(), Component.literal("Paid Chest")));
			}
			case 135 -> {
				KuudraModule ku = (KuudraModule) ModuleManager.byId("kuudra");
				double profit = ku.chestProfitForTest();
				boolean chestOk = !Double.isNaN(profit) && ku.profitCount() == kuudraProfitsBefore + 1;
				Polychrome.LOGGER.info("[smoketest] kuudra chest {}: profit={} (value - 1M cost)", chestOk ? "PASS" : "FAIL", profit);
				shoot(mc, "kuudra-chest");
				mc.gui.setScreen(null);
				ku.forgetProfitsForTest(kuudraProfitsBefore);
				ku.setTestMode(false);
				((RiftModule) ModuleManager.byId("rift")).setTestMode(false);
				((EventCalendarModule) ModuleManager.byId("calendar")).setTestMode(false);
				String afterDig = dianaWaypoints();
				var dianaHud = ((DianaModule) ModuleManager.byId("diana")).hudForTest();
				String dianaChain = dianaHud.lineForTest(dianaHud.lineCountForTest() - 1);
				((DianaModule) ModuleManager.byId("diana")).setTestMode(false); // forgets everything, like a new lobby
				boolean digOk = dianaBefore == 3 && afterDig.equals("[Next: Mob burrow, Treasure burrow]")
						&& dianaChain.equals("Chain: 1/4") && dianaWaypoints().equals("[]");
				Polychrome.LOGGER.info("[smoketest] diana dig {}: before={} after={} '{}' cleared={}", digOk ? "PASS" : "FAIL",
						dianaBefore, afterDig, dianaChain, dianaWaypoints());
				mc.player.connection.sendCommand("item replace entity @s hotbar.7 with air");
				mc.player.getInventory().setSelectedSlot(dianaSlot);
				mc.player.setYRot(dianaYaw);
				mc.player.setXRot(dianaPitch);
				((EggHuntModule) ModuleManager.byId("egg_hunt")).spotsForTest().clear();
				dev.senlxng.skyblockmod.waypoint.WaypointService.removeSource("egg");
				dev.senlxng.skyblockmod.events.ElectionService.setForTest(null);
				dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
			}
			case 136 -> {
				// Slayer health ring: a zombie "boss" with its name tag 4 blocks ahead, at full health
				((SlayerRingModule) ModuleManager.byId("slayer_ring")).setTestMode(true);
				mc.player.connection.sendCommand("execute at @s run summon zombie ^ ^ ^4 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"pcring\"]}");
				mc.player.connection.sendCommand("execute at @s run summon armor_stand ^ ^2.2 ^4 {Invisible:1b,NoGravity:1b,Marker:1b,"
						+ "CustomNameVisible:1b,Tags:[\"pcring\",\"pcringtag\"],CustomName:\"☠ Revenant Horror 500k❤\"}");
				mc.player.setXRot(35); // look down at it
			}
			case 137 -> {
				mc.player.connection.sendCommand("data merge entity @e[tag=pcringtag,limit=1] {CustomName:\"☠ Revenant Horror 250k❤\"}");
				// 0.5.3: the boss is knocked 3 blocks up; the ring must stay on the ground
				mc.player.connection.sendCommand("execute as @e[tag=pcring] at @s run tp @s ~ ~3 ~");
			}
			case 138 -> {
				SlayerRingModule ring = (SlayerRingModule) ModuleManager.byId("slayer_ring");
				double f = ring.fractionForTest();
				boolean ok = Math.abs(f - 0.5) < 0.01;
				Polychrome.LOGGER.info("[smoketest] slayer ring {}: health fraction={} (250k of 500k)", ok ? "PASS" : "FAIL", f);
				double gy = ring.groundForTest();
				double my = ring.mobYForTest();
				Polychrome.LOGGER.info("[smoketest] slayer ring ground {}: boss at y={} ring at y={}",
						my - gy > 2.5 ? "PASS" : "FAIL", my, gy);
				shoot(mc, "slayer-ring");
				logCosts(mc, "slayer ring");
				mc.player.connection.sendCommand("kill @e[tag=pcring]");
				mc.player.setXRot(0);
				ring.setTestMode(false);
			}
			case 139 -> {
				// Reduce Motion: remember the player's own options, then turn it on
				motionBobBefore = mc.options.bobView().get();
				motionTiltBefore = mc.options.damageTiltStrength().get();
				ReduceMotionModule rm = (ReduceMotionModule) ModuleManager.byId("reduce_motion");
				rm.setEnabled(true);
				rm.apply(mc.options);
			}
			case 140 -> {
				ReduceMotionModule rm = (ReduceMotionModule) ModuleManager.byId("reduce_motion");
				int swing = -1;
				try {
					var m = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("getModifiedSwingDuration",
							net.minecraft.world.item.component.SwingAnimation.class);
					m.setAccessible(true);
					swing = (int) m.invoke(mc.player, net.minecraft.world.item.component.SwingAnimation.DEFAULT);
				} catch (ReflectiveOperationException e) {
					Polychrome.LOGGER.info("[smoketest] swing duration not readable: {}", e.toString());
				}
				boolean calm = !mc.options.bobView().get() && mc.options.damageTiltStrength().get() == 0
						&& mc.options.screenEffectScale().get() == 0 && dev.senlxng.skyblockmod.ui.Anim.reduced;
				rm.setEnabled(false);
				boolean restored = mc.options.bobView().get() == motionBobBefore
						&& mc.options.damageTiltStrength().get().equals(motionTiltBefore) && !dev.senlxng.skyblockmod.ui.Anim.reduced;
				boolean ok = swing == 12 && calm && restored;
				Polychrome.LOGGER.info("[smoketest] reduce motion {}: swing ticks={} (normal 6), calm options={}, restored after off={}",
						ok ? "PASS" : "FAIL", swing, calm, restored);
			}
			case 141 -> {
				// General QoL (Phase 12): an ender chest page with a Hyperion, searched from the item list box
				SimpleContainer page = new SimpleContainer(27);
				page.setItem(0, skyblockItem(net.minecraft.world.item.Items.IRON_SWORD, 1, "§6Hyperion", "HYPERION", null, null));
				page.setItem(1, skyblockItem(net.minecraft.world.item.Items.DIAMOND, 32, "§aEnchanted Diamond", "ENCHANTED_DIAMOND", null, null));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(100, mc.player.getInventory(), page),
						mc.player.getInventory(), Component.literal("Ender Chest (1/9)")));
				CooldownsModule cm = (CooldownsModule) ModuleManager.byId("cooldowns");
				cm.setTestMode(true);
				cm.used(new dev.senlxng.skyblockmod.qol.Cooldowns.Ability("Wither Impact", "RIGHT CLICK", 60), System.currentTimeMillis());
				cm.used(new dev.senlxng.skyblockmod.qol.Cooldowns.Ability("Ragnarok", "RIGHT CLICK", 30), System.currentTimeMillis());
				ModuleManager.allowGameMessage(Component.literal("§cThis ability is on cooldown for 25s."), false);
				((SessionModule) ModuleManager.byId("session")).begin(System.currentTimeMillis() - 3_600_000L, 1_000_000);
				TabListModule tl = (TabListModule) ModuleManager.byId("tab_list");
				tl.setTestMode(true);
				SkyblockContext.setTabForTest("§a§lPlayers (3)", "§b[MVP§c+§b] Steve", "§7Alex", "",
						"§b§lArea: §7Hub", " Server: §8mini45CD", " Profile: §aApple", "",
						"§e§lSkills:", " Farming 50: §aMAX", " Combat 30: §e45.2%", " Mining 45: §e12%", "",
						"§6§lStats:", " Speed: §f✦400", " Strength: §c❁250", " Crit Damage: §9☠300%", "",
						"§d§lPet:", " §7[Lvl 87] §6Ender Dragon");
			}
			case 142 -> {
				if (mc.gui.screen() instanceof ContainerScreen && ItemListOverlay.current() != null) {
					ItemListOverlay.current().setQuery("hyperion");
				}
			}
			case 143 -> {
				qolFinder = ((ItemFinderModule) ModuleManager.byId("item_finder")).lastMatches();
				shoot(mc, "inventory-search");
				mc.gui.setScreen(null);
			}
			case 144 -> {
				TabListModule tl = (TabListModule) ModuleManager.byId("tab_list");
				qolTab = tl.drawingForTest() ? tl.sectionsForTest() : 0;
				CooldownsModule cm = (CooldownsModule) ModuleManager.byId("cooldowns");
				qolCooldown = cm.hudForTest().lineText(1) + " / " + cm.hudForTest().lineText(2);
				shoot(mc, "tab-list");
				StorageModule st = (StorageModule) ModuleManager.byId("storage");
				dev.senlxng.skyblockmod.ui.StorageScreen ss = new dev.senlxng.skyblockmod.ui.StorageScreen(st);
				mc.gui.setScreen(ss);
				ss.searchForTest("hyperion");
			}
			case 145 -> {
				int pagesShown = mc.gui.screen() instanceof dev.senlxng.skyblockmod.ui.StorageScreen ss ? ss.pagesShownForTest() : -1;
				StorageModule st = (StorageModule) ModuleManager.byId("storage");
				List<String> where = st.searchReport("hyperion");
				SessionModule sm = (SessionModule) ModuleManager.byId("session");
				sm.end(false, 3_500_000);
				List<String> summary = sm.lastForTest();
				boolean finderOk = qolFinder == 1;
				boolean tabOk = qolTab >= 4;
				boolean cdOk = qolCooldown.contains("Wither Impact") && qolCooldown.contains("Ragnarok");
				boolean storageOk = pagesShown == 1 && where.size() == 2 && where.get(1).contains("Ender Chest (1/9): Hyperion");
				boolean sessionOk = !summary.isEmpty() && summary.get(0).contains("coins +2.5M");
				boolean ok = finderOk && tabOk && cdOk && storageOk && sessionOk;
				Polychrome.LOGGER.info("[smoketest] qol {}: finder matches={} tab cards={} cooldowns='{}' storage pages={} {} session={}",
						ok ? "PASS" : "FAIL", qolFinder, qolTab, qolCooldown, pagesShown, where, summary);
				shoot(mc, "storage");
				logCosts(mc, "qol");
				mc.gui.setScreen(null);
				((TabListModule) ModuleManager.byId("tab_list")).setTestMode(false);
				((CooldownsModule) ModuleManager.byId("cooldowns")).setTestMode(false);
				st.store().clear();
				((NetWorthModule) ModuleManager.byId("networth")).clearForTest();
				sm.forgetForTest();
				SkyblockContext.setTabForTest();
				dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
			}
			case 146 -> {
				// M41 puzzles: a quiz in chat, a tic-tac-toe wall, an ice floor, a creeper with sea lanterns
				PuzzleSolversModule ps = (PuzzleSolversModule) ModuleManager.byId("puzzle_solvers");
				ps.setTestMode(true);
				BlockPos p = mc.player.blockPosition();
				puzX = p.getX();
				puzY = p.getY();
				puzZ = p.getZ();
				int x = puzX;
				int y = puzY;
				int z = puzZ;
				// A clean flat floor to build on
				mc.player.connection.sendCommand("fill " + (x - 25) + " " + (y - 1) + " " + (z - 8) + " " + (x + 8) + " " + (y - 1) + " " + (z + 17) + " stone");
				mc.player.connection.sendCommand("fill " + (x - 25) + " " + y + " " + (z - 8) + " " + (x + 8) + " " + (y + 6) + " " + (z + 17) + " air");
				// Tic-tac-toe: wall, 8 buttons, one map frame (top-left) that counts as an O
				mc.player.connection.sendCommand("fill " + (x - 1) + " " + y + " " + (z - 7) + " " + (x + 1) + " " + (y + 2) + " " + (z - 7) + " stone");
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = 0; dy <= 2; dy++) {
						if (dx != -1 || dy != 2) {
							mc.player.connection.sendCommand("setblock " + (x + dx) + " " + (y + dy) + " " + (z - 6)
									+ " stone_button[face=wall,facing=south]");
						}
					}
				}
				mc.player.connection.sendCommand("summon item_frame " + (x - 0.5) + " " + (y + 2.5) + " " + (z - 5.5)
						+ " {Facing:3b,Fixed:1b,Invulnerable:1b,Tags:[\"pcpuzzle\"],Item:{id:\"minecraft:filled_map\",count:1}}");
				// Ice Fill: a 3x3 ice floor whose corner is next to you
				mc.player.connection.sendCommand("fill " + (x + 2) + " " + (y - 1) + " " + z + " " + (x + 4) + " " + (y - 1) + " " + (z + 2) + " ice");
				// Creeper Beams: a still creeper with two lantern pairs through it
				mc.player.connection.sendCommand("summon creeper " + (x + 0.5) + " " + (y + 3) + " " + (z + 10.5)
						+ " {NoAI:1b,NoGravity:1b,Silent:1b,PersistenceRequired:1b,Invulnerable:1b,Tags:[\"pcpuzzle\"]}");
				for (int[] l : new int[][] {{-6, 0}, {6, 0}, {0, -6}, {0, 6}}) {
					mc.player.connection.sendCommand("setblock " + (x + l[0]) + " " + (y + 3) + " " + (z + 10 + l[1]) + " sea_lantern");
				}
				// Quiz
				ModuleManager.allowGameMessage(Component.literal("§e[STATUE] Oruo the Omniscient§r§f: I am Oruo the Omniscient."), false);
				ModuleManager.allowGameMessage(Component.literal("§f                What is the name of Rick's brother?"), false);
				ModuleManager.allowGameMessage(Component.literal("§6     ⓐ §aRick"), false);
				ModuleManager.allowGameMessage(Component.literal("§6     ⓑ §aPat"), false);
				ModuleManager.allowGameMessage(Component.literal("§6     ⓒ §aMarco"), false);
			}
			case 147 -> {
				PuzzleSolversModule ps = (PuzzleSolversModule) ModuleManager.byId("puzzle_solvers");
				BlockPos best = ps.tttBestForTest();
				boolean quizOk = "ⓑ Pat".equals(ps.quizForTest());
				boolean tttOk = best != null && best.equals(new BlockPos(puzX, puzY + 1, puzZ - 6)); // the centre
				boolean iceOk = ps.icePathForTest() == 9;
				boolean beamsOk = ps.beamPairsForTest() == 2;
				puzResult = "quiz=" + ps.quizForTest() + " ttt=" + best + " ice=" + ps.icePathForTest() + " beams=" + ps.beamPairsForTest();
				puzResult = (quizOk && tttOk && iceOk && beamsOk ? "ok " : "BAD ") + puzResult;
				shoot(mc, "puzzle-solvers");
				// Teleport Maze: four pads; stand on the first
				int x = puzX;
				int y = puzY;
				int z = puzZ;
				for (int[] pad : new int[][] {{-12, 0}, {-22, 0}, {-12, 10}, {-22, 10}}) {
					mc.player.connection.sendCommand("setblock " + (x + pad[0]) + " " + (y - 1) + " " + (z + pad[1]) + " end_portal_frame");
				}
				mc.player.connection.sendCommand("tp @s " + (x - 11.5) + " " + y + " " + (z + 0.5) + " 90 20");
			}
			case 148 -> mc.player.connection.sendCommand("tp @s " + (puzX - 21.5) + " " + puzY + " " + (puzZ + 0.5) + " 0 20");
			case 149 -> {
				PuzzleSolversModule ps = (PuzzleSolversModule) ModuleManager.byId("puzzle_solvers");
				int exit = ps.mazeExitForTest();
				double[] pad = exit >= 0 ? ps.mazePadForTest(exit) : null;
				boolean mazeOk = pad != null && pad[0] == puzX - 21.5 && pad[1] == puzZ + 10.5 && ps.mazeUsedForTest() == 2;
				shoot(mc, "teleport-maze");
				boolean ok = puzResult.startsWith("ok ") && mazeOk;
				Polychrome.LOGGER.info("[smoketest] puzzles {}: {} maze exit={} used={}", ok ? "PASS" : "FAIL", puzResult,
						pad == null ? "none" : pad[0] + "," + pad[1], ps.mazeUsedForTest());
				logCosts(mc, "puzzles");
				mc.player.connection.sendCommand("kill @e[tag=pcpuzzle]");
				mc.player.connection.sendCommand("tp @s " + (puzX + 0.5) + " " + puzY + " " + (puzZ + 0.5));
				ps.setTestMode(false);
			}
			case 150 -> {
				// Glossy Look: back to the overworld (earlier steps left us in the End), noon
				mc.gui.setScreen(null);
				mc.player.connection.sendCommand("time set 6000");
				mc.player.connection.sendCommand("execute in minecraft:overworld run tp @s 0.5 200 0.5 0 25");
				((dev.senlxng.skyblockmod.module.impl.GlossyModule) ModuleManager.byId("glossy")).setStrengthForTest(1);
			}
			case 151 -> {
				// a little scene: a polished stone floor, grass, a pond, a tree and a cow (the chunk is loaded now)
				mc.player.connection.sendCommand("fill -6 199 -3 6 199 14 minecraft:grass_block");
				mc.player.connection.sendCommand("fill -3 199 1 3 199 6 minecraft:polished_andesite");
				mc.player.connection.sendCommand("fill -5 199 7 -1 199 11 minecraft:water");
				mc.player.connection.sendCommand("fill 2 200 9 2 203 9 minecraft:oak_log");
				mc.player.connection.sendCommand("fill 0 203 7 4 205 11 minecraft:oak_leaves[persistent=true] keep");
				mc.player.connection.sendCommand("fill -2 200 8 -2 202 8 minecraft:gold_block");
				mc.player.connection.sendCommand("summon cow 1.5 200 4.5 {NoAI:1b,Tags:[\"pcfocus\"]}");
				mc.player.connection.sendCommand("tp @s 0.5 200 0.5 0 25");
				glossFrames = dev.senlxng.skyblockmod.visuals.Glossy.framesProcessed;
			}
			case 152 -> {
				int frames = dev.senlxng.skyblockmod.visuals.Glossy.framesProcessed - glossFrames;
				shoot(mc, "glossy");
				Polychrome.LOGGER.info("[smoketest] glossy {}: frames with the effect {}", frames > 0 ? "PASS" : "FAIL", frames);
				((dev.senlxng.skyblockmod.module.impl.GlossyModule) ModuleManager.byId("glossy")).setStrengthForTest(2);
			}
			case 153 -> {
				shoot(mc, "glossy-mirror");
				ModuleManager.byId("glossy").setEnabled(false);
				glossFrames = dev.senlxng.skyblockmod.visuals.Glossy.framesProcessed;
			}
			case 154 -> {
				int frames = dev.senlxng.skyblockmod.visuals.Glossy.framesProcessed - glossFrames;
				shoot(mc, "glossy-off");
				Polychrome.LOGGER.info("[smoketest] glossy off {}: frames with the effect while off {}", frames == 0 ? "PASS" : "FAIL", frames);
				var g = (dev.senlxng.skyblockmod.module.impl.GlossyModule) ModuleManager.byId("glossy");
				g.setEnabled(true);
				g.setStrengthForTest(1);
			}
			case 155 -> { } // (was Focus Mode, removed in 0.5.2)
			case 156 -> mc.player.connection.sendCommand("kill @e[tag=pcfocus]");
			case 157 -> {
				// 0.5.0 Party Menu: a /pl list (I lead), someone leaves, someone joins; menu shows a Party button
				var pm = (dev.senlxng.skyblockmod.module.impl.PartyModule) ModuleManager.byId("party");
				pm.setTestMode(true);
				String me = mc.player.getName().getString();
				ModuleManager.allowGameMessage(Component.literal("§9§m------------------------\n§6Party Members (4)\n\n"
						+ "§eParty Leader: §b[MVP§c+§b] " + me + " §a●\n§eParty Moderators: §a[VIP] Modgal §a●\n"
						+ "§eParty Members: §7Plainjoe §c● §7Newbie §a●\n§9§m------------------------"), false);
				ModuleManager.allowGameMessage(Component.literal("§7Newbie §ehas left the party."), false);
				ModuleManager.allowGameMessage(Component.literal("§a[VIP] Amy §ejoined the party."), false);
				mc.gui.setScreen(new MenuScreen(Category.PARTY, null));
			}
			case 158 -> {
				boolean button = false;
				for (var w : mc.gui.screen().children()) {
					if (w instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("Party")) {
						button = true;
					}
				}
				partyMenuButton = button;
				shoot(mc, "menu-party");
				mc.gui.setScreen(null);
				mc.player.connection.sendCommand("poly party"); // opens the Party Menu (alias + new sub-command)
			}
			case 159 -> {
				shoot(mc, "party-menu");
				if (mc.gui.screen() instanceof dev.senlxng.skyblockmod.ui.PartyScreen ps) {
					partyPressed = ps.pressForTest("Warp party") & ps.pressForTest("Kick Plainjoe"); // kick only arms
				}
			}
			case 160 -> {
				shoot(mc, "party-confirm");
				var pm = (dev.senlxng.skyblockmod.module.impl.PartyModule) ModuleManager.byId("party");
				var party = pm.party();
				String me = mc.player.getName().getString();
				boolean opened = mc.gui.screen() instanceof dev.senlxng.skyblockmod.ui.PartyScreen;
				String status = "";
				if (mc.gui.screen() instanceof dev.senlxng.skyblockmod.ui.PartyScreen ps) {
					partyPressed &= ps.pressForTest("Kick Plainjoe"); // second click: sent
					ps.pressForTest("Invite"); // empty name: nothing sent
					status = ps.statusForTest();
				}
				boolean stateOk = party.inParty() && me.equals(party.leader()) && party.size() == 4
						&& party.find("Newbie") == null && party.find("Amy") != null
						&& party.find("Plainjoe").online() == dev.senlxng.skyblockmod.party.Party.Online.OFFLINE
						&& party.find("Modgal").role() == dev.senlxng.skyblockmod.party.Party.Role.MODERATOR;
				List<String> sent = List.copyOf(pm.sentForTest());
				boolean sentOk = sent.equals(List.of("p warp", "p kick Plainjoe"));
				Polychrome.LOGGER.info("[smoketest] party menu {}: state={} ({}) menu button={} opened by /poly party={} pressed={} sent={} status='{}'",
						stateOk && sentOk && partyMenuButton && opened && partyPressed ? "PASS" : "FAIL",
						stateOk, party, partyMenuButton, opened, partyPressed, sent, status);
				pm.setTestMode(false);
				party.clear();
			}
			case 161 -> {
				// 0.5.1 Party Alerts + Highlights: a Diana mob share and a drop in party chat, my own dig,
				// and a "Minos Inquisitor" (zombie + name stand) 5 blocks ahead
				mc.gui.setScreen(null);
				var pa = (dev.senlxng.skyblockmod.module.impl.PartyAlertsModule) ModuleManager.byId("party_alerts");
				pa.setTestMode(true);
				partyAlertsBefore = pa.alertCount();
				var ph = (dev.senlxng.skyblockmod.module.impl.PartyHighlightsModule) ModuleManager.byId("party_highlights");
				ph.setAnyIslandForTest(true);
				ph.setForTest(2, false); // outline + unicolor, depth-tested
				int x = mc.player.getBlockX();
				int y = mc.player.getBlockY();
				int z = mc.player.getBlockZ();
				ModuleManager.allowGameMessage(Component.literal("§9Party §8> §b[MVP§c+§b] Modgal§f: x: " + (x + 20) + ", y: " + y
						+ ", z: " + z + " | Minos Inquisitor"), false);
				partyBeacon = false;
				for (var w : dev.senlxng.skyblockmod.waypoint.WaypointService.all()) {
					partyBeacon |= w.source.equals(dev.senlxng.skyblockmod.module.impl.PartyAlertsModule.SOURCE)
							&& w.name.equals("Modgal's Minos Inquisitor");
				}
				partyWaypoints = dev.senlxng.skyblockmod.waypoint.WaypointService.all().stream()
						.map(w -> w.source + ":" + w.name).toList().toString();
				ModuleManager.allowGameMessage(Component.literal("§9Party §8> §a[VIP] Amy§f: RARE DROP! Chimera I"), false);
				ModuleManager.allowGameMessage(Component.literal("§eUh oh! You dug out a Minos Inquisitor!"), false);
				dev.senlxng.skyblockmod.highlight.MobGlow.drawnCount = 0;
				String stand = "{Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,Tags:[\"pcparty\"],CustomName:\"%s\"}";
				mc.player.connection.sendCommand("execute at @s rotated ~ 0 run summon zombie ^ ^ ^5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"pcparty\"]}");
				mc.player.connection.sendCommand("execute at @s rotated ~ 0 run summon armor_stand ^ ^2.3 ^5 "
						+ String.format(stand, "[Lv750] ✿ Minos Inquisitor 40M/40M❤"));
			}
			case 162 -> {
				var pa = (dev.senlxng.skyblockmod.module.impl.PartyAlertsModule) ModuleManager.byId("party_alerts");
				var ph = (dev.senlxng.skyblockmod.module.impl.PartyHighlightsModule) ModuleManager.byId("party_highlights");
				shoot(mc, "party-highlight");
				partyZombie = null;
				for (var e : mc.level.entitiesForRendering()) {
					if (e instanceof net.minecraft.world.entity.monster.zombie.Zombie zz && zz.distanceTo(mc.player) < 8) {
						partyZombie = zz;
					}
				}
				boolean beacon = partyBeacon;
				String first = pa.shareDug(mc);
				String second = pa.shareDug(mc); // one share per dug mob
				partyStep1 = "alerts=" + (pa.alertCount() - partyAlertsBefore) + " beacon=" + beacon + " diana found="
						+ ph.dianaFoundForTest() + " boxes=" + ph.boxesDrawnForTest() + " tinted=" + dev.senlxng.skyblockmod.highlight.MobGlow.drawnCount
						+ " outline while off=" + (partyZombie == null ? -1 : dev.senlxng.skyblockmod.highlight.MobGlow.outlineOf(partyZombie.getId()))
						+ " share='" + first + "' again=" + second + " waypoints=" + partyWaypoints;
				partyOk1 = pa.alertCount() - partyAlertsBefore == 2 && beacon && ph.dianaFoundForTest() == 1
						&& ph.boxesDrawnForTest() >= 1 && dev.senlxng.skyblockmod.highlight.MobGlow.drawnCount > 0
						&& partyZombie != null && dev.senlxng.skyblockmod.highlight.MobGlow.outlineOf(partyZombie.getId()) == 0
						&& first != null && first.startsWith("pc x: ") && first.endsWith(" Minos Inquisitor") && second == null;
				// A stone wall between us and the mob, then the opt-in through-walls mode
				mc.player.connection.sendCommand("execute at @s rotated ~ 0 run fill ^-2 ^ ^3 ^2 ^3 ^3 stone");
				ph.setForTest(0, true);
			}
			case 163 -> { } // let the highlight scan run with the new setting
			case 164 -> {
				shoot(mc, "party-through-walls");
				int outlineOn = partyZombie == null ? 0 : dev.senlxng.skyblockmod.highlight.MobGlow.outlineOf(partyZombie.getId());
				var ph = (dev.senlxng.skyblockmod.module.impl.PartyHighlightsModule) ModuleManager.byId("party_highlights");
				ph.setForTest(0, false);
				Polychrome.LOGGER.info("[smoketest] party alerts + highlights {}: {} | through walls on: outline={}",
						partyOk1 && outlineOn != 0 ? "PASS" : "FAIL", partyStep1, Integer.toHexString(outlineOn));
			}
			case 165 -> {
				var pa = (dev.senlxng.skyblockmod.module.impl.PartyAlertsModule) ModuleManager.byId("party_alerts");
				var ph = (dev.senlxng.skyblockmod.module.impl.PartyHighlightsModule) ModuleManager.byId("party_highlights");
				int outlineOff = partyZombie == null ? 0 : dev.senlxng.skyblockmod.highlight.MobGlow.outlineOf(partyZombie.getId());
				Polychrome.LOGGER.info("[smoketest] through walls off again {}: outline={}", outlineOff == 0 ? "PASS" : "FAIL", outlineOff);
				checkAutoShare(mc, pa);
				pa.setTestMode(false);
				ph.setAnyIslandForTest(false);
				ph.setForTest(0, false);
				partyZombie = null;
				dev.senlxng.skyblockmod.waypoint.WaypointService.removeSource(dev.senlxng.skyblockmod.module.impl.PartyAlertsModule.SOURCE);
				mc.player.connection.sendCommand("kill @e[tag=pcparty]");
				mc.player.connection.sendCommand("execute at @s rotated ~ 0 run fill ^-2 ^ ^3 ^2 ^3 ^3 air");
			}
			case 166 -> {
				// 0.5.2 Etherwarp Preview: an AOTV (ethermerge, tuned 4) in hand, looking down at a stone floor
				mc.player.connection.sendCommand("fill 199 220 199 201 220 201 stone");
				mc.player.connection.sendCommand("fill 197 218 204 203 218 216 stone");
				mc.player.connection.sendCommand("tp @s 200.5 221 200.5 0 30");
				mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with diamond_shovel"
						+ "[custom_data={id:\"ASPECT_OF_THE_VOID\",ethermerge:1,tuned_transmission:4}]");
				((dev.senlxng.skyblockmod.module.impl.EtherwarpModule) ModuleManager.byId("etherwarp")).setTestMode(true);
			}
			case 167 -> {
				var ew = (dev.senlxng.skyblockmod.module.impl.EtherwarpModule) ModuleManager.byId("etherwarp");
				shoot(mc, "etherwarp-valid");
				etherValid = ew.statusForTest() == dev.senlxng.skyblockmod.utilities.Etherwarp.Status.VALID && ew.rangeForTest() == 61;
				etherHit = ew.hitForTest();
				etherText = "range=" + ew.rangeForTest() + " first=" + ew.statusForTest() + " at " + etherHit[0] + "," + etherHit[1] + "," + etherHit[2];
				// One block two above the landing block: no room to stand
				mc.player.connection.sendCommand("setblock " + etherHit[0] + " " + (etherHit[1] + 2) + " " + etherHit[2] + " stone");
			}
			case 168 -> {
				var ew = (dev.senlxng.skyblockmod.module.impl.EtherwarpModule) ModuleManager.byId("etherwarp");
				shoot(mc, "etherwarp-blocked");
				boolean blocked = ew.statusForTest() == dev.senlxng.skyblockmod.utilities.Etherwarp.Status.BLOCKED;
				Polychrome.LOGGER.info("[smoketest] etherwarp {}: {} then with a block 2 above: {} (frames drawn {})",
						etherValid && blocked && ew.framesDrawnForTest() > 0 ? "PASS" : "FAIL", etherText, ew.statusForTest(),
						ew.framesDrawnForTest());
				ew.setTestMode(false);
				mc.player.connection.sendCommand("setblock " + etherHit[0] + " " + (etherHit[1] + 2) + " " + etherHit[2] + " air");
				mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), ItemStack.EMPTY);
				// Dwarven Carpets: 15 red + 5 white carpets on the floor ahead
				mc.player.connection.sendCommand("fill 198 219 205 202 219 207 red_carpet");
				mc.player.connection.sendCommand("fill 198 219 208 202 219 208 white_carpet");
				// only carpets near Mithril / ores glow: one Prismarine (Mithril) block under them,
				// and 3 carpets 8+ blocks away from it that must stay plain
				mc.player.connection.sendCommand("setblock 200 218 206 prismarine");
				mc.player.connection.sendCommand("fill 198 219 214 200 219 214 red_carpet");
				((dev.senlxng.skyblockmod.module.impl.DwarvenCarpetsModule) ModuleManager.byId("dwarven_carpets")).setTestMode(true);
			}
			case 169 -> { } // a full sweep takes ~17 ticks
			case 170 -> {
				var dc = (dev.senlxng.skyblockmod.module.impl.DwarvenCarpetsModule) ModuleManager.byId("dwarven_carpets");
				shoot(mc, "dwarven-carpets");
				int shown = dc.shownCount();
				Polychrome.LOGGER.info("[smoketest] dwarven carpets {}: carpets glowing {} (20 near Mithril, 3 isolated ones ignored)",
						shown == 20 ? "PASS" : "FAIL", shown);
				logCosts(mc, "etherwarp + carpets");
				dc.setTestMode(false);
				// Pickobulus Preview: looking down at the stone floor (test mode = sneaking with it ready)
				mc.player.connection.sendCommand("tp @s 200.5 219 210.5 0 60"); // on the stone floor (z 204-216)
				((dev.senlxng.skyblockmod.module.impl.PickobulusModule) ModuleManager.byId("pickobulus")).setTestMode(true);
			}
			case 171 -> {
				var pk = (dev.senlxng.skyblockmod.module.impl.PickobulusModule) ModuleManager.byId("pickobulus");
				shoot(mc, "pickobulus-preview");
				int blocks = pk.blocksForTest();
				int frames = pk.framesDrawnForTest();
				Polychrome.LOGGER.info("[smoketest] pickobulus preview {}: blocks in the blast {} (frames drawn {})",
						blocks > 0 && frames > 0 ? "PASS" : "FAIL", blocks, frames);
				pk.setTestMode(false);
				mc.player.connection.sendCommand("fill 197 218 204 203 219 216 air");
				mc.player.connection.sendCommand("fill 199 220 199 201 220 201 air");
			}
			case 172 -> {
				// 0.5.3 item list: heads get their real names, searching covers the menu, compare, long tooltips
				var db = dev.senlxng.skyblockmod.itemlist.ItemRepository.db();
				int heads = 0;
				int badHeads = 0;
				for (int i = 0; i < db.size() && heads < 300; i++) {
					if (db.get(i).skin != null) {
						ItemStack st = dev.senlxng.skyblockmod.itemlist.ItemStacks.get(db, i);
						if (st.is(net.minecraft.world.item.Items.PLAYER_HEAD)) {
							heads++;
							String n = st.getHoverName().getString();
							if (n.endsWith("'s Head") || !n.equals(db.get(i).name)) {
								badHeads++;
							}
						}
					}
				}
				Polychrome.LOGGER.info("[smoketest] item list heads {}: {} heads checked, {} wrong names",
						heads > 0 && badHeads == 0 ? "PASS" : "FAIL", heads, badHeads);
				// A chest screen (in creative the player inventory would open the creative screen, which has no list)
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(96, mc.player.getInventory(), new SimpleContainer(27)),
						mc.player.getInventory(), Component.literal("Test Chest")));
			}
			case 173 -> {
				var o = dev.senlxng.skyblockmod.itemlist.ItemListOverlay.current();
				Polychrome.LOGGER.info("[smoketest] item list search off on open {}: focused={}",
						o != null && !o.searchFocusedForTest() ? "PASS" : "FAIL", o != null && o.searchFocusedForTest());
				int pets = 0;
				var petDb = dev.senlxng.skyblockmod.itemlist.ItemRepository.db();
				for (int i = 0; i < petDb.size(); i++) {
					if ("PET".equals(petDb.get(i).category) && petDb.get(i).id.contains(";")) {
						pets++;
					}
				}
				Polychrome.LOGGER.info("[smoketest] item list pets {}: {} pet entries (needs network the first time)", pets > 20 ? "PASS" : "FAIL", pets);
				if (o != null) {
					o.setQuery("sword");
					o.focusSearchForTest(true);
				}
				dev.senlxng.skyblockmod.itemlist.ItemListOverlay.coveredFrames = 0;
			}
			case 174 -> {
				shoot(mc, "item-list-search");
				int covered = dev.senlxng.skyblockmod.itemlist.ItemListOverlay.coveredFrames;
				Polychrome.LOGGER.info("[smoketest] item list search cover {}: menu covered for {} frames while typing",
						covered > 0 ? "PASS" : "FAIL", covered);
				var o = dev.senlxng.skyblockmod.itemlist.ItemListOverlay.current();
				if (o != null) {
					o.focusSearchForTest(false);
					o.setQuery("");
				}
				// Compare two swords
				dev.senlxng.skyblockmod.itemlist.Compare.clear();
				dev.senlxng.skyblockmod.itemlist.Compare.add(dev.senlxng.skyblockmod.itemlist.ItemListOverlay.compareItem(
						orderItem(net.minecraft.world.item.Items.IRON_SWORD, "§9Test Sword A", "§7Damage: §c+100", "§7Strength: §c+50",
								"§7Crit Damage: §c+20%"), null));
				dev.senlxng.skyblockmod.itemlist.Compare.add(dev.senlxng.skyblockmod.itemlist.ItemListOverlay.compareItem(
						orderItem(net.minecraft.world.item.Items.DIAMOND_SWORD, "§5Test Sword B", "§7Damage: §c+120",
								"§7Crit Damage: §c+10%", "§7Intelligence: §b+30"), null));
				// A 60-line tooltip is cut to what fits
				List<Component> tip = new ArrayList<>();
				for (int i = 0; i < 60; i++) {
					tip.add(Component.literal(i == 0 ? "Long Item" : "Line " + i));
				}
				ModuleManager.fireTooltip(orderItem(net.minecraft.world.item.Items.PAPER, "Long Item"), tip);
				tooltipLines = tip.size();
			}
			case 175 -> {
				shoot(mc, "compare");
				var c = dev.senlxng.skyblockmod.itemlist.Compare.rows(dev.senlxng.skyblockmod.itemlist.Compare.first(),
						dev.senlxng.skyblockmod.itemlist.Compare.second());
				boolean ok = dev.senlxng.skyblockmod.itemlist.Compare.ready() && c.size() == 4 && c.get(0).better() == 2;
				Polychrome.LOGGER.info("[smoketest] compare {}: {} stat rows, Dmg better on B={}", ok ? "PASS" : "FAIL",
						c.size(), !c.isEmpty() && c.get(0).better() == 2);
				Polychrome.LOGGER.info("[smoketest] tooltip scroll {}: 60 lines -> {} shown (screen fits {})",
						tooltipLines < 60 && tooltipLines >= 6 ? "PASS" : "FAIL", tooltipLines,
						dev.senlxng.skyblockmod.ui.TooltipWindow.fits(mc.getWindow().getGuiScaledHeight()));
				dev.senlxng.skyblockmod.itemlist.Compare.clear();
				mc.gui.setScreen(null);
				// Powder Mining: a chest with crit particles in front of it, and a Worm spawn line
				var pm = (dev.senlxng.skyblockmod.module.impl.PowderMiningModule) ModuleManager.byId("powder_mining");
				pm.setTestMode(true);
				var bp = mc.player.blockPosition();
				chestPos = bp.offset(3, 0, 0);
				mc.player.setYRot(-90); // face +X, toward the chest
				mc.player.setXRot(25);
				mc.player.connection.sendCommand("setblock " + chestPos.getX() + " " + chestPos.getY() + " " + chestPos.getZ() + " chest");
				ModuleManager.allowGameMessage(Component.literal("§7§oYou hear the sound of something approaching..."), false);
				// 0.5.22: the new worm's name tag says it's a Scatha
				mc.player.connection.sendCommand("summon armor_stand " + bp.getX() + " " + (bp.getY() + 1) + " " + (bp.getZ() + 2)
						+ " {Tags:[\"pcworm\"],CustomName:\"[Lv10] Scatha 10k/10k\",CustomNameVisible:1b,NoGravity:1b,Invisible:1b}");
			}
			case 176 -> mc.player.connection.sendCommand("particle minecraft:crit " + (chestPos.getX() - 0.1) + " "
					+ (chestPos.getY() + 0.5) + " " + (chestPos.getZ() + 0.5) + " 0 0 0 0 4 force");
			case 177 -> {
				var pm = (dev.senlxng.skyblockmod.module.impl.PowderMiningModule) ModuleManager.byId("powder_mining");
				shoot(mc, "chest-particles");
				boolean ok = pm.framesWithBoxesForTest() > 0 && pm.wormsForTest() == 1
						&& dev.senlxng.skyblockmod.ui.Alerts.recent().stream().anyMatch(a -> a.startsWith("Worm spawned"));
				var ww = pm.watchForTest();
				boolean wormOk = ww.scathas() == 1 && ww.last() == dev.senlxng.skyblockmod.mining.WormWatch.Kind.SCATHA
						&& "Worm / Scatha!".equals(dev.senlxng.skyblockmod.module.impl.PowderMiningModule.titleShown)
						&& ww.remaining(System.currentTimeMillis()) > 20_000 && pm.wormHudForTest().hasContent()
						&& pm.wormBarFramesForTest > 0;
				Polychrome.LOGGER.info("[smoketest] scatha mining {}: title '{}', scathas {}, worm cooldown left {} ms, box {}, bar frames {}",
						wormOk ? "PASS" : "FAIL", dev.senlxng.skyblockmod.module.impl.PowderMiningModule.titleShown, ww.scathas(),
						ww.remaining(System.currentTimeMillis()), pm.wormHudForTest().hasContent(), pm.wormBarFramesForTest);
				mc.player.connection.sendCommand("kill @e[tag=pcworm]");
				Polychrome.LOGGER.info("[smoketest] powder mining {}: frames with chest boxes {}, worms {}, chest block {}, spots {}",
						ok ? "PASS" : "FAIL", pm.framesWithBoxesForTest(), pm.wormsForTest(),
						mc.level.getBlockState(chestPos).getBlock(), java.util.Arrays.stream(dev.senlxng.skyblockmod.mining.ChestParticles.AT).filter(t -> t != 0).count());
				pm.setTestMode(false);
				mc.player.connection.sendCommand("setblock " + chestPos.getX() + " " + chestPos.getY() + " " + chestPos.getZ() + " air");
				mc.player.setXRot(0);
				mc.gui.setScreen(new dev.senlxng.skyblockmod.ui.GuideScreen(1));
			}
			case 178 -> {
				shoot(mc, "guide");
				String sum = dev.senlxng.skyblockmod.ui.GuideScreen.summaryForTest();
				int lines = mc.gui.screen() instanceof dev.senlxng.skyblockmod.ui.GuideScreen gs ? gs.wrappedLinesForTest() : 0;
				Polychrome.LOGGER.info("[smoketest] guide {}: {} (first chapter {} lines)",
						sum.contains("Using Polychrome") && sum.contains("SkyBlock guide") && lines > 5 ? "PASS" : "FAIL", sum, lines);
			}
			case 179 -> {
				// 0.5.5: Hide Snow drops a real snowflake particle packet; Commission Blocks reads a Commissions menu
				// (Royal Pigeon) and outlines Umber
				((HideSnowModule) ModuleManager.byId("hide_snow")).setTestMode(true);
				((CommissionBlocksModule) ModuleManager.byId("commission_blocks")).setTestMode(true);
				snowBefore = dev.senlxng.skyblockmod.utilities.HideSnow.dropped;
				mc.player.connection.sendCommand("execute at @s run fill ^-1 ^ ^3 ^1 ^1 ^3 brown_terracotta");
				mc.player.connection.sendCommand("execute at @s run fill ~8 ~-1 ~-6 ~14 ~-1 ~6 packed_ice"); // a patch for the map
				mc.player.connection.sendCommand("execute at @s run fill ~-14 ~-1 ~-3 ~-9 ~-1 ~3 black_stained_glass");
				mc.player.connection.sendCommand("particle minecraft:snowflake ~ ~1 ~ 0.5 0.5 0.5 0 30 force");
				SimpleContainer com = new SimpleContainer(27);
				com.setItem(11, orderItem(net.minecraft.world.item.Items.WRITABLE_BOOK, "§6Commission #1",
						"§9Umber Collector", "", "§7Collect §a1,500 §7Umber.", "", "§7Progress: §e12%"));
				com.setItem(12, orderItem(net.minecraft.world.item.Items.WRITABLE_BOOK, "§6Commission #2",
						"§9Onyx Gemstone Collector", "§a§lCOMPLETED"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(99, mc.player.getInventory(), com),
						mc.player.getInventory(), Component.literal("Commissions")));
			}
			case 180 -> mc.gui.setScreen(null);
			case 181 -> {
				shoot(mc, "commission-blocks");
				CommissionBlocksModule cb = (CommissionBlocksModule) ModuleManager.byId("commission_blocks");
				int dropped = dev.senlxng.skyblockmod.utilities.HideSnow.dropped - snowBefore;
				boolean ok = cb.wantedForTest().equals(java.util.EnumSet.of(dev.senlxng.skyblockmod.mining.OreKind.UMBER))
						&& cb.shownCount() >= 3 && dropped > 0;
				Polychrome.LOGGER.info("[smoketest] glacite {}: commission ores={} outlined={} snow particles dropped={}",
						ok ? "PASS" : "FAIL", cb.wantedForTest(), cb.shownCount(), dropped);
				logCosts(mc, "glacite");
				mc.player.connection.sendCommand("execute at @s run fill ^-1 ^ ^3 ^1 ^1 ^3 air");
				((HideSnowModule) ModuleManager.byId("hide_snow")).setTestMode(false);
				cb.setTestMode(false);
			}
			case 182 -> {
				// 0.5.6: Mining Routes: mark 3 blocks, save, start a new one, load it back
				MiningRoutesModule mr = (MiningRoutesModule) ModuleManager.byId("mining_routes");
				mr.newRoute();
				var p = mc.player.blockPosition();
				mr.mark(p.getX() + 3, p.getY() - 1, p.getZ(), mc);
				mr.mark(p.getX() + 7, p.getY() - 1, p.getZ() + 5, mc);
				mr.mark(p.getX() - 2, p.getY() - 1, p.getZ() + 9, mc);
				mr.mark(p.getX() + 9, p.getY() - 1, p.getZ() - 9, mc);
				mr.mark(p.getX() + 9, p.getY() - 1, p.getZ() - 9, mc); // marked again: removed
				routeSaved = mr.save("Smoke Route");
				mr.newRoute();
				routeLoaded = mr.load("smoke route"); // names ignore case
				mc.player.setYRot(-60); // look along the route
				mc.player.setXRot(30);
			}
			case 183 -> {
				shoot(mc, "mining-route");
				MiningRoutesModule mr = (MiningRoutesModule) ModuleManager.byId("mining_routes");
				boolean ok = routeSaved.startsWith("Saved route") && routeLoaded.startsWith("Loaded route")
						&& mr.current().size() == 3 && mr.shownCount() == 3 && mr.nextForTest() >= 0
						&& mr.hudForTest().hasContent() && mr.names().contains("Smoke Route");
				Polychrome.LOGGER.info("[smoketest] mining routes {}: points={} shown={} next={} saved='{}' loaded='{}' names={}",
						ok ? "PASS" : "FAIL", mr.current().size(), mr.shownCount(), mr.nextForTest(), routeSaved, routeLoaded, mr.names());
				mr.delete("Smoke Route");
				mr.newRoute();
			}
			case 184 -> {
				// 0.5.7: a HOTM menu with two perks and the Reset item
				SimpleContainer hotm = new SimpleContainer(54);
				hotm.setItem(10, orderItem(net.minecraft.world.item.Items.EMERALD, "§aMining Speed", "§7Level 3§8/50", "",
						"§7Grants §a+60 §6⸕ Mining Speed§7.", "", "§7Cost", "§264 Mithril Powder", "", "§eClick to upgrade!"));
				hotm.setItem(11, orderItem(net.minecraft.world.item.Items.EMERALD, "§aQuick Forge", "§7Level 20§8/20", "",
						"§7Decreases the time it takes to forge by §a30%§7.", "", "§a§lMAXED"));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(100, mc.player.getInventory(), hotm),
						mc.player.getInventory(), Component.literal("Heart of the Mountain")));
			}
			case 185 -> {
				HotmModule hm = (HotmModule) ModuleManager.byId("hotm");
				long[] speed = hm.treeForTest().perk("Mining Speed");
				hotmOk = speed != null && speed[0] == 35 && hm.boxForTest().hasContent();
				shoot(mc, "hotm");
				SimpleContainer forge = new SimpleContainer(54);
				forge.setItem(13, skyblockItem(net.minecraft.world.item.Items.IRON_INGOT, 1, "§9Refined Mithril", "REFINED_MITHRIL", null, null));
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(101, mc.player.getInventory(), forge),
						mc.player.getInventory(), Component.literal("The Forge")));
			}
			case 186 -> {
				ForgeHelperModule fh = (ForgeHelperModule) ModuleManager.byId("forge_helper");
				fh.rebuildNowForTest();
				if (fh.overlayForTest() != null) {
					fh.overlayForTest().selectForTest("MITHRIL_PLATE");
				}
			}
			case 187 -> {
				ForgeHelperModule fh = (ForgeHelperModule) ModuleManager.byId("forge_helper");
				fh.rebuildNowForTest();
				var v = fh.overlayForTest();
				if (v != null) {
					v.amount.setValue("2*3");
				}
				shoot(mc, "forge-helper");
				boolean listHidden = dev.senlxng.skyblockmod.itemlist.ItemListOverlay.hiddenOn == mc.gui.screen();
				boolean calc = v != null && dev.senlxng.skyblockmod.ui.Calc.eval(v.amount.getValue()) == 6;
				boolean ok = hotmOk && v != null && v.visible() && listHidden && calc && fh.rowCount() >= 0;
				Polychrome.LOGGER.info("[smoketest] forge + hotm {}: hotm={} quick forge={} helper shown={} rows={} first={} item list hidden={} calc={} left width={}",
						ok ? "PASS" : "FAIL", hotmOk, dev.senlxng.skyblockmod.forge.ForgeFlips.withQuickForge(3600, 20),
						v != null && v.visible(), fh.rowCount(), v == null ? List.of() : v.firstIdsForTest(3), listHidden, calc,
						v == null ? 0 : v.leftWidthForTest());
				forgePartOk = v != null && v.openPartForTest("GOLDEN_PLATE");
			}
			case 188 -> {
				shoot(mc, "forge-part");
				var v = ((ForgeHelperModule) ModuleManager.byId("forge_helper")).overlayForTest();
				forgePartOk &= v != null && "GOLDEN_PLATE".equals(v.currentForTest());
				if (v != null) {
					v.selectForTest("MITHRIL_PLATE");
					v.treeModeForTest(true);
				}
			}
			case 189 -> {
				shoot(mc, "forge-tree");
				var v = ((ForgeHelperModule) ModuleManager.byId("forge_helper")).overlayForTest();
				if (v != null) {
					v.treeModeForTest(false);
				}
				Polychrome.LOGGER.info("[smoketest] forge recipe view {}: clicked into Golden Plate={}", forgePartOk ? "PASS" : "FAIL", forgePartOk);
			}
			case 190 -> {
				// 0.5.10: Slot Locker. Lock hotbar slot 5 (holding a diamond), try to drop / move it, and open a chest to look at the padlock
				var inv = mc.player.getInventory();
				inv.setItem(5, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3));
				inv.setItem(6, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 3));
				dev.senlxng.skyblockmod.utilities.SlotLock.setMask(0);
				if (!dev.senlxng.skyblockmod.utilities.SlotLock.locked(5)) {
					dev.senlxng.skyblockmod.utilities.SlotLock.toggle(5);
				}
				var menu = mc.player.containerMenu;
				int lockedId = -1;
				int freeId = -1;
				for (int i = 0; i < menu.slots.size(); i++) {
					var sl = menu.slots.get(i);
					if (sl.container == inv && sl.getContainerSlot() == 5) {
						lockedId = i;
					} else if (sl.container == inv && sl.getContainerSlot() == 6) {
						freeId = i;
					}
				}
				int before = dev.senlxng.skyblockmod.utilities.SlotLock.blocked;
				var cid = menu.containerId;
				boolean dropBlocked = dev.senlxng.skyblockmod.utilities.SlotLock.blocksInput(cid, lockedId, 1,
						net.minecraft.world.inventory.ContainerInput.THROW, mc.player);
				boolean moveBlocked = dev.senlxng.skyblockmod.utilities.SlotLock.blocksInput(cid, lockedId, 0,
						net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player);
				boolean swapBlocked = dev.senlxng.skyblockmod.utilities.SlotLock.blocksInput(cid, freeId, 5,
						net.minecraft.world.inventory.ContainerInput.SWAP, mc.player);
				boolean freeOk = !dev.senlxng.skyblockmod.utilities.SlotLock.blocksInput(cid, freeId, 1,
						net.minecraft.world.inventory.ContainerInput.THROW, mc.player);
				// The real click path (the mixin): a throw on the locked slot must leave the item where it is
				mc.gameMode.handleContainerInput(cid, lockedId, 1, net.minecraft.world.inventory.ContainerInput.THROW, mc.player);
				boolean kept = inv.getItem(5).getCount() == 3;
				int blockedNow = dev.senlxng.skyblockmod.utilities.SlotLock.blocked - before;
				Polychrome.LOGGER.info("[smoketest] slot lock {}: drop blocked={} shift-click blocked={} swap into locked blocked={} free slot ok={} item kept after real click={} blocked count={}",
						dropBlocked && moveBlocked && swapBlocked && freeOk && kept && blockedNow >= 4 ? "PASS" : "FAIL",
						dropBlocked, moveBlocked, swapBlocked, freeOk, kept, blockedNow);
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(95, inv, new SimpleContainer(27)), inv,
						Component.literal("Test Chest")));
			}
			case 191 -> {
				shoot(mc, "slot-lock");
				mc.gui.setScreen(null);
				dev.senlxng.skyblockmod.utilities.SlotLock.setMask(0);
				mc.player.getInventory().setItem(5, net.minecraft.world.item.ItemStack.EMPTY);
				mc.player.getInventory().setItem(6, net.minecraft.world.item.ItemStack.EMPTY);
			}
			case 192 -> {
				// 0.5.12: walking into a Jade 1 Mineshaft loads the library route; the Routes menu lists it
				MiningRoutesModule mr = (MiningRoutesModule) ModuleManager.byId("mining_routes");
				mr.newRoute();
				mr.setShaftForTest("JADE_1", mc);
				shaftRouteName = mr.current().name;
				shaftRouteSize = mr.current().size();
				var rs = new dev.senlxng.skyblockmod.ui.RoutesScreen(mr);
				mc.gui.setScreen(rs);
			}
			case 193 -> {
				shoot(mc, "routes-menu");
				MiningRoutesModule mr = (MiningRoutesModule) ModuleManager.byId("mining_routes");
				boolean ok = false;
				int rows = -1;
				if (mc.gui.screen() instanceof dev.senlxng.skyblockmod.ui.RoutesScreen rs) {
					rows = rs.rowCountForTest();
					boolean kept = rs.clickForTest("Keep Jade 1") && mr.names().contains("Jade 1")
							&& !mr.current().fromLibrary() && mr.current().size() == 71;
					boolean mineTab = rs.clickForTest("My routes") && rs.rowCountForTest() >= 1;
					mr.delete("Jade 1");
					mr.setShaftForTest(null, mc);
					ok = "Jade 1".equals(shaftRouteName) && shaftRouteSize == 71 && rows == 22 && kept && mineTab;
				}
				Polychrome.LOGGER.info("[smoketest] routes library {}: auto-loaded '{}' ({} points), menu rows={}",
						ok ? "PASS" : "FAIL", shaftRouteName, shaftRouteSize, rows);
				mr.newRoute();
			}
			case 194 -> {
				// 0.5.14: the Rule Hotkeys block editor builds a rule by clicking blocks
				mc.gui.setScreen(null);
				HotkeyRulesModule hk = (HotkeyRulesModule) ModuleManager.byId("hotkey_rules");
				hk.setEnabled(true);
				var hs = new dev.senlxng.skyblockmod.ui.HotkeyRulesScreen(hk, null);
				mc.gui.setScreen(hs);
				hs.newRuleForTest();
				hotkeyBuilt = hs.clickForTest("addcond0") && hs.pickForTest(5) // + "sneaking"
						&& hs.clickForTest("c0.1.not") // -> "not sneaking"
						&& hs.clickForTest("do0.v") && hs.typeForTest("/warp forge")
						&& hs.clickForTest("add-branch")
						&& hs.clickForTest("c1.0.type") && hs.pickForTest(1) // "on island [Hub]"
						&& hs.clickForTest("else.type") && hs.pickForTest(0) // else: send command
						&& hs.clickForTest("else.v") && hs.typeForTest("time set 1234");
			}
			case 195 -> {
				shoot(mc, "hotkey-editor");
				HotkeyRulesModule hk = (HotkeyRulesModule) ModuleManager.byId("hotkey_rules");
				if (mc.gui.screen() instanceof dev.senlxng.skyblockmod.ui.HotkeyRulesScreen hs) {
					hs.toolbarForTest("Run now"); // not on SkyBlock -> "else" -> /time set 1234
				}
			}
			case 196 -> {
				HotkeyRulesModule hk = (HotkeyRulesModule) ModuleManager.byId("hotkey_rules");
				var r = hk.rules().isEmpty() ? null : hk.rules().get(hk.rules().size() - 1);
				long time = mc.level.getOverworldClockTime() % 24000;
				boolean shape = r != null && r.branches.size() == 2
						&& r.branches.get(0).conditions.get(1).not
						&& r.branches.get(0).conditions.get(1).type == dev.senlxng.skyblockmod.hotkey.HotkeyRule.CondType.SNEAKING
						&& r.branches.get(0).action.command().equals("warp forge")
						&& r.branches.get(1).conditions.get(0).value.equals("Hub")
						&& r.otherwise.command().equals("time set 1234");
				boolean ran = time >= 1234 && time < 1300 && hk.lastResult().contains("/time set 1234");
				Polychrome.LOGGER.info("[smoketest] rule hotkeys {}: built={} shape={} ran={} (time {}, '{}')",
						hotkeyBuilt && shape && ran ? "PASS" : "FAIL", hotkeyBuilt, shape, ran, time, hk.lastResult());
				if (r != null) {
					hk.rules().remove(r);
					hk.changed();
				}
				mc.player.connection.sendCommand("time set day");
			}
			case 197 -> {
				// 0.5.15: AH "Same as last" on the auction price sign
				var ah = (dev.senlxng.skyblockmod.module.impl.AuctionPriceModule) ModuleManager.byId("ah_same_price");
				ahSaved = new com.google.gson.JsonObject();
				ah.saveData(ahSaved);
				ah.pricesForTest().load(null, null);
				ahSign(mc, "BIOHAZARD_HELMET", "Biohazard Helmet");
				boolean detected = ah.priceSignOpenForTest();
				boolean emptyAtFirst = ah.labelsForTest().isEmpty();
				ah.typeForTest("1.2m");
				mc.gui.setScreen(null);
				ahSign(mc, "HYPERION", "Hyperion");
				ah.typeForTest("900m");
				mc.gui.setScreen(null);
				boolean remembered = "900000000".equals(ah.pricesForTest().last())
						&& "1200000".equals(ah.pricesForTest().forKind("BIOHAZARD"));
				ahSign(mc, "BIOHAZARD_BOOTS", "Biohazard Boots");
				var labels = ah.labelsForTest();
				ah.pressForTest(1);
				String line = ah.firstLineForTest();
				// A sign that didn't come from the Create Auction menu gets no buttons
				mc.gui.setScreen(new ContainerScreen(ChestMenu.threeRows(96, mc.player.getInventory(), new SimpleContainer(27)),
						mc.player.getInventory(), Component.literal("Auction House")));
				var other = new net.minecraft.world.level.block.entity.SignBlockEntity(mc.player.blockPosition(),
						net.minecraft.world.level.block.Blocks.OAK_SIGN.defaultBlockState());
				other.setLevel(mc.level);
				mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.SignEditScreen(other, net.minecraft.world.level.block.entity.SignTextSlot.FRONT, false));
				boolean otherIgnored = !ah.priceSignOpenForTest();
				ahSign(mc, "BIOHAZARD_BOOTS", "Biohazard Boots");
				ah.pressForTest(0); // the screenshot shows the sign with the price in it
				boolean ok = detected && emptyAtFirst && remembered && otherIgnored
						&& labels.equals(List.of("Same as last: 900,000,000", "Last Biohazard: 1,200,000"))
						&& "1200000".equals(line);
				Polychrome.LOGGER.info("[smoketest] ah same as last {}: detected={} empty at first={} remembered={} other sign ignored={} buttons={} filled='{}'",
						ok ? "PASS" : "FAIL", detected, emptyAtFirst, remembered, otherIgnored, labels, line);
			}
			case 198 -> {
				shoot(mc, "ah-same-as-last");
				var ah = (dev.senlxng.skyblockmod.module.impl.AuctionPriceModule) ModuleManager.byId("ah_same_price");
				mc.gui.setScreen(null);
				ah.loadData(ahSaved);
			}
			case 199 -> {
				// 0.5.16: Mining Mode paints stone and gemstones one flat colour each
				mc.gui.setScreen(null);
				mc.player.connection.sendCommand("execute at @s run fill ^-2 ^ ^4 ^2 ^2 ^4 stone");
				mc.player.connection.sendCommand("execute at @s run setblock ^-1 ^1 ^3 red_stained_glass");
				mc.player.connection.sendCommand("execute at @s run setblock ^ ^ ^3 lime_stained_glass");
				mc.player.connection.sendCommand("execute at @s run setblock ^1 ^1 ^3 light_blue_stained_glass_pane");
				MiningModeModule mm = (MiningModeModule) ModuleManager.byId("mining_mode");
				mm.setTestMode(true);
				mm.setEnabled(true);
			}
			case 200 -> {
				shoot(mc, "mining-mode");
				int on = dev.senlxng.skyblockmod.visuals.FlatBlocks.painted;
				MiningModeModule mm = (MiningModeModule) ModuleManager.byId("mining_mode");
				mm.setEnabled(false); // writes the real pixels back
				int off = dev.senlxng.skyblockmod.visuals.FlatBlocks.painted;
				mm.setTestMode(false);
				Polychrome.LOGGER.info("[smoketest] mining mode {}: painted {} textures, {} after turning it off",
						on == 25 && off == 0 ? "PASS" : "FAIL", on, off);
				mc.player.connection.sendCommand("execute at @s run fill ^-2 ^ ^3 ^2 ^2 ^4 air");
			}
			case 201 -> {
				// 0.5.17: Dark Menus; 0.5.21: the big storage view (all pages on one screen, the open one live)
				StorageModule st = (StorageModule) ModuleManager.byId("storage");
				st.store().put("Ender Chest (3/9)", List.of(new dev.senlxng.skyblockmod.qol.StorageStore.Item("", "Diamond", 64, 9),
						new dev.senlxng.skyblockmod.qol.StorageStore.Item("", "Gold Ingot", 12, 20)), 1, 5, 1);
				st.store().put("Small Backpack (Slot #1)", List.of(new dev.senlxng.skyblockmod.qol.StorageStore.Item("", "Emerald", 3, 9)),
						1, 1, 1);
				SimpleContainer box = new SimpleContainer(54);
				for (int i = 0; i < 9; i++) {
					ItemStack pane = new ItemStack(Items.GLASS_PANE);
					pane.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal(" "));
					box.setItem(i, pane); // Hypixel's top row of glass + page buttons: not storage
				}
				box.setItem(10, new ItemStack(Items.DIAMOND_SWORD));
				box.setItem(11, new ItemStack(Items.ENDER_PEARL, 16));
				ModuleManager.byId("dark_menus").setEnabled(true);
				mc.player.setRemainingFireTicks(200); // No Fire Overlay: burning, but no flames on screen
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(95, mc.player.getInventory(), box),
						mc.player.getInventory(), Component.literal("Ender Chest (2/9)")));
			}
			case 202 -> {
				shoot(mc, "storage-big-view");
				var ov = dev.senlxng.skyblockmod.ui.StorageOverlay.active;
				boolean on = ov != null && ov.screen == mc.gui.screen() && ov.hasOpenPageForTest();
				int pages = dev.senlxng.skyblockmod.ui.StorageOverlay.drawnForTest;
				String place = "no view";
				String cmd = null;
				boolean slotsOk = false;
				boolean clickOk = false;
				if (on) {
					var slots = ov.screen.getMenu().slots;
					var live = slots.get(10);
					var nav = slots.get(0);
					var inv = slots.get(54); // first row of your inventory
					slotsOk = live.x > 0 && live.x < mc.gui.screen().width && live.y > 0 && nav.x < -1000
							&& inv.y > mc.gui.screen().height / 2;
					int[] c = ov.otherPageCentreForTest();
					cmd = c == null ? null : ov.commandAt(c[0], c[1]);
					clickOk = c != null && ov.insidePanels(c[0], c[1]) && ("enderchest 3".equals(cmd) || "backpack 1".equals(cmd));
					place = "live " + live.x + "," + live.y + " nav " + nav.x + " inv " + inv.x + "," + inv.y;
					dev.senlxng.skyblockmod.ui.StorageOverlay.searchForTest("sword");
				}
				int fire = dev.senlxng.skyblockmod.utilities.NoFire.skipped;
				bigViewOk = on && pages == 3 && slotsOk && clickOk && fire > 0;
				bigViewResult = "pages=" + pages + " " + place + " click->" + cmd + " fire overlays skipped=" + fire;
			}
			case 203 -> {
				shoot(mc, "storage-big-view-search");
				dev.senlxng.skyblockmod.ui.StorageOverlay.searchForTest("");
				mc.player.clearFire();
				int dark = dev.senlxng.skyblockmod.visuals.DarkMenus.paintedCount();
				boolean labels = dev.senlxng.skyblockmod.visuals.DarkMenus.on;
				ModuleManager.byId("dark_menus").setEnabled(false);
				int off = dev.senlxng.skyblockmod.visuals.DarkMenus.paintedCount();
				boolean ok = dark >= 20 && labels && off == 0 && !dev.senlxng.skyblockmod.visuals.DarkMenus.on;
				Polychrome.LOGGER.info("[smoketest] dark menus {}: {} menu pictures dark, {} after off", ok ? "PASS" : "FAIL", dark, off);
				Polychrome.LOGGER.info("[smoketest] big storage view + no fire overlay {}: {}", bigViewOk ? "PASS" : "FAIL", bigViewResult);
				mc.gui.setScreen(null);
				StorageModule st = (StorageModule) ModuleManager.byId("storage");
				st.store().remove("Ender Chest (2/9)");
				st.store().remove("Ender Chest (3/9)");
				st.store().remove("Small Backpack (Slot #1)");
				// 0.5.17: half-step GUI scale (1.5 fits the test window; 2.5 needs a bigger one)
				var gs = (dev.senlxng.skyblockmod.module.impl.GuiScaleModule) ModuleManager.byId("gui_scale");
				gs.setScaleForTest(1.5);
				gs.setEnabled(true);
			}
			case 204 -> {
				var w = mc.getWindow();
				double applied = dev.senlxng.skyblockmod.utilities.GuiScale.applied;
				int sw = w.getGuiScaledWidth();
				int expect = (int) Math.ceil(w.getWidth() / 1.5 - 1e-9);
				mc.gui.setScreen(new dev.senlxng.skyblockmod.ui.StorageScreen((StorageModule) ModuleManager.byId("storage")));
				gsResult = applied + " " + sw + " " + expect;
				gsOk = applied == 1.5 && sw == expect && w.getGuiScale() == 2;
			}
			case 205 -> {
				shoot(mc, "gui-scale-1.5");
				var gs = (dev.senlxng.skyblockmod.module.impl.GuiScaleModule) ModuleManager.byId("gui_scale");
				gs.setEnabled(false);
				gs.setScaleForTest(2.5);
				var w = mc.getWindow();
				boolean back = !dev.senlxng.skyblockmod.utilities.GuiScale.active()
						&& w.getGuiScaledWidth() == (int) Math.ceil(w.getWidth() / (double) w.getGuiScale() - 1e-9);
				Polychrome.LOGGER.info("[smoketest] gui scale {}: scale/width/expected {} then back to whole scale {}",
						gsOk && back ? "PASS" : "FAIL", gsResult, back);
				mc.gui.setScreen(null);
			}
			case 206 -> {
				// 0.5.18: Chat Copy puts a copy button beside each chat message
				mc.gui.hud.getChat().clearMessages(false);
				Component msg = Component.literal("Party > Steve: meet at x 12 y 70 z -30").withStyle(net.minecraft.ChatFormatting.BLUE);
				Component shown = dev.senlxng.skyblockmod.module.ModuleManager.formatGameMessage(msg, false);
				Component divider = Component.literal("----------------------");
				Component dividerShown = dev.senlxng.skyblockmod.module.ModuleManager.formatGameMessage(divider, false);
				List<net.minecraft.network.chat.ClickEvent> clicks = new ArrayList<>();
				collectClicks(shown, clicks);
				String copied = null;
				String hideCmd = null;
				for (var click : clicks) {
					if (click instanceof net.minecraft.network.chat.ClickEvent.CopyToClipboard c) {
						copied = c.value();
					} else if (click instanceof net.minecraft.network.chat.ClickEvent.RunCommand r) {
						hideCmd = r.command();
					}
				}
				chatCopyOk = "Party > Steve: meet at x 12 y 70 z -30".equals(copied) && dividerShown == divider
						&& dev.senlxng.skyblockmod.module.ModuleManager.formatGameMessage(msg, true) == msg;
				// 0.5.19: the ✖ button hides this message and every one like it (other numbers), undo shows them again
				Component similar = Component.literal("Party > Steve: meet at x 1,500 y 64 z -7");
				Component other = Component.literal("Party > Steve: see you soon");
				boolean hidOk = false;
				if (hideCmd != null && hideCmd.startsWith("/polychrome filter hide ")) {
					int before = ((ChatModule) ModuleManager.byId("chat")).rules().size();
					mc.player.connection.sendUnattendedCommand(hideCmd.substring(1), null);
					hideRules = ((ChatModule) ModuleManager.byId("chat")).rules().size() - before;
					boolean hidden = !dev.senlxng.skyblockmod.module.ModuleManager.allowGameMessage(similar, false);
					boolean kept = dev.senlxng.skyblockmod.module.ModuleManager.allowGameMessage(other, false);
					mc.player.connection.sendUnattendedCommand("polychrome filter undo", null);
					boolean back = dev.senlxng.skyblockmod.module.ModuleManager.allowGameMessage(similar, false);
					hidOk = hidden && kept && back;
				}
				ChatModule chatM = (ChatModule) ModuleManager.byId("chat");
				chatM.setRepeatsForTest(1);
				boolean firstShown = dev.senlxng.skyblockmod.module.ModuleManager.allowGameMessage(Component.literal("This chest is locked!"), false);
				boolean againHidden = !dev.senlxng.skyblockmod.module.ModuleManager.allowGameMessage(Component.literal("This chest is locked!"), false);
				chatM.setRepeatsForTest(0);
				chatCopyOk &= hidOk && firstShown && againHidden;
				chatCopyResult = copied + "' hide=" + hideCmd + " like-this=" + hidOk + " (rules +" + hideRules + ")" + " repeats=" + (firstShown && againHidden) + " '";
				mc.gui.hud.getChat().addServerSystemMessage(dividerShown);
				mc.gui.hud.getChat().addServerSystemMessage(shown);
				mc.gui.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false));
			}
			case 207 -> {
				shoot(mc, "chat-copy");
				Polychrome.LOGGER.info("[smoketest] chat buttons {}: copy button copies '{}', none on dividers or the action bar",
						chatCopyOk ? "PASS" : "FAIL", chatCopyResult);
				mc.gui.setScreen(null);
				mc.gui.hud.getChat().clearMessages(false);
			}
			case 208 -> {
				// 0.5.20: the updater reads the build folder; the dev game never swaps jars
				var r = dev.senlxng.skyblockmod.update.Updater.check();
				boolean devJar = dev.senlxng.skyblockmod.update.Updater.runningJar() == null;
				boolean ok = devJar && (r.status() == dev.senlxng.skyblockmod.update.Updater.Status.UP_TO_DATE
						|| r.status() == dev.senlxng.skyblockmod.update.Updater.Status.DEV)
						&& r.current().equals(dev.senlxng.skyblockmod.update.Updater.currentVersion());
				Polychrome.LOGGER.info("[smoketest] updater {}: running {} newest build {} -> {}",
						ok ? "PASS" : "FAIL", r.current(), r.newest(), r.status());
				// 0.5.23: Profile Viewer with a pretend lookup, and Player Interactions in test mode
				var pv = dev.senlxng.skyblockmod.module.impl.ProfileViewerModule.get();
				var e = pv.putForTest("SmokeBob", "abc", "{\"profiles\":[{\"profile_id\":\"p\",\"cute_name\":\"Kiwi\",\"selected\":true,"
						+ "\"banking\":{\"balance\":2000000},\"members\":{\"abc\":{\"player_data\":{\"experience\":{\"SKILL_MINING\":5000000}},"
						+ "\"currencies\":{\"coin_purse\":12345},\"slayer\":{\"slayer_bosses\":{\"zombie\":{\"xp\":5000}}},"
						+ "\"collection\":{\"WHEAT\":1200},\"bestiary\":{\"kills\":{\"zombie_1\":5}},"
						+ "\"pets_data\":{\"pets\":[{\"type\":\"BEE\",\"tier\":\"EPIC\",\"exp\":1000000,\"active\":true}]}}}}]}");
				pv.setTestMode(true);
				pv.clickedForTest("SmokeBob");
				var pis = new dev.senlxng.skyblockmod.ui.PlayerInteractionsScreen(pv, "SmokeBob", null);
				mc.gui.setScreen(pis);
				boolean pressed = pis.pressForTest("Party invite") && pis.pressForTest("Copy name");
				var ps = new dev.senlxng.skyblockmod.ui.ProfileScreen(pv, pv.lookup("smokebob", false));
				mc.gui.setScreen(ps);
				// 0.5.25: Metal Detector solver from four readings on one floor, then one a step up
				var md = (dev.senlxng.skyblockmod.module.impl.MetalDetectorModule) ModuleManager.byId("metal_detector");
				double[][] spots = {{500.3, 65, 490.2}, {508.8, 65, 492.1}, {503.1, 65, 505.7}, {497.6, 65, 500.4}, {502, 67.2, 497}, {506, 66.25, 495}};
				for (double[] sp : spots) {
					double dd = Math.sqrt(Math.pow(sp[0] - 512.5, 2) + Math.pow(sp[1] - 60.5, 2) + Math.pow(sp[2] - 498.5, 2));
					md.reading(sp[0], sp[1], sp[2], Math.round(dd * 10) / 10.0);
				}
				var mr = md.solverForTest().result();
				boolean wpOk = dev.senlxng.skyblockmod.waypoint.WaypointService.all().stream()
						.anyMatch(w -> w.source.equals("metal_detector") && w.x == 512 && w.z == 498);
				Polychrome.LOGGER.info("[smoketest] metal detector {}: {} at {} {} {}",
						mr.status() == dev.senlxng.skyblockmod.mining.MetalDetector.Status.FOUND && wpOk ? "PASS" : "FAIL",
						mr.status(), mr.x(), mr.y(), mr.z());
				md.solverForTest().clear();
				dev.senlxng.skyblockmod.waypoint.WaypointService.removeSource("metal_detector");
				// 0.5.24: Compare page against a pretend "you"
				var me = pv.putForTest(mc.getUser().getName(), "abc", "{\"profiles\":[{\"profile_id\":\"p\",\"cute_name\":\"Kiwi\",\"selected\":true,"
						+ "\"members\":{\"abc\":{\"player_data\":{\"experience\":{\"SKILL_MINING\":100}},\"currencies\":{\"coin_purse\":5}}}}]}");
				var diffs = dev.senlxng.skyblockmod.profile.ProfileCompare.compare(me.data, e.data, id -> Double.NaN);
				boolean cmpOk = !diffs.isEmpty() && diffs.stream().anyMatch(x -> x.label().equals("Mining") && x.theyAreAhead());
				Polychrome.LOGGER.info("[smoketest] profile compare {}: {} differences, first {}", cmpOk ? "PASS" : "FAIL",
						diffs.size(), diffs.isEmpty() ? null : diffs.get(0).label());
				ps.tabForTest(dev.senlxng.skyblockmod.ui.ProfileScreen.COMPARE_TAB);
				boolean pvOk = pressed && pv.sentForTest().equals(List.of("p invite SmokeBob"))
						&& "SmokeBob".equals(mc.keyboardHandler.getClipboard()) && ps.entryForTest() == e
						&& e.data != null && "Kiwi".equals(e.data.profile.cuteName()) && e.data.purse == 12345
						&& e.data.collections.get("WHEAT") == 1200L && e.data.bestiaryTotal == 5;
				pv.setTestMode(false);
				Polychrome.LOGGER.info("[smoketest] profile viewer {}: sent {} profile {}", pvOk ? "PASS" : "FAIL",
						pv.sentForTest(), e.data == null ? null : e.data.profile);
			}
			case 209 -> {
				shoot(mc, "profile-viewer-compare");
				mc.gui.setScreen(null);
				// 0.5.32: tiny copies of the Ice Path, Boulder and Water Board rooms, all facing north
				PuzzleSolversModule ps = (PuzzleSolversModule) ModuleManager.byId("puzzle_solvers");
				ps.setTestMode(true);
				BlockPos p = mc.player.blockPosition();
				roomX = p.getX() + 60;
				roomY = p.getY();
				roomZ = p.getZ();
				mc.player.connection.sendCommand("tp @s " + (roomX + 0.5) + " " + roomY + " " + (roomZ - 3.5) + " 180 30");
			}
			case 210 -> {
				// Build once the chunks there are loaded
				int x = roomX;
				int y = roomY;
				int z = roomZ;
				int kx = x - 22; // boulder chest
				int wx = x + 20; // water chest
				var c = mc.player.connection;
				c.sendCommand("fill " + (x - 9) + " " + y + " " + (z - 5) + " " + (x + 9) + " " + (y + 3) + " " + (z + 21) + " air");
				c.sendCommand("fill " + (kx - 11) + " " + y + " " + (z - 1) + " " + (kx + 11) + " " + (y + 3) + " " + (z + 22) + " air");
				c.sendCommand("fill " + (wx - 6) + " " + (y - 2) + " " + (z - 2) + " " + (wx + 6) + " " + (y + 6) + " " + (z + 13) + " air");
				c.sendCommand("fill " + (wx - 2) + " " + (y + 20) + " " + (z + 6) + " " + (wx + 2) + " " + (y + 27) + " " + (z + 10) + " air");
				// Ice Path: chest on packed ice, hopper two up, stone bricks north; 17x17 ice floor behind it,
				// one wall so the silverfish stops on the gate (col 9, row 0); silverfish in the far corner
				c.sendCommand("fill " + (x - 8) + " " + (y - 1) + " " + (z + 4) + " " + (x + 8) + " " + (y - 1) + " " + (z + 20) + " packed_ice");
				c.sendCommand("setblock " + x + " " + (y - 1) + " " + z + " packed_ice");
				c.sendCommand("setblock " + x + " " + y + " " + z + " chest[facing=south]");
				c.sendCommand("setblock " + x + " " + (y + 2) + " " + z + " hopper");
				c.sendCommand("setblock " + x + " " + y + " " + (z - 1) + " stone_bricks");
				c.sendCommand("setblock " + (x + 2) + " " + y + " " + (z + 4) + " stone");
				c.sendCommand("summon silverfish " + (x - 7.5) + " " + y + " " + (z + 12.5)
						+ " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Invulnerable:1b,Tags:[\"pcroom\"]}");
				// Boulder: chest on stone bricks, barrier three up, terracotta north; boxes (one block each)
				// row 0 "...B...", row 1 "BB..BBB"
				c.sendCommand("setblock " + kx + " " + (y - 1) + " " + z + " stone_bricks");
				c.sendCommand("setblock " + kx + " " + y + " " + z + " chest[facing=south]");
				c.sendCommand("setblock " + kx + " " + (y + 3) + " " + z + " barrier");
				c.sendCommand("setblock " + kx + " " + y + " " + (z - 1) + " white_terracotta");
				for (int[] b : new int[][] {{3, 0}, {0, 1}, {1, 1}, {4, 1}, {5, 1}, {6, 1}}) {
					c.sendCommand("setblock " + (kx - 9 + 3 * b[0]) + " " + y + " " + (z + 5 + 3 * b[1]) + " stone");
				}
				// Water Board: chest on stone, stained glass two up, sticky piston behind and down, stone in front;
				// layout 3 (gold + quartz by the spout); orange and green doors left; quartz + gold levers on
				c.sendCommand("setblock " + wx + " " + (y - 1) + " " + z + " stone");
				c.sendCommand("setblock " + wx + " " + y + " " + z + " chest[facing=south]");
				c.sendCommand("setblock " + wx + " " + (y + 2) + " " + z + " red_stained_glass");
				c.sendCommand("setblock " + wx + " " + (y - 2) + " " + (z + 3) + " sticky_piston");
				c.sendCommand("setblock " + wx + " " + y + " " + (z - 2) + " stone");
				c.sendCommand("setblock " + wx + " " + y + " " + (z + 4) + " orange_wool");
				c.sendCommand("setblock " + wx + " " + y + " " + (z + 6) + " green_wool");
				c.sendCommand("setblock " + wx + " " + (y + 26) + " " + (z + 8) + " piston_head[facing=down]");
				c.sendCommand("setblock " + (wx + 1) + " " + (y + 21) + " " + (z + 8) + " gold_block");
				c.sendCommand("setblock " + (wx - 1) + " " + (y + 22) + " " + (z + 8) + " quartz_block");
				for (int i = 0; i < 6; i++) {
					int lx = wx + (i < 3 ? 5 : -5);
					int lz = z + 2 + 5 * (i % 3);
					c.sendCommand("setblock " + lx + " " + (y + 4) + " " + lz + " stone");
					c.sendCommand("setblock " + lx + " " + (y + 5) + " " + lz + " lever[face=floor,powered=" + (i <= 1) + "]");
				}
				c.sendCommand("tp @s " + (x + 0.5) + " " + y + " " + (z - 3.5) + " 0 30");
			}
			case 211 -> {
				// wait: the rooms are looked for every 2 seconds
			}
			case 212 -> {
				PuzzleSolversModule ps = (PuzzleSolversModule) ModuleManager.byId("puzzle_solvers");
				List<int[]> ice = ps.iceRouteForTest();
				boolean iceOk = ice != null && ice.size() == 3 && ice.get(1)[0] == 0 && ice.get(1)[1] == 0
						&& ice.get(2)[0] == 9 && ice.get(2)[1] == 0;
				boolean boulderOk = List.of(new dev.senlxng.skyblockmod.dungeon.puzzle.Boulder.Push(3, 0, 2)).equals(ps.boulderForTest());
				boolean waterOk = ps.waterLayoutForTest() == 3 && ps.waterColorForTest() == 1 && ps.waterFlipForTest() == 5;
				shoot(mc, "puzzle-rooms");
				Polychrome.LOGGER.info("[smoketest] puzzle rooms {}: {} (ice {} boulder {} water {})",
						iceOk && boulderOk && waterOk ? "PASS" : "FAIL", ps.roomsForTest(), iceOk, boulderOk, waterOk);
				logCosts(mc, "puzzle rooms");
			}
			case 213 -> {
				PuzzleSolversModule ps = (PuzzleSolversModule) ModuleManager.byId("puzzle_solvers");
				mc.player.connection.sendCommand("kill @e[tag=pcroom]");
				ps.setTestMode(false);
			}
			case 214 -> mc.gui.setScreen(new MenuScreen(Category.GENERAL, null));
			case 215 -> {
				// Real input: click each card's on/off switch through the mouse handler, like a player
				StringBuilder res = new StringBuilder();
				boolean ok = mc.gui.screen() instanceof MenuScreen;
				if (ok) {
					MenuScreen ms = (MenuScreen) mc.gui.screen();
					for (int n = 0; n < 3 && ms.cardModule(n) != null; n++) {
						dev.senlxng.skyblockmod.module.Module m = ms.cardModule(n);
						boolean before = m.isEnabled();
						int[] p = ms.toggleSpot(n);
						realClick(mc, p[0], p[1]);
						boolean flipped = m.isEnabled() != before;
						realClick(mc, p[0], p[1]);
						boolean back = m.isEnabled() == before;
						res.append(m.id).append(flipped ? " off/on" : " NO CHANGE").append(back ? "" : " NOT RESTORED").append("; ");
						ok &= flipped && back;
						m.setEnabled(before);
					}
				}
				Polychrome.LOGGER.info("[smoketest] real menu clicks {}: {}", ok ? "PASS" : "FAIL", res);
			}
			case 216 -> {
				ModuleManager.byId("item_list").setEnabled(true);
				mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(97, mc.player.getInventory(), new SimpleContainer(54)),
						mc.player.getInventory(), Component.literal("Chest"))); // like a Hypixel menu (creative inventory has no list)
			}
			case 217 -> {
				// Real input: press O through the keyboard handler while the inventory is open
				ItemListModule il = (ItemListModule) ModuleManager.byId("item_list");
				boolean before = il.listVisible();
				realKey(mc, il.toggleKey());
				boolean flipped = il.listVisible() != before;
				boolean stillOpen = mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
				realKey(mc, il.toggleKey());
				boolean back = il.listVisible() == before;
				Polychrome.LOGGER.info("[smoketest] real O key {}: flipped {} back {} inventory still open {}",
						flipped && back && stillOpen ? "PASS" : "FAIL", flipped, back, stillOpen);
				mc.gui.setScreen(null);
			}
			case 218 -> {
				// Put back every setting the test changed, so runs don't affect each other
				NpcHighlightModule npc = (NpcHighlightModule) ModuleManager.byId("npc_highlight");
				npc.setEnabled(true);
				npc.setSkyblockOnly(true);
				npc.setLabels(false);
				EndVisualsModule end = (EndVisualsModule) ModuleManager.byId("end_visuals");
				end.setEnabled(true);
				end.setAnyEnd(false);
				npc.locations().remove(npc.locations().find("Test Spot", ""));
				// M19: every reader the test went through says it recognised something
				List<String> missing = new ArrayList<>();
				for (var w : new dev.senlxng.skyblockmod.debug.Seen.What[] {
						dev.senlxng.skyblockmod.debug.Seen.What.SCOREBOARD, dev.senlxng.skyblockmod.debug.Seen.What.TAB_LIST,
						dev.senlxng.skyblockmod.debug.Seen.What.OBJECTIVE, dev.senlxng.skyblockmod.debug.Seen.What.SLAYER_QUEST,
						dev.senlxng.skyblockmod.debug.Seen.What.SKILL_XP, dev.senlxng.skyblockmod.debug.Seen.What.ITEM_DATA,
						dev.senlxng.skyblockmod.debug.Seen.What.PRICES, dev.senlxng.skyblockmod.debug.Seen.What.BOSS_BAR,
						dev.senlxng.skyblockmod.debug.Seen.What.SLAYER_TAG, dev.senlxng.skyblockmod.debug.Seen.What.BAZAAR_CHAT,
						dev.senlxng.skyblockmod.debug.Seen.What.BAZAAR_MENU, dev.senlxng.skyblockmod.debug.Seen.What.DUNGEON_MAP,
						dev.senlxng.skyblockmod.debug.Seen.What.DUNGEON_SECRETS, dev.senlxng.skyblockmod.debug.Seen.What.REWARD_CHEST}) {
					if (dev.senlxng.skyblockmod.debug.Seen.ago(w) < 0) {
						missing.add(w.name());
					}
				}
				Polychrome.LOGGER.info("[smoketest] status {}: not seen {}", missing.isEmpty() ? "PASS" : "FAIL", missing);
				// 0.1.1: /poly and /po reach the same sub-commands as /polychrome
				var disp = net.fabricmc.fabric.api.client.command.v2.ClientCommands.getActiveDispatcher();
				boolean aliasOk = disp != null;
				for (String cmd : new String[] {"poly status", "po status", "poly waypoint clear", "po", "polychrome status", "po guide skyblock", "pv", "pv Bob", "po pv Bob", "po compare Bob"}) {
					if (disp != null) {
						var parse = disp.parse(cmd, mc.player.connection.getSuggestionsProvider() instanceof net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource src ? src : null);
						aliasOk &= !parse.getReader().canRead() && parse.getExceptions().isEmpty()
								&& parse.getContext().build(cmd).getLastChild().getCommand() != null;
					}
				}
				Polychrome.LOGGER.info("[smoketest] command aliases {}: /poly and /po parse like /polychrome", aliasOk ? "PASS" : "FAIL");
				Polychrome.LOGGER.info("[smoketest] done");
				mc.stop();
			}
			default -> {
			}
		}
	}

	/** A left click at a GUI point, sent through Minecraft's own mouse handler (press + release). */
	private static void realClick(Minecraft mc, int guiX, int guiY) {
		var w = mc.getWindow();
		double sx = (double) w.getScreenWidth() / w.getGuiScaledWidth();
		double sy = (double) w.getScreenHeight() / w.getGuiScaledHeight();
		try {
			var fx = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
			var fy = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
			fx.setAccessible(true);
			fy.setAccessible(true);
			fx.setDouble(mc.mouseHandler, (guiX + 0.5) * sx);
			fy.setDouble(mc.mouseHandler, (guiY + 0.5) * sy);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		var info = new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0);
		mc.mouseHandler.onButton(mc.getWindow().handle(), info, 1);
		mc.mouseHandler.onButton(mc.getWindow().handle(), info, 0);
	}

	/** A key press + release sent through Minecraft's own keyboard handler. */
	private static void realKey(Minecraft mc, int key) {
		var e = new net.minecraft.client.input.KeyEvent(key, 0, 0);
		mc.keyboardHandler.keyPress(mc.getWindow().handle(), 1, e);
		mc.keyboardHandler.keyPress(mc.getWindow().handle(), 0, e);
	}

	private static com.google.gson.JsonObject ahSaved;
	private static boolean gsOk;
	private static boolean bigViewOk;
	private static String bigViewResult = "";
	private static boolean chatCopyOk;
	private static int hideRules;

	private static void collectClicks(Component c, List<net.minecraft.network.chat.ClickEvent> out) {
		if (c.getStyle().getClickEvent() != null) {
			out.add(c.getStyle().getClickEvent());
		}
		for (Component s : c.getSiblings()) {
			collectClicks(s, out);
		}
	}
	private static String chatCopyResult = "";
	private static String gsResult = "";

	/** Opens a fake "Create BIN Auction" menu selling this item, then its price sign. */
	private static void ahSign(Minecraft mc, String id, String name) {
		SimpleContainer menu = new SimpleContainer(54);
		menu.setItem(13, skyblockItem(Items.LEATHER_HELMET, 1, "§5" + name, id, null, null));
		mc.gui.setScreen(new ContainerScreen(ChestMenu.sixRows(96, mc.player.getInventory(), menu),
				mc.player.getInventory(), Component.literal("Create BIN Auction")));
		var sign = new net.minecraft.world.level.block.entity.SignBlockEntity(mc.player.blockPosition(),
				net.minecraft.world.level.block.Blocks.OAK_SIGN.defaultBlockState());
		sign.setLevel(mc.level);
		mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.SignEditScreen(sign, net.minecraft.world.level.block.entity.SignTextSlot.FRONT, false));
	}

	private static int dianaSlot;
	private static float dianaYaw;
	private static float dianaPitch;
	private static int dianaBefore;

	/** Names of Diana's waypoints, sorted. */
	private static String dianaWaypoints() {
		return dev.senlxng.skyblockmod.waypoint.WaypointService.all().stream()
				.filter(w -> w.source.equals(DianaModule.SOURCE)).map(w -> w.name).sorted().toList().toString();
	}

	/** One particle packet handed to the game as if the server sent it (nothing leaves the game). */
	private static void dianaPacket(Minecraft mc, net.minecraft.core.particles.ParticleOptions type, double x, double y, double z,
			int count, float speed, float side, float up) {
		mc.getConnection().handleParticleEvent(new net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket(
				type, true, true, x, y, z, side, up, side, speed, count));
	}

	/** The first {@code send} of {@code total} steps of a spade trail from your eyes to x, y, z. */
	private static void dianaTrail(Minecraft mc, double x, double y, double z, int send, int total) {
		var eye = mc.player.getEyePosition();
		var look = mc.player.getLookAngle();
		double[] p0 = {eye.x, eye.y, eye.z};
		double[] p1 = {eye.x + 4 * look.x, eye.y + 4 * look.y + 3, eye.z + 4 * look.z};
		double[] p2 = {x - 3, y + 6, z};
		double[] p3 = {x, y, z};
		for (int i = 0; i < send; i++) {
			double t = i / (double) total;
			double[] p = new double[3];
			for (int k = 0; k < 3; k++) {
				p[k] = (1 - t) * (1 - t) * (1 - t) * p0[k] + 3 * (1 - t) * (1 - t) * t * p1[k]
						+ 3 * (1 - t) * t * t * p2[k] + t * t * t * p3[k];
			}
			dianaPacket(mc, net.minecraft.core.particles.ParticleTypes.DRIPPING_LAVA, p[0], p[1], p[2], 2, -0.5f, 0, 0);
		}
	}

	/** 0.5.11: auto-share, with every message only recorded (test mode), never sent. */
	private static void checkAutoShare(Minecraft mc, dev.senlxng.skyblockmod.module.impl.PartyAlertsModule pa) {
		var sent = pa.sentForTest();
		boolean wasOn = pa.autoShareForTest();
		var party = ((dev.senlxng.skyblockmod.module.impl.PartyModule) ModuleManager.byId("party")).party();
		party.clear();
		dev.senlxng.skyblockmod.events.DianaState.EVENT.reset();
		ModuleManager.allowGameMessage(Component.literal("§eYou dug out a Griffin Burrow! §7(1/4)"), false);
		pa.setAutoShareForTest(false);
		int start = sent.size();
		ModuleManager.allowGameMessage(Component.literal("§c§lUh oh! §r§eYou dug out a §r§2Sphinx§r§e!"), false);
		int off = sent.size() - start;
		pa.setAutoShareForTest(true);
		ModuleManager.allowGameMessage(Component.literal("§c§lOi! §r§eYou dug out a §r§2Manticore§r§e!"), false);
		int alone = sent.size() - start;
		String key = pa.shareDug(mc); // the one-press share still works for that one
		ModuleManager.allowGameMessage(Component.literal("§9Party §8> §aAmy§f: hi"), false); // now we know of a party
		int before = sent.size();
		ModuleManager.allowGameMessage(Component.literal("§2Guild > §aBob§f: Uh oh! You dug out a Minos Inquisitor!"), false);
		ModuleManager.allowGameMessage(Component.literal("§9Party §8> §aAmy§f: x: 1, y: 70, z: 2 Minos Inquisitor"), false);
		ModuleManager.allowGameMessage(Component.literal("§c§lUh oh! §r§eYou dug out a §r§2Minos Champion§r§e!"), false);
		int others = sent.size() - before;
		ModuleManager.allowGameMessage(Component.literal("§c§lUh oh! §r§eYou dug out a §r§2King Minos§r§e!"), false);
		ModuleManager.allowGameMessage(Component.literal("§c§lUh oh! §r§eYou dug out a §r§2King Minos§r§e!"), false);
		ModuleManager.allowGameMessage(Component.literal("§6§lRARE DROP! §9Chimera I §b(+250% ✯ Magic Find)"), false);
		int mine = sent.size() - before;
		String last = sent.isEmpty() ? "" : sent.get(sent.size() - 1);
		String again = pa.shareDug(mc); // already sent: the key doesn't send it twice
		pa.setAutoShareForTest(wasOn);
		party.clear();
		dev.senlxng.skyblockmod.events.DianaState.EVENT.reset();
		dev.senlxng.skyblockmod.waypoint.WaypointService.removeSource(
				dev.senlxng.skyblockmod.module.impl.PartyAlertsModule.SOURCE);
		boolean ok = !wasOn && off == 0 && alone == 0 && key != null && key.endsWith(" Manticore") && others == 0 && mine == 1
				&& last.startsWith("pc x: ") && last.endsWith(" King Minos") && again == null;
		Polychrome.LOGGER.info("[smoketest] diana auto-share {}: off by default={} sent while off={} without a party={} key='{}'"
				+ " others' or common finds={} own rare find={} '{}' key after that='{}'", ok ? "PASS" : "FAIL", !wasOn, off, alone,
				key, others, mine, last, again);
	}

	/** Builds a scoreboard + tab list the way Hypixel does and checks what Polychrome reads. */
	private static void checkContext() {
		Scoreboard sb = new Scoreboard();
		fillSidebar(sb);
		checkContextWith(sb);
	}

	/** Puts a Hypixel-style SkyBlock sidebar on {@code sb}: team prefix + hidden emoji name + suffix per line. */
	private static Objective fillSidebar(Scoreboard sb) {
		Objective obj = sb.addObjective("sidebar", ObjectiveCriteria.DUMMY, Component.literal("§e§lSKYBLOCK CO-OP"),
				ObjectiveCriteria.RenderType.INTEGER, true, null);
		sb.setDisplayObjective(DisplaySlot.SIDEBAR, obj);
		// Each line = team prefix + hidden player name (emoji) + team suffix, like Hypixel
		String[][] lines = {
				{"§707/31/26 §8m45", "§8🎂", "CD"},
				{"§7 ", "§7👾", ""},
				{" Late Summer", "§a🌠", " 24th"},
				{" §79:40pm", "§b🔮", " §e☀"},
				{" §7⏣ §bVil", "§b🍭", "lage"},
				{"", "§1🐍", ""},
				{"Purse: §61,2", "§6⚽", "34,567 §e(+12)"},
				{"Bits: §b1,23", "§b👽", "4"},
				{"", "§2🎉", ""},
				{"Objective", "§3🎁", ""},
				{"§eTalk to the ", "§e👹", "Banker"},
				{"", "§4🏀", ""},
				{"Slayer Quest", "§6🍩", ""},
				{"§cRevenant Horror I", "§7🎈", ""},
				{"§c(12§7/§c100) ", "§c🎀", "§7Combat XP"},
				{"", "§9🎃", ""},
				{"§ewww.hyp", "§e🍫", "ixel.net"},
		};
		for (int i = 0; i < lines.length; i++) {
			String owner = lines[i][1];
			PlayerTeam team = sb.addPlayerTeam("line_" + i);
			team.setPlayerPrefix(Component.literal(lines[i][0]));
			team.setPlayerSuffix(Component.literal(lines[i][2]));
			sb.addPlayerToTeam(owner, team);
			sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly(owner), obj).set(lines.length - i);
		}
		return obj;
	}

	private static void checkContextWith(Scoreboard sb) {
		String[] tabLines = {"§b§lInfo", "§b§lArea: §7Hub", " Server: §8mini45CD",
				"§e§lAccount Info", " Profile: §aApple ♲", " SB Level: §8[§b234§8] §f12§7/§b100 XP"};
		List<PlayerInfo> tab = new ArrayList<>();
		for (int i = 0; i < tabLines.length; i++) {
			PlayerInfo p = new PlayerInfo(new GameProfile(UUID.randomUUID(), "!A-" + (char) ('a' + i)), false);
			p.setTabListDisplayName(Component.literal(tabLines[i]));
			tab.add(p);
		}

		SkyblockContext.update(sb, tab);

		boolean ok = SkyblockContext.onSkyblock()
				&& SkyblockContext.coop()
				&& SkyblockContext.island() == Island.HUB
				&& "Village".equals(SkyblockContext.zone())
				&& SkyblockContext.purse() == 1_234_567
				&& SkyblockContext.bits() == 1_234
				&& "Apple".equals(SkyblockContext.profile())
				&& "mini45CD".equals(SkyblockContext.server())
				&& SkyblockContext.sbLevel() == 234
				&& "Late Summer 24th".equals(SkyblockContext.date())
				&& "Talk to the Banker".equals(SkyblockContext.objective());
		Polychrome.LOGGER.info("[smoketest] context {}: island={} zone={} purse={} bits={} profile={} server={} level={} date={} objective={}",
				ok ? "PASS" : "FAIL", SkyblockContext.island(), SkyblockContext.zone(), SkyblockContext.purse(),
				SkyblockContext.bits(), SkyblockContext.profile(), SkyblockContext.server(), SkyblockContext.sbLevel(),
				SkyblockContext.date(), SkyblockContext.objective());
	}

	/**
	 * Checks the price lines for a few SkyBlock items with the live prices. Items can't be
	 * created before a world is loaded in 26.2, so this goes through the same price keys the
	 * tooltip code builds from an item's custom data.
	 */
	private static List<Component> checkPrices() {
		ItemPricesModule prices = (ItemPricesModule) ModuleManager.byId("item_prices");
		PriceKeys[] keys = {
				PriceKeys.build("ENCHANTED_DIAMOND", null, null, -1, null, 0, null, 0),
				PriceKeys.build("HYPERION", null, null, -1, null, 0, null, 0),
				PriceKeys.build("PET", "ENDER_DRAGON", "LEGENDARY", 100, null, 0, null, 0),
				PriceKeys.build("ENCHANTED_BOOK", null, null, -1, "ultimate_wise", 5, null, 0),
		};
		String[] expect = {"Bazaar", "Lowest BIN", "Lowest BIN", "Bazaar"};
		boolean ok = true;
		List<Component> first = null;
		for (int i = 0; i < keys.length; i++) {
			List<Component> lines = prices.linesFor(keys[i], i == 0 ? 64 : 1, false);
			if (first == null) {
				first = lines;
			}
			StringBuilder text = new StringBuilder();
			for (Component c : lines) {
				text.append(c.getString()).append(" | ");
			}
			boolean pass = text.indexOf(expect[i]) >= 0;
			ok &= pass;
			Polychrome.LOGGER.info("[smoketest]   {} {}: {}", pass ? "ok" : "BAD", keys[i].lowestBin(), text);
		}
		List<Component> stack = prices.linesFor(keys[0], 64, true);
		Polychrome.LOGGER.info("[smoketest]   with Shift: {}", stack.isEmpty() ? "" : stack.get(0).getString());
		Polychrome.LOGGER.info("[smoketest] prices {}: {}", ok ? "PASS" : "FAIL", PriceService.describe());
		return first;
	}

	/** Shows a SkyBlock-style tooltip with the price lines, for the screenshot. */
	private static final class TooltipScreen extends Screen {
		private final List<Component> lines = new ArrayList<>();

		TooltipScreen(List<Component> priceLines) {
			super(Component.literal("Tooltip test"));
			lines.add(Component.literal("Enchanted Diamond").withStyle(ChatFormatting.GREEN));
			lines.add(Component.literal("Right-click to view recipes!").withStyle(ChatFormatting.YELLOW));
			lines.add(Component.empty());
			lines.add(Component.literal("UNCOMMON").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
			lines.addAll(priceLines);
		}

		@Override
		public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
			super.extractRenderState(g, mouseX, mouseY, partialTick);
			g.setComponentTooltipForNextFrame(font, lines, width / 2 - 60, height / 2 - 30);
		}
	}

	/** Presses the button whose label has this translation key (like "selectWorld.create"). */
	private static void clickButton(Screen screen, String key) {
		if (screen == null) {
			Polychrome.LOGGER.info("[smoketest] no screen to click '{}' on", key);
			return;
		}
		for (var child : screen.children()) {
			if (child instanceof AbstractWidget w && w.getMessage().getContents() instanceof TranslatableContents t
					&& t.getKey().equals(key)) {
				if (w instanceof net.minecraft.client.gui.components.AbstractButton b) {
					b.onPress(new net.minecraft.client.input.KeyEvent(0, 0, 0)); // 26.3: a synthetic click through the screen no longer reaches the button
					return;
				}
				MouseButtonEvent e = new MouseButtonEvent(w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0,
						new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0));
				screen.mouseClicked(e, false);
				screen.mouseReleased(e);
				return;
			}
		}
		Polychrome.LOGGER.info("[smoketest] button '{}' not found on {}", key, screen.getClass().getSimpleName());
	}

	/** Builds a stack the way Hypixel does: SkyBlock data lives in minecraft:custom_data. */
	private static ItemStack skyblockItem(Item item, int count, String name, String id, String petInfo, CompoundTag enchants) {
		ItemStack stack = new ItemStack(item, count);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		CompoundTag tag = new CompoundTag();
		tag.putString("id", id);
		if (petInfo != null) {
			tag.putString("petInfo", petInfo);
		}
		if (enchants != null) {
			tag.put("enchantments", enchants);
		}
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	/** Real ItemStacks with Hypixel-style custom data, through the real tooltip event. */
	private static void checkRealItems() {
		CompoundTag wise = new CompoundTag();
		wise.putInt("ultimate_wise", 5);
		ItemStack[] stacks = {
				skyblockItem(Items.DIAMOND, 64, "Enchanted Diamond", "ENCHANTED_DIAMOND", null, null),
				skyblockItem(Items.IRON_SWORD, 1, "Hyperion", "HYPERION", null, null),
				skyblockItem(Items.PLAYER_HEAD, 1, "[Lvl 100] Ender Dragon", "PET",
						"{\"type\":\"ENDER_DRAGON\",\"tier\":\"LEGENDARY\",\"exp\":25353230.0}", null),
				skyblockItem(Items.ENCHANTED_BOOK, 1, "Enchanted Book", "ENCHANTED_BOOK", null, wise),
				new ItemStack(Items.STONE, 1),
		};
		String[] expect = {"Bazaar", "Lowest BIN", "Lowest BIN", "Bazaar", null};
		boolean ok = true;
		for (int i = 0; i < stacks.length; i++) {
			List<Component> lines = new ArrayList<>();
			ModuleManager.fireTooltip(stacks[i], lines);
			StringBuilder text = new StringBuilder();
			for (Component c : lines) {
				text.append(c.getString()).append(" | ");
			}
			boolean pass = expect[i] == null ? lines.isEmpty() : text.indexOf(expect[i]) >= 0;
			ok &= pass;
			Polychrome.LOGGER.info("[smoketest]   {} {}: {}", pass ? "ok" : "BAD", stacks[i].getHoverName().getString(), text);
		}
		Polychrome.LOGGER.info("[smoketest] real item prices {}", ok ? "PASS" : "FAIL");
	}

	/** Logs how long each enabled module takes (smoothed), plus the item list panel and FPS. */
	private static void logCosts(Minecraft mc, String phase) {
		StringBuilder sb = new StringBuilder();
		double totalTick = 0;
		double totalFrame = 0;
		for (var m : ModuleManager.all()) {
			if (!m.isEnabled()) {
				continue;
			}
			double t = ModuleManager.tickNanos(m) / 1000.0;
			double r = ModuleManager.renderNanos(m) / 1000.0;
			totalTick += t;
			totalFrame += r;
			sb.append(String.format(java.util.Locale.ROOT, "%s %.1f/%.1f  ", m.id, t, r));
		}
		Polychrome.LOGGER.info("[smoketest] cost ({}), µs per tick/frame: {}| item list panel {} µs/frame | total {} µs/tick, {} µs/frame | {} FPS",
				phase, sb, String.format(java.util.Locale.ROOT, "%.1f", ItemListOverlay.renderNanos / 1000.0),
				String.format(java.util.Locale.ROOT, "%.1f", totalTick), String.format(java.util.Locale.ROOT, "%.1f", totalFrame),
				mc.getFps());
	}

	/** The quest box should show the fake objective, the slayer quest and the chat completion. */
	private static void checkQuests() {
		List<String> lines = ((QuestTrackerModule) ModuleManager.byId("quest_tracker")).currentLines();
		boolean ok = lines.contains("» Talk to the Banker")
				&& lines.contains("Slayer: Revenant Horror I  (12/100) Combat XP")
				&& lines.contains("✔ Visit the Village");
		Polychrome.LOGGER.info("[smoketest] quests {}: {}", ok ? "PASS" : "FAIL", lines);
	}

	/** Banker is in plain view and must be marked; Hidden Guy is behind a wall and must not be. */
	private static void checkNpcs() {
		NpcHighlightModule npc = (NpcHighlightModule) ModuleManager.byId("npc_highlight");
		boolean bankerSeen = false;
		boolean hiddenSeen = false;
		boolean hiddenTracked = false;
		StringBuilder text = new StringBuilder();
		for (int i = 0; i < npc.trackedCount(); i++) {
			String name = npc.trackedName(i);
			boolean v = npc.trackedVisible(i);
			text.append(name).append(v ? " (in sight) " : " (hidden) ");
			if ("Banker".equals(name)) {
				bankerSeen = v;
			}
			if ("Hidden Guy".equals(name)) {
				hiddenTracked = true;
				hiddenSeen = v;
			}
		}
		boolean ok = bankerSeen && hiddenTracked && !hiddenSeen;
		Polychrome.LOGGER.info("[smoketest] npc line of sight {}: {}", ok ? "PASS" : "FAIL", text);
		NpcLocations.Entry spot = npc.locations().find("Test Spot", "");
		Polychrome.LOGGER.info("[smoketest] waypoint command {}", spot != null && spot.waypoint ? "PASS" : "FAIL");
	}

	/** Checks the Skill Tracker box after the fake farming. */
	private static void checkSkill() {
		SkillHudElement hud = (SkillHudElement) ModuleManager.byId("skill_tracker").huds().get(0);
		boolean ok = hud.hasContent() && hud.title.equals("Farming 37") && hud.line3.contains("XP/h")
				&& !hud.line3.startsWith("Measuring") && hud.line4.endsWith(" to 40");
		Polychrome.LOGGER.info("[smoketest] skill {}: '{}' '{}' '{}' '{}' '{}'", ok ? "PASS" : "FAIL",
				hud.title, hud.right, hud.line2, hud.line3, hud.line4);
	}

	/** Drags the Timings box to 3 px right of the screen centre and checks it snapped onto the centre line. */
	private static void checkDrag(Minecraft mc) {
		if (!(mc.gui.screen() instanceof HudEditScreen screen)) {
			Polychrome.LOGGER.info("[smoketest] drag FAIL: edit screen not open");
			return;
		}
		HudElement e = ModuleManager.byId("debug_overlay").huds().get(0);
		boolean preview = !e.hasContent();
		int w = screen.width;
		int h = screen.height;
		int grabX = e.screenX(w, preview) + e.scaledWidth(preview) - 5; // right side: the left may sit under another box
		int grabY = e.screenY(h, preview) + 5;
		int targetX = w / 2 - e.scaledWidth(preview) / 2 + 3;
		int targetY = h / 2 + 4;
		MouseButtonInfo left = new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0);
		screen.mouseClicked(new MouseButtonEvent(grabX, grabY, left), false);
		int dropX = targetX + (grabX - e.screenX(w, preview));
		screen.mouseDragged(new MouseButtonEvent(dropX, targetY + 5, left), 0, 0);
		screen.mouseReleased(new MouseButtonEvent(dropX, targetY + 5, left));
		int centre = e.screenX(w, preview) + e.scaledWidth(preview) / 2;
		boolean ok = Math.abs(centre - w / 2) <= 1;
		Polychrome.LOGGER.info("[smoketest] drag {}: element centre {} vs screen centre {}", ok ? "PASS" : "FAIL", centre, w / 2);
		e.reset();
		ModuleManager.byId("debug_overlay").huds().forEach(HudElement::reset);
		for (var m : dragHidden) {
			m.setEnabled(true);
			m.huds().forEach(HudElement::reset); // test config only: undo any box a failed run dragged
		}
		dragHidden.clear();
	}

	/** Four different blocks on the turned spots of offset (7, 3) around the test room's middle, turned {@code turn}. */
	private static void buildFeatures(Minecraft mc, int turn) {
		String[] blocks = {"emerald_block", "lapis_block", "redstone_block", "iron_block"};
		int[][] spots = {{7, 3}, {-3, 7}, {-7, -3}, {3, -7}};
		for (int k = 0; k < 4; k++) {
			int[] o = spots[(k + turn) % 4];
			mc.player.connection.sendCommand("setblock " + (-185 + o[0]) + " 66 " + (-185 + o[1]) + " " + blocks[k]);
		}
	}

	private static long gardenCounter;
	private static int foragingLabel;
	private static int enchantPairs;
	private static long petT0;
	private static int econSnipes;
	private static int snowBefore;
	private static String routeSaved = "";
	private static boolean hotkeyBuilt;
	private static String shaftRouteName = "";
	private static int shaftRouteSize;
	private static boolean hotmOk;
	private static boolean forgePartOk;
	private static String routeLoaded = "";
	private static double dianaX;
	private static int qolFinder;
	private static int qolTab;
	private static String qolCooldown = "";
	private static int puzX;
	private static int roomX;
	private static int roomY;
	private static int roomZ;
	private static int glossFrames;
	private static boolean partyMenuButton;
	private static boolean partyPressed;
	private static int partyAlertsBefore;
	private static boolean partyBeacon;
	private static String partyWaypoints = "";
	private static boolean partyOk1;
	private static String partyStep1 = "";
	private static net.minecraft.world.entity.Entity partyZombie;
	private static int puzY;
	private static int puzZ;
	private static String puzResult = "";
	private static boolean motionBobBefore;
	private static Double motionTiltBefore;
	private static double dianaY;
	private static double dianaZ;
	private static int kuudraProfitsBefore;
	private static String econTrade = "";
	private static List<String> econNetWorth = List.of();
	private static int petScore;
	private static List<String> petGain = List.of();
	private static com.google.gson.JsonObject petScoreBefore;

	/** The tab list's Pet widget with this much XP into level 87 (Legendary needs 726,700). */
	private static void setPetTab(double xp) {
		SkyblockContext.setTabForTest("§e§lPet:", " §7[Lvl 87] §6Ender Dragon",
				" §e" + String.format(java.util.Locale.ROOT, "%,.1f", xp) + "§6/§e726,700 XP §6(1.7%)");
	}

	/** A rune (id RUNE) or gear with a rune applied: custom_data runes = {type: level}. */
	private static ItemStack runeItem(String id, String type, int level) {
		ItemStack stack = skyblockItem(net.minecraft.world.item.Items.PLAYER_HEAD, 1, "§d" + type + " Rune", id, null, null);
		CompoundTag tag = stack.get(DataComponents.CUSTOM_DATA).copyTag();
		CompoundTag runes = new CompoundTag();
		runes.putInt(type, level);
		tag.put("runes", runes);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}
	private static SimpleContainer chronoBox;
	private static long miningPowder;
	private static boolean miningGoblinDone;
	private static int tooltipLines;
	private static net.minecraft.core.BlockPos chestPos = net.minecraft.core.BlockPos.ZERO;
	private static boolean cooldownHidden;
	private static boolean etherValid;
	private static int[] etherHit = new int[3];
	private static String etherText = "";

	private static void setMiningTab() {
		SkyblockContext.setTabForTest("§b§lArea: §7Crystal Hollows", " Server: §8mini45CD", " Profile: §aApple",
				"§9§lCommissions:", " §fGoblin Slayer: " + (miningGoblinDone ? "§aDONE" : "§e45%"), " §fJade Crystal Hunter: §aDONE",
				"§9§lPowders:", " Mithril: §2" + miningPowder, " Gemstone: §d" + (miningPowder / 20));
	}

	/** A test sidebar: one team per line, named prefix_i. */
	private static Objective testSidebar(Scoreboard sb, String prefix, String[] lines) {
		Objective obj = sb.addObjective(prefix, ObjectiveCriteria.DUMMY, Component.literal("§e§lSKYBLOCK"),
				ObjectiveCriteria.RenderType.INTEGER, true, null);
		sb.setDisplayObjective(DisplaySlot.SIDEBAR, obj);
		String[] hidden = {"§8🎂", "§7👾", "§a🌠", "§b🔮", "§1🐍", "§6⚽", "§2🎉", "§3🎁", "§e👹", "§4🏀", "§6🍩", "§7🎈", "§c🎀"};
		for (int i = 0; i < lines.length; i++) {
			PlayerTeam team = sb.addPlayerTeam(prefix + "_" + i);
			team.setPlayerPrefix(Component.literal(lines[i]));
			sb.addPlayerToTeam(hidden[i], team);
			sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly(hidden[i]), obj).set(lines.length - i);
		}
		return obj;
	}

	/** A Garden sidebar during a Jacob's contest, standing in plot 5 with 2 pests. */
	private static Objective gardenSidebar(Scoreboard sb) {
		Objective obj = sb.addObjective("garden", ObjectiveCriteria.DUMMY, Component.literal("§e§lSKYBLOCK"),
				ObjectiveCriteria.RenderType.INTEGER, true, null);
		sb.setDisplayObjective(DisplaySlot.SIDEBAR, obj);
		String[] lines = {"§707/31/26 §8m45CD", " ", " Late Summer 24th", " §7⏣ §aPlot §7- §b5 §4§lൠ§7 x2", "  ",
				"Purse: §61,234,567", "   ", "§eJacob's Contest", "§e○ §fWheat §a18m17s", " Collected §e123,456",
				" §6GOLD §fwith §e123,456", "    ", "§ewww.hypixel.net"};
		String[] hidden = {"§8🎂", "§7👾", "§a🌠", "§b🔮", "§1🐍", "§6⚽", "§2🎉", "§3🎁", "§e👹", "§4🏀", "§6🍩", "§7🎈", "§c🎀"};
		for (int i = 0; i < lines.length; i++) {
			PlayerTeam team = sb.addPlayerTeam("garden_" + i);
			team.setPlayerPrefix(Component.literal(lines[i]));
			sb.addPlayerToTeam(hidden[i], team);
			sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly(hidden[i]), obj).set(lines.length - i);
		}
		return obj;
	}

	/** A Wheat hoe whose counter says {@code crops}, with fortune lines and two enchants. */
	private static ItemStack testHoe(long crops) {
		ItemStack stack = new ItemStack(net.minecraft.world.item.Items.DIAMOND_HOE);
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "THEORETICAL_HOE_WHEAT_3");
		tag.putString("uuid", "polychrome-test");
		tag.putLong("mined_crops", crops);
		CompoundTag ench = new CompoundTag();
		ench.putInt("harvesting", 5);
		ench.putInt("turbo_wheat", 2);
		tag.put("enchantments", ench);
		stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
		stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("§5Euclid's Wheat Hoe Tier 3"));
		stack.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
				Component.literal("§7Farming Fortune: §a+45"), Component.literal("§7Wheat Fortune: §a+25"),
				Component.literal("§7Counter: §e" + crops + " Wheat"))));
		return stack;
	}

	/** A menu item with a name and lore lines (for the fake Manage Orders menu). */
	private static ItemStack orderItem(net.minecraft.world.item.Item item, String name, String... lore) {
		ItemStack stack = new ItemStack(item);
		stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal(name));
		List<Component> lines = new ArrayList<>();
		for (String l : lore) {
			lines.add(Component.literal(l));
		}
		stack.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lines));
		return stack;
	}

	/** A sword carrying Hypixel-style item data (id, enchant levels, lore), for Item Info. */
	private static ItemStack testSword() {
		ItemStack stack = new ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "HYPERION");
		CompoundTag ench = new CompoundTag();
		ench.putInt("ultimate_wise", 5);
		ench.putInt("sharpness", 7);
		ench.putInt("ender_slayer", 6);
		tag.put("enchantments", ench);
		stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
		stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Heroic Hyperion").withStyle(ChatFormatting.GOLD));
		List<Component> lore = new ArrayList<>();
		for (String line : new String[] {"§7Gear Score: §d615", "§7Damage: §c+260 §e(+20)", "§7Strength: §c+150",
				"§7Intelligence: §a+350", "", "§d§lUltimate Wise V", "", "§6§l§ka§r §6§lLEGENDARY DUNGEON SWORD §6§l§ka"}) {
			lore.add(Component.literal(line));
		}
		stack.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
		return stack;
	}

	private static void shoot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "polychrome-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
				msg -> Polychrome.LOGGER.info("[smoketest] {}", msg.getString()));
	}
}
