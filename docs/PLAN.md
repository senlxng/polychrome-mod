# Polychrome plan

Client-side Fabric mod for Hypixel SkyBlock. Mod ID `polychrome`, package `dev.senlxng.skyblockmod`.

## Versions (checked 2026-10-31)

| Thing | Version | Why |
|---|---|---|
| Minecraft | **26.2** | What Skyblocker and SkyHanni target today; Sodium is stable on 26.2 (26.3 only has a beta). Hypixel requires a recent version (reported 1.21.9+ since Feb 2026), so 26.2 is safe. Your Horizon "Hypixel Skyblock" instance is also 26.2. |
| Fabric Loader | 0.20.1 | Latest stable |
| Fabric API | 0.161.0+26.2 | Latest for 26.2 |
| Fabric Loom | 1.19-SNAPSHOT | What Fabric's own 26.2 template uses |
| Mappings | none (Mojang names) | Minecraft 26.x ships unobfuscated, so Yarn ended at 1.21.11 |
| Java | 25 | Required by Minecraft 26.x |
| Gradle | 9.8.2 (wrapper) | From Fabric's template |

## What we learned from Skyblocker / SkyHanni / Firmament

Licences: Skyblocker is LGPL-3.0, SkyHanni LGPL-2.1, Firmament GPL-3.0. We only borrow
**ideas**, never code.

- **Item ID:** SkyBlock items carry their ID in the `minecraft:custom_data` component, key `id`
  (e.g. `HYPERION`). Pets/enchanted books/runes need extra keys (`petInfo`, `enchantments`, `runes`) to
  build a unique price key. Cache the parsed ID per stack.
- **Location:** Mods read the tab list "Area:" line and the scoreboard; Skyblocker also uses the official
  Hypixel Mod API location packet. We start with tab list + scoreboard (no extra dependency) and can add the
  Hypixel Mod API later (published for 26.1; your Horizon SkyBlock instance already runs
  `HypixelModAPI-1.0.2+build.1+mc26.1` on 26.2, so it works there).
- **Item list data:** The NotEnoughUpdates REPO (GitHub) is what everyone uses: one JSON per item, with
  recipes, NPC info and wiki links. Hypixel's `/v2/resources/skyblock/items` has names/rarities but no recipes.
  Plan: NEU repo zip (downloaded once, updated by commit hash), Hypixel items resource as fallback.
- **Prices** (tested 2026-10-31):
  - Bazaar: `https://api.hypixel.net/v2/skyblock/bazaar` (public, no key) ✅
  - Lowest BIN: `https://hysky.de/api/auctions/lowestbins` (Skyblocker's service) ✅
  - `moulberry.codes` (old NEU endpoint) is **down** (HTTP 525) ❌ — not used.

## Milestones

Each milestone ends with: `./gradlew build` passes, how to test in-game, wait for feedback.

### M1 — Project setup, module system, config, menu ✅
- Gradle project, `fabric.mod.json`, client entrypoint.
- `Module` base class + `ModuleManager` (register one line per module). Disabled modules have no listeners.
- `Category` enum (General, HUD, Items, Visuals, Quests, Upcoming).
- Settings: boolean, number slider, choice, colour, keybind (data only in M1; editors arrive with the modules that need them).
- Config: `config/polychrome.json`, versioned, migration hook, saved on change (debounced, off the main thread).
- Main menu on **Right Shift**: sidebar, module cards with toggle + gear, search box, Upcoming tab from a simple list.
- Two real modules to prove the system: **Debug Overlay** (FPS + per-module timing, empty for now) and **HUD Edit Mode** placeholder.

### M2 — SkyBlock context, HUD framework, debug timings ✅
- `SkyblockContext`: on SkyBlock, co-op, island (enum + raw name), zone, server, profile, purse,
  bits, motes, SkyBlock level, date/time, objective. Sidebar every 10 ticks, tab list every 20,
  re-read right away on server switch. `LocationListener` for island changes.
- Parsers (`ScoreboardParser`, `TabListParser`, `TextUtil`) are plain Java and never throw on bad
  input; reading errors are logged once (`QuietLog`) and the last good values stay.
- Unit tests with sample text in `src/test/resources/samples`. **Note:** the samples are written
  from known Hypixel formats, not captured live yet — capture real ones on Hypixel and add them.
- `HudElement` base + `TextBoxElement`; positions saved per module under `"hud"` in the config.
- HUD edit mode (menu button or an unbound key): drag, snap, scroll to scale, right-click reset,
  arrow-key nudge, Reset all.
- Debug Overlay = two movable boxes: Timings and SkyBlock data. Config v2 migration moves the old
  "corner" setting into the new HUD position.
- Smoke test feeds a fake Hypixel-style scoreboard/tab list through the real reading code and
  drags a HUD element to check snapping.

### M3 — Skill progress + XP/hour (spec 4.1) ✅
- `ActionBarParser`: "+X Skill (cur/needed)" with k/M/B, "(45.2%)" and maxed "(total)" forms.
- `TabListParser` reads the Skills widget ("Farming 55: 45.2%", roman numerals, "MAX").
- `Skill` enum with XP tables (standard 0–60, Runecrafting, Social); level is worked out from
  the "needed" number, tab list fills gaps.
- `SkillTracker` counts XP from how much the progress number rose (Hypixel repeats the same
  action bar message), handles level-ups, guards against misread spikes.
- `XpRate`: rolling window of active time (default 5 min), pauses after 60 s idle, ring buffer,
  no allocations. Reset key.
- Skill Tracker HUD box (movable in edit mode): skill + level, %, bar, XP, XP/h, time to next level.
- `MessageListener` added to the module system (one Fabric chat listener for all modules).
- **Note:** action bar samples are from known Hypixel formats; check on Hypixel.
### M4 — Item prices in tooltips (spec 4.2) ✅
- Endpoints (tested 2026-11-01): Hypixel bazaar (gzip, ~0.5 MB, 60 s), hysky.de lowest BIN
  (60 s), Coflnet `/api/prices/neu` as the average (10 min; it is cached 10 min server-side).
  Not used: moulberry.codes (down, HTTP 525), hysky.de averages (404), lb.tricked.dev (works,
  kept as a fallback idea).
- `PriceKeys` maps an item to each source's name (pets `LVL_100_LEGENDARY_X` / `X;4`, books
  `ENCHANTMENT_X_5`, runes `X_RUNE_1` / `RUNE_X_1`); `ItemKeyReader` reads `custom_data`.
- `PriceParsers` stream the JSON (bazaar order books are skipped, never built in memory).
- `PriceService`: one background thread, `HttpClient` created off the game thread, 30 s
  timeouts, exponential backoff up to 10 min, logged once, disk cache loaded at start,
  maps swapped whole (no locks). Off Hypixel only one startup fetch.
- Tooltip: keys cached per stack (weak identity map), lines cached until item / count /
  Shift / prices / settings change. `TooltipListener` added to the module system.
- Smoke test checks real prices for four items, also on real ItemStacks inside a test world
  (added in M5).
### M5 — Item list panel (spec 4.3) ✅
- Data: Hypixel `/v2/resources/skyblock/items` for the list (official, 5,682 items, ~1.9 MB
  gzip, daily, cached gzipped). NEU repo files per item for recipes, fetched on click, cached
  a week; ids are checked against a safe pattern before being used as file names.
- `LegacyMaterials`: Hypixel's 1.8 material names + damage (327 used) -> modern items
  (colours, woods, flowers, skulls, discs, renames). Hypixel `item_model` used when the
  resource pack has it (checked against the missing model, rebuilt on resource reload).
- `ItemSearch`: words over pre-lowercased name/id/category, `@rarity` / `@category` filters,
  results cached per query.
- Panel: per-screen Fabric events (re-registered on each init, Fabric clears them),
  container position read via VarHandle (26.x keeps Mojang names, no mixin), virtualised
  grid (only visible rows), ItemStacks built lazily once, info view with recipe grid / forge
  inputs, ingredient navigation with history. Attach on open: ~0.06 ms.
- Keys: O toggles (setting), Ctrl+F search, Backspace back; typing never triggers inventory keys.
- Creative inventory is skipped (it has its own search; Hypixel never uses creative).
### M6 — NPC + quest highlighting (spec 4.4) ✅
- NPCs: fake players with UUID version 2 (plus villagers), named by the top name stand
  above them; mob tags ("[Lv5] … ❤") and "CLICK" lines are ignored (`NpcNames`).
- Line of sight, twice over: markers use depth-tested `RenderTypes.lines()` and
  `Font.DisplayMode.NORMAL` text via `LevelRenderEvents.COLLECT_SUBMITS`, and an NPC is only
  marked after a raycast (`ClipContext.Block.VISUAL`, glass is see-through) reaches its head
  or middle. Smoke test: villager in view marked, villager behind a stone wall not.
- Scan every 10 ticks, sight checks every 5, fixed arrays; shapes are reusable renderers.
- `NpcLocations`: learned per island, saved in the module's config `data`, max 500,
  `/polychrome waypoint …` client command (Brigadier, Fabric client commands; not `/pc`,
  which is Hypixel's party chat). Waypoint pole + label (depth-tested) and a HUD arrow box.
- Quest Tracker: scoreboard "Objective" block (up to 3 wrapped lines) and "Slayer Quest" block,
  objective changes count as done, chat "OBJECTIVE COMPLETE" / "SLAYER QUEST …" lines.
  **Note:** chat formats are from memory of Hypixel; check them live.
- New module hooks: `WorldRenderListener`, `Module.saveData/loadData`.
### M7 — End visuals (spec 4.5) ✅
- Active when `SkyblockContext.island() == THE_END` (setting "Any End world" for single player).
- Darker world: mixin at the end of `LightmapRenderStateExtractor.extract` scales sky factor and
  ambient colour by the brightness setting, block light by half as much (torches and lit mobs
  stand out); the vanilla lightmap shader does the rest. Eased in/out over ~0.5 s. No gamma.
- Pink mobs: mixin on `LivingEntityRenderer.extractRenderState` marks hostile mobs (Fabric
  `RenderStateDataKey`) and raises their block light; `PinkGlowLayer` (registered with Fabric's
  layer callback) draws the model again with `RenderTypes.eyes` + a white texture in the glow
  colour, like enderman eyes: additive, depth-tested, no outline. Multiplying the model colour
  was tried first and dropped: it can't brighten black textures (endermen).
- Iris: `IrisApi.isShaderPackInUse()` via reflection; with a pack on it pauses and posts one
  chat notice (setting to try anyway). Not tested with Iris here (not installed in dev).
- Smoke test: End dimension, two endermen, world light 55%, both glowing; screenshots before/after.
### M8 — Polish and compatibility ✅
- `./gradlew runSmokeTest -Pcompat` adds Sodium 0.9.2, Lithium 0.25.3, ImmediatelyFast 1.16.5
  and Iris 1.11.4 from Modrinth's Maven (`localRuntime`, dev only). All checks pass with and
  without the Complementary Reimagined shader pack (results in the README).
- Iris finding: the pink glow layer works under shaders, the lightmap darkening has no visible
  effect, so with a pack on End Visuals skips only the darkening (notice once; setting to force).
- Costs measured in the smoke test (README "What it costs"); End Visuals' Iris check is cached
  for a second (also fixed an overflow that stopped the check from running).
- Item list: info view text, price lines, counts and vanilla ingredient stacks are built once
  and reused; grid header text only rebuilt when numbers change.
- Settings: real dropdown for choices and a colour picker (saturation/brightness square, hue
  bar, swatches, hex box, preview), kept inside the panel. HSV maths unit-tested.
- Smoke test made robust: fixed facing for the NPC wall scene, no pause on lost focus,
  settings restored at the end.
- Spark how-to in the README; Polychrome's own profiler (Debug Overlay) covers per-module cost.

## Round 2 (planned 2026-11-01)

Ten new features, grouped so each milestone is testable on its own. Same rules as before:
client-side only, every feature is a module (or setting) in the Right Shift menu, nothing that
acts for the player. Each milestone ends with: build passes, smoke test passes, test steps, feedback.

Decisions made while planning:
- **Nothing through walls, also in Dungeons.** The request asked for secrets "through walls";
  that is ESP and breaks Hypixel's rules and our own hard rule. Secrets get depth-tested markers
  (same as NPC markers): you see them when they are in view, never through blocks.
- **Command hotkeys send one command per key press**, exactly what typing it would send. No
  repeats, no chains, no timers. That is the only packet any of these features sends, and only
  because the player pressed the key.
- **Buttons we add to Hypixel menus only change our own overlay.** They never click slots.
- **Compatibility** (item 7): Horizon is the launcher, not a mod. We keep testing against the
  Polychrome Horizon instance (Polychrome + Fabric API) and the `-Pcompat` set (Sodium,
  Lithium, ImmediatelyFast, Iris).
- New menu categories: **Dungeons**, **Slayer**, **Utilities**.

### M9 — Item list upgrades (items 1, 2) ✅
- Left edge drag: grab zone 6 px around the line (turns accent pink, `RESIZE_EW` cursor),
  Fabric `allowMouseDrag`/`allowMouseRelease`; a missed release is caught by checking the
  mouse button each frame. Width saved only on release as "List width" (5–40 columns). The
  panel is right-aligned and never covers the container; dragged to the limit = 40 = "fill".
- Tooltips: the list stack's lore is replaced by the NEU item file's `lore` (`LegacyText`
  splits "§" codes, 1.8 rules: a colour resets bold etc.) plus the id line. The file is
  requested after the mouse rests 250 ms on an item (sweeping downloads nothing), cached a
  week; full stacks cached per id (max 512) and dropped with the other stack caches. Recipe
  slots in the info view get the same tooltip. Setting "Full tooltips". Price lines still
  come from Item Prices.
- Smoke test steps 25–29: press on the edge, move and release in three steps with ~40
  ticks of frames in between (like a real drag), check columns and saved setting; hover the
  first "hyperion" result, wait for its NEU file, check the description; bazaar items as
  ×64 in tooltips. Screenshots `item-list-narrow` / `item-tooltip`; width restored after.
- Fixes after the user's first test: (1) dragging didn't work in game: the panel ended the
  drag on any frame where `MouseHandler.isLeftPressed()` was false, but Minecraft only
  updates that with no screen open, so it always cancelled. Now only the release event
  ends a drag. The old smoke test did press/move/release in one call with no frames in
  between, so it missed this. (2) Shift showed no stack price in the item list (its items
  are single): bazaar items now get a 64-stack for the tooltip (`ItemStacks.asStack`,
  cached per id, cleared on new prices), so Item Prices' Shift line works there.

### M10 — Item info: stats + enchants (item 3) ✅
- `iteminfo/ItemInfo` (pure): stats from plain lore lines ("Damage: +260 (+20)" -> Dmg +260;
  27 known stat names with short labels and Hypixel colours), item type from the rarity line
  at the bottom of the lore (handles "a MYTHIC DUNGEON SWORD a" with obfuscated chars,
  VERY SPECIAL), enchant summary (ultimate first, max level marked), missing slots.
- `iteminfo/EnchantData` (pure): `src/main/resources/polychrome/item_info.json` = short
  names + max levels (~110 enchants), optimal slots per type ("a|b" alternatives, "turbo_*"
  prefix, "ultimate" = any ultimate), `same_as` (LONGSWORD -> SWORD, DRILL -> PICKAXE...).
  A copy in `config/polychrome/item_info.json` replaces it (read on module enable).
- `ItemInfoModule` (Items, registered before Item Prices so its line sits above prices):
  info read once per stack (weak map), tooltip lines cached per stack until settings change,
  held-item `TextBoxElement` rebuilt only when the main-hand stack object changes (checked
  every 4 ticks). Settings: enchants in tooltip, stats in tooltip (off), show missing (off),
  held item box, only on SkyBlock, background, accent.
- Smoke test steps 28–29: Hyperion-like stack (custom_data id + enchant levels + lore)
  through the real tooltip hook, with and without "missing"; held in hand -> box shown,
  screenshot `held-item`. Unit tests: 5 (stats, type, built-in data, enchants/missing,
  broken data). **Note:** lore format and enchant ids unverified on live Hypixel; max levels
  and optimal lists are from general knowledge and may need corrections.

### M11 — Utilities: fullbright, zoom, command hotkeys (items 5, 7) ✅
- New category **Utilities**.
- **Fullbright** (off by default): `utilities/Fullbright.apply` runs in the existing lightmap
  mixin after End Visuals: night vision intensity and lightmap brightness raised to the
  strength, darkness effect faded. Only the per-frame `LightmapRenderState`; the Brightness
  option is never written. Toggle key (unbound) flips "On"; Iris pack -> notice once.
- **Zoom** (on, key C): `utilities/Zoom` + 2 new mixins (allowed: Fabric has no FOV or
  in-game scroll event). `CameraMixin` (`@ModifyReturnValue` on `Camera.calculateFov`)
  divides the FOV by the eased zoom (frame-rate independent exponential, ~0.25 s).
  `MouseHandlerMixin`: `onScroll` HEAD cancels and changes zoom ×1.25/×0.8 (1.5–50) while
  held; `turnPlayer` HEAD scales `accumulatedDX/DY` by 1/zoom. Key read with
  `InputConstants.isKeyDown`, only with no screen open.
- **Command Hotkeys** (on, all unbound): wardrobe, pets, storage, equipment, bz, sbmenu.
  Edge-triggered in the tick, no screen open, SkyBlock only (setting), `sendCommand` once,
  500 ms minimum gap.
- Smoke test steps 32–37: midnight, screenshots `night-off` / `night-fullbright`, lightmap
  night vision ≥ 0.99; zoom held -> FOV < 1/3.5, screenshot `zoom`, released -> FOV back;
  hotkey press sent, second within 0.5 s blocked. Unit tests: easing (60 vs 240 FPS),
  no-smooth jump, zoom range.
- **Note:** `/equipment` and `/sbmenu` written from memory; check on Hypixel.

### M12 — Custom scoreboard + boss bar (items 6, 8) ✅
- Vanilla elements swapped with Fabric `HudElementRegistry.replaceElement` (SCOREBOARD,
  BOSS_BAR), registered once from the module constructors; the wrapper calls vanilla
  whenever our version isn't showing / the module is off.
- `SkyblockContext` now also keeps the sidebar title + lines **with colours**
  (`skyblock/LegacyText.of(Component)` -> "§" string; 26.2's `ChatFormatting` no longer
  exposes colours, so it has its own 16-colour table), with a version that only changes
  when the text changes. `TextUtil.cleanKeepColors` drops the hidden emoji but keeps codes.
- **Scoreboard** (HUD): `scoreboard/SidebarFormatter` (pure): clean lines, optional
  hypixel.net removal, Hypixel's "Objective" / "Slayer Quest" blocks dropped (only when our
  quest section has lines), extras block (level, profile), quest block, blank-line collapse.
  Drawn as a `TextBoxElement` (movable), rebuilt only on sidebar version / setting changes.
  Only on SkyBlock by default.
- **Boss Bar** (HUD): `bossbar/BossBarElement` (up to 4 bars: label + slim bar), server
  bars read from `Hud.getBossOverlay()`'s private `events` map via VarHandle (no mixin),
  name -> legacy string, % shown, boss colours mapped. Slayer: `bossbar/BossTag` (pure)
  parses "☠ <name> <hp>❤" and "Spawned by: <name>"; armor stands scanned every 10 ticks
  within 40 blocks, ours = boss tag with "Spawned by: <me>" within ~3 blocks below; if no
  owner tags exist, the nearest; someone else's never. Max health = most seen for that
  entity. Re-read every tick.
- Smoke test steps 38–41: the Hypixel-style sidebar put on the test world's scoreboard,
  `/bossbar` purple 40%, boss tag + "Spawned by" stands; checks: our scoreboard showing with
  the quest section and without Objective / hypixel.net, 2 bars, boss max 2M, after the
  tag drops to 1.2M max stays 2M; screenshot `scoreboard-bossbar`; all cleaned up.
  Unit tests: 5 (cleanKeepColors, formatter with/without quest section, empty, boss tags).
- **Note:** slayer tag formats and "Spawned by" placement written from memory; live check.

### M13 — Bazaar orders overlay (item 4) ✅
- `bazaar/BazaarOrders` (pure + Gson): orders (type, item, amount, filled, price per unit),
  max 40. Manage Orders menu items ("BUY/SELL <item>", lore "Order/Offer amount: Nx",
  "Filled: a/b", "Price per unit: X coins") replace the whole list. Chat: Buy Order / Sell
  Offer Setup (price = total / amount), "... was filled!", "Claimed Nx ... bought for X
  each" / "Claimed X coins from selling Nx ... at X each" (partial claims shrink the order),
  "Cancelled! Refunded Nx <item> ... Sell Offer", "Cancelled! Refunded X coins ... Buy
  Order" (no item: matched by unfilled cost within 1%). Saved in the module's config data.
- `BazaarOrdersModule` (Items): `TextBoxElement` window (movable), rebuilt on order /
  price / setting changes. Outbid: buy order < bazaar sell price (highest buy order);
  undercut: sell offer > bazaar buy price (lowest offer); 0.05 coin tolerance. Item name ->
  id via new `ItemDb.byName`. Bazaar menus = container title contains "Bazaar"; Manage
  Orders = "Bazaar Orders" (read every 10 ticks while open, only once items arrived).
  "Orders: On/Off" vanilla `Button` above the menu (leftPos/topPos via VarHandle) only
  flips the "Show window" setting; window also drawn on top of Bazaar menus
  (`ScreenEvents.afterExtract`). Toggle key (unbound).
- Smoke test steps 42–44: chat setup ×2 + filled -> 2 orders, "Filled" and "Outbid" (a
  1-coin buy order) in the window; fake "Your Bazaar Orders" chest menu -> list replaced
  (filled 32, SELL), button present; screenshot `bazaar-orders`; cleaned up. Unit tests: 5.
- **Note:** every chat line and the menu lore are from memory; capture live ones.

### M14 — Slayer tracker (item 9) ✅
- New category **Slayer**.
- `slayer/SlayerType`: six bosses with base XP and coin cost per tier (Riftstalker = motes,
  0 coins; Sven/Voidgloom/Inferno have 4 tiers), "Revenant Horror IV" / "Atoned Horror"
  parsing. `slayer/SlayerTracker` (pure + Gson): per type session + all-time stats (kills,
  fails, XP, cost, drop count/value, per-drop counts/values, active ms). Last quest from the
  scoreboard kept for "SLAYER QUEST COMPLETE!" (kill + XP + cost) / "FAILED!" (cost); drops
  ("RARE DROP!", "VERY RARE", "CRAZY RARE", "INSANE", "PRAY RNGESUS"... with "(Name)" or
  "Nx Name", optional Magic Find) count within 60 s of the quest. Active time only while a
  quest is on the scoreboard, gaps over 10 s ignored. Per hour after a minute of data.
- `SlayerTrackerModule`: drop price = bazaar instant-sell, else lowest BIN, via
  `ItemDb.byName`. Window rebuilt every 10 ticks, hidden after N minutes idle (setting),
  session/all-time switch, top drops by value. Reset key + `/polychrome slayer reset [all]`.
  All-time saved in module data.
- Smoke test steps 45–46: 2 min Revenant IV quest, 2 kills, 3 Foul Flesh priced from the
  live bazaar -> kills 2, XP 1000, cost 100k, per-hour shown; screenshot `slayer`; reset.
  Unit tests: 5 (quest names/tables, kills+drops+profit, drop grace, active time, save).
- **Note:** chat formats, XP and cost tables from memory; check live.

### M15 — Dungeons: map (item 10, part 1) ✅
- New category **Dungeons**.
- `dungeon/DungeonMap` (pure): reads the 128×128 map bytes of the hotbar slot 9 map item.
  Grid from the green entrance room (first row with a 14–20 px run of colour 30 = room size
  16/18, cell = size + 4, offset = corner mod cell, up to 6×6). Per cell: type from (2,2)
  inside the room (30 entrance, 18 blood, 63 normal, 66 puzzle, 82 fairy, 62 trap,
  74 miniboss, 85 unopened), check from the centre pixel (34 white, 30 green, 18 red,
  119 unknown), right/down gap near the top = same room (big rooms fill the gap), middle =
  door (colour kept: wither 119, blood 18, ...), corner gap = 2×2 middle. Union-find groups
  cells into rooms; cleared rooms = groups with a white/green check.
- `dungeon/DungeonMapElement`: drawn from the layout in Polychrome colours, checks as ✔/✖/?,
  player arrows (rotated) with 0.5-scale names, stats line. `DungeonMapModule`: parse every
  10 ticks, markers every 2 from map decorations (pixel = (x + 128) / 2, rot × 22.5°), each
  named after the nearest real player (UUID v4) mapped with Hypixel's grid (x/z -200, 32
  blocks per room). Hover: any screen's `afterExtract` (chat, inventory), mouse -> cell ->
  tooltip drawn right away (type, shape, state). The box is sized to the columns/rows that
  have rooms (`usedCols/usedRows`), so small floors don't leave empty space.
- The Edit HUD drag smoke test grabs Debug Overlay's top-right box; the map preview shares
  that corner, so the test turns the map off while dragging.
- Tab list now also gives "Secrets Found", "Crypts", "Completed Rooms" (`SkyblockContext`).
- Smoke test steps 47–48: `dungeon/DungeonMapSample` (entrance, 2×1 cleared, puzzle all
  secrets, blood behind a wither door, 2×2 failed, unopened) in a client map
  (`overrideMapData`) in slot 9 -> 6 rooms, 2 cleared, hover text; screenshot
  `dungeon-map`. Unit tests: 5 (grid, types/checks, doors/big rooms, not a map, positions).
- **Note:** colour values and the -200/32 grid are community knowledge, not verified here;
  a checkmark drawn in a big room's gap (not in a cell centre) isn't seen.

### M16 — Dungeons: secrets + run profit (item 10, part 2) ✅
- Room data decision: other mods' room/secret databases come from GPL/LGPL projects, so
  nothing is copied. Polychrome **learns** secret spots while playing.
- `dungeon/RoomPrint` (pure, world behind an interface): cells at -200 + 32·n, middle +15.
  The middle column (y 50–150 block ids, FNV hash; plain columns rejected) doesn't change when
  a room turns; a reference column at one of 7 offsets, chosen so its 4 turned spots all
  differ, gives the turn (0–3). Big rooms work per cell (each cell turns about its own middle).
- `dungeon/SecretStore` (pure + Gson): cells by middle hash (list for collisions), per cell
  the print, room total and up to 24 secrets (kind + turn-0 offset + y), 1.5-block dedupe,
  max 2000 cells, saved in the module data.
- `dungeon/DungeonRun` (shared run state): per room (key = first cell index) found/total from
  the "x/y Secrets" action bar, loot value, collected spots, reward chests. `DungeonState`:
  in-dungeon (+ test override), new run on entering, layout/map data once per 10 ticks.
- **Dungeon Secrets** (off by default): `UseBlockCallback` (always PASS) remembers chest /
  trapped chest / lever / player head use; a rising action bar count learns that spot (if
  within 3 s) or the player's block (item / bat) into the cell containing it, and marks it
  collected. Cells around the player recognised every 10 ticks. Markers: depth-tested
  `RenderTypes.lines()` box just outside the block (-0.02..1.02: an inset box was hidden
  inside the chest model) + NORMAL text label, range setting, hidden once collected. The
  smoke test checks one marker is drawn per frame; in its screenshot the test pillar in
  front hides the box top and label, showing the depth test works.
  Loot: inventory SkyBlock-item counts every 10 ticks, increases valued (bazaar sell / BIN).
- **Run Profit** (on): menus titled Wood/Gold/Diamond/Emerald/Obsidian/Bedrock Chest are read
  (items via `ItemKeyReader`, "X Essence xN" by name, cost from "Open Reward Chest" lore
  after "Cost"); window lists chests (profit, cost, ★ best), run loot, history avg (last 10,
  saved; best chest added when leaving the dungeon).
- Dungeon Map: per-room "found/total" text and hover lines (secrets, loot).
- Smoke test steps 49–55: a room built at cell (0,0); learned through block use + action bar
  (total 3, collected, no marker); new run with the room turned 90° -> recognised as turn 1,
  marker exactly at the turned chest; screenshot `secrets`; fake Gold Chest (Recombobulator +
  20 Wither Essence, 100k) -> 2 priced items, cost 100k; screenshot `run-profit`; leaving ->
  history 1; everything cleaned up. Unit tests: 5 (turned rooms, plain/unloaded, secrets
  follow the turn + save, run counts/chests/room keys, reward chest parsing).
- **Note:** action bar, chest titles and cost lore from memory; the -200/32 grid and
  turning model need a live check. Symmetric rooms can't be recognised (no unique turn).

### M17 — Polish and compatibility, round 2 ✅
- `-Pcompat` (Sodium 0.9.2, Lithium 0.25.3, ImmediatelyFast 1.16.5, Iris 1.11.4): all 30
  checks pass, all four mixins apply. With Complementary Reimagined: all pass after a test
  timing fix (the secret test now starts its "new run" one step after rebuilding the room;
  at ~25 FPS the old room was recognised again before the server rebuilt it).
- Boss Bar per tick 15–27 µs -> 5–7 µs: labels cached per bar (rebuilt only when the name
  object or whole percent changes) and the slayer-boss entity scan only runs during a slayer
  quest (or while a found boss is being followed).
- Menu: with 9 categories the sidebar ran under "Edit HUD" / the footer on short windows.
  Now the Upcoming tab is hidden while `UpcomingFeatures.LIST` is empty and rows shrink to
  fit (20 px down to 12 px). Smoke test screenshots `menu-items/hud/dungeons/utilities`.
- README compatibility + costs updated; STYLE has a "Round 2 elements" section.
- Live samples: none captured yet (see M18's capture command).

## Round 3: follow-ups (started 2026-11-01, no new features)

### M18 — Live capture + layout tidy ✅
- **Capture** module (General, on) + `/polychrome capture`: `debug/Capture` writes (on a
  background thread) `config/polychrome/captures/capture-<date>-<time>.txt` with context,
  sidebar and tab list (colour codes kept via `LegacyText`), last action bar, last 60 game
  messages (`debug/CaptureLog`, fed from `ModuleManager.fireGameMessage`; player chat isn't
  included), boss bars, armor-stand name tags within 32 blocks, held item (name, lore, full
  custom data), open menu items (custom data cut at 400 chars) and the dungeon map's colour
  histogram + layout. A capture key (unbound) works with menus open (raw key state).
- New default HUD layout (no overlaps at ~480×270 GUI): Skill Tracker top right, Scoreboard
  right middle, Held Item bottom right; Bazaar Orders 0.05, Quests 0.4, Slayer Tracker and
  Run Profit 0.78 on the left (never shown together); Dungeon Map top left (Bazaar Orders
  hides in dungeons); Waypoint arrow 0.16 below the boss bar. Config v3 migration moves boxes
  still exactly at their old default (scale 1) and keeps moved ones (unit-tested).
- Smoke test: vanilla tutorial popup off; capture checked with the Gold Chest menu open
  (title, Recombobulator custom data, essence, cost) and the file written (then deleted);
  the HUD drag test turns off every other HUD module while it drags (boxes kept landing in
  the corner it grabs) and resets their boxes after.

### M19 — Status + dungeon defaults fix ✅
- `debug/Seen`: one timestamp per kind of Hypixel text, marked where each reader succeeds
  (scoreboard, tab area, objective, slayer quest, skill XP, item ids, prices, boss bar, slayer
  chat, slayer tag, bazaar chat, Manage Orders, dungeon map, secrets action bar, reward
  chest). `/polychrome status` lists them with ✔ + time or ✖ "not yet". The smoke test
  checks that every reader it exercised is marked.
- Bug fix: the map's per-room secret counts and Run Profit's loot were only fed by Dungeon
  Secrets, which is off by default. "x/y Secrets" is now read once per message in
  `DungeonState.actionBar` (cached by message identity, so the map and Dungeon Secrets don't
  count it twice); Dungeon Map listens to the action bar itself; loot tracking moved to Run
  Profit ("Loot picked up" setting).

### M20 — Testing guide ✅
- `docs/TESTING.md`: a beginner-friendly Hypixel checklist per feature (where, what to do,
  what you should see, what to send if not), plus how to use status and captures.

### M21 — Small upgrades ✅
- Dungeon map: checkmarks Hypixel draws in a big room's gap (right gap, gap below, 2×2
  middle) are found (`gapCheck` / `gapWhere`), count for the room and are drawn there.
- Dungeon map arrows pointed backwards: map marker rotation is yaw / 22.5 with yaw 0 =
  south, so the up-pointing arrow needs +180° (`DungeonMap.markerAngle` / `yawAngle`,
  unit-tested). In real dungeons your own arrow is drawn every frame from your interpolated
  position and view yaw; the map item's marker for you is skipped.
- Bazaar Orders: "To claim" line (coins from filled sell offers before tax, items from buys).
- Slayer Tracker: "Zombie Slayer LVL 6 - Next LVL in 50,000 XP!" / "LVL MAXED OUT!" parsed
  per type; window shows level, XP to next and ~bosses at the current tier.
- Menu search also matches setting names ("missing enchants" -> Item Info); smoke-tested.

### M22 — Robustness ✅
- A module that throws is still turned off, but now the player gets one chat notice per
  module and session, and `/polychrome status` lists it (`ModuleManager.failedModules`).
  Smoke test: Zoom made to "fail" -> off + listed + notice, then back on.
- `ItemDb.byName` falls back to the name without leading symbols ("◆ Snake Rune I"), so
  slayer drops and bazaar items written that way get prices (unit-tested).
- Settings pages have a two-click **Reset** (first click arms for 3 s); smoke-tested.
- Readers checked against known variants (Piggy:, Rift ф/Motes, Objectives,
  "LVL MAXED OUT"): already covered.

### M23 — Safety + cost ✅
- Before an older config is upgraded, the old file is kept as `polychrome.json.v<N>.bak`
  (`ConfigManager.backupBeforeUpgrade`, unit-tested). The v3 layout migration is the first
  that rewrites user data, so this protects existing setups.
- Skill Tracker 5–19 µs/tick -> 1.2–2.5: the box text is only rebuilt when the shown
  numbers change (key over skill, level, XP, session XP, paused, XP/h to 10s, settings).

### M24 — Craft cost + welcome ✅
- Item list recipes show "Cost X · Sells Y (+/-Z)": `itemlist/CraftCost` (pure: grid or
  inputs × buy price, SKYBLOCK_COIN = coins, unpriced kinds counted; only crafting / forge /
  NPC shop / trade), buy = bazaar instant-buy or lowest BIN, sell = instant-sell or BIN, times
  output count. Wrapped to the panel width; rebuilt with the info view (prices version).
  Unit-tested; smoke test checks the live Enchanted Lapis Lazuli recipe.
- First launch (no config file yet): one welcome line in chat on the first join.

### Possible next steps (not planned yet)
- Capture real Hypixel scoreboard / tab / action bar / chat lines and add them as test samples.
- Hypixel Mod API location packet as a second location source.
- Pet levels between 1 and 100 for lowest-BIN prices (needs a pet XP table).

## Round 4: backlog in phases (started 2026-11-01)

Shared systems first, then one category per phase; each phase ends with "what was added +
how to test" and waits for the user's feedback.

### M25 — Priority: Ice Walkers + skill milestone ✅
- `highlight/MobGlow` (entity id -> boxed colour, swapped in once per scan) + `visuals/GlowLayer`
  (was PinkGlowLayer; a highlight colour wins over the End tint). Mixin calls `MobGlow.mark`.
- **Mob Highlights** module: name-tag rules (`highlight/MobRules`, pure): Ice Walker (cyan,
  Dwarven Mines only), rare mobs (gold + chat alert once per mob), slayer minibosses (red),
  your list (`/polychrome highlight add|remove|list`). Mob under a stand = closest sideways
  with the stand 0–3 blocks above its head; mobs carrying their own name count too.
- Skill Tracker 4th line "3h 05m to 50" (`Skill.nextMilestone`, `Skill.xpToReach`, real caps
  Foraging 54, Fishing/Alchemy/Carpentry 50). Only while XP comes in.

### M26 — Phase 1: core systems ✅
- `render/WorldShapes`: lines, boxes, `Marker` (box + beam, own colour), labels; a
  through-walls line style (vanilla lines pipeline, `CompareOp.ALWAYS_PASS`, no depth write).
- Waypoints: `waypoint/Waypoint`, `WaypointService` (temporary, per source, expire, cleared on
  island change), `SharedCoords` (party "x: y: z: note" parser, pure). **Waypoints** module
  draws saved spots (NpcLocations) + temporary ones; through blocks by default (places only);
  far labels pulled to 24 blocks and scaled. Share key / `/polychrome share [note]`;
  Inquisitor dig -> clickable suggestion. NPC Highlights no longer draws waypoints itself.
- Chat: messages now go through Fabric `ALLOW_GAME` (readers first, then
  `ChatFilterListener`s may hide) and `MODIFY_GAME` (timestamps). `chat/ChatRules` (text or
  `regex:`), `chat/BuiltInFilters`; **Chat** module + `/polychrome filter ...`.
- `ui/ContainerAccess` (leftPos/topPos/size/hoveredSlot VarHandles; Item List and Bazaar
  Orders now use it). **Safeguards** (Inferno Minion Fuel, Fabric allowMouseClick/allowKeyPress).
  **Item Finder** (`itemfind/ItemQuery`, per-slot identity cache). **Party Finder**
  (`dungeon/PartyFinder`, missing classes tooltip).
- Not yet (later phases): Diana burrow guesses (needs particle data), Garden pest and egg
  hunt waypoints (their phases feed `WaypointService`), custom tab list.

### M27 — Phase 2: Garden ✅
- Shared: `SkyblockContext.tabLine/tabIndented/tabVersion` (cleaned tab lines; indented =
  widget content), `garden/GardenState` (tab widgets re-read only when the tab changes; pests
  per plot from chat + tab + scoreboard; Garden XP/hour from chat), `price/ItemValue` (price by
  id/name/book; Slayer Tracker uses it too), `hud/BarBoxElement` (text lines with progress
  bars), `ui/Alerts` (chat + title + ping, last 8 kept).
- Pure readers (unit-tested): `Crop`, `GardenPlots` (5×5 grid of 96, plot numbers),
  `GardenTab` (Pests/Composter/Visitors/Jacob's/Stats widgets), `PestChat`, `VisitorOffer`,
  `MenuProgress` (milestone / Garden level lore), `JacobContest` (xx:15 schedule, sidebar,
  records), `CropCounter` (tool "mined_crops"/"farmed_cultivating"), `Fortune` (lore lines,
  upgrade ranking).
- Modules (new Garden category): Farming Tracker (+ Speed & Angles box), Pests (pest beams via
  WaypointService, pest glow via Mob Highlights), Visitors, Composter, Jacob's Contest, Farming
  Fortune. Slayer box hides in the Garden. Default box spots chosen so they don't overlap.
- Unverified live (formats written from memory): tab widget lines, pest chat wording,
  visitor lore, crop milestone / Garden level lore, contest sidebar, tool counter keys.

### M28 — Phase 3: Mining ✅
- Shared: `skyblock/TabWidget` (any widget's lines by title), `mining/MiningState` (Commissions +
  Powders widgets), `mining/ZoneMap` (learned zone centres per island, saved in Commissions'
  data; learned on every island for later features), `ui/Direction` (arrows; NPC Highlights uses it).
- Pure readers (unit-tested): `MiningTab`, `CommissionPlaces`, `MiningEvent`, `PickaxeAbility`
  (cooldown learned from used/available chat), `Drill` (fuel + parts lore), `FossilSolver`
  (adjacency + checkerboard heuristic; real fossil shapes not built in).
- Modules (new Mining category): Commissions (+ beam via WaypointService "commission"), Powder
  Tracker, Mining Events (+ party key), Crystal Hollows (source "ch", cleared on server change;
  party coords received in CH stay as "ch"), Fossil Helper, Gemstone Highlight (sweep 2 slices
  per tick, exposed-to-air blocks only, depth-tested lines), Pickaxe & Drill. Slayer box also
  hides on mining islands. Smoke drag test parks the Debug Overlay's second box.
- Unverified live: widget lines, event sidebar lines, ability chat, drill lore, Fossil
  Excavator item names ("Dirt", "Fossil"), gem glass colours for Citrine/Peridot/Onyx/Aquamarine.

### M29 — Phase 4: Combat / Slayer ✅
- Shared: `bossbar/SlayerBoss` (your boss tag; one cached search every 10 ticks for Boss Bar
  and Boss Fight), `combat/` pure readers: `CombatText` (RNG meter chat + menu lore, rare
  drops, damage numbers), `BossMechanics` (tag -> tip/urgent), `KillTimes`, `Bestiary`
  (names, progress, kill countdown; menu read with garden `MenuProgress`).
- Slayer Tracker: RNG meter line (saved per slayer). New: Boss Fight (Slayer), DPS, Drop Log
  (`/polychrome drops [clear]`), Bestiary (new Combat category). XP/hour and boss kills were
  already in Slayer Tracker; miniboss highlight in Mob Highlights (M25).
- Unverified live: RNG meter chat/menu text, drop line variants, damage tag symbols, boss
  mechanic tags, Bestiary menu titles/lore.

### M30 — Phase 5: Dungeons ✅
- Pure readers (unit-tested): `DungeonText` (split lines, deaths, scoreboard teammates, floor,
  Three Weirdos true lines, Croesus contents, blaze health), `DungeonSplits` (parts + bests per
  floor), `Catacombs` (level from XP), `PlayerStats` (Hypixel player/profiles JSON).
- `dungeon/ProfileService`: Mojang name->UUID + Hypixel API with the user's own key
  (`/polychrome apikey`), one background thread, 10-minute cache.
- `MobGlow.setExtra` (other features can mark mobs; used for the blaze order).
- Modules: Dungeon Splits, Teammate Alerts, Puzzle Helper (Weirdos beam via WaypointService
  "puzzle"), Chest Profit (Croesus; essence priced by id via RewardChest.essence), Party Finder
  stats. Already there: per-room secrets on the Dungeon Map. Slayer box hides in dungeons.
- Not done: other puzzles (quiz, water, ice, tic-tac-toe, teleport maze, creeper, boulder),
  gear in Party Finder.
- Unverified live: split/death chat wording, teammate scoreboard format, weirdo lines,
  blaze tags, Croesus lore ("Contents"), PF join message.

### M31 — Phase 6: Fishing ✅
- Pure: `fishing/SeaCreature` (catch lines, rare flag, tag names), `TrophyFish` (18 fish,
  rarity, condition, catch line), `FishingStats` (shared, saved by Sea Creatures; counts, double
  hook, last rare, trophies per tier).
- Modules (new Fishing category): Sea Creatures (+ cap counter from name tags), Trophy Fish,
  Bobber Timer (FishingHook + "!!!" stand), Fishing Hotspots (WaypointService "hotspot" +
  remembered spots). Commands: `/polychrome fishing [reset]`, `trophy`, `hotspots`, `note`.
- Unverified live: every catch line, trophy line, hotspot tag text, "!!!" stand; trophy
  rarities are written as rarity names (no exact odds); default cap 20.

### M32 — Phase 7: Foraging ✅
- Pure: `foraging/ForagingText` (log item names, lore cooldown + fortune), `RegrowTimes`
  (learned per island). `foraging/ChopWatcher`: a targeted log that stops being a log = a
  chop; spots that become logs again teach the regrow time (shared by both modules).
- Modules (new Foraging category): Foraging Tracker (inventory log diff with a per-slot
  identity cache, chops, fortune, axe cooldown bar via BarBoxElement), Tree Timers
  (depth-tested labels).
- Unverified live: Hypixel log item names (Galatea), "Cooldown:" lore, Foraging Fortune tab
  line; logs into sacks aren't counted.

### M33 — Phase 8: Enchanting ✅
- Pure: `enchanting/Experiments` (kind from title, "Remember the pattern!", reset time from
  lore, Chrono order + clicks, Ultra number slots, Superpairs memory + known pairs).
- Modules (new Enchanting category): Experiments (per-screen afterExtract outlines + a
  watch-only allowMouseClick to count your clicks; Chronomatron lit note = glint or the
  minority item type; table reset reminder), Enchant Value (ItemValue.book per enchant).
- Unverified live: experiment menu items (lit notes, numbers, hidden cards), table lore.

### M34 — Phase 9: Alchemy / Taming / Carpentry / Runecrafting ✅
- New Skills category. Pure readers (unit-tested): `alchemy/BrewTimers` (per stand, saved),
  `alchemy/EffectText` (durations "1d 2h"/"12:34", footer/widget sections, /effects lore),
  `pets/PetLevels` (pet XP table + rarity offsets, checked against known totals; Golden Dragon
  to 200, approximate past 100), `pets/PetText` (Pet widget, summon/level-up chat, petInfo),
  `pets/PetProgress` (XP gained across level-ups), `pets/PetScore` (best rarity per pet,
  +1 at max level, Magic Find milestones), `carpentry/CarpentryXp` (learned from crafts),
  `runes/RuneText`. `pets/PetState` shares the active pet's held item. `ItemValue.rune`,
  `SkyblockContext.tabRaw`.
- Modules: Brewing Timers (vanilla brewing stand menu `getBrewingTicks`, position from the
  block you looked at), Active Effects (tab footer via VarHandle, "Active Effects"/"Cookie
  Buff" widgets, /effects menu), Pet Tracker, Pet Helper (tooltips + Pets menu),
  Carpentry (watch-only click on the crafting result + action bar XP; box drawn next to
  crafting menus; `/polychrome carpentry [clear]`), Rune Helper. `/polychrome pets`.
- Unverified live: whether Hypixel brewing stands use the vanilla menu and timer, the tab
  footer / widget effect lines, /effects lore ("Remaining:"), Pet widget lines and colours,
  summon/Autopet chat, pet score rules (+1 at max level) and MF milestones, "Craft Item"
  menu result slot 23, which crafts give Carpentry XP.

### M35 — Menu: groups and smart search ✅
- `Category` has a group (sidebar headings Basics / Activities / Combat), a one-line blurb and
  the islands it fits (`usefulOn`, `forIsland`): a dot marks them, and the menu opens on the
  island's tab after you move. Sidebar rows are fixed (14 px) and scroll (bar + fade) instead
  of squashing into the Edit HUD button; each tab shows its module count.
- Title line above the cards ("Items  5 of 5 on · ..." or "3 results").
- `ui/MenuSearch` (pure, unit-tested): every word must match; scored name > keyword/command >
  tab > setting name > description > setting description; one-typo tolerance on names;
  nickname/command table per module id. Results sorted by score, show their tab and why they
  matched; a setting hit opens settings scrolled to that setting, which flashes. Typing
  anywhere focuses search, Ctrl+F, Enter = top result, Esc clears.

### M36 — Phase 10: Economy ✅
- New Economy category (Basics group). `price/StackValue` (stack worth: bazaar sell, else
  lowest BIN, else average), `PriceService.lowestBinAll/averageAll`, `ui/SideBox` (a box left
  of an open menu). Item Prices: "NPC sell" line (setting).
- Pure (unit-tested) in `economy/`: `CraftFlips`, `Snipes` (percent + coins thresholds,
  per-item cooldown, watch list), `NetWorth` (storage pages by title, per category),
  `Minions` (title, "Time Between Actions", ~50 produce entries, fuels with speed/multiplier/
  duration, upgrades, items/day, measured rate), `TradeText` (title, coins items, sides,
  verdict).
- Modules: Craft Flips (tooltip + background recipe checks of menu items, 1 per 0.5 s;
  `/polychrome flips`), AH Snipe Alerts (on price refresh; `/polychrome snipe ...`), Net
  Worth (`/polychrome networth`), Minion Profit (box beside the menu; storage snapshots per
  minion position saved), Lowball Check (box beside the trade window). Notifications only.
- Unverified live: minion menu lore/slots and produce amounts, fuel/upgrade names, trade
  window title/layout and coin item names, "Bank:" tab line, storage menu titles.

### M37 — Phase 11: Rift / Kuudra / Events ✅
- New Events category (Activities group; Rift + Kuudra islands). Pure (unit-tested) in
  `events/`: `SkyblockCalendar` (real time -> SkyBlock date from the 2019-06-11 17:55 UTC
  epoch; seasonal events, Dark Auction :55, Jacob :15, Cult of the Fallen Star), `EventText`
  (Rift timer line, Kuudra phases/supplies/tier, Hoppity egg chat), `Election` (public API
  parser), `DianaGuess` (principal-axis line fit of a trail, two trails crossed), `EggSpots`.
  `ElectionService` (one background thread, every 20 min), `DianaState` (particles while
  listening).
- 5th mixin: `ClientPacketListenerMixin` (handleParticleEvent TAIL; one boolean check).
- Modules: Rift Timer, Kuudra Helper (box + chat splits + reward chest profit via SideBox and
  `RewardChest`), Event Calendar (`/polychrome events`, `/polychrome mayor`), Diana Burrows
  (WaypointService "diana"), Egg Hunt Spots (WaypointService "egg", learned spots).
- Smoke test spawns real `dripping_lava` particles for two trails and checks the guess.
- Unverified live: Rift sidebar timer text, Kuudra chat lines + chest layout/key lore, calendar
  epoch vs Hypixel's sidebar date, event dates, spade trail particle type, burrow/egg chat.

### M38 — Slayer Health Ring ✅ (user request, 2026-11-02)
- `combat/HealthRing` (pure, unit-tested: 300° gauge with the gap behind the boss from the
  camera's side, health fraction vs the fullest seen, green-yellow-red colour, smooth easing).
- Slayer Health Ring module (Slayer tab): finds the boss mob under your `SlayerBoss` tag,
  draws filled quads (`RenderTypes.debugQuads()`, depth-tested): dark track, health fill, a
  lighter outer edge. Only during a slayer quest. Settings: size, thickness.
- Unverified live: how each slayer's mob sits under its tag (Voidgloom/Inferno may differ).

### M39 — Reduce Motion ✅ (user request, 2026-11-02)
- `utilities/ReduceMotion` + 6th mixin `LivingEntitySwingMixin` (getCurrentSwingDuration
  return value stretched, client side only, your player unless "Others too").
- Reduce Motion module (Visuals, off by default): sets vanilla options (bobView,
  damageTiltStrength, screenEffectScale, fovEffectScale, darknessEffectScale,
  hideLightningFlash, glintSpeed) per switch; originals saved in module data and restored on
  disable. `ui/Anim.reduced` makes Polychrome's animations instant (also the slayer ring).

### M40 — Phase 12: General QoL ✅
- Pure (unit-tested) in `qol/`: `Cooldowns` (ability + cooldown from lore, "on cooldown for
  Xs" chat, timers), `StorageStore` (pages by title, search, ordering, JSON), `Session` (time,
  coins, XP per skill, drops -> lines), `TabLayout` (tab lines -> sections; player names until
  the next empty line).
- Item Finder follows the item list search box (`ItemListOverlay.query()`), "@" filters excluded.
- Modules: Cooldowns (BarBox at 0.62/0.8; use/attack key edges), Storage Overview
  (`ui/StorageScreen`, `/polychrome storage [words]`), Session Summary (Fabric DISCONNECT +
  leaving SkyBlock; skill XP from `SkillTrackerModule.tracker()` deltas, drops from Drop Log;
  `/polychrome session`), Tab List (`HudElementRegistry.replaceElement(PLAYER_LIST)`, cards).
- Unverified live: ability lore format, cooldown chat, storage menu titles/buttons, Hypixel tab
  list indentation of player names and widget titles.

### M41 — Leftovers: puzzles, Party Finder gear, git ✅ (2026-11-02)
- Project on git (`main`), private GitHub repo `polychrome`.
- Pure (unit-tested) in `dungeon/puzzle/`: `Quiz` (built-in answers, year from
  `SkyblockCalendar`), `TicTacToe` (minimax), `CreeperBeams` (lantern pairs whose segment
  passes the creeper), `IceFill` (Hamiltonian path, Warnsdorff order + dead-end pruning, step
  limit), `TeleportMaze` (used pads; exit = pad closest to the facing rays after teleports).
- Module Puzzle Solvers (`PuzzleSolversModule`, Dungeons): one switch per puzzle; board from
  map item frames (X = ink in the map centre, O = ring) + buttons on the same wall; all
  shapes on blocks, depth-tested; no mob highlighted.
- Not built: Water Board and Boulder (need per-layout solution tables that can't be derived
  client-side; not guessed).
- Party Finder gear: `dungeon/Gear` (tiny NBT reader for `inventory.inv_armor/inv_contents`
  base64+gzip; first SWORD/LONGSWORD/BOW in the hotbar; armour set = words all pieces share).
  "gear hidden" when the player's inventory API is off.
- Unverified live: quiz wording/answers and ⓐⓑⓒ option lines, tic-tac-toe map pixels and who
  moves first, ice floor height, creeper/lantern layout, teleport yaw pointing to the exit,
  v2 profile `inventory.*.data` shape.

### M42 — Modrinth, performance mods, Glossy Look, Focus Mode (2026-11-09/10)
- Play/test moved from Horizon to the Modrinth App profile "Polychrome". Added (user request)
  Sodium, Lithium, ImmediatelyFast, FerriteCore, Entity Culling, Dynamic FPS; `-Pcompat` runs
  the same set (+ Iris).
- Polychrome Sky: built, then removed on the user's request (didn't like it).
- Monet Look: built, then removed on the user's request.
- Glossy Look (`GlossyModule`, `visuals/Glossy`, `GameRendererMixin` before the hand's depth
  clear): `shaders/post/glossy.fsh` = edge-aware smoothing + screen-space reflections from the
  depth buffer (normals from depth, fresnel) + sheen. 26.x depth is REVERSED (near 1, sky 0);
  JSON per strength x depth range (`_z01` when the device is zero-to-one), from
  `tools/glossy/make_effects.py`.
- Focus Mode (`visuals/FocusMode`, `FocusModeModule`): lightmap darkening anywhere + every
  living entity (not armour stands) at full light via the existing mixins; screen effect
  `assets/polychrome/post_effect/focus.json` + `shaders/post/focus.fsh` in Minecraft's
  post-effect slot (GameRenderer.setPostEffect via MethodHandle; never replaces another effect).
- Menu sketches: modern (rejected), cozy brush strokes (built into the menu, then reverted).
- 2026-11-10: on the user's request reverted everything from this round except Glossy Look and
  Focus Mode: Mouse Tweaks, Seasonal Colours and the brush-stroke menu are gone (menu is the
  M41 one again). Modrinth + performance mods stay (setup, not features).

### Tried and taken out
See `docs/TRIED.md` (one row per reverted or skipped feature, with what was learned).

### Backlog status
All phases of the 2026-11-01 list are built (M25–M41), plus user requests M35 (menu), M38
(slayer ring) and M39 (reduce motion). Next: live testing on Hypixel and fixing parsers from
the user's captures/screenshots.

## Hypixel rules (apply to every milestone)
No automation, no ESP/x-ray, only data the client already receives plus public APIs. Mobs,
players and NPCs are only ever drawn depth-tested. Since M26, fixed **places** (waypoints) may
be drawn through blocks (user request, setting on by default), never entities.
