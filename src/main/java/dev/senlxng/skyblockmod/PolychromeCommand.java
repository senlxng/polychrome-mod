package dev.senlxng.skyblockmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.senlxng.skyblockmod.debug.Seen;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.impl.CaptureModule;
import dev.senlxng.skyblockmod.module.impl.ChatModule;
import dev.senlxng.skyblockmod.module.impl.ItemFinderModule;
import dev.senlxng.skyblockmod.module.impl.MobHighlightModule;
import dev.senlxng.skyblockmod.module.impl.WaypointsModule;
import dev.senlxng.skyblockmod.module.impl.NpcHighlightModule;
import dev.senlxng.skyblockmod.module.impl.SlayerTrackerModule;
import dev.senlxng.skyblockmod.npc.NpcLocations;
import dev.senlxng.skyblockmod.ui.HudEditScreen;
import dev.senlxng.skyblockmod.ui.MenuScreen;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/**
 * {@code /polychrome}: a client-side command (never sent to the server).
 *
 * <pre>
 * /polychrome                      help
 * /polychrome menu | hud           open the menu / HUD edit mode
 * /polychrome guide [mod|skyblock] how to use the mod, and a SkyBlock progression guide
 * /polychrome npcs                 NPC spots known on this island, nearest first
 * /polychrome waypoint &lt;name&gt;      turn an NPC spot's waypoint on or off
 * /polychrome waypoint add &lt;name&gt;  save your position as a waypoint
 * /polychrome waypoint remove &lt;name&gt;
 * /polychrome waypoint clear       turn off all waypoints on this island
 * /polychrome slayer reset         new slayer session (add "all" to clear all-time totals)
 * /polychrome capture              save what Polychrome reads to config/polychrome/captures
 * /polychrome party                Party Menu (members, leader, one-click /p commands)
 * /polychrome status               which kinds of Hypixel text have been recognised so far
 * /polychrome highlight add|remove &lt;mob name&gt;, highlight list
 * /polychrome filter add|remove &lt;text or regex:...&gt;, filter list, filter clear
 * /polychrome find [words]         highlight matching items in menus (no words = stop)
 * /polychrome share [note]         send your coordinates to party chat
 * /polychrome ch add &lt;name&gt;, ch clear   Crystal Hollows waypoints for this lobby
 * /polychrome drops [clear]        the last rare drops with time and value
 * /polychrome fishing [reset]      sea creature counts; trophy; hotspots
 * /polychrome note &lt;text&gt;         save a note (waypoint) where you stand
 * /polychrome carpentry [clear]    best Carpentry XP per coin from what you've crafted
 * /polychrome pets                 your pet score and Magic Find milestones
 * /polychrome flips                best craft flips among items checked so far
 * /polychrome events               the next SkyBlock events
 * /polychrome storage [words]      storage overview screen, or where an item is
 * /polychrome session              this session's coins, XP and drops
 * /polychrome mayor                the mayor's and minister's perks
 * /polychrome networth             net worth by category
 * /polychrome snipe add|remove &lt;item&gt;, snipe list, snipe clear   AH snipe watch list
 * </pre>
 */
public final class PolychromeCommand {
	private PolychromeCommand() {
	}

	/** Short names for /polychrome: "/poly status" and "/po status" do the same as "/polychrome status". */
	public static final String[] ALIASES = {"poly", "po"};

	public static void register(CommandDispatcher<FabricClientCommandSource> d) {
		LiteralCommandNode<FabricClientCommandSource> root = d.register(literal("polychrome")
				.executes(PolychromeCommand::help)
				.then(literal("menu").executes(c -> open(() -> new MenuScreen())))
				.then(literal("hud").executes(c -> open(() -> new HudEditScreen(null))))
				.then(literal("update").executes(c -> {
					if (ModuleManager.byId("updater") instanceof dev.senlxng.skyblockmod.module.impl.UpdaterModule u) {
						say(c, "Looking for a newer Polychrome...", ChatFormatting.GRAY);
						u.update(msg -> c.getSource().sendFeedback(msg));
					}
					return 1;
				}))
				.then(literal("guide")
						.executes(c -> open(() -> new dev.senlxng.skyblockmod.ui.GuideScreen(-1)))
						.then(literal("mod").executes(c -> open(() -> new dev.senlxng.skyblockmod.ui.GuideScreen(0))))
						.then(literal("skyblock").executes(c -> open(() -> new dev.senlxng.skyblockmod.ui.GuideScreen(1)))))
				.then(literal("compare").then(argument("name", StringArgumentType.word())
						.executes(c -> profileView(c, StringArgumentType.getString(c, "name"), dev.senlxng.skyblockmod.ui.ProfileScreen.COMPARE_TAB))))
				.then(literal("pv")
						.executes(c -> profileView(c, ""))
						.then(argument("name", StringArgumentType.word())
								.executes(c -> profileView(c, StringArgumentType.getString(c, "name")))))
				.then(literal("npcs").executes(PolychromeCommand::listNpcs))
				.then(literal("status").executes(PolychromeCommand::status))
				.then(literal("party").executes(c -> {
					if (ModuleManager.byId("party") instanceof dev.senlxng.skyblockmod.module.impl.PartyModule pm && pm.isEnabled()) {
						return open(() -> new dev.senlxng.skyblockmod.ui.PartyScreen(pm));
					}
					say(c, "Party Menu is off (Right Shift menu -> Party).", ChatFormatting.RED);
					return 0;
				}))
				.then(literal("capture").executes(c -> {
					Minecraft.getInstance().execute(() -> CaptureModule.capture(Minecraft.getInstance()));
					return 1;
				}))
				.then(literal("slayer").then(literal("reset")
						.executes(c -> slayerReset(c, false))
						.then(literal("all").executes(c -> slayerReset(c, true)))))
				.then(literal("highlight")
						.then(literal("list").executes(PolychromeCommand::listHighlights))
						.then(literal("add").then(argument("name", StringArgumentType.greedyString())
								.executes(c -> highlight(c, true))))
						.then(literal("remove").then(argument("name", StringArgumentType.greedyString())
								.executes(c -> highlight(c, false)))))
				.then(literal("filter")
						.executes(PolychromeCommand::listFilters)
						.then(literal("list").executes(PolychromeCommand::listFilters))
						.then(literal("clear").executes(PolychromeCommand::clearFilters))
						.then(literal("add").then(argument("rule", StringArgumentType.greedyString())
								.executes(PolychromeCommand::addFilter)))
						.then(literal("remove").then(argument("rule", StringArgumentType.greedyString())
								.executes(PolychromeCommand::removeFilter)))
						.then(literal("hide").then(argument("id", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
								.executes(PolychromeCommand::hideLike)))
						.then(literal("undo").executes(PolychromeCommand::undoFilter)))
				.then(literal("find")
						.executes(c -> find(c, ""))
						.then(argument("words", StringArgumentType.greedyString())
								.executes(c -> find(c, StringArgumentType.getString(c, "words")))))
				.then(literal("apikey")
						.then(literal("clear").executes(c -> {
							if (ModuleManager.byId("party_finder") instanceof dev.senlxng.skyblockmod.module.impl.PartyFinderModule pf) {
								pf.setApiKey("");
							}
							say(c, "API key removed.", ChatFormatting.GREEN);
							return 1;
						}))
						.then(argument("key", StringArgumentType.word()).executes(c -> {
							if (ModuleManager.byId("party_finder") instanceof dev.senlxng.skyblockmod.module.impl.PartyFinderModule pf) {
								pf.setApiKey(StringArgumentType.getString(c, "key"));
							}
							say(c, "API key saved (only on this computer). Party Finder and /pv can now look up players.",
									ChatFormatting.GREEN);
							return 1;
						})))
				.then(literal("fishing")
						.executes(PolychromeCommand::fishing)
						.then(literal("reset").executes(c -> {
							dev.senlxng.skyblockmod.fishing.FishingStats.SHARED.resetCreatures();
							dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
							say(c, "Sea creature counts reset (trophy fish kept).", ChatFormatting.GREEN);
							return 1;
						})))
				.then(literal("trophy").executes(PolychromeCommand::trophy))
				.then(literal("carpentry")
						.executes(c -> {
							var m = (dev.senlxng.skyblockmod.module.impl.CarpentryModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("carpentry");
							for (String line : m.report()) {
								say(c, line, ChatFormatting.GRAY);
							}
							return 1;
						})
						.then(literal("clear").executes(c -> {
							((dev.senlxng.skyblockmod.module.impl.CarpentryModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("carpentry")).clearLearned();
							say(c, "Forgot all learned Carpentry XP.", ChatFormatting.GREEN);
							return 1;
						})))
				.then(literal("storage")
						.executes(c -> open(() -> new dev.senlxng.skyblockmod.ui.StorageScreen(
								(dev.senlxng.skyblockmod.module.impl.StorageModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("storage"))))
						.then(argument("words", StringArgumentType.greedyString()).executes(c -> {
							var m = (dev.senlxng.skyblockmod.module.impl.StorageModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("storage");
							for (String line : m.searchReport(StringArgumentType.getString(c, "words"))) {
								say(c, line, ChatFormatting.GRAY);
							}
							return 1;
						})))
				.then(literal("session").executes(c -> {
					var m = (dev.senlxng.skyblockmod.module.impl.SessionModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("session");
					List<String> lines = m.current();
					if (lines.isEmpty()) {
						say(c, "Nothing to report yet this session.", ChatFormatting.GRAY);
					}
					for (String line : lines) {
						say(c, line, ChatFormatting.GRAY);
					}
					return 1;
				}))
				.then(literal("events").executes(c -> {
					for (String line : dev.senlxng.skyblockmod.module.impl.EventCalendarModule.report()) {
						say(c, line, ChatFormatting.GRAY);
					}
					return 1;
				}))
				.then(literal("mayor").executes(c -> {
					for (String line : dev.senlxng.skyblockmod.module.impl.EventCalendarModule.mayorReport()) {
						say(c, line, ChatFormatting.GRAY);
					}
					return 1;
				}))
				.then(literal("flips").executes(c -> {
					var m = (dev.senlxng.skyblockmod.module.impl.CraftFlipModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("craft_flips");
					for (String line : m.report()) {
						say(c, line, ChatFormatting.GRAY);
					}
					return 1;
				}))
				.then(literal("networth").executes(c -> {
					var m = (dev.senlxng.skyblockmod.module.impl.NetWorthModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("networth");
					for (String line : m.report(net.minecraft.client.Minecraft.getInstance())) {
						say(c, line, ChatFormatting.GRAY);
					}
					return 1;
				}))
				.then(literal("snipe")
						.then(literal("open").then(argument("id", StringArgumentType.greedyString()).executes(c -> {
							String id = StringArgumentType.getString(c, "id");
							var item = dev.senlxng.skyblockmod.itemlist.ItemRepository.db().byId(id);
							String name = item == null ? id : dev.senlxng.skyblockmod.skyblock.TextUtil.clean(item.name);
							Minecraft mc = Minecraft.getInstance();
							mc.execute(() -> dev.senlxng.skyblockmod.economy.AuctionLookup.open(id, name));
							return 1;
						})))
						.then(literal("list").executes(c -> {
							var m = snipes();
							say(c, m.watchList().isEmpty() ? "Watch list is empty: alerts cover every item."
									: "Watching: " + String.join(", ", m.watchList()), ChatFormatting.GRAY);
							return 1;
						}))
						.then(literal("clear").executes(c -> {
							snipes().watchClear();
							say(c, "Watch list cleared.", ChatFormatting.GREEN);
							return 1;
						}))
						.then(literal("add").then(argument("item", StringArgumentType.greedyString()).executes(c -> {
							String id = snipes().watchAdd(StringArgumentType.getString(c, "item"));
							say(c, id == null ? "No item with that name." : "Watching " + id + " for snipes.",
									id == null ? ChatFormatting.RED : ChatFormatting.GREEN);
							return 1;
						})))
						.then(literal("remove").then(argument("item", StringArgumentType.greedyString()).executes(c -> {
							boolean ok = snipes().watchRemove(StringArgumentType.getString(c, "item"));
							say(c, ok ? "Removed." : "That item isn't on the list.", ok ? ChatFormatting.GREEN : ChatFormatting.RED);
							return 1;
						}))))
				.then(literal("pets").executes(c -> {
					var m = (dev.senlxng.skyblockmod.module.impl.PetScoreModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("pet_score");
					say(c, m.summary(), ChatFormatting.GRAY);
					return 1;
				}))
				.then(literal("hotspots").executes(PolychromeCommand::hotspots))
				.then(literal("note").then(argument("text", StringArgumentType.greedyString()).executes(c -> {
					NpcHighlightModule m = module(c);
					String text = StringArgumentType.getString(c, "text").trim();
					Vec3 me = c.getSource().getPlayer().position();
					m.locations().add("Note: " + text, NpcHighlightModule.islandKey(), me.x, me.y, me.z, true);
					say(c, "Note saved here (shows as a waypoint). Remove: /polychrome waypoint remove Note: " + text,
							ChatFormatting.GREEN);
					return 1;
				})))
				.then(literal("forge").executes(c -> {
					if (ModuleManager.byId("forge_helper") instanceof dev.senlxng.skyblockmod.module.impl.ForgeHelperModule f
							&& f.isEnabled()) {
						Minecraft mc = Minecraft.getInstance();
						mc.execute(() -> f.openScreen(mc));
					} else {
						say(c, "Forge Helper is off: turn it on in the menu (Mining).", ChatFormatting.RED);
					}
					return 1;
				}))
				.then(literal("hotm").executes(c -> {
					if (ModuleManager.byId("hotm") instanceof dev.senlxng.skyblockmod.module.impl.HotmModule h) {
						for (String line : h.report()) {
							say(c, line, ChatFormatting.AQUA);
						}
					}
					return 1;
				}))
				.then(literal("hotkeys").executes(c -> {
					if (!(ModuleManager.byId("hotkey_rules") instanceof dev.senlxng.skyblockmod.module.impl.HotkeyRulesModule hm)
							|| !hm.isEnabled()) {
						say(c, "Turn on Rule Hotkeys in the menu first.", ChatFormatting.RED);
						return 0;
					}
					return open(() -> new dev.senlxng.skyblockmod.ui.HotkeyRulesScreen(hm, null));
				}))
				.then(literal("routes").executes(c -> {
					var rm = routes();
					if (rm == null || !rm.isEnabled()) {
						say(c, "Turn on Mining Routes in the menu first.", ChatFormatting.RED);
						return 0;
					}
					return open(() -> new dev.senlxng.skyblockmod.ui.RoutesScreen(rm));
				}))
				.then(literal("route")
						.executes(PolychromeCommand::routeHelp)
						.then(literal("save").then(argument("name", StringArgumentType.greedyString())
								.executes(c -> route(c, r -> r.save(StringArgumentType.getString(c, "name"))))))
						.then(literal("load").then(argument("name", StringArgumentType.greedyString())
								.suggests((c, b) -> {
									for (String n : routes().names()) {
										b.suggest(n);
									}
									return b.buildFuture();
								})
								.executes(c -> route(c, r -> r.load(StringArgumentType.getString(c, "name"))))))
						.then(literal("delete").then(argument("name", StringArgumentType.greedyString())
								.suggests((c, b) -> {
									for (String n : routes().names()) {
										b.suggest(n);
									}
									return b.buildFuture();
								})
								.executes(c -> route(c, r -> r.delete(StringArgumentType.getString(c, "name"))))))
						.then(literal("list").executes(PolychromeCommand::listRoutes))
						.then(literal("new").executes(c -> route(c, dev.senlxng.skyblockmod.module.impl.MiningRoutesModule::newRoute)))
						.then(literal("undo").executes(c -> route(c, dev.senlxng.skyblockmod.module.impl.MiningRoutesModule::undo)))
						.then(literal("export").executes(c -> route(c, r -> r.export(Minecraft.getInstance()))))
						.then(literal("import")
								.executes(c -> route(c, r -> r.importClipboard(Minecraft.getInstance(), null)))
								.then(argument("name", StringArgumentType.greedyString())
										.executes(c -> route(c, r -> r.importClipboard(Minecraft.getInstance(),
												StringArgumentType.getString(c, "name")))))))
				.then(literal("drops")
						.executes(PolychromeCommand::listDrops)
						.then(literal("clear").executes(c -> {
							if (ModuleManager.byId("drop_log") instanceof dev.senlxng.skyblockmod.module.impl.DropLogModule log) {
								log.clear();
							}
							say(c, "Drop log cleared.", ChatFormatting.GREEN);
							return 1;
						})))
				.then(literal("ch")
						.then(literal("clear").executes(c -> {
							dev.senlxng.skyblockmod.waypoint.WaypointService.removeSource("ch");
							say(c, "Crystal Hollows waypoints cleared.", ChatFormatting.GREEN);
							return 1;
						}))
						.then(literal("add").then(argument("name", StringArgumentType.greedyString()).executes(c -> {
							String name = StringArgumentType.getString(c, "name").trim();
							Minecraft mc = Minecraft.getInstance();
							if (ModuleManager.byId("crystal_hollows") instanceof dev.senlxng.skyblockmod.module.impl.CrystalHollowsModule ch) {
								mc.execute(() -> ch.addHere(mc, name));
							}
							say(c, "Marked \"" + name + "\" here for this lobby. Share it: /polychrome share " + name, ChatFormatting.GREEN);
							return 1;
						}))))
				.then(literal("share")
						.executes(c -> share(""))
						.then(argument("note", StringArgumentType.greedyString())
								.executes(c -> share(StringArgumentType.getString(c, "note")))))
				.then(literal("waypoint")
						.then(literal("clear").executes(PolychromeCommand::clearWaypoints))
						.then(literal("add").then(argument("name", StringArgumentType.greedyString())
								.executes(PolychromeCommand::addWaypoint)))
						.then(literal("remove").then(argument("name", StringArgumentType.greedyString())
								.executes(PolychromeCommand::removeWaypoint)))
						.then(argument("name", StringArgumentType.greedyString())
								.executes(PolychromeCommand::toggleWaypoint))));
		// "/pv <name>" like other SkyBlock mods (client-side: never sent to Hypixel)
		d.register(literal("pv")
				.executes(c -> profileView(c, ""))
				.then(argument("name", StringArgumentType.word())
						.executes(c -> profileView(c, StringArgumentType.getString(c, "name")))));
		for (String alias : ALIASES) {
			// Bare "/poly" shows the help like "/polychrome"; anything after it goes to /polychrome's sub-commands
			d.register(literal(alias).executes(PolychromeCommand::help).redirect(root));
		}
	}

	private static int profileView(CommandContext<FabricClientCommandSource> c, String name) {
		return profileView(c, name, 0);
	}

	private static int profileView(CommandContext<FabricClientCommandSource> c, String name, int tab) {
		var pv = dev.senlxng.skyblockmod.module.impl.ProfileViewerModule.get();
		if (pv == null || !pv.isEnabled()) {
			say(c, "Profile Viewer is off (Right Shift menu -> Party).", ChatFormatting.RED);
			return 0;
		}
		pv.open(name, tab);
		return 1;
	}

	private static int open(java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> screen) {
		// The chat screen closes right after the command runs, so open ours on the next frame
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> mc.gui.setScreen(screen.get()));
		return 1;
	}

	private static int help(CommandContext<FabricClientCommandSource> c) {
		say(c, "Polychrome commands (short: /poly or /po instead of /polychrome):", ChatFormatting.LIGHT_PURPLE);
		say(c, "/polychrome guide  -  how to use Polychrome + a SkyBlock guide", ChatFormatting.AQUA);
		say(c, "/polychrome menu  ·  /polychrome hud", ChatFormatting.GRAY);
		say(c, "/polychrome hotkeys  -  your own if / else hotkeys (block editor)", ChatFormatting.GRAY);
		say(c, "/polychrome npcs  -  NPC spots on this island", ChatFormatting.GRAY);
		say(c, "/polychrome waypoint <name>  -  show or hide a waypoint", ChatFormatting.GRAY);
		say(c, "/polychrome waypoint add|remove <name>  ·  waypoint clear", ChatFormatting.GRAY);
		say(c, "/polychrome route  -  mining routes (mark blocks with N, save, load, list)", ChatFormatting.GRAY);
		say(c, "/polychrome routes  -  Routes menu (Mineshaft routes load by themselves)", ChatFormatting.GRAY);
		say(c, "/polychrome forge  -  Forge Helper  ·  /polychrome hotm  -  HOTM powder spent / to max", ChatFormatting.GRAY);
		say(c, "/polychrome slayer reset [all]  -  new slayer session", ChatFormatting.GRAY);
		say(c, "/polychrome highlight add|remove <mob>  ·  highlight list", ChatFormatting.GRAY);
		say(c, "/polychrome update  -  take the newest Polychrome build (used after a restart)", ChatFormatting.GRAY);
		say(c, "/polychrome filter add|remove <text>  ·  filter list  ·  filter undo  -  hide chat lines (or click ✖ beside a message)", ChatFormatting.GRAY);
		say(c, "/polychrome find <words>  -  highlight items in menus (no words = stop)", ChatFormatting.GRAY);
		say(c, "/polychrome share [note]  -  send your coordinates to party chat", ChatFormatting.GRAY);
		say(c, "/polychrome ch add <name>  ·  ch clear  -  Crystal Hollows waypoints (this lobby)", ChatFormatting.GRAY);
		say(c, "/polychrome drops [clear]  -  your last rare drops", ChatFormatting.GRAY);
		say(c, "/polychrome fishing [reset]  ·  trophy  ·  hotspots  -  fishing records", ChatFormatting.GRAY);
		say(c, "/polychrome note <text>  -  save a note where you stand", ChatFormatting.GRAY);
		say(c, "/pv [name]  -  Profile Viewer: gear, stats and money (needs your API key)", ChatFormatting.GRAY);
		say(c, "/polychrome compare <name>  -  only the differences between you and them", ChatFormatting.GRAY);
		say(c, "/polychrome apikey <key>  -  your Hypixel API key, for Party Finder stats", ChatFormatting.GRAY);
		say(c, "/polychrome party  -  Party Menu: members + one-click /p commands", ChatFormatting.GRAY);
		say(c, "/polychrome capture  -  save what Polychrome reads (to send for fixes)", ChatFormatting.GRAY);
		say(c, "/polychrome status  -  what Polychrome has recognised on Hypixel so far", ChatFormatting.GRAY);
		return 1;
	}

	/** One line per kind of Hypixel text: recognised (and when), or not yet this session. */
	private static int status(CommandContext<FabricClientCommandSource> c) {
		say(c, "Polychrome: what has been recognised since the game started", ChatFormatting.LIGHT_PURPLE);
		for (Seen.What w : Seen.What.values()) {
			long ago = Seen.ago(w);
			Component line = ago < 0
					? Component.literal("✖ ").withStyle(ChatFormatting.DARK_GRAY)
							.append(Component.literal(w.label + ": not yet").withStyle(ChatFormatting.GRAY))
					: Component.literal("✔ ").withStyle(ChatFormatting.GREEN)
							.append(Component.literal(w.label + ": " + agoText(ago)).withStyle(ChatFormatting.GRAY));
			c.getSource().sendFeedback(line);
		}
		if (!ModuleManager.failedModules().isEmpty()) {
			say(c, "Turned off after an error: " + String.join(", ", ModuleManager.failedModules()), ChatFormatting.RED);
		}
		say(c, "\"Not yet\" is normal for things you haven't done (e.g. dungeons). If something you did"
				+ " shows \"not yet\", /polychrome capture and send the file.", ChatFormatting.DARK_GRAY);
		return 1;
	}

	private static String agoText(long ms) {
		long s = ms / 1000;
		if (s < 60) {
			return s + "s ago";
		}
		if (s < 3600) {
			return (s / 60) + " min ago";
		}
		return (s / 3600) + " h ago";
	}

	private static int slayerReset(CommandContext<FabricClientCommandSource> c, boolean all) {
		if (!(ModuleManager.byId("slayer_tracker") instanceof SlayerTrackerModule m)) {
			return 0;
		}
		if (all) {
			m.resetAll();
			say(c, "Slayer Tracker: session and all-time totals cleared.", ChatFormatting.GRAY);
		} else {
			m.resetSession(Minecraft.getInstance());
			say(c, "Slayer Tracker: new session started (all-time totals kept).", ChatFormatting.GRAY);
		}
		return 1;
	}

	private static NpcHighlightModule module(CommandContext<FabricClientCommandSource> c) {
		if (ModuleManager.byId("npc_highlight") instanceof NpcHighlightModule m) {
			return m;
		}
		return null;
	}

	private static int listNpcs(CommandContext<FabricClientCommandSource> c) {
		NpcHighlightModule m = module(c);
		String island = NpcHighlightModule.islandKey();
		List<NpcLocations.Entry> list = new ArrayList<>(m.locations().search("", island));
		if (list.isEmpty()) {
			say(c, "No NPC spots saved for " + islandName(island) + " yet. Walk past some NPCs first.", ChatFormatting.GRAY);
			return 1;
		}
		Vec3 me = c.getSource().getPlayer().position();
		list.sort(Comparator.comparingDouble(e -> me.distanceToSqr(e.x, e.y, e.z)));
		say(c, list.size() + " NPC spots on " + islandName(island) + " (nearest first):", ChatFormatting.LIGHT_PURPLE);
		for (int i = 0; i < Math.min(10, list.size()); i++) {
			NpcLocations.Entry e = list.get(i);
			long dist = Math.round(Math.sqrt(me.distanceToSqr(e.x, e.y, e.z)));
			say(c, (e.waypoint ? "★ " : "  ") + e.name + "  " + dist + "m", e.waypoint ? ChatFormatting.GOLD : ChatFormatting.GRAY);
		}
		return 1;
	}

	private static int toggleWaypoint(CommandContext<FabricClientCommandSource> c) {
		NpcHighlightModule m = module(c);
		String name = StringArgumentType.getString(c, "name").trim();
		String island = NpcHighlightModule.islandKey();
		NpcLocations.Entry e = m.locations().find(name, island);
		if (e == null) {
			List<NpcLocations.Entry> matches = m.locations().search(name, island);
			if (matches.size() == 1) {
				e = matches.get(0);
			} else if (matches.size() > 1) {
				say(c, matches.size() + " NPCs match \"" + name + "\", be more specific.", ChatFormatting.RED);
				return 0;
			}
		}
		if (e == null) {
			say(c, "No NPC called \"" + name + "\" on " + islandName(island) + ". Try /polychrome npcs, or "
					+ "/polychrome waypoint add " + name, ChatFormatting.RED);
			return 0;
		}
		e.waypoint = !e.waypoint;
		m.locations().markDirty();
		say(c, (e.waypoint ? "Waypoint on: " : "Waypoint off: ") + e.name, ChatFormatting.GREEN);
		return 1;
	}

	private static int addWaypoint(CommandContext<FabricClientCommandSource> c) {
		NpcHighlightModule m = module(c);
		String name = StringArgumentType.getString(c, "name").trim();
		Vec3 me = c.getSource().getPlayer().position();
		m.locations().add(name, NpcHighlightModule.islandKey(), me.x, me.y, me.z, true);
		say(c, "Saved waypoint \"" + name + "\" here.", ChatFormatting.GREEN);
		return 1;
	}

	private static int removeWaypoint(CommandContext<FabricClientCommandSource> c) {
		NpcHighlightModule m = module(c);
		String name = StringArgumentType.getString(c, "name").trim();
		NpcLocations.Entry e = m.locations().find(name, NpcHighlightModule.islandKey());
		if (e == null || !m.locations().remove(e)) {
			say(c, "No spot called \"" + name + "\" here.", ChatFormatting.RED);
			return 0;
		}
		say(c, "Removed \"" + e.name + "\".", ChatFormatting.GREEN);
		return 1;
	}

	private static int clearWaypoints(CommandContext<FabricClientCommandSource> c) {
		NpcHighlightModule m = module(c);
		String island = NpcHighlightModule.islandKey();
		int n = 0;
		for (NpcLocations.Entry e : m.locations().all()) {
			if (e.waypoint && e.island.equalsIgnoreCase(island)) {
				e.waypoint = false;
				n++;
			}
		}
		m.locations().markDirty();
		say(c, "Turned off " + n + " waypoint" + (n == 1 ? "" : "s") + ".", ChatFormatting.GREEN);
		return 1;
	}

	// ---- Mob Highlights: your own list ----

	private static int highlight(CommandContext<FabricClientCommandSource> c, boolean add) {
		if (!(ModuleManager.byId("mob_highlight") instanceof MobHighlightModule m)) {
			return 0;
		}
		String name = StringArgumentType.getString(c, "name").trim();
		if (add) {
			if (m.addCustom(name)) {
				say(c, "Mobs called \"" + name + "\" will glow (Mob Highlights > My list).", ChatFormatting.GREEN);
				return 1;
			}
			say(c, "\"" + name + "\" is already on the list (or the list is full).", ChatFormatting.RED);
			return 0;
		}
		if (m.removeCustom(name)) {
			say(c, "Removed \"" + name + "\".", ChatFormatting.GREEN);
			return 1;
		}
		say(c, "\"" + name + "\" isn't on your list. /polychrome highlight list shows it.", ChatFormatting.RED);
		return 0;
	}

	private static int listHighlights(CommandContext<FabricClientCommandSource> c) {
		if (!(ModuleManager.byId("mob_highlight") instanceof MobHighlightModule m)) {
			return 0;
		}
		if (m.customNames().isEmpty()) {
			say(c, "Your highlight list is empty. Add one: /polychrome highlight add <mob name>", ChatFormatting.GRAY);
		} else {
			say(c, "Your highlighted mobs: " + String.join(", ", m.customNames()), ChatFormatting.LIGHT_PURPLE);
		}
		say(c, "Built in: Ice Walkers, rare mobs and slayer minibosses (turn them on/off in Mob Highlights).",
				ChatFormatting.DARK_GRAY);
		return 1;
	}

	// ---- Chat filters ----

	private static ChatModule chat() {
		return ModuleManager.byId("chat") instanceof ChatModule m ? m : null;
	}

	private static int addFilter(CommandContext<FabricClientCommandSource> c) {
		ChatModule m = chat();
		String rule = StringArgumentType.getString(c, "rule");
		String error = m.rules().add(rule);
		if (error != null) {
			say(c, "Not added: " + error + ".", ChatFormatting.RED);
			return 0;
		}
		m.rulesChanged();
		say(c, "Chat lines containing \"" + rule.trim() + "\" will be hidden.", ChatFormatting.GREEN);
		return 1;
	}

	private static int removeFilter(CommandContext<FabricClientCommandSource> c) {
		ChatModule m = chat();
		var removed = m.rules().remove(StringArgumentType.getString(c, "rule"));
		if (removed == null) {
			say(c, "No such rule. /polychrome filter list shows them with numbers.", ChatFormatting.RED);
			return 0;
		}
		m.rulesChanged();
		say(c, "Removed rule \"" + removed.text + "\".", ChatFormatting.GREEN);
		return 1;
	}

	/** The ✖ button beside a chat message: hide it and every message like it. */
	private static int hideLike(CommandContext<FabricClientCommandSource> c) {
		ChatModule m = chat();
		int id = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "id");
		String rule = m.buttons().rule(id);
		if (rule == null) {
			say(c, "That message is too old to hide from its button. Use /polychrome filter add <text>.", ChatFormatting.RED);
			return 0;
		}
		String error = m.rules().add(rule);
		if (error != null && !error.contains("already")) {
			say(c, "Not hidden: " + error + ".", ChatFormatting.RED);
			return 0;
		}
		m.rulesChanged();
		String sample = m.buttons().sample(id);
		if (sample.length() > 60) {
			sample = sample.substring(0, 57) + "...";
		}
		c.getSource().sendFeedback(Component.literal("Hidden from now on: messages like \"" + sample + "\"  ")
				.withStyle(ChatFormatting.GREEN)
				.append(Component.literal("[Undo]").withStyle(s -> s.withColor(ChatFormatting.YELLOW)
						.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/polychrome filter undo"))
						.withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(Component.literal("Show them again"))))));
		return 1;
	}

	private static int undoFilter(CommandContext<FabricClientCommandSource> c) {
		ChatModule m = chat();
		if (m.rules().size() == 0) {
			say(c, "No chat filters of your own to undo.", ChatFormatting.RED);
			return 0;
		}
		var removed = m.rules().remove(String.valueOf(m.rules().size()));
		m.rulesChanged();
		say(c, "Showing again: \"" + dev.senlxng.skyblockmod.chat.ChatHide.pretty(removed.text) + "\".", ChatFormatting.GREEN);
		return 1;
	}

	private static int clearFilters(CommandContext<FabricClientCommandSource> c) {
		ChatModule m = chat();
		int n = m.rules().size();
		m.rules().clear();
		m.rulesChanged();
		say(c, "Removed " + n + " rule" + (n == 1 ? "" : "s") + ".", ChatFormatting.GREEN);
		return 1;
	}

	private static int listFilters(CommandContext<FabricClientCommandSource> c) {
		ChatModule m = chat();
		var rules = m.rules().all();
		say(c, "Chat filters: " + m.hiddenCount() + " line(s) hidden this session", ChatFormatting.LIGHT_PURPLE);
		if (rules.isEmpty()) {
			say(c, "No rules of your own yet. Add one: /polychrome filter add <text>  (or regex:<pattern>)", ChatFormatting.GRAY);
		}
		for (int i = 0; i < rules.size(); i++) {
			var r = rules.get(i);
			say(c, (i + 1) + ". " + dev.senlxng.skyblockmod.chat.ChatHide.pretty(r.text) + "  (hid " + r.hits + ")", ChatFormatting.GRAY);
		}
		say(c, "Ready-made filters are switched in the menu: General > Chat.", ChatFormatting.DARK_GRAY);
		return 1;
	}

	// ---- Item Finder / share ----

	private static int find(CommandContext<FabricClientCommandSource> c, String words) {
		if (!(ModuleManager.byId("item_finder") instanceof ItemFinderModule m)) {
			return 0;
		}
		m.setQuery(words);
		if (words.isBlank()) {
			say(c, "Item Finder: stopped highlighting.", ChatFormatting.GRAY);
		} else {
			say(c, "Item Finder: highlighting \"" + words.trim() + "\" in menus. /polychrome find to stop.",
					ChatFormatting.GREEN);
			if (!m.isEnabled()) {
				say(c, "Item Finder is turned off in the menu (Items); turn it on to see it.", ChatFormatting.RED);
			}
		}
		return 1;
	}

	private static int share(String note) {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> WaypointsModule.shareMySpot(mc, note));
		return 1;
	}

	private static int listDrops(CommandContext<FabricClientCommandSource> c) {
		if (!(ModuleManager.byId("drop_log") instanceof dev.senlxng.skyblockmod.module.impl.DropLogModule d)) {
			return 0;
		}
		var log = d.log();
		if (log.isEmpty()) {
			say(c, "No rare drops logged yet.", ChatFormatting.GRAY);
			return 1;
		}
		double total = 0;
		for (var e : log) {
			total += Double.isNaN(e.value()) ? 0 : e.value();
		}
		say(c, log.size() + " rare drops logged, worth about " + dev.senlxng.skyblockmod.skyblock.TextUtil.formatCompact(total)
				+ " (newest first):", ChatFormatting.LIGHT_PURPLE);
		for (int i = log.size() - 1; i >= Math.max(0, log.size() - 10); i--) {
			var e = log.get(i);
			java.time.LocalDate day = java.time.Instant.ofEpochMilli(e.time()).atZone(java.time.ZoneId.systemDefault()).toLocalDate();
			say(c, day + " " + dev.senlxng.skyblockmod.module.impl.DropLogModule.clock(e.time()) + "  " + e.rarity() + "  "
					+ (e.count() > 1 ? e.count() + "× " : "") + e.item()
					+ (Double.isNaN(e.value()) ? "" : "  " + dev.senlxng.skyblockmod.skyblock.TextUtil.formatCompact(e.value())),
					ChatFormatting.GRAY);
		}
		return 1;
	}

	private static int fishing(CommandContext<FabricClientCommandSource> c) {
		var s = dev.senlxng.skyblockmod.fishing.FishingStats.SHARED;
		long now = System.currentTimeMillis();
		say(c, "Sea creatures: " + s.total() + " · " + s.sinceRare() + " catches since a rare one", ChatFormatting.LIGHT_PURPLE);
		for (var cr : dev.senlxng.skyblockmod.fishing.SeaCreature.VALUES) {
			long n = s.count(cr);
			if (n == 0 && !cr.rare) {
				continue;
			}
			long last = s.lastSeen(cr);
			say(c, (cr.rare ? "★ " : "  ") + cr.label + ": " + n
					+ (last > 0 ? "  (last " + dev.senlxng.skyblockmod.skyblock.TextUtil.formatDuration((now - last) / 1000.0) + " ago)" : ""),
					cr.rare ? ChatFormatting.GOLD : ChatFormatting.GRAY);
		}
		return 1;
	}

	private static int trophy(CommandContext<FabricClientCommandSource> c) {
		var s = dev.senlxng.skyblockmod.fishing.FishingStats.SHARED;
		say(c, "Trophy fish: " + s.trophyTiersDone() + " / 72  (B S G D)", ChatFormatting.LIGHT_PURPLE);
		for (var f : dev.senlxng.skyblockmod.fishing.TrophyFish.VALUES) {
			StringBuilder tiers = new StringBuilder();
			for (int t = 0; t < 4; t++) {
				tiers.append(s.trophies(f, t) > 0 ? "✔" : "·");
			}
			say(c, tiers + "  " + f.label + " (" + f.rarity + "): " + f.condition, ChatFormatting.GRAY);
		}
		return 1;
	}

	private static int hotspots(CommandContext<FabricClientCommandSource> c) {
		if (!(ModuleManager.byId("hotspots") instanceof dev.senlxng.skyblockmod.module.impl.HotspotsModule h)) {
			return 0;
		}
		String island = dev.senlxng.skyblockmod.skyblock.SkyblockContext.islandName();
		Vec3 me = c.getSource().getPlayer().position();
		List<dev.senlxng.skyblockmod.module.impl.HotspotsModule.Spot> list = new ArrayList<>();
		for (var s : h.spots()) {
			if (s.island().equals(island)) {
				list.add(s);
			}
		}
		if (list.isEmpty()) {
			say(c, "No hotspots seen on " + islandName(island) + " yet.", ChatFormatting.GRAY);
			return 1;
		}
		list.sort(Comparator.comparingDouble(s -> me.distanceToSqr(s.x(), s.y(), s.z())));
		say(c, list.size() + " hotspot spots on " + islandName(island) + " (nearest first):", ChatFormatting.LIGHT_PURPLE);
		for (int i = 0; i < Math.min(8, list.size()); i++) {
			var s = list.get(i);
			say(c, "x: " + s.x() + ", y: " + s.y() + ", z: " + s.z() + "  " + Math.round(Math.sqrt(me.distanceToSqr(s.x(), s.y(), s.z())))
					+ "m" + (s.bonus().isEmpty() ? "" : "  " + s.bonus()), ChatFormatting.GRAY);
		}
		return 1;
	}

	private static String islandName(String island) {
		return island.isEmpty() ? "this world" : island;
	}

	private static dev.senlxng.skyblockmod.module.impl.SnipesModule snipes() {
		return (dev.senlxng.skyblockmod.module.impl.SnipesModule) dev.senlxng.skyblockmod.module.ModuleManager.byId("snipes");
	}

	private static dev.senlxng.skyblockmod.module.impl.MiningRoutesModule routes() {
		return (dev.senlxng.skyblockmod.module.impl.MiningRoutesModule) ModuleManager.byId("mining_routes");
	}

	private static int route(CommandContext<FabricClientCommandSource> c,
			java.util.function.Function<dev.senlxng.skyblockmod.module.impl.MiningRoutesModule, String> action) {
		var r = routes();
		if (!r.isEnabled()) {
			say(c, "Mining Routes is off: turn it on in the menu (Mining).", ChatFormatting.RED);
			return 0;
		}
		say(c, action.apply(r), ChatFormatting.AQUA);
		return 1;
	}

	private static int routeHelp(CommandContext<FabricClientCommandSource> c) {
		var r = routes();
		var cur = r.current();
		say(c, "Mining Routes: look at a block and press the mark key (N, change it in the menu) to add it; again to remove it.",
				ChatFormatting.LIGHT_PURPLE);
		say(c, "Now: " + (cur.name.isEmpty() ? "unsaved route" : "\"" + cur.name + "\"") + ", " + cur.size() + " points.", ChatFormatting.GRAY);
		say(c, "/polychrome route save <name>  ·  load <name>  ·  list  ·  delete <name>", ChatFormatting.GRAY);
		say(c, "/polychrome route new  ·  undo  ·  export (copy)  ·  import [name] (paste)", ChatFormatting.GRAY);
		say(c, "/polychrome routes  -  the Routes menu: built-in Mineshaft routes, yours, import Skyblocker/Skytils codes",
				ChatFormatting.GRAY);
		return 1;
	}

	private static int listRoutes(CommandContext<FabricClientCommandSource> c) {
		var r = routes();
		List<String> names = r.names();
		if (names.isEmpty()) {
			say(c, "No saved routes yet. Mark some blocks, then /polychrome route save <name>.", ChatFormatting.GRAY);
			return 1;
		}
		say(c, "Saved routes (click one to load it):", ChatFormatting.LIGHT_PURPLE);
		for (String n : names) {
			var route = r.savedRoute(n);
			boolean open = route == r.current();
			c.getSource().sendFeedback(Component.literal((open ? " ▶ " : " • ") + n)
					.withStyle(s -> s.withColor(open ? ChatFormatting.GREEN : ChatFormatting.AQUA)
							.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/polychrome route load " + n))
							.withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(Component.literal("Load " + n))))
					.append(Component.literal("  " + route.size() + " points" + (route.island.isEmpty() ? "" : " · " + route.island))
							.withStyle(ChatFormatting.GRAY)));
		}
		return 1;
	}

	private static void say(CommandContext<FabricClientCommandSource> c, String text, ChatFormatting color) {
		c.getSource().sendFeedback(Component.literal(text).withStyle(color));
	}
}
