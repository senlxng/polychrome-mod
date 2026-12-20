# Polychrome — context for new chats

Client-side Fabric mod for **Hypixel SkyBlock**, Minecraft **26.2**. Mod id `polychrome`,
package `dev.senlxng.skyblockmod`, author senlxng (the only names to use anywhere: senlxng, senlong, sen.long), MIT. The original spec was
`$HOME/Downloads/skyblock-mod-prompt.md` (read only if needed).

**Versioning (since 2026-11-20):** `docs/PLAN.md` is now organised as `MAJOR.MINOR.PATCH`
versions: `0.0.1`–`0.0.10` = the old M1–M42 grouped by area, `0.1.0-alpha` = that baseline,
then the roadmap `0.1.1-alpha`…`0.4.1-alpha`, `0.5.x-alpha` Party & Co-op (later `0.6.x-beta`,
`1.0.0`). Work on ONE version at a time; each version bumps `mod_version` in
`gradle.properties` (jar `polychrome-<mod_version>+26.2.jar`), then build + smoke test + Horizon
test steps + wait for feedback. Done: `0.1.1-alpha` (`/poly` + `/po` aliases, DPS counts only
your own damage via `combat/DamageOwnership`), `0.5.0-alpha` (Party Menu, `party/` package; the
user asked for 0.5.x before 0.1.2). `0.5.1-alpha` (Party Alerts + Party
Highlights, opt-in through-walls), `0.5.2-alpha` (mining QoL: commissions count / area markers /
done counter, Pickobulus Preview, hidden cooldown spam, Etherwarp Preview, Dwarven Carpets glow;
Focus Mode removed). `0.5.3-alpha` (feedback: Count with wiki goals, event alerts
not fooled by commission names + quiet once per lobby, text-only markers, grounded wider slayer
ring, item list search cover / head names / Compare (C), Tooltip Scroll, Powder Mining chest
particle boxes + worm alert, `/polychrome guide`), built. `0.5.4-alpha` (Raw Craft Cost: tooltip line, every crafted/forged part
broken down to raw materials, `itemlist/RawCraftCost` + `RawCraftCostModule`, Shift = parts), built. `0.5.5-alpha`
(Hide Snow, Glacite Map HUD, Commission Blocks outlines), built, being tested. `0.5.6-alpha` (Mining
Routes: N marks blocks, numbered route with lines, `/polychrome route save|load|list|delete|new|undo|export|import`), built.
`0.5.7-alpha` (HOTM Powder, area outline + tint, Forge Helper with slightly rounded panels, calculator in
search boxes / signs, clickable snipes, Shift tooltip scroll fix), built. `0.5.8-alpha` (Forge Helper round 2:
resizable smaller panels, icon tabs, bookmarks, Can make, 3×3 / furnace recipe + tree, tooltips), built. `0.5.9-alpha` (tooltips on top of the Forge Helper via `ui/TooltipNow`, Tooltip Scroll down to one line), built. `0.5.10-alpha`
(Slot Locker `utilities/SlotLock*` + `MultiPlayerGameModeMixin`, pets in the item list `itemlist/PetCatalog`, item list search not focused on open, Glacite Map tunnels), built, waiting for feedback. **`0.5.11-alpha`** (Diana helper: one-use burrow
guess from the trail's curve, confirmed burrows with type, box; opt-in auto-share of rare finds), built, waiting for feedback.
**Current: `0.5.12-alpha`** (route library: 22 Mining Cult routes built in, Mineshaft routes auto-load from the sidebar
code, Routes menu `/polychrome routes`, Skyblocker/Skytils import), built. `0.5.13-alpha` (Glacite Map removed, see TRIED; mined ores/gems lose their outline the same tick via `RegionDraw.prune`, sweep 4 slices/tick; `render/BlockScan` reads chunk sections directly and skips sections whose palette can't hold a wanted block (ores/gems/carpets 5× cheaper); boss tag parsed once per name change), built, waiting for feedback. **`0.5.14-alpha`** (Rule Hotkeys: Scratch-like if / else block editor `ui/HotkeyRulesScreen`,
pure `hotkey/HotkeyRule`, any /command, one action per press; `module/setting/ButtonSetting`), built, waiting for feedback.
**`0.5.15-alpha`** (AH Same as Last: buttons on the auction price sign type the last price / last price for the same set;
pure `economy/AuctionPrices`, `AuctionPriceModule`; only types into the sign, the user presses Done), built, waiting for feedback; **`0.5.16-alpha`** (Mining Mode: `visuals/FlatBlocks` paints the stone + stained glass sprites one flat colour straight in the block
atlas on the GPU, instant, restored from the sprite images; pure `mining/MiningModeColors`), built, waiting for feedback;
**`0.5.17-alpha`** (Dark Menus `visuals/DarkMenus` repaints `textures/gui/container/*` on the GPU + `ContainerLabelsMixin`; storage
pages side by side `qol/StorageLayout` + `ui/StorageGrid`, also beside an open page; half-step GUI Scale `utilities/GuiScale` +
`WindowMixin` + `GuiRendererMixin`; `KeySetting` combos up to 3 keys, `isDown(window)`), built, waiting for feedback;
**`0.5.18-alpha`** (Chat Copy: ⧉ copy button on every game message, `ClickEvent.CopyToClipboard`, pure `chat/ChatCopy`,
registered before ChatModule), built, waiting for feedback; **`0.5.19-alpha`** (✖ "hide messages like this" button ->
`/polychrome filter hide <id>` + `filter undo`, Chat Hide repeats; pure `chat/ChatHide`; Chat Copy module shown as "Chat Buttons"),
built, waiting for feedback; **`0.5.20-alpha`** (Updater: `update/Updater` + `Versions`, `/polychrome update`, copies the
newest `build/libs` jar in as `.jar.new`, swapped at quit by a shutdown hook), built, waiting for feedback;
**`0.5.21-alpha`** (big storage view `ui/StorageOverlay`: all pages on one screen, the open page's real slots moved
into the grid via `SlotAccessor`, click another page = `/enderchest N` / `/backpack N`, pure `qol/StoragePages`;
replaces the 0.5.17 side view; No Fire Overlay `ScreenEffectRendererMixin`), built, waiting for feedback;
**`0.5.22-alpha`** (Scatha mining: pure `mining/WormWatch`, worm spawn cooldown box + last worm, "Worm" title with
"Scatha!" from the name tag, `ui/CrosshairBar` faint bars (left worm, right pickaxe ability); Cooldowns box skips mining
tools), built, waiting for feedback; **`0.5.23-alpha`** (Profile Viewer `/pv`: pure `profile/ProfileData` + `PlayerActions`,
`ui/ProfileScreen`, `ProfileViewerModule` (Party), Player Interactions button on Hypixel's right-click menu via
`UseEntityCallback` + `ui/PlayerInteractionsScreen`; own API key only, no public fallback), built, waiting for feedback;
**`0.5.24-alpha`** (Compare tab, pure `profile/ProfileCompare`,
`/polychrome compare <name>`, "Compare with me" button), built, waiting for feedback; **`0.5.25-alpha`** (Metal Detector solver, pure `mining/MetalDetector` +
`MetalDetectorModule`, treasure waypoint in the Mines of Divan), built, waiting for feedback; **`0.5.26-alpha`** (Profile Viewer second tab row: Collections, Minions, Bestiary,
Garden via pure `profile/ProfileGarden`), built, waiting for feedback; **`0.5.27-alpha`** (= roadmap 0.1.2: Own Message Highlight, pure
`chat/OwnMessage`, bar in ChatModule.formatMessage; Rainbow Purse, pure `scoreboard/RainbowPurse` in ScoreboardModule; Metal
Detector now reads while walking), built, waiting for feedback; **`0.5.28-alpha`** (Rainbow Purse animated: digits drawn per frame
via `TextBoxElement.drawLine`, colour modes + bounce patterns + speed in `RainbowPurse`), built, waiting for feedback; **`0.5.29-alpha`** (Profile Viewer without a key: recent auctions + bids
from Coflnet's public API, pure `profile/PublicTrades`, `ProfileService.fetchPublic`, credit line "Auction data: sky.coflnet.com";
never use other mods' keys), built, waiting for feedback; **`0.5.30-alpha`** (= roadmap 0.2.0: Item List "When to show" Always /
Only while searching / Right screen edge, Icon Scale 1–2× (`slot` field in ItemListOverlay), Scoreboard "Hide in menus"), built,
smoke test PASS, waiting for feedback; then
**`0.5.31-alpha`** (port to Minecraft **26.3**, Fabric API 0.169.4+26.3: GPU classes moved `com.mojang.blaze3d.*` -> `com.mojang.renderpearl.api.*`,
particle packet is a record (`x()`, `xDist()`, `xMaxSpeed()`), `InputConstants.isKeyDown(key)` (no window), `Type.KEYBOARD`, Q-drop now
`MultiPlayerGameMode.dropItem` (LocalPlayerMixin removed), swing `getModifiedSwingDuration`, hand depth clear in `GameRenderer.render3dHud`,
shaders need `layout(location=…)` (SPIR-V), pipelines need `withColorTargetState`; smoke test presses buttons via `onPress`), built,
smoke test 108 PASS, installed in hakeroni only (the "polychrome" instance is still MC 26.2, so don't install 0.5.31+ there); **`0.5.32-alpha`** (Puzzle Solvers for every puzzle room: pure `dungeon/puzzle/IcePath`,
`Boulder` (own BFS, not tables), `WaterBoard` (lever table); rooms found from chests with fixed blocks around them; facts
from Skytils' public solvers, no code copied; smoke steps 209–213), built, smoke test 109 PASS, waiting for feedback; **`0.5.33-alpha`** (fix: 26.3 uses SDL input numbers, so menu clicks and mod keys were dead; see the 26.3 gotcha below; config v4 converts saved keys), built, smoke test 111 PASS, waiting for feedback; **`0.5.34-alpha`** (new players start with only Updater, Item List, Item Prices, Safeguards on; new modules default off unless the user asks), built, waiting for feedback; then
back to `0.2.1-alpha`…`0.4.1-alpha` in order (version numbers keep counting up from 0.5.x so the updater sees them as newer). (2026-11-22: a 0.5.2–0.6.1 round was built and then rolled back to
0.5.1 on request, see the "0.5.2–0.6.1 round" row in `docs/TRIED.md`; don't redo it unless asked.)

**History (2026-11-02):** milestones 1–26 done (see `docs/PLAN.md`). Round 4 = the user's big
backlog in phases: M25 (Ice Walkers cyan, skill ETA to next ×10), M26 (Phase 1 core systems) and
M27 (Phase 2 Garden), M28 (Phase 3 Mining), M29 (Phase 4 Combat/Slayer), M30 (Phase 5 Dungeons), M31 (Phase 6 Fishing), M32 (Phase 7 Foraging), M33 (Phase 8 Enchanting), M34 (Phase 9 Alchemy/Pets/Carpentry/Runes) done; M35 menu groups + smart search, M36 (Phase 10 Economy), M37 (Phase 11 Rift/Kuudra/Events)
done; M38 Slayer Health Ring (3D gauge around the boss), M39 Reduce Motion, M40 (Phase 12 General QoL) done; M41 leftovers (git repo, Puzzle
Solvers, Party Finder gear) done; M42 (2026-11-09/10) Modrinth move, performance mods,
Focus Mode, Glossy Look (built then reverted on request: Polychrome Sky, modern + cozy menu
sketches, the Monet look, Mouse Tweaks, Seasonal Colours, the brush-stroke menu; the user wants a
clean, glossy, slightly reflective look): the whole backlog is built; waiting for live-testing feedback. Also open: real-Hypixel testing by the user. Details of each feature are in
`docs/USAGE.md` (list: `docs/FEATURES.md`; building: `docs/DEVELOPING.md`; `README.md` is the short GitHub page); the look is in `docs/STYLE.md`. Features that were tried and taken out (or
skipped) are in `docs/TRIED.md`: check it before suggesting something, and add a row for every
revert (latest: the Fast Travel Map, 2026-11-19, reverted after the first live look). Don't re-read those whole unless the task needs it.

## The user
- A beginner ("vibe coding"). Explain in plain words, keep the build green, give exact test steps.
- Wants to give feedback after each chunk of work before moving on.
- **Since 2026-11-17 the project plays in Horizon again** (Modrinth App was used 11-09..11-17).
  Instance "Polychrome" (id `polychrome`) at
  `~/Library/Application Support/horizon/instances/polychrome/` (Fabric 0.20.1, MC 26.2); its
  `mods/` has only Polychrome + Fabric API.
- In-game testing uses **their own account** in Horizon, **never offline mode**. Ask the
  user to press **Play** there. Never type passwords for them.
- The old Modrinth profile (`~/Library/Application Support/ModrinthApp/profiles/Polychrome/`,
  no longer used) also had the performance mods Sodium, Lithium, ImmediatelyFast, FerriteCore, Entity Culling, Dynamic FPS
  (the same versions `-Pcompat` tests). Never add other mods there without asking.

## Hard rules (from the spec)
- Hypixel: no automation, **no mob/player/NPC visible through walls** (entities depth-tested; NPC
  markers also gated by a raycast). Exception the user asked for (M26): fixed *places*
  (waypoints, via `WorldShapes.lines(true)`) may show through blocks, with a setting.
  Second exception, explicitly requested by the user (0.5.1-alpha, 2026-11-20): Party
  Highlights' setting **"Through walls [Use at Own Risk — Hypixel Disallowed]"**, OFF by default,
  lets party members and Diana mobs show through blocks (vanilla glow outline via
  `MobGlow.setParty` -> `state.outlineColor`). Third exception, asked for by the user (0.5.5-alpha,
  2026-11-26): Commission Blocks' setting "Through walls [Use at Own Risk — Hypixel Disallowed]",
  OFF by default, draws the commission ore outlines through blocks (x-ray on Hypixel). Everything
  else stays depth-tested, and no other feature may draw entities or blocks through walls.
  Only client-received data + public APIs. Sending chat/commands only on a key press, a click or a command.
  Single exception to that, asked for by the user (0.5.11-alpha, 2026-12-01): Party Alerts' setting
  "Auto-share rare finds [Use at Own Risk — Not Clearly Allowed by Hypixel]", OFF by default, may send one
  `/pc` message by itself for a rare Diana mob you dug out yourself (Minos Inquisitor, Sphinx, Manticore, King
  Minos) or, with its own switch that is also off, a rare Diana drop. Only in the Hub, during the event, in a
  known party, rate-limited, never queued (`party/DianaShare`). It covers only these party messages: nothing
  else may send by itself (no `/pl`, warps, other chats), and nothing moves, aims, digs or warps for the user.
  Don't add mobs to `PartyActivity.TAGS` (used by the through-walls highlight) when adding them to chat reading.
- Performance first: no allocations in tick/render hot paths, network off-thread, cache
  everything, throttle scans. Disabled modules have no listeners.
- Prefer Fabric API events. 17 mixins (0.5.21: + ContainerScreen.extractBackground (draw the big storage view
  instead of the chest), AbstractContainerScreen hasClickedOutside + extractLabels, SlotAccessor (Slot.x/y are final),
  ScreenEffectRenderer.submitFire cancel (No Fire Overlay); 0.5.17: + Window.setGuiScale HEAD/TAIL and GuiRenderer draw ortho + enableScissor for
  half-step GUI Scale, + AbstractContainerScreen/InventoryScreen extractLabels text colour for Dark Menus; 0.5.10: + LocalPlayer.drop HEAD for the Slot Locker drop key, + MultiPlayerGameMode.handleContainerInput HEAD for the Slot Locker; 0.5.5: + WeatherEffectRenderer.extractRenderState TAIL for Hide Snow;
  the particle mixin also has a HEAD cancel for snow particles): lightmap + living entity renderer (End Visuals,
  Fullbright), camera FOV + mouse (Zoom), ClientPacketListener.handleParticleEvent TAIL (Diana
  trail + burrows, only in the Hub with a spade on the hotbar; Powder Mining chest particles; one boolean check each when not listening), LivingEntity.getCurrentSwingDuration (Reduce
  Motion slow swing), GameRenderer.renderLevel before the hand's depth clear (Glossy Look's
  depth-reading effect; 26.x depth is reversed). (Focus Mode was removed in 0.5.2; a new one is
  planned later.) Add more only when Fabric has no event.
- Adding a module = one class in `module/impl` + one line in `module/Modules.java`.
- Parsers fail quietly (`QuietLog.warnOnce`), never crash the game.

## Git
Repo on branch `main`. Since 2026-11-17 `origin` = private GitHub `senlxng/polychrome-mod`; the
old repo `senlxng/polychrome` is the remote `old-origin` (no longer pushed). `.gitignore` keeps out
`build/`, `.gradle/`, `run/` (configs, saves, third-party shader zip) and `logs/`. The user's API
key lives in `run/config` / the game instance's config only, never in `src`.

First GitHub release: `v0.5.34-alpha` (2026-12-20, pre-release, jar attached). Never run `gradlew clean`: it
deletes the older version jars in `build/libs`.

## Build / test (macOS, zsh)
Java 25 isn't installed system-wide; use the JDK left in Horizon's folder (just a Java location):
```
export JAVA_HOME="$HOME/Library/Application Support/horizon-launcher/minecraft/runtime/java-runtime-epsilon/mac-os-arm64/java-runtime-epsilon/jre.bundle/Contents/Home"
./gradlew build            # compile + 411 unit tests + jar -> build/libs/polychrome-<mod_version>+26.2.jar
./gradlew runSmokeTest     # ~2 min, real game: checks every feature, screenshots run/screenshots/
./gradlew runSmokeTest -Pcompat   # same + Sodium/Lithium/ImmediatelyFast/Iris (dev only, localRuntime)
```
- Read smoke results with: `grep -E "\[smoketest\]" <log>`; every line should say PASS, plus a
  `cost (...)` line with per-module µs.
- Smoke test = `DevSmokeTest.java` (steps 0–214, one per 40 ticks; enabled by
  `-Dpolychrome.smoketest=true`). It creates `run/saves/New World` each run: delete it by its
  exact path (a glob `rm -rf run/saves/*` is blocked by a safety check). It restores the
  settings it changes.
- Shader test: `run/shaderpacks/ComplementaryReimagined_r5.9.3.zip`; turn on by setting
  `shaderPack=ComplementaryReimagined_r5.9.3.zip` in `run/config/iris.properties` (currently
  empty = off), then run with `-Pcompat`.
- Since 0.5.20 a running game can update itself: after `./gradlew build`, the user clicks [Update] in chat (or
  `/polychrome update`) and restarts; that never touches the running jar. `tools/install.sh` is still the way when
  the game is closed (or for an instance older than 0.5.20).
- Install for the user: `tools/install.sh` (hakeroni + polychrome; or name the instances). It skips
  an instance whose game is running: ask the user to close the game, then run it again. Never `cp`
  over the jar: overwriting it under a running game crashed it twice (2026-11-29 and 11-30,
  "ZipFile invalid LOC header" when a class was first used).
- Long runs: redirect output to a log in the scratchpad and grep it (don't stream the game log).

## Versions
MC 26.2 (unobfuscated, Mojang names, no Yarn), Fabric Loader 0.20.1, Fabric API 0.161.0+26.2,
Loom 1.19-SNAPSHOT (`net.fabricmc.fabric-loom`, plain `implementation`/`localRuntime`, no `mod*`
configurations), Gradle 9.8.2, Java 25, mixin compatibility `JAVA_25`, MixinExtras available.

## 26.2 API gotchas (verified with javap; check the jar before guessing)
- **26.3 input = SDL, not GLFW**: mouse left = `InputConstants.MOUSE_BUTTON_LEFT` (1), right = 3; key numbers are
  SDL scancodes (`InputConstants.KEY_O` = 18). Never write raw button/key numbers; old GLFW numbers go through
  `config/GlfwToSdl`. Smoke tests must send real input (`DevSmokeTest.realClick/realKey`, real window handle).
Minecraft jar: `.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-merged-a8e9c7b123/26.2/*.jar`
(use `$JAVA_HOME/bin/javap -cp <jar> -public <class>`; Fabric jars are in `~/.gradle/caches`).
- GUI: `GuiGraphicsExtractor` (`fill`, `outline`, `text`, `centeredText`, `fillGradient`, `item`,
  `itemDecorations`, `setTooltipForNextFrame`, `pose()` = Matrix3x2fStack). Screens use
  `extractRenderState` / `extractBackground`; input via `MouseButtonEvent`/`KeyEvent`/`CharacterEvent`.
- `mc.gui.screen()` / `mc.gui.setScreen()`, `mc.gameRenderer.mainCamera()`, `Identifier`.
- ItemStacks can't be created before a world is loaded ("Components not bound").
- Fabric per-screen events are reset on every screen init → register in `ScreenEvents.AFTER_INIT`.
- Container position: `leftPos`/`imageWidth` are protected; read via VarHandle (`ItemListOverlay`).
- World drawing: `LevelRenderEvents.COLLECT_SUBMITS` → `SubmitNodeCollector.submitCustomGeometry`
  with `RenderTypes.lines()`, text with `Font.DisplayMode.NORMAL` (never SEE_THROUGH).
- Lightmap: `LightmapRenderStateExtractor.extract` fills `LightmapRenderState` (mixin target).
- Entity glow: Fabric `LivingEntityRenderLayerRegistrationCallback` + `RenderTypes.eyes(white)`.
- Client commands: `ClientCommandRegistrationCallback`, `ClientCommands.literal/argument`.
  `/pc` is Hypixel party chat, so ours is `/polychrome`; `/poly` and `/po` redirect to it
  (`PolychromeCommand.ALIASES`).

## Code map (`src/main/java/dev/senlxng/skyblockmod/`)
- `PolychromeClient` entrypoint: registers keys, ONE Fabric listener per event forwarding to
  `module/ModuleManager` (arrays rebuilt on toggle; per-module timing when profiling; a module
  that throws is turned off). Listener interfaces in `module/listener/` (Tick, Hud, Message,
  Tooltip, Location, Screen, WorldRender).
- `module/Module` base (settings, `addHud`, `saveData/loadData`), `module/setting/*`
  (Boolean, Number, Choice, Color, Key). `config/ConfigManager` → `config/polychrome.json`
  (v2, debounced async save, atomic write); `ConfigMigrations` (v1→v2 moved Debug Overlay corner).
- `skyblock/`: `SkyblockContext` (sidebar every 10 ticks, tab every 20; island enum, zone,
  purse, bits, server, profile, skills, objective, slayer), pure parsers `ScoreboardParser`,
  `TabListParser`, `ActionBarParser`, `TextUtil`; skills: `Skill` (XP tables), `SkillTracker`, `XpRate`.
- `hud/`: `HudElement` (fractional position + scale, saved per module), `TextBoxElement`,
  `SkillHudElement`. `ui/HudEditScreen` (drag/snap/scale/reset), `ui/MenuScreen` (Right Shift
  menu, cards, settings, dropdown + colour picker popups; grouped scrolling sidebar; `ui/MenuSearch`
  scored search over names/settings/commands), `ui/Theme`, `ui/Hsv`.
- Modules (`module/impl/`): DebugOverlay + Capture (General), SkillTracker + Scoreboard + BossBar (HUD), ItemInfo + ItemPrices +
  ItemList + BazaarOrders (Items), NpcHighlight + QuestTracker (Quests), EndVisuals (Visuals), SlayerTracker (Slayer), DungeonMap + DungeonSecrets (off by default) + RunProfit (Dungeons), Fullbright + Zoom +
  CommandHotkeys (Utilities). `UpcomingFeatures.LIST` is empty, so the Upcoming tab is hidden;
  sidebar is grouped (Category.group) and scrolls; Category.usefulOn(island) marks tabs.
- `price/`: `PriceService` (bazaar api.hypixel.net 60 s, lowest BIN hysky.de 60 s, average
  sky.coflnet.com/api/prices/neu 10 min; disk cache `config/polychrome/cache/`), `PriceKeys`
  (per-source names for pets/books/runes), `ItemKeyReader` (custom_data), `PriceParsers`.
- `dungeon/` (`DungeonMap` pure map reader, `DungeonMapElement`, `DungeonMapSample` for tests,
  `RoomPrint` + `SecretStore` (learned secrets, pure), `DungeonRun` (shared run state),
  `DungeonState` (in dungeon, layout), `RewardChest`). Secrets are learned, never copied.
- `slayer/` (`SlayerType` tables, `SlayerTracker` pure). `PolychromeCommand` also has `slayer reset [all]`.
- `bazaar/BazaarOrders` (menu + chat parsing, pure). `ItemDb.byName` for name -> id.
- `debug/`: `Capture` + `CaptureLog` (/polychrome capture, Capture module), `Seen` (/polychrome status).
  When the user sends a capture file: turn its lines into samples + tests, then fix parsers.
- `scoreboard/SidebarFormatter`, `bossbar/` (`BossTag`, `BossBarElement`). Vanilla sidebar /
  boss bar replaced via `HudElementRegistry.replaceElement` in the module constructors.
- `ChatFormatting` in 26.2 has no colour/char getters (only `toString()` = "§x"); use
  `skyblock/LegacyText` for Component -> "§" strings.
- `iteminfo/`: `ItemInfo` (stats/type/enchants, pure), `EnchantData` (`resources/polychrome/item_info.json`,
  overridable in config). `itemlist/` also has `LegacyText` (§ codes -> runs).
- `itemlist/`: `ItemRepository` (Hypixel /v2/resources/skyblock/items daily, gzipped cache;
  NEU repo item JSON per click), `LegacyMaterials` (1.8 names → modern ids), `ItemSearch`
  (`@rarity`/`@category`), `ItemStacks` (lazy, cached), `ItemListOverlay` (panel), `NeuItem`/`Recipe`.
- `npc/`: `NpcNames` (UUID v2 = NPC, label rules), `NpcLocations` (learned spots + waypoints,
  saved in module data). `PolychromeCommand` = `/polychrome npcs|waypoint|menu|hud`.
- Round 4 shared systems: `highlight/` (`MobGlow` table drawn by `visuals/GlowLayer`, `MobRules`),
  `render/WorldShapes` (lines/boxes/beams/labels, through-walls style for places), `waypoint/`
  (`WaypointService` temporary waypoints any feature can add, `SharedCoords`), `chat/`
  (`ChatRules`, `BuiltInFilters`; modules implement `ChatFilterListener`, messages enter via
  Fabric ALLOW_GAME so readers see hidden lines), `ui/ContainerAccess` (menu VarHandles),
  `itemfind/ItemQuery`, `dungeon/PartyFinder`. Modules: MobHighlight (Visuals), Waypoints +
  Safeguards (Utilities), Chat (General), ItemFinder (Items), PartyFinder (Dungeons).
- Garden (M27): `garden/` pure readers + `GardenState` (shared tab/pest/XP state; modules call
  `GardenState.tick()`/`onChat`), `SkyblockContext.tabLine/tabIndented` (setTabForTest pins a
  fake tab), `price/ItemValue`, `hud/BarBoxElement`, `ui/Alerts`. Modules in Category.GARDEN:
  FarmingTracker, Pests, Visitors, Composter, Jacob, FarmingFortune.
- 0.5.12 (routes): `mining/Mineshafts` (sidebar code JADE_1 / RUBY_C -> type), `RouteLibrary` (loads
  `assets/polychrome/routes/library.json`; source data in `docs/routes/`), `RouteImport` (Skyblocker, Skytils,
  ColeWeight, x y z; WP: -> converter hint), `ui/RoutesScreen`. `MiningRoute` has area / ordered / by / libraryId
  / per-point notes. Library routes are never edited in place (marking makes a copy). Waypointer is GPL: never copy
  its code; convert WP: codes offline and add only coordinates.
- 0.5.11 (Diana): pure `events/DianaGuess` (cubic fit of the trail; first control point = 4 blocks along the view
  + 3 up, so d = 3u + sqrt(9u²+7); no guess unless the points are one curve and `steady()`), `DianaParticles`
  (exact particle numbers), `DianaBurrows` (confirmed burrows + one guess, dig / gone / clear rules), `DianaEvent`
  (chat lines, is the event on), `party/DianaShare` (auto-share decision). `DianaState` = the glue (packets, dig
  block, particle rings for `/polychrome capture`). A new `mc.level` = a new lobby (Hub -> Hub has no location
  change). `WaypointService.replaceSource`, `Waypoint.area` (flat 3x3 outline).
- 0.5.10: `utilities/SlotLockRules` (pure) + `SlotLock` + SlotLockModule (L over a slot), `mixin/MultiPlayerGameModeMixin`
  (10 mixins now), `itemlist/PetCatalog` + `ItemRepository.loadPets` (NEU petnums, own thread), `GlaciteGrid` open-tunnel cells.
- 0.5.9: `ui/TooltipNow` (draw a tooltip now on a new stratum: panels drawn in afterExtract cover the queued one),
  `TooltipWindow` scrolls any tooltip down to one line.
- 0.5.8: `forge/RecipeTree` (pure), ForgeHelperView rewrite (resizable panels, icon tabs, bookmarks, recipe/tree),
  `HotmTree.tier`, `ForgeFlips.hotmNeeded` + Category.BOOKMARKS.
- 0.5.7: `render/RegionMesh` (pure) + `RegionDraw` (patch outlines + tint), `mining/HotmTree` (pure) + HotmModule,
  `forge/` (ForgeFlips pure, ForgeHelperView) + ForgeHelperModule + `ui/ForgeScreen` + `ui/Round` (rounded only there),
  `ui/Calc` (pure) + CalculatorModule, `economy/AuctionLookup` (snipe click), `ItemListOverlay.hiddenOn`.
- 0.5.6: `mining/MiningRoute` (pure, ColeWeight import/export) + MiningRoutesModule, `/polychrome route ...`.
- 0.5.5: `utilities/HideSnow` + HideSnowModule (Visuals), `mining/OreKind` (pure) + `OreBlocks`, CommissionBlocksModule,
  `mining/GlaciteGrid` (pure) (removed in 0.5.13).
- 0.5.4: `itemlist/RawCraftCost` (pure, recursive crafting+forge breakdown, loop-safe) + RawCraftCostModule (Items).
- 0.5.3: `mining/ChestParticles` + PowderMiningModule, `itemlist/Compare` (C key in ItemListOverlay),
  `ui/TooltipWindow` + TooltipScrollModule (registered LAST), `ui/GuideScreen` + `assets/polychrome/guide.txt`
  (`/polychrome guide`), `Waypoint.textOnly`, `MiningEvent.eventLine`/`area`, `CommissionGoals.builtIn`.
- 0.5.2: `mining/CommissionGoals` (count goals from the menu), `CommissionCounter` (done + /hr),
  `CommissionPlaces.dwarvenSpot`, `Pickobulus` + PickobulusModule, `PickaxeAbility` cooldown
  lines (PickaxeModule is a ChatFilterListener), `utilities/Etherwarp` + EtherwarpModule,
  DwarvenCarpetsModule; SkyblockContext reads every 5 ticks on mining islands.
- Mining (M28): `mining/` pure readers + `MiningState`, `ZoneMap` (learned zone centres),
  `skyblock/TabWidget`, `ui/Direction`. Modules in Category.MINING: Commissions, Powder,
  MiningEvents, CrystalHollows (`/polychrome ch add|clear`), Fossil, Gemstones, Pickaxe.
- Combat (M29): `combat/` pure readers, `bossbar/SlayerBoss.current()` (shared cached boss
  search). Slayer Tracker has the RNG meter; BossFight (Slayer), Dps, DropLog
  (`/polychrome drops`), Bestiary in Category.COMBAT. SlayerRing (M38, `combat/HealthRing`,
  debugQuads depth-tested) in Category.SLAYER.
- Dungeons (M30): `dungeon/DungeonText`, `DungeonSplits`, `Catacombs`, `PlayerStats`,
  `ProfileService` (Hypixel API with the user's key, `/polychrome apikey`), `MobGlow.setExtra`.
  Modules: DungeonSplits, Teammates, Puzzles, Croesus; PartyFinder shows stats + gear
  (`dungeon/Gear`, NBT from the profile API). M41: `dungeon/puzzle/` (Quiz, TicTacToe,
  CreeperBeams, IceFill, TeleportMaze) + PuzzleSolversModule. No Water Board/Boulder (needs
  per-layout tables).
- Fishing (M31): `fishing/` (SeaCreature, TrophyFish, FishingStats.SHARED). Modules in
  Category.FISHING: SeaCreatures, TrophyFish, Bobber, Hotspots; `/polychrome fishing|trophy|hotspots|note`.
- Foraging (M32): `foraging/` (ForagingText, RegrowTimes, ChopWatcher shared chop detection).
  Modules in Category.FORAGING: ForagingTracker, TreeTimers.
- Enchanting (M33): `enchanting/Experiments`; Experiments + EnchantValue in Category.ENCHANTING.
- QoL (M40): `qol/` (Cooldowns, StorageStore, Session, TabLayout); modules Cooldowns, Storage
  (`ui/StorageScreen`, `/polychrome storage [words]`), Session (`/polychrome session`), TabList
  (replaces PLAYER_LIST); Item Finder follows `ItemListOverlay.query()`.
- Events (M37, Category.EVENTS): `events/` (SkyblockCalendar, EventText, Election + ElectionService,
  DianaGuess + DianaState, EggSpots). Modules: Rift, Kuudra, EventCalendar (`/polychrome events|mayor`),
  Diana (particle mixin), EggHunt.
- Economy (M36, Category.ECONOMY): `economy/` (CraftFlips, Snipes, NetWorth, Minions, TradeText),
  `price/StackValue`, `ui/SideBox`. Modules: CraftFlip (`/polychrome flips`), Snipes (`/polychrome
  snipe ...`, notify only), NetWorth (`/polychrome networth`), Minion, Trade (lowball box).
- Skills (M34, Category.SKILLS): `alchemy/` (BrewTimers, EffectText), `pets/` (PetLevels XP table,
  PetText, PetProgress, PetScore, PetState = active pet's held item), `carpentry/CarpentryXp`
  (learned per craft, never guessed), `runes/RuneText`. Modules: Brewing, Effects (tab footer via
  VarHandle), PetTracker, PetScore ("Pet Helper"), Carpentry (`/polychrome carpentry`), Runes;
  `/polychrome pets`. `ItemValue.rune`, `SkyblockContext.tabRaw`.
- Party (0.5.0, Category.PARTY): `party/` (`Party` state, `PartyChat` pure chat reader,
  `PartyActions` exact `/p` commands + name check), `PartyModule`, `ui/PartyScreen`
  (`/polychrome party`, menu button left of search, unbound key). 1 click = 1 command.
  0.5.1: `party/PartyActivity` (Diana mob shares with coords, drops, dig lines, name tags),
  PartyAlertsModule (alerts, `party_alert` beacons, one-press Diana share), PartyHighlightsModule
  (depth-tested box / unicolor via `MobGlow.setParty`; opt-in through-walls outline),
  `highlight/NameTags.mobUnder` (shared with Mob Highlights).
- `quest/QuestTracker`. `visuals/`: `EndVisuals` (shared state, Iris check cached 1 s),
  `GlowLayer`, `ColorMath`. `utilities/`: `Fullbright`, `Zoom`, `ReduceMotion` (state the mixins read).
  `mixin/`: `LightmapExtractorMixin`, `LivingEntityRendererMixin`, `CameraMixin`, `MouseHandlerMixin`,
  `ClientPacketListenerMixin`, `LivingEntitySwingMixin`.
- In-menu mouse: `MouseHandler.isLeftPressed()` is only updated with NO screen open; never
  use it inside screens (broke the item list drag). Use Fabric drag/release events.
- Tests in `src/test/java/...` with samples in `src/test/resources/samples/`.

## Known unknowns (verify on live Hypixel)
Test samples were written from known formats, not captured live: scoreboard/tab widgets,
action bar skill text, chat lines "OBJECTIVE COMPLETE" / "SLAYER QUEST …". Garden (M27) formats are also unverified: tab widgets (Pests/Composter/Visitors/Jacob's/Stats),
pest spawn chat, visitor "Accept Offer" lore, milestone/Garden level lore, contest sidebar lines,
tool counter keys "mined_crops"/"farmed_cultivating". Mining (M28) too: Commissions/Powders widgets,
event lines, pickaxe ability chat, drill lore, Fossil Excavator names, some gem glass colours.
Skills (M34): brewing stand menu timer on Hypixel, tab footer / effect widget lines, /effects
"Remaining:" lore, Pet widget lines + name colours, summon/Autopet chat, pet score rules, "Craft Item"
result slot 23. Economy (M36): minion menu lore/slots/produce, trade window layout + coin items,
"Bank:" tab line, storage menu titles. QoL (M40): ability lore, cooldown chat, tab player-name indentation.
Puzzles/gear (M41): quiz questions + ⓐⓑⓒ lines + answers, tic-tac-toe map pixels/first
mover, ice/creeper/teleport room layouts, teleport facing the exit, profile `inventory.*.data`.
0.5.26: Garden level XP table, `/v2/skyblock/garden` field names, bestiary kill keys ("zombie_1").
0.5.25: the action bar wording "TREASURE: 12.3m", whether the distance is from your feet or eyes, the zone name
"Mines of Divan" on the sidebar.
0.5.23: Hypixel v2 member keys (`currencies.coin_purse`, `profile.bank_account`, `skill_tree.experience.mining`,
`inventory.equipment_contents`, `bag_contents.talisman_bag`), that right-clicking a player opens a container screen.
0.5.22: the 30 s worm spawn cooldown, Worm/Scatha name tags "[Lv5] Worm" / "[Lv10] Scatha" on armor stands.
0.5.21: that `/enderchest N` and `/backpack N` open those pages on Hypixel, backpack titles "... Backpack (Slot #N)",
that the top row of every storage page is glass + buttons.
0.5.15: the Create (BIN) Auction menu titles, the sold item in slot 13, Hypixel's price sign reading line 1.
0.5.12: that the Mineshaft sidebar really shows the code (`JADE_1`; known only from Waypointer's source), that the
library coordinates line up in every shaft of a type.
0.5.11 (Diana): every particle number (from SkyHanni's public source, not captured by us), that the trail is
complete enough for a guess, dig / chain / "isn't active" lines, lead-ins and articles in "You dug out ...",
whether burrow particles keep coming while you stand there. The dust arrow after digging is only recorded in
captures, not used (its colours/distances are unclear). Hypixel's support pages refuse automated reading, so
its rules are known only from search results that quote them.
0.5.3: real event lines (do they name an area?), the treasure chest particle type, the worm line
wording, wiki commission counts. 0.5.2: Commissions menu lore "x/y", the "is on cooldown for Xs" wording, pickaxe lore naming
Pickobulus, Pickobulus blast radius / throw range, the built-in Dwarven Mines area spots.
Party (0.5.0/0.5.1): every party chat line and the `/pl` layout/dot colours, dig lines, Diana mob
name tags, the formats other mods use when sharing coordinates.
Events (M37): Rift timer line, Kuudra chat/chest, calendar
epoch + event dates, spade particle type, burrow/egg chat. Also unverified live:
reading `custom_data` from real Hypixel items, NPC detection on real NPCs. When the user sends
screenshots of real lines, add them as samples + tests, then fix the parser.
