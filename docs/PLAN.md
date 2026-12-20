# Polychrome plan

Client-side Fabric mod for Hypixel SkyBlock. Mod ID `polychrome`, package `dev.senlxng.skyblockmod`.

## How versions work (since 2026-11-20)

Polychrome uses `MAJOR.MINOR.PATCH` version numbers, with `-alpha` / `-beta` while it is still being tested.

- **`0.0.x` — Pre-Alpha:** everything built before 2026-11-20 (the old milestones M1–M42), grouped by feature area.
  The old milestone numbers are kept inside each group so older notes and commits still make sense.
- **`0.1.0-alpha`:** all of `0.0.1`–`0.0.10` bundled as the first playable Alpha.
- **`0.1.1-alpha` and up:** the new roadmap (on 2026-11-20 the user asked to do `0.5.0-alpha`
  next, so `0.1.2`–`0.4.1` stay planned and are done after it, in order), one version at a time (build, smoke test, user feedback, then the next one).
- Every version we build sets `mod_version` in `gradle.properties`, so the jar is named after it,
  e.g. `build/libs/polychrome-0.1.1-alpha+26.2.jar` (`+26.2` = the Minecraft version).

### Overview

| Version | What | Status |
|---|---|---|
| `0.0.1` | Core framework, config, Right Shift menu & HUD system (M1, M2, M3, M8, M12, M17, M18, M19, M20, M21, M22, M23, M26, M35) | ✅ built |
| `0.0.2` | Garden (M27) | ✅ built |
| `0.0.3` | Mining (M28) | ✅ built |
| `0.0.4` | Combat & Slayer (M14, M25, M29, M38) | ✅ built |
| `0.0.5` | Dungeons (M15, M16, M30, M41) | ✅ built |
| `0.0.6` | Fishing & Foraging (M31, M32) | ✅ built |
| `0.0.7` | Enchanting & Skills (Alchemy, Pets, Carpentry, Runes) (M33, M34) | ✅ built |
| `0.0.8` | Economy, Item List & Price Cache (M4, M5, M9, M10, M13, M24, M36) | ✅ built |
| `0.0.9` | Events & General QoL (M6, M11, M37, M39, M40) | ✅ built |
| `0.0.10` | Visuals (Glossy Look & Focus Mode) (M7, M42) | ✅ built |
| `0.1.0-alpha` | First Alpha baseline: all of `0.0.1`–`0.0.10` | ✅ baseline |
| `0.1.1-alpha` | Command aliases (`/poly`, `/po`) & DPS fix | 🔨 built, waiting for feedback |
| `0.1.2-alpha` | Own message highlight & Rainbow Purse | built as `0.5.27-alpha` |
| `0.2.0-alpha` | Item List UX & layout (13" MacBook Air, GUI Scale 4) | built as `0.5.30-alpha` |
| `0.2.1-alpha` | Item List Quick Market | planned |
| `0.3.0-alpha` | User Bug Reporter | planned |
| `0.3.1-alpha` | Profile Viewer | planned |
| `0.4.0-alpha` | 3D island map: design sketch + base orbit viewer | planned |
| `0.4.1-alpha` | 3D map: custom markers & quest NPC pins | planned |
| `0.5.0-alpha` | Party Menu & state tracker | ✅ tested by the user |
| `0.5.1-alpha` | Party activity alerts, waypoints & entity highlights | ✅ built |
| `0.5.2-alpha` | Mining QoL: commissions, Pickobulus, Etherwarp, carpets; Focus Mode removed | ✅ done ("yes" 2026-11-22) |
| `0.5.3-alpha` | Feedback round: Count fix, quiet events, text-only markers, grounded ring, item list compare/search/heads/tooltips, powder chests + worms, `/polychrome guide` | 🔨 built, waiting for feedback |
| `0.5.4-alpha` | Raw Craft Cost on tooltips (plates / refined parts broken down to raw materials) | 🔨 built, waiting for feedback |
| `0.5.5-alpha` | Glacite round: Hide Snow, Glacite Map, Commission Blocks outlines | 🔨 built, being tested |
| `0.5.6-alpha` | Mining Routes: mark Etherwarp/AOTV blocks in order, save / load / share routes | 🔨 built, being tested |
| `0.5.7-alpha` | HOTM powder, area outlines + tint, Forge Helper, calculator in search boxes, clickable snipes, Shift tooltip scroll | 🔨 built, tested (feedback → 0.5.8) |
| `0.5.8-alpha` | Forge Helper round 2: smaller resizable panels, icon tabs, bookmarks, "Can make", 3×3 / furnace recipe view + tree, item tooltips | 🔨 built, tested (feedback → 0.5.9) |
| `0.5.9-alpha` | Tooltips on top of the Forge Helper; Tooltip Scroll down to one line on any tooltip | 🔨 built, tested (feedback → 0.5.10) |
| `0.5.10-alpha` | Slot Locker, pets in the item list, item list search off by default, Glacite Map shows tunnels + works on the whole island | 🔨 built, waiting for feedback |
| `0.5.11-alpha` | Diana helper: one-use burrow guess, confirmed burrows with type, next-burrow box, opt-in auto-share of rare finds | 🔨 built, waiting for feedback |
| `0.5.12-alpha` | Route library (built-in routes removed in `0.5.36-alpha`), Mineshaft routes load by themselves, Routes menu, Skyblocker/Skytils import, ordered/static routes | 🔨 built, waiting for feedback |
| `0.5.13-alpha` | Glacite Map removed, mined ores lose their outline at once, cheaper block scans | 🔨 built, waiting for feedback |
| `0.5.14-alpha` | Rule Hotkeys: your own keys built from Scratch-like if / else blocks, any /command | 🔨 built, waiting for feedback |
| `0.5.15-alpha` | AH "Same as last": a button on the auction price sign that types the last price (and the last price for the same set) | 🔨 built, waiting for feedback |
| `0.5.16-alpha` | Mining Mode: Hard Stone one flat colour, each gemstone its own flat colour, toggle key | 🔨 built, waiting for feedback |
| `0.5.17-alpha` | Dark Menus, storage pages side by side, half-step GUI scale, key combos | 🔨 built, waiting for feedback |
| `0.5.18-alpha` | Chat Copy: a copy button beside every chat message | 🔨 built, waiting for feedback |
| `0.5.19-alpha` | Hide repetitive messages: ✖ "hide messages like this" button + Hide repeats | 🔨 built, waiting for feedback |
| `0.5.20-alpha` | Updater: update from the build folder inside the game | removed in `0.5.35-alpha` |
| `0.5.21-alpha` | Big storage view (all pages on one screen, open page live, click to open) + No Fire Overlay | 🔨 built, waiting for feedback |
| `0.5.22-alpha` | Scatha mining: worm spawn cooldown box + last worm, Worm / Scatha! title, crosshair bars; pickaxe abilities only in the Pickaxe box | 🔨 built, waiting for feedback |
| `0.5.23-alpha` | Profile Viewer (`/pv`): gear, accessories & pets, stats, money; Player Interactions button on Hypixel's right-click menu | 🔨 built, waiting for feedback |
| `0.5.24-alpha` | Profile Viewer Compare page: only the differences, biggest gaps first | 🔨 built, waiting for feedback |
| `0.5.25-alpha` | Metal Detector solver (Mines of Divan): treasure waypoint from the action bar distances | 🔨 built, waiting for feedback |
| `0.5.26-alpha` | Profile Viewer: collections, minions, bestiary, garden | 🔨 built, waiting for feedback |
| `0.5.32-alpha` | Puzzle Solvers for every puzzle room: + Ice Path, Boulder, Water Board | 🔨 built, waiting for feedback |
| `0.5.33-alpha` | Fix: menu clicks + mod keys broken since the 26.3 port (SDL input numbers), saved keys converted | 🔨 built, waiting for feedback |
| `0.5.34-alpha` | New players start with most features off (only Updater, Item List, Item Prices, Safeguards on) | 🔨 built, waiting for feedback |
| `0.5.35-alpha` | Updater removed (module, `/polychrome update`) | 🔨 built, waiting for feedback |
| `0.5.36-alpha` | Built-in community routes removed; your own routes and importing stay | 🔨 built, waiting for feedback |
| `0.6.x-beta` | Live Hypixel parser fixes & stabilisation | later |
| `1.0.0` | First full public release | later |

## Toolchain (checked 2026-10-31)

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

## 0.0.x — Pre-Alpha (M1–M42)

Built 2026-10-31 .. 2026-11-19 in four rounds. Each old milestone ended with: `./gradlew build`
passes, smoke test passes, how to test in-game, wait for feedback. The milestone texts below
are unchanged; only their order changed (grouped by feature area instead of by date).

Planning notes kept from the rounds:

**Round 2 (planned 2026-11-01)**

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

**Round 3: follow-ups (started 2026-11-01, no new features)**

**Round 4: backlog in phases (started 2026-11-01)**

Shared systems first, then one category per phase; each phase ends with "what was added +
how to test" and waits for the user's feedback.

### 0.0.1 — Core framework, config, Right Shift menu & HUD system ✅

Module system, config, menu and search, SkyBlock reading, HUD boxes, shared systems (waypoints, chat, world shapes), status/capture tools, robustness and compatibility.

#### M1 — Project setup, module system, config, menu ✅
- Gradle project, `fabric.mod.json`, client entrypoint.
- `Module` base class + `ModuleManager` (register one line per module). Disabled modules have no listeners.
- `Category` enum (General, HUD, Items, Visuals, Quests, Upcoming).
- Settings: boolean, number slider, choice, colour, keybind (data only in M1; editors arrive with the modules that need them).
- Config: `config/polychrome.json`, versioned, migration hook, saved on change (debounced, off the main thread).
- Main menu on **Right Shift**: sidebar, module cards with toggle + gear, search box, Upcoming tab from a simple list.
- Two real modules to prove the system: **Debug Overlay** (FPS + per-module timing, empty for now) and **HUD Edit Mode** placeholder.

#### M2 — SkyBlock context, HUD framework, debug timings ✅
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

#### M3 — Skill progress + XP/hour (spec 4.1) ✅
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

#### M8 — Polish and compatibility ✅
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

#### M12 — Custom scoreboard + boss bar (items 6, 8) ✅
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

#### M17 — Polish and compatibility, round 2 ✅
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

#### M18 — Live capture + layout tidy ✅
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

#### M19 — Status + dungeon defaults fix ✅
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

#### M20 — Testing guide ✅
- `docs/TESTING.md`: a beginner-friendly Hypixel checklist per feature (where, what to do,
  what you should see, what to send if not), plus how to use status and captures.

#### M21 — Small upgrades ✅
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

#### M22 — Robustness ✅
- A module that throws is still turned off, but now the player gets one chat notice per
  module and session, and `/polychrome status` lists it (`ModuleManager.failedModules`).
  Smoke test: Zoom made to "fail" -> off + listed + notice, then back on.
- `ItemDb.byName` falls back to the name without leading symbols ("◆ Snake Rune I"), so
  slayer drops and bazaar items written that way get prices (unit-tested).
- Settings pages have a two-click **Reset** (first click arms for 3 s); smoke-tested.
- Readers checked against known variants (Piggy:, Rift ф/Motes, Objectives,
  "LVL MAXED OUT"): already covered.

#### M23 — Safety + cost ✅
- Before an older config is upgraded, the old file is kept as `polychrome.json.v<N>.bak`
  (`ConfigManager.backupBeforeUpgrade`, unit-tested). The v3 layout migration is the first
  that rewrites user data, so this protects existing setups.
- Skill Tracker 5–19 µs/tick -> 1.2–2.5: the box text is only rebuilt when the shown
  numbers change (key over skill, level, XP, session XP, paused, XP/h to 10s, settings).

#### M26 — Phase 1: core systems ✅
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

#### M35 — Menu: groups and smart search ✅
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

### 0.0.2 — Garden ✅

Farming tracker, pests, visitors, composter, Jacob's contests, farming fortune.

#### M27 — Phase 2: Garden ✅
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

### 0.0.3 — Mining ✅

Commissions, powder, mining events, Crystal Hollows, fossils, gemstones, pickaxe/drill.

#### M28 — Phase 3: Mining ✅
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

### 0.0.4 — Combat & Slayer ✅

Slayer tracker, mob highlights, boss fight, DPS, drop log, bestiary, slayer health ring.

#### M14 — Slayer tracker (item 9) ✅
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

#### M25 — Priority: Ice Walkers + skill milestone ✅
- `highlight/MobGlow` (entity id -> boxed colour, swapped in once per scan) + `visuals/GlowLayer`
  (was PinkGlowLayer; a highlight colour wins over the End tint). Mixin calls `MobGlow.mark`.
- **Mob Highlights** module: name-tag rules (`highlight/MobRules`, pure): Ice Walker (cyan,
  Dwarven Mines only), rare mobs (gold + chat alert once per mob), slayer minibosses (red),
  your list (`/polychrome highlight add|remove|list`). Mob under a stand = closest sideways
  with the stand 0–3 blocks above its head; mobs carrying their own name count too.
- Skill Tracker 4th line "3h 05m to 50" (`Skill.nextMilestone`, `Skill.xpToReach`, real caps
  Foraging 54, Fishing/Alchemy/Carpentry 50). Only while XP comes in.

#### M29 — Phase 4: Combat / Slayer ✅
- Shared: `bossbar/SlayerBoss` (your boss tag; one cached search every 10 ticks for Boss Bar
  and Boss Fight), `combat/` pure readers: `CombatText` (RNG meter chat + menu lore, rare
  drops, damage numbers), `BossMechanics` (tag -> tip/urgent), `KillTimes`, `Bestiary`
  (names, progress, kill countdown; menu read with garden `MenuProgress`).
- Slayer Tracker: RNG meter line (saved per slayer). New: Boss Fight (Slayer), DPS, Drop Log
  (`/polychrome drops [clear]`), Bestiary (new Combat category). XP/hour and boss kills were
  already in Slayer Tracker; miniboss highlight in Mob Highlights (M25).
- Unverified live: RNG meter chat/menu text, drop line variants, damage tag symbols, boss
  mechanic tags, Bestiary menu titles/lore.

#### M38 — Slayer Health Ring ✅ (user request, 2026-11-02)
- `combat/HealthRing` (pure, unit-tested: 300° gauge with the gap behind the boss from the
  camera's side, health fraction vs the fullest seen, green-yellow-red colour, smooth easing).
- Slayer Health Ring module (Slayer tab): finds the boss mob under your `SlayerBoss` tag,
  draws filled quads (`RenderTypes.debugQuads()`, depth-tested): dark track, health fill, a
  lighter outer edge. Only during a slayer quest. Settings: size, thickness.
- Unverified live: how each slayer's mob sits under its tag (Voidgloom/Inferno may differ).

### 0.0.5 — Dungeons ✅

Map, learned secrets, run profit, splits, teammates, puzzles, Croesus, Party Finder.

#### M15 — Dungeons: map (item 10, part 1) ✅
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

#### M16 — Dungeons: secrets + run profit (item 10, part 2) ✅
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

#### M30 — Phase 5: Dungeons ✅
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

#### M41 — Leftovers: puzzles, Party Finder gear, git ✅ (2026-11-02)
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

### 0.0.6 — Fishing & Foraging ✅

Sea creatures, trophy fish, bobber, hotspots; foraging tracker and tree timers.

#### M31 — Phase 6: Fishing ✅
- Pure: `fishing/SeaCreature` (catch lines, rare flag, tag names), `TrophyFish` (18 fish,
  rarity, condition, catch line), `FishingStats` (shared, saved by Sea Creatures; counts, double
  hook, last rare, trophies per tier).
- Modules (new Fishing category): Sea Creatures (+ cap counter from name tags), Trophy Fish,
  Bobber Timer (FishingHook + "!!!" stand), Fishing Hotspots (WaypointService "hotspot" +
  remembered spots). Commands: `/polychrome fishing [reset]`, `trophy`, `hotspots`, `note`.
- Unverified live: every catch line, trophy line, hotspot tag text, "!!!" stand; trophy
  rarities are written as rarity names (no exact odds); default cap 20.

#### M32 — Phase 7: Foraging ✅
- Pure: `foraging/ForagingText` (log item names, lore cooldown + fortune), `RegrowTimes`
  (learned per island). `foraging/ChopWatcher`: a targeted log that stops being a log = a
  chop; spots that become logs again teach the regrow time (shared by both modules).
- Modules (new Foraging category): Foraging Tracker (inventory log diff with a per-slot
  identity cache, chops, fortune, axe cooldown bar via BarBoxElement), Tree Timers
  (depth-tested labels).
- Unverified live: Hypixel log item names (Galatea), "Cooldown:" lore, Foraging Fortune tab
  line; logs into sacks aren't counted.

### 0.0.7 — Enchanting & Skills (Alchemy, Pets, Carpentry, Runes) ✅

Experiments, enchant value, brewing, effects, pets, carpentry, runes.

#### M33 — Phase 8: Enchanting ✅
- Pure: `enchanting/Experiments` (kind from title, "Remember the pattern!", reset time from
  lore, Chrono order + clicks, Ultra number slots, Superpairs memory + known pairs).
- Modules (new Enchanting category): Experiments (per-screen afterExtract outlines + a
  watch-only allowMouseClick to count your clicks; Chronomatron lit note = glint or the
  minority item type; table reset reminder), Enchant Value (ItemValue.book per enchant).
- Unverified live: experiment menu items (lit notes, numbers, hidden cards), table lore.

#### M34 — Phase 9: Alchemy / Taming / Carpentry / Runecrafting ✅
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

### 0.0.8 — Economy, Item List & Price Cache ✅

Prices in tooltips, item list panel, item info, bazaar orders, craft cost, flips, snipes, net worth, minions, trades.

#### M4 — Item prices in tooltips (spec 4.2) ✅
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

#### M5 — Item list panel (spec 4.3) ✅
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

#### M9 — Item list upgrades (items 1, 2) ✅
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

#### M10 — Item info: stats + enchants (item 3) ✅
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

#### M13 — Bazaar orders overlay (item 4) ✅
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

#### M24 — Craft cost + welcome ✅
- Item list recipes show "Cost X · Sells Y (+/-Z)": `itemlist/CraftCost` (pure: grid or
  inputs × buy price, SKYBLOCK_COIN = coins, unpriced kinds counted; only crafting / forge /
  NPC shop / trade), buy = bazaar instant-buy or lowest BIN, sell = instant-sell or BIN, times
  output count. Wrapped to the panel width; rebuilt with the info view (prices version).
  Unit-tested; smoke test checks the live Enchanted Lapis Lazuli recipe.
- First launch (no config file yet): one welcome line in chat on the first join.

#### M36 — Phase 10: Economy ✅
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

### 0.0.9 — Events & General QoL ✅

NPC + quest highlighting, utilities (fullbright, zoom, hotkeys), Rift/Kuudra/events, reduce motion, cooldowns, storage, session, tab list.

#### M6 — NPC + quest highlighting (spec 4.4) ✅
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

#### M11 — Utilities: fullbright, zoom, command hotkeys (items 5, 7) ✅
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

#### M37 — Phase 11: Rift / Kuudra / Events ✅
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

#### M39 — Reduce Motion ✅ (user request, 2026-11-02)
- `utilities/ReduceMotion` + 6th mixin `LivingEntitySwingMixin` (getCurrentSwingDuration
  return value stretched, client side only, your player unless "Others too").
- Reduce Motion module (Visuals, off by default): sets vanilla options (bobView,
  damageTiltStrength, screenEffectScale, fovEffectScale, darknessEffectScale,
  hideLightningFlash, glintSpeed) per switch; originals saved in module data and restored on
  disable. `ui/Anim.reduced` makes Polychrome's animations instant (also the slayer ring).

#### M40 — Phase 12: General QoL ✅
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

### 0.0.10 — Visuals (Glossy Look & Focus Mode) ✅

End visuals, Glossy Look, Focus Mode (and the M42 setup move).

#### M7 — End visuals (spec 4.5) ✅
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

#### M42 — Modrinth, performance mods, Glossy Look, Focus Mode (2026-11-09/10)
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

### Ideas noted during the pre-alpha (not planned yet)

- Capture real Hypixel scoreboard / tab / action bar / chat lines and add them as test samples.
- Hypixel Mod API location packet as a second location source.
- Pet levels between 1 and 100 for lowest-BIN prices (needs a pet XP table).

### Pre-alpha backlog status

All phases of the 2026-11-01 list are built (M25–M41), plus user requests M35 (menu), M38
(slayer ring) and M39 (reduce motion). Next: live testing on Hypixel and fixing parsers from
the user's captures/screenshots.

## 0.1.0-alpha — First Alpha baseline ✅

All `0.0.1`–`0.0.10` features bundled as the first playable Alpha (git commit `ac53879`,
jar `polychrome-0.1.0+26.2.jar`, built before the `-alpha` suffix was added). Being tested on
real Hypixel by the user in the Horizon instance "Polychrome".
## Roadmap 0.1.1-alpha – 0.4.1-alpha (planned 2026-11-20)

Rules for this roadmap:
- **One version at a time**, in order. Never two versions in parallel.
- Every hard rule still applies: Hypixel-safe (no automation, 1 action = 1 command, never
  entities through walls), network off the game thread, no allocations per tick/frame, parsers
  fail quietly (`QuietLog.warnOnce`), clean/glossy look from `docs/STYLE.md`. No commit/push
  unless the user asks.
- Per version: explain the plan in plain words, bump `mod_version`, build it, `./gradlew build`
  + `./gradlew runSmokeTest`, show results (+ screenshots for UI changes) and exact Horizon
  test steps, then **wait for feedback**.

### 0.1.x-alpha — First Alpha & core fixes

#### 0.1.1-alpha — Command aliases & DPS fix 🔨 (2026-11-20, waiting for feedback)
- `/poly` and `/po` = `/polychrome` (Brigadier `redirect` to the `/polychrome` node, so every
  sub-command and its tab completion work; bare `/poly` / `/po` shows the help). `/polychrome`
  keeps working. No `.p` chat interception.
- DPS counted every damage number within 16 blocks, so other players' hits inflated it. New
  `combat/DamageOwnership` (pure, 7 unit tests) remembers your own actions and accepts a number
  only if it pops up close to one of them, shortly after:
  - melee hit (Fabric `AttackEntityCallback`): within 5 blocks of the mob you hit, for 1 s;
  - item ability (Fabric `UseItemCallback`, not bows/crossbows/rods): within 12 blocks of where
    you stood, for 2 s;
  - your projectiles (`Projectile.getOwner() == you`, scanned with the damage tags every 2
    ticks): within 4 blocks of the last spot each one was seen, for 1 s after.
  Both callbacks only watch (always `PASS`). Setting "Only my damage" (on; off = old
  behaviour). Limit: another player hitting the same mob in the same second can still count.
- Smoke test: a hit through the real attack event, three of "my" numbers 3 blocks ahead and
  one other player's ✧99,999✧ 9 blocks ahead -> total 37,035 (the 99,999 skipped); `/po
  waypoint add Test Spot` used for the NPC waypoint step; `/poly status`, `/po status`,
  `/poly waypoint clear`, `/po` parse like `/polychrome`. Unit test `CommandAliasTest` parses the same. Results:
  249 unit tests, smoke test 71 PASS / 0 FAIL.

#### 0.1.2-alpha — Chat highlight & Rainbow Purse
1. **Own Message Highlight**: highlight my own chat messages (match `mc.getUser().getName()`
   in the sender part of chat lines).
2. **Rainbow Purse**: when the purse on the right-side scoreboard is above a configurable
   threshold, each digit of the amount gets its own rainbow colour (only when drawing;
   `ScoreboardParser` still reads the clean number).

### 0.2.x-alpha — Item List & Market

#### 0.2.0-alpha — Item List UX & layout (13" MacBook Air, GUI Scale 4)
1. Visibility modes: shown by default, manual show/hide toggle, "only show when the search bar
   is focused", plus a right-edge hover option (cursor at the right screen edge reveals it).
2. Hide the right-side scoreboard while any container is open (Bazaar, AH, chests, inventory).
3. **Icon Scale** setting so icons are big enough on a 13" MacBook Air (windowed / macOS
   fullscreen) at GUI Scale 4; grid columns recalculated so the list never covers the menu.

#### 0.2.1-alpha — Item List Quick Market
1. Toggleable: right-click an item in the list sends one command, `/bz <name>` (bazaar item,
   from `price/` data) or `/ahs <name>` (everything else). 1 click = 1 command. The setting
   says remote `/bz` and `/ahs` need a Booster Cookie.

### 0.3.x-alpha — Diagnostics & profiles

#### 0.3.0-alpha — User Bug Reporter
1. `/poly bug` + a Right Shift menu button: collects `/polychrome status`, recent `QuietLog`
   warnings/errors, enabled modules and Minecraft/mod versions into a local report file and
   copies a formatted summary to the clipboard. No webhooks or tokens in the mod.

#### 0.3.1-alpha — Profile Viewer
1. `/poly pv <username>` + easy clickable access: off-thread Mojang UUID + Hypixel v2 API
   (the user's key from `config/`, never in source), cached; a clean, glossy Polychrome screen
   with skills, purse/networth, armour/equipment, slayers, dungeons and pets.

### 0.4.x-alpha — 3D interactive island map

#### 0.4.0-alpha — Design sketch & base 3D orbit viewer
1. **Before any code**: `docs/MAP_3D_PLAN.md`, a Blender-style rotatable/zoomable island map
   (drag = orbit, scroll = zoom, right-drag = pan). Compare cached chunk terrain vs simplified
   heightmaps, performance, Minecraft 26.2 rendering hooks. **Wait for the user's approval.**
2. After approval: the base 3D orbit viewer.

#### 0.4.1-alpha — Custom markers & quest NPC pins
1. Custom user markers and a "next Quest NPC" pin linked to `SkyblockContext`'s current
   sidebar objective, so hard-to-find quest NPCs are easy to locate on the 3D island.

### 0.5.x-alpha — Party & Co-op (planned 2026-11-20)

#### 0.5.0-alpha — Party Menu & state tracker
1. Track the party (leader, moderators, members, online/offline) passively from Hypixel party
   chat lines and `/pl` (`/p list`) output: pure, unit-tested parsers in a new `party/` package,
   samples in `src/test/resources/samples/`. (`/pc` is Hypixel party chat, never ours.)
2. **Party Menu** screen (Right Shift menu button, a key, or `/poly party`) in the clean/glossy
   look: members, leader crown, online dots, and single-click actions, 1 click = 1 command:
   warp, transfer, kick, promote, invite, leave, disband (`/p ...`), plus a list refresh
   (`/pl`). Nothing is sent without a click.

Built 2026-11-20:
- `party/Party` (pure state: members in order leader -> moderators -> members, role, online
  ONLINE/OFFLINE/UNKNOWN, `version` bumped only on a real change), `party/PartyChat` (pure
  reader, one line at a time, "§" codes kept so the `/pl` dot colours give online state; quick
  exit for unrelated chat; never throws), `party/PartyActions` (exact command text, names
  checked against `\w{1,16}` so the invite box can't turn into another command; risky =
  transfer/kick/leave/disband).
- Lines read (written from known formats, **unverified live**): `Party Members (n)` + `Party
  Leader/Moderators/Members:` lists, `You have joined X's party!`, `You'll be partying with:`,
  `X joined the party.`, `Party Finder > X joined the dungeon group!`, `X has left the party.`,
  `X has been removed from the party.`, `Kicked X because they were offline.`, `The party was
  transferred to X by|because Y`, `X has promoted Y to Party Leader|Moderator`, `X has demoted Y
  to Party Member`, `(The party leader,) X has disconnected ...` / `has rejoined`, `X invited Y
  to the party!` (an inviter with no known party = leader), `Party > X: ...`; cleared by `You are
  not (currently) in a party`, `You left the party.`, `You have been kicked from the party`,
  `X has disbanded the party!`, `The party was disbanded ...`, and on disconnect.
- `PartyModule` (new Party category, on): MessageListener -> PartyChat; unbound "Party Menu
  key"; "Confirm risky actions" (on); `send()` = one command per click with a 500 ms gap.
- `ui/PartyScreen`: panel with a soft top sheen, accent bar, status ("4 members · you lead"),
  rows (●, ♔ / ◆, name, "you"), row buttons Promote / Transfer / Kick, invite box + Invite,
  Refresh list / Warp party / Leave / Disband; "Sure?" for 3 s on risky buttons; rebuilt only
  when the party version changes; scrolls when the party is taller than the screen.
- Ways in: `/polychrome party` (so `/poly party`, `/po party`), Right Shift menu **Party**
  button left of the search box (only while the module is on), the key.
- Tests: `PartyChatTest` (9: samples file `samples/party_chat.txt` step by step, dots, joining
  someone's party, my invite, unknown party, transfers/promote/demote/disconnect, every way out,
  unrelated/broken lines, exact commands). Smoke steps 157–160: /pl + leave + join through the
  real chat path, Party button in the menu, opened by `poly party`, Warp sent, Kick armed then
  sent on the second click, empty invite sends nothing (commands recorded, not sent); screenshots
  `menu-party`, `party-menu`, `party-confirm`. Results: 258 unit tests, smoke 72 PASS / 0 FAIL.

#### 0.5.1-alpha — Party activity alerts, waypoints & entity highlights
1. **Alerts & waypoints:** party chat lines about valuable drops (RNG / rare) and shared mob
   spawns (especially Diana / Mythological Ritual mobs: Minos Inquisitor, Champion, Gaia
   Construct...) -> clean on-screen alert + sound; coordinates parsed from party messages
   (`x: ..., y: ..., z: ...` and the Patcher / SkyHanni / Skytils formats) become a temporary
   waypoint beacon (`WaypointService`). One key / button shares your own coordinates to `/pc`
   when you spawn a Diana mob (1 press = 1 message).
2. **Party member outlines** (configurable colour) so party members stand out in crowds.
3. **Highlighted / unicolor mobs**: tracked party-activity mobs (Diana mobs) get an outline
   and/or a flat single-colour tint (style: outline, unicolor fill, or both; colour setting).
4. **Through-wall toggle (off by default):** every outline/tint is depth-tested (line of sight
   only). A separate setting, off by default and labelled
   `[Use at Own Risk — Hypixel Disallowed]`, allows drawing party members and tracked Diana mobs
   through walls. This is an explicit user-requested exception to hard rule #1 (noted in
   `CLAUDE.md`).

Built 2026-11-20:
- `party/PartyActivity` (pure): "Party > Name: ..." lines -> DIANA_MOB (a Diana mob name as a
  whole word: Minos Inquisitor / inq, Champion, Hunter, Gaia Construct, Siamese Lynx(es),
  Minotaur, **and** coordinates) or DROP (RARE / VERY / CRAZY RARE / PET / RNG DROP, PRAY TO
  RNGESUS, or a known valuable name: Chimera, Daedalus Stick, Minos Relic, Scythe Blade...;
  not a bare "rng"). `dugOut` ("You dug out a Minos Inquisitor!"), `dianaTag` (full names only,
  for name tags).
- `waypoint/SharedCoords`: also "x:1 y:2 z:3" without commas, a "| note" after the numbers, and
  in party chat only plain "12 70 -33" / "(12, 70, -33)" (y must be -64..320).
- **Party Alerts** module (Party tab, on): Diana mob share -> title + chat + ping + gold beacon
  (`WaypointService` source `party_alert`, 90 s, drawn by the Waypoints module); drop -> title +
  chat + ping; your own messages ignored. After you dig a Diana mob: a clickable chat line
  (suggests `/polychrome share <mob>`) and the unbound "Share my Diana mob" key: one press = one
  `/pc x: .., y: .., z: .. <mob>`, only within 60 s, once per mob. Waypoints skips lines Party
  Alerts handles and its own Inquisitor offer while Party Alerts is on (no doubles).
  Bug found by the smoke test: our own alert line re-entered the reader and emptied the shared
  result before the beacon was named; values are now copied out first.
- **Party Highlights** module (Party tab, on): every 5 ticks, players in the Party Menu's party
  and Diana mobs (name stand -> mob under it via the shared `highlight/NameTags.mobUnder`, or the
  mob's own name) within 48 blocks. Style Outline (thin depth-tested box, interpolated), Unicolor
  (`MobGlow.setParty` -> `GlowLayer`, depth-tested) or Both. **"Through walls [Use at Own Risk —
  Hypixel Disallowed]"** (off): sets the vanilla glow outline (`state.outlineColor`, drawn through
  blocks) for those entities only.
- Tests: `PartyActivityTest` (5: share formats, chat without coords, drops, dig lines + tags,
  coordinate formats). Smoke steps 161–165: Diana share + drop + dig through the real chat path,
  "Minos Inquisitor" zombie + stand: 2 alerts, beacon, found, box drawn, tinted, no outline while
  off, share sent once; stone wall + through walls on -> outline set; off again -> cleared.
  Screenshots `party-highlight`, `party-through-walls`. Results: 263 unit tests, smoke 74 PASS /
  0 FAIL. Party member highlighting can't be smoke-tested (no other players in single player).

### 0.5.2-alpha — Mining QoL round (2026-11-22)
Asked for after the rollback to 0.5.1 (the earlier 0.5.2–0.6.1 round is in docs/TRIED.md).
- **Focus Mode removed** (module, `visuals/FocusMode`, `visuals/ScreenEffect`, the focus post
  effect + shader, its two mixin calls and smoke steps 155/156, now empty). The user's idea for a
  new one (later): every texture greyed / darker, simple like a performance mode, with Mithril
  standing out cyan and Titanium in another fitting colour so you see what to mine.
- **Commissions**: no "(visit … once)" tip; "Show progress as" Percent / Count (goal read from
  the Commissions menu lore "x/y", `mining/CommissionGoals`; Titanium Miner 15 and area Titanium
  10 from the wiki); a marker beam over every unfinished commission's area (built-in Dwarven
  Mines spots in `CommissionPlaces.dwarvenSpot`, from the wiki's Emissary positions; learned
  spots otherwise); done counter + per hour (`mining/CommissionCounter`: in progress -> DONE
  counts once); faster: on mining islands the sidebar + tab are read every 5 ticks (was 10 / 20)
  and the box redraws when the tab changes.
- **Pickaxe**: "This ability / Your pickaxe ability is on cooldown for Xs." hidden
  (`ChatFilterListener`, setting) and used to sync the countdown; a subtle grey subtitle + quiet
  tick 3 s (setting) before the ability is ready.
- **Pickobulus Preview** (`mining/Pickobulus` pure + `PickobulusModule`): sneaking, holding a
  pickaxe / drill whose lore says Pickobulus (or Pickobulus was the last ability used), ability
  ready, on a mining island: Etherwarp's voxel cast finds the impact block (range 30), the blast
  ball (radius 2, settings) is drawn as outside faces + the impact block's outline, depth-tested.
- **Etherwarp Preview** + **Dwarven Carpets** brought back from the rolled-back round; carpets
  now glow on all sides (a translucent box a little bigger than the carpet + bright edges), only
  near Mithril / Titanium / ores / gemstone glass (setting, on).
- Tests: CommissionsAndPickaxeTest (5) + EtherwarpTest (6). Smoke: the mining step finishes a
  commission (counter 1, "Commissions · 1 done") and hides a fake cooldown line; steps 166–171
  Etherwarp (valid / blocked), carpets (20 near Mithril, 3 ignored), Pickobulus preview;
  screenshots `etherwarp-valid`, `etherwarp-blocked`, `dwarven-carpets`, `pickobulus-preview`.
- Unverified live: the Commissions menu lore format, the exact cooldown wording, whether the
  pickaxe lore names Pickobulus, the real blast radius / throw range.

### 0.5.3-alpha — Feedback round (2026-11-22)
- **Commissions Count fix**: Count showed percent until the Commissions menu was opened. Now the
  wiki's counts are built in (`CommissionGoals.builtIn`: Mithril Miner 350, area Mithril 250,
  Titanium 15/10, Goblin Slayer 100 (13 in the Crystal Hollows), gemstone collectors 1,000, Hard
  Stone 1,000, ...); the menu still overrides. Raffle / Goblin Raid have no count: stay percent.
- **Mining event false alarms**: "Goblin Raid started!" came from the *commission* names in the
  tab list ("Goblin Raid Slayer: 20%", "Raffle: DONE"). `MiningEvent.eventLine` now only accepts
  the event's name alone (or after "Event:"), never a commission line; the area (if a line names
  one) is read too. The note is small (chat + subtitle, no ping), once per event per lobby, and
  never while you're in the event's area. A text-only marker (name + distance) shows the area.
- **Text-only waypoints** (`Waypoint.textOnly`): no box or beam, just the name and distance. Used
  for commission areas and event areas (the beam through blocks annoyed the user).
- **Slayer ring**: wider (Width 0.5, Size 1.2; new setting ids so the new defaults apply) and
  always flat on the ground: `groundBelow` finds the top of the first solid block under the boss
  every tick, so a boss knocked into the air keeps its ring on the floor.
- **Item list**: typing in the search covers the menu behind (setting); player heads were named
  "'s Head" (Minecraft names a head with a profile "<name>'s Head"; our profile has no name), now
  they get a custom name; **Compare** (`itemlist/Compare`): C on one item, C on another (list or any
  menu) opens a side-by-side box with every stat, which is higher, the difference and the value.
- **Tooltip Scroll** (new module, last in `Modules` so it sees every line): tooltips taller than
  the screen show what fits with "▲ N more / ▼ N more", the wheel scrolls them (Shift+wheel in the
  item list). `ui/TooltipWindow` is pure.
- **Powder Mining** (new module): particles next to a chest (treasure chests) get a small box
  (particle mixin, one more boolean: `mining/ChestParticles`); Worm alert on "You hear the sound of
  something approaching..." in the Crystal Hollows.
- **`/polychrome guide [mod|skyblock]`** (`ui/GuideScreen`, text in `assets/polychrome/guide.txt`):
  "Using Polychrome" (every part of the mod) and "SkyBlock guide" (how it works, stages, mining /
  combat / dungeons / fishing, where to spend money first, making money, stats, mistakes).
- Tests: builtInGoals, eventsAreNotCommissions, CompareTest (2), TooltipWindowTest. Smoke: ring
  ground, commission count, item list heads / search cover / compare / tooltip scroll, powder
  mining (real `/particle crit` next to a chest), guide; screenshots `item-list-search`,
  `compare`, `chest-particles`, `guide`.
- Unverified live: the event lines on the real scoreboard/tab (and whether they name an area),
  the chest particle type (any particle next to a chest is boxed), the worm line wording, wiki
  commission counts vs the current game.

### 0.5.4-alpha — Raw Craft Cost (2026-11-26)
- Asked for: "when I hover over an item I can see the raw craft cost", counting plates raw ("a
  Mithril Plate's craft cost is the Golden Plate + stuff", broken down).
- `itemlist/RawCraftCost` (pure): recursive over crafting + forge recipes from the NEU repo;
  each part that has a recipe is broken down (cheapest recipe), loops (gold ingot <-> gold
  block) cut by skipping a recipe that needs an item already being broken down; depth 12, 400
  items max. "Un-crafting" recipes (more out than in: block -> 9 diamonds, log -> 4 planks) only
  for items with no price (the first smoke run "made" diamonds from an AH-priced Block of Diamond). Mode "Only when cheaper" buys a part when buying costs less or the same.
  Result = total, unpriced part count, loading flag, raw parts (most expensive first).
- `RawCraftCostModule` (Items tab, on by default, registered right after Craft Flips): line
  "Raw craft cost: X" (+ "N without a price", "(loading…)"), "Hold Shift for the raw
  materials", Shift lists the top 10. Cached per stack / Shift / price version / settings;
  while recipes load it recomputes every 250 ms. Needs Item Prices on (prices).
- Tests: RawCraftCostTest (6: Mithril Plate counts + cost, only-when-cheaper, loops + cheapest
  recipe, un-crafting only without a price, loading / missing / no price, coins). Smoke: Enchanted Diamond raw lines (step 129/131).
- Unverified live: NEU recipes match the current game (forge recipe changes), bazaar ids of
  every raw part.

### 0.5.5-alpha — Glacite round (2026-11-26)
- Asked for: disable snow particles; a map of the Base Camp gemstones and ores; when you use the
  Royal Pigeon the commissions are highlighted ("when I have to mine Umber, Umber gets marked with
  an outline like gemstones and see-through other blocks").
- **Hide Snow** (Visuals, on): `utilities/HideSnow` flags. New mixin `WeatherEffectRendererMixin`
  (extractRenderState TAIL: `snowColumns.clear()`, rain stays) and a HEAD cancel in
  `ClientPacketListenerMixin.handleParticleEvent` for SNOWFLAKE / ITEM_SNOWBALL / WHITE_ASH.
  Settings: falling snow, snow particles, only while mining.
- **Commission Blocks** (Mining, on): `mining/OreKind` (pure: ores + gems, colours,
  `forCommission`, `fromMenuItem` for the Commissions menu = Emissary / Royal Pigeon) and
  `mining/OreBlocks` (Hypixel blocks: Umber = terracotta / brown terracotta / smooth red
  sandstone, Tungsten = cobblestone / clay, Glacite = packed ice, Titanium = polished diorite,
  Mithril = gray / light blue wool, cyan terracotta, prismarine; gems = glass + panes). Outlines
  blocks touching air that unfinished commissions need (tab list, else the last menu read on that
  island). **Third through-walls exception**, asked for by the user: setting "Through walls [Use
  at Own Risk — Hypixel Disallowed]", OFF by default (`WorldShapes.lines(true)`).
- **Glacite Map** (Mining, on, HUD): `mining/GlaciteGrid` (pure, 1024×1024 column grid of the
  Dwarven Mines, gzip save to `config/polychrome/glacite_map.bin.gz`), `mining/GlaciteMapElement`
  (128 px DynamicTexture, north up, your arrow, legend). One x-slice per tick, ±12 blocks of
  height, exposed blocks only, unloaded chunks skipped, gems beat ores in a column. Shown in the
  Base Camp / Glacite zones (setting: all of the Dwarven Mines). Zoom 64/128/256 blocks.
  `/polychrome glacitemap clear`.
- Tests: OreKindTest (3: commission -> ore, Royal Pigeon menu, grid save/load). Smoke steps
  179–181: real `/particle snowflake` dropped, Commissions menu -> Umber outlined, map filled;
  screenshot `commission-blocks`.
- Unverified live: which blocks Umber / Tungsten really are, whether the Base Camp snow is
  weather or particles (both hidden), the Commissions menu item names ("Commission #1") and lore,
  zone names ("Dwarven Base Camp", "Glacite Tunnels").

### 0.5.6-alpha — Mining Routes (2026-11-26)
- Asked for: "mark blocks for AOTV so I know where to tp when mining a specific route, and save".
- `mining/MiningRoute` (pure): ordered block list (max 500), toggle (mark again = remove),
  `nearest` / `next` (loops), JSON save, export / import in the ColeWeight / Skyblocker list
  format (`[{"x","y","z","r","g","b","options":{"name":n}}]`, sorted by name number) or "x y z" lines.
- `MiningRoutesModule` (Mining, on): mark key N (look at a block, raycast 61 blocks = longest
  Etherwarp) adds / removes; outlines + numbers + lines in order (last back to first), the next
  point (after the one you stand on, else the closest) green with its distance; HUD box "Route:
  name (n points) / Next: 5 · 18m ↗". Places, so through blocks with a setting (on), like
  waypoints. Only draws: never teleports. Current route kept between restarts; editing a saved
  route saves it.
- `/polychrome route` (help), `save <name>`, `load <name>` (suggestions), `list` (click to load),
  `delete <name>`, `new`, `undo`, `export` (clipboard), `import [name]` (clipboard).
- Tests: MiningRouteTest (3). Smoke steps 182–183: mark 4 + unmark 1, save, new, load, drawn;
  screenshot `mining-route`.
- Unverified live: the N key against other mods' keys; whether marking from 61 blocks matches
  where Etherwarp lands (it marks the block you look at; Etherwarp Preview shows the landing).

### 0.5.7-alpha — Forge / HOTM round (2026-11-26)
- Asked for: HOTM powder spent + left to max; highlights as one outline around an area with the
  blocks inside tinted; a Forge Helper (best to forge raw and sell, calculator; panels outside the
  menu on top / left / right with categories; sort button opening a menu: max profit, what I can
  afford, long / short; slightly rounded corners); every search bar a calculator; snipe alerts
  clickable to open the auction; bug: Shift tooltips (Raw Craft Cost parts) couldn't be scrolled.
- **Tooltip scroll fix**: macOS sends Shift+wheel as a sideways scroll (sy = 0): Tooltip Scroll
  and the item list now use sx when sy is 0. Pressing Shift on an item (same name, more lines)
  jumps the window to the bottom so the new lines show at once.
- **Area outline + tint** (`render/RegionMesh` pure + `render/RegionDraw`): blocks of one colour
  that touch form a patch; only outside edges get lines, faces touching air get a see-through
  tint (debugQuads, depth-tested). Commission Blocks + Gemstone Highlight: setting "Style" (Area
  outline + tint / Every block) and "Tint" (22%). Commission Blocks' through-walls setting still
  only affects the lines.
- **HOTM Powder** (`mining/HotmTree` pure + HotmModule, Mining): reads "Level X/Y" and the "Cost"
  line of every perk in the HOTM menu, formulas per perk (SkyHanni / wiki 2024: Mining Speed
  (l+1)^3, Daily Powder 200+18l, Orbiter 70(l+1), ...); a formula that disagrees with the shown
  cost is counted as unknown. "Reset Heart of the Mountain" lore = exact spent. Side box: per
  powder spent / to max / have; perk tooltips "Spent · To max"; `/polychrome hotm`.
- **Forge Helper** (`forge/ForgeFlips` pure, `forge/ForgeHelperView`, ForgeHelperModule, Mining;
  `ui/ForgeScreen`, `ui/Round`): around menus titled "...Forge..." (item list hidden there) and in
  `/polychrome forge`. Top bar (or the left panel's top when there's no room above the menu):
  category tabs (All / Materials / Drill parts / Tools / Gear / Other) + "Sort: … ▾" opening a
  menu (Max profit, Profit / hour, What I can afford (purse), Shortest, Longest, Cheapest). Left:
  list with icon + profit. Right: raw cost, buy-the-parts cost, sells for, profit, forge time with
  Quick Forge (setting: from HOTM, maxed -30% until /hotm is read; or always maxed; or off; the
  details show "30s -30% Quick Forge" under the time; the 30 s NEU times are real), profit/h, "How many" box (calculator) with totals, top raw parts.
  ~95 built-in forge ids; Forge-menu items with a forge recipe are learned. Rounded corners (2 px,
  fills) only here, as asked.
- **Calculator** (`ui/Calc` pure + CalculatorModule, Utilities): any focused EditBox (item list,
  menu search, storage, Forge Helper) and Hypixel sign inputs show "= result" for a sum
  (+ - * / ^ %, x ×, ÷, k m b t, s = 64); ending with "=" puts the answer in. Chat excluded.
- **Clickable snipes**: the alert line runs `/polychrome snipe open <id>` → `economy/AuctionLookup`
  gets the cheapest active BIN from sky.coflnet.com (async) → `/viewauction <uuid>`, else
  `/ahs <name>`. Only on a click; never bids.
- Tests: CalcTest (4, incl. RegionMesh), HotmTreeTest (3), AuctionLookupTest (2, incl. forge sort),
  TooltipWindowTest +1. Smoke 184–187: HOTM menu, Forge menu + helper + calc; screenshots `hotm`,
  `forge-helper`.
- Unverified live: HOTM lore format ("Level X/Y", "Cost" line, Reset item lines) and formulas;
  the forge ids list; Forge menu titles; Coflnet's active-BIN endpoint and whether /viewauction
  needs a Booster Cookie; whether Hypixel's sign search reads a replaced line.

### 0.5.8-alpha — Forge Helper round 2 (2026-11-27)
- Asked for: side panels resizable and generally smaller; clicking an item shows a crafting
  tree, a 3×3 for crafting and a furnace for the Forge; bookmarks; nicer tabs; only show
  craftable items; item tooltips drawn over the helper when hovering items.
- Panels now as tall as the menu (not the whole screen), 120 / 136 px by default; drag the outer
  edge of either side (accent line on hover) to resize, 90–260 px, saved in module data.
- Tabs are one row of item icons (All, Materials, Drill parts, Tools, Gear, Other, Bookmarks)
  with a tooltip each; "☐/✔ Can make" chip: only rows with a price whose "Requires: HotM N"
  (NEU crafttext, `ForgeFlips.hotmNeeded`) your tier meets (`HotmTree.tier` from "Tier N" items
  marked UNLOCKED; unknown = price only); "⇅ sort" button still opens the sort menu.
- Bookmarks: right-click a row, or the ☆ in the details; ★ in the list; Bookmarks tab.
- Details: profit / raw cost / sells / time, then "Recipe" (3×3 grid for crafting, inputs + arrow
  + flame + result for the Forge, with forge time) or "Tree" (`forge/RecipeTree` pure: indented
  parts, Forge ones blue, scrolls). Click a part to see how it's made, ◀ goes back.
  "How many" calculator pinned to the bottom (root item only).
- Tooltips: hovering a list row, a recipe slot, a tree line, the header icon or a tab shows the
  item's tooltip via `setTooltipForNextFrame` (drawn on top of everything).
- Tests: RecipeTreeTest (2), HotmTreeTest +1. Smoke 186–189: select Mithril Plate, click into
  Golden Plate, tree view; screenshots `forge-helper`, `forge-part`, `forge-tree`.
- Unverified live: the HOTM "Tier N" item lore ("UNLOCKED").

### 0.5.9-alpha — Tooltips on top (2026-11-27)
- Asked for: item tooltips in the Forge menu always on top of the helper; Tooltip Scroll able to
  scroll until one line is left.
- Cause: `Screen.extractRenderStateWithTooltipAndSubtitles` = background, extractRenderState,
  `extractDeferredElements` (the queued tooltip); Fabric's afterExtract runs after all of it, so
  panels drawn there cover the tooltip, and `setTooltipForNextFrame` from there is a frame late
  (under the panels). Fix: `ui/TooltipNow` (from the item list's old drawTooltip) draws a tooltip
  at once on a new stratum. The Forge Helper draws its own item / tab tooltips with it last, and
  re-draws the Forge menu's hovered-slot tooltip on top of its panels.
- Tooltip Scroll (`ui/TooltipWindow`): any tooltip can be scrolled (not only ones taller than
  the screen) until one line is left under the name; a tooltip that fits and isn't scrolled is
  untouched; Shift still jumps to the bottom of a cut tooltip.
- Tests: TooltipWindowTest +1 (one line left, short tooltips).

### 0.5.10-alpha — Slot Locker + list fixes (2026-11-28)
- **Slot Locker** (top priority, Utilities, on): `utilities/SlotLockRules` (pure: bit mask over the
  41 player inventory slots, `blocksClick` for PICKUP / QUICK_MOVE / THROW / SWAP) + `SlotLock`
  (state, `blocksInput` for the mixin, `tick` eats the drop key while the held slot is locked) +
  `SlotLockModule` (key L over a slot, padlock + dim on locked slots in container screens, padlock
  on the hotbar HUD, saved in the module data as `locked`). 9th mixin: `MultiPlayerGameModeMixin`
  on `handleContainerInput` HEAD (every inventory/chest click goes through it). Double-click
  (PICKUP_ALL) is blocked while a locked slot holds the same item as the hand.
- **Pets in the item list**: Hypixel's item API has none. `itemlist/PetCatalog` builds one entry
  per pet and rarity from the NEU repo's `constants/petnums.json` (cached 7 days, own thread
  `Polychrome-Pets`); head textures come from each pet's NEU file (cached in
  `cache/pet_skins.json`); descriptions get `{STRENGTH}` / `{0}` filled in for level 100.
- **Search box not focused on open**: the box used to take focus by itself when a screen opened
  (so E didn't close the inventory and the menu was covered). `wantFocus` now only turns on from a
  click or Ctrl+F; a focus it didn't ask for is removed in render and on the first key.
- **Glacite Map**: by default works on the whole Dwarven Mines island (the zone names in the
  tunnels vary; setting "Only in the Base Camp and Glacite Tunnels" narrows it), also draws the
  tunnels you walked (dark grey, `GlaciteGrid` cell value 100), counts ores, and says how it works
  while empty.
- Tests: SlotLockRulesTest (6), PetCatalogTest (5), OreKindTest +1. Smoke 173 (search off, pets),
  190–191 (slot lock; screenshot `slot-lock`).
- Unverified live: pet names / rarities against Hypixel's real pet menu, the lock on Hypixel's
  menus (SkyBlock menu slots are not inventory slots, so they are never locked).

### 0.5.22-alpha — Scatha mining + one pickaxe cooldown (2026-12-05)
- Asked for: "when scatha mining theres a worm cooldown showcaser and fix the cool down menu [...] the one that is
  more middle shows a different time the bottom CD showder and fuel thing is better remove the middle one and make
  a bar next to crosshair very suble to see when the actual cd i done then make it so when the worn things shows up
  it says normal worm or worm and under that "Scatha!"", then "and last worm". Capture 2026-12-05 22:48 (Crystal
  Hollows, Magma Fields, Tunnel Vision drill).
- **Cooldowns** box no longer takes abilities of mining tools (lore with Breaking Power): it started Tunnel Vision
  from the lore's "Cooldown: 82s" on every right click and disagreed with the Pickaxe box, which uses Hypixel's
  "used" / "now available" lines.
- **Pickaxe & Drill** "Crosshair bar" (on): `ui/CrosshairBar`, 2×14 px right of the crosshair, faint white fill
  while the ability cools down, green for 2.5 s (fading) when it's ready; only holding a mining tool, no bar in menus.
- **Powder Mining** (Scatha mining): pure `mining/WormWatch`. Spawn line -> chat "Worm spawned! (n)", big red
  title "Worm" + ping; the new worm's name tag ("[Lv10] Scatha" vs "[Lv5] Worm", tags that were there before don't
  count, 5 s window, 24 blocks) adds "Scatha!" under it, a higher ping and "It's a Scatha! (n)". Box "Worm
  Cooldown" (Crystal Hollows, after the first worm in this lobby): "Worm spawn · 18s / ready", "Last worm: Scatha
  · 12s ago", "Worms 27 · Scathas 1". Faint red bar left of the crosshair for the spawn cooldown. Settings: Worm
  cooldown box, Worm crosshair bar, Worm spawn cooldown (30 s, the number other Scatha mods use; unverified).
- Tests: WormWatchTest (2). Smoke 175–177: a "[Lv10] Scatha" stand after the spawn line -> title "Worm / Scatha!",
  box shown, bar drawn.

### 0.5.21-alpha — Big storage view + No Fire Overlay (2026-12-05)
- Asked for: "I want the enderchest to be like in other skyblock mods thats not how it is right now fix it", then
  "and no fire overlay when burning".
- **Big storage view** (Storage Overview module, setting "Big storage view", on): an ender chest page, a backpack or
  the Storage menu (only once a page is remembered) fills the screen with all pages in a grid (masonry, up to 4
  columns, scrolls), search on top (matches outlined, the rest dimmed; kept between pages), your inventory at the
  bottom. The open page is the real menu: its slots are moved onto its spot in the grid (`mixin/SlotAccessor`,
  Slot.x/y are final), menu at 0,0, so click / Shift / number keys / drag work as usual; the top row of glass +
  page buttons is hidden. Other pages show what they held last time; a click sends `/enderchest N` or
  `/backpack N` (from the title "Ender Chest (N/9)" / "... Backpack (Slot #N)"; one click = one command).
  "Normal view" (top-left) turns the setting off and shows the plain menu with a "Big storage view" button.
  `ContainerScreenMixin` draws the view instead of the chest picture; `AbstractContainerScreenMixin`: "clicked
  outside" (drops the held item) = outside the view's panels, no old labels. Replaces 0.5.17's "other pages
  beside" (TRIED). Pure `qol/StoragePages`, `StorageLayout.masonry`; `ui/StorageOverlay`.
- **No Fire Overlay** (Visuals, on by default): `ScreenEffectRendererMixin` cancels `submitFire`; you still burn.
- Tests: StorageLayoutTest +2 (masonry, page commands). Smoke 201–203: open page live (slot 10 in the grid, the
  glass row hidden, inventory at the bottom), 3 pages, a click on another page = "enderchest 3", fire overlay
  skipped; screenshots `storage-big-view`, `storage-big-view-search`.

### 0.5.20-alpha — Updater (2026-12-05)
- Asked for: "make an update button in the mod so you can update it withou reinsalling". The repo is private
  with no releases, so the user chose: update from this Mac's build folder (`~/polychrome/build/libs`).
- New module **Updater** (General, on by default; Tell me on join, Update now button) + `/polychrome update`.
  On join it checks off-thread and says "Polychrome X is ready [Update]". Update = copy the newest
  `polychrome-<v>+26.2.jar` next to the running jar as `.jar.part` -> atomic move to `.jar.new` (Fabric only
  loads `.jar`; the running jar is never written to); a shutdown hook renames it to `.jar` and deletes the old
  jar. A `.jar.new` left by a crash is finished at the next start. Dev runs (no jar) never swap.
- Pure `update/Versions` (jar names, number-by-number compare, alpha < beta < release); `update/Updater`.
  Tests VersionsTest (3, incl. the swap in a temp folder). Smoke 208 (check reads the build folder, dev game = no jar).

### 0.5.19-alpha — Hide repetitive messages (2026-12-05)
- Asked for: "make it so all repetetive messages can be turned off like for compact and locked chests in
  nucleus". Their exact wording isn't known (not captured), so instead of guessed built-in filters:
- **✖ button** beside every message (Chat Copy module, now named **Chat Buttons**: Copy button, Hide button,
  Button side). It runs `/polychrome filter hide <id>` (client command; Fabric hooks
  `sendUnattendedCommand`, so chat clicks reach it); the id points into `ChatHide.Buttons` (last 500
  messages) holding a "like this" rule: `regex:^...$` of the whole cleaned line with every number (with , .)
  as `[\d,.]+`. Added to the Chat module's own filters; reply has an [Undo] (`/polychrome filter undo` =
  remove the newest rule). `/polychrome filter list` and undo show such rules readable ("You found # ...").
- **Hide repeats** (Chat module: Off / 10 s / 1 min / 5 min, default Off): the exact same cleaned line again
  within the window is hidden (a steady stream stays hidden until it pauses; last 300 lines kept).
- Pure `chat/ChatHide` (likeRule, pretty, Buttons, Repeats); tests ChatHideTest (3). Smoke 206 also clicks
  the ✖ command for real (rule +1, a similar line hidden, another kept, undo shows it again) and checks repeats.

### 0.5.18-alpha — Chat Copy (2026-12-05)
- Asked for: "make it so there is a copy button beside chat messages so i can coppy things".
- New module **Chat Copy** (General, on by default; Button side Right / Left). A dark grey "⧉" is added to
  each game message (Fabric MODIFY_GAME, via `ChatFilterListener.formatMessage`) with
  `ClickEvent.CopyToClipboard` (plain text, § codes removed) and a "Click to copy" hover. Open chat and
  click it. No button on the action bar, blank lines or dividers. Registered before ChatModule, so the copied
  text has no timestamp. Only game messages (everything on Hypixel); signed player chat on other servers
  has no Fabric modify event.
- Pure `chat/ChatCopy`; tests ChatCopyTest (2). Smoke 206–207; screenshot `chat-copy`.

### 0.5.17-alpha — Dark Menus, storage side by side, GUI scale, key combos (2026-12-05)
- Asked for: "a dark mode for all containers and a better visual for enderchest and backpacks so every
  window is besides themselfs so i can see everything and make it so gui scale can be scaled by 0.5 also
  and that keybinds can have multiple keys".
- **Dark Menus** (Visuals, off by default; Menu colour, dark grey): `visuals/DarkMenus` repaints the 21
  container pictures (`textures/gui/container/*.png`: chest, inventory, furnace, ...) on the GPU from the
  active resource pack's own pictures (`writeToTexture`, the textures allow COPY_DST), instant; off = the
  real pictures written back; reload = painted again. Pure `visuals/DarkPalette` (greys keep their place
  against the panel grey, so edges and slots stay visible; colours dimmed). Titles light via
  `ContainerLabelsMixin` (AbstractContainerScreen + InventoryScreen `extractLabels`, only vanilla's 0xFF404040).
- **Storage side by side**: `StorageStore` now keeps each item's menu slot and the page's storage rows
  (old pages = packed). Pure `qol/StorageLayout` (rows of pages in reading order, the column count that
  makes everything biggest while it fits; scrolls only below the smallest size). `ui/StorageGrid` draws
  them; the overview (`/polychrome storage`, new Open key) uses the whole screen, and an open ender chest
  page / backpack / Hypixel's "Storage" menu shows the other pages to its left (setting "Other pages
  beside", read-only, item list search highlights matches). Needs room left of the menu (a smaller GUI
  scale gives more).
- **GUI Scale** (General, off by default; 1–6 in 0.5 steps, 2.5): `utilities/GuiScale` + `WindowMixin`
  (setGuiScale: whole scale = half step rounded up for sharp items, GUI size = framebuffer / scale) +
  `GuiRendererMixin` (ortho projection + scissor use the real scale). Put in when the Polychrome menu
  closes. Never smaller than 320 x 240 GUI pixels.
- **Key combos**: `KeySetting` holds up to 3 keys, all held = pressed (`isDown(window)`); saved as a
  number (one key) or a list. In the menu: hold the keys, let go to save, Esc = None. Every module key
  uses it (Zoom too). Hotkey Rules keep their own single keys.
- 13 mixins now. Tests: SettingsTest.keyCombos, GuiScaleTest (2), DarkPaletteTest (2), StorageLayoutTest
  (3). Smoke 201–205 (dark menus 21 pictures / 0 after off / pages beside; GUI scale 1.5 -> GUI width
  matches, back to whole after off); screenshots `dark-menus-storage`, `gui-scale-1.5`.

### 0.5.16-alpha — Mining Mode (2026-12-05)
- Asked for: "toggle mining mode so hard stone is one color gemstones are one color like full the texture
  only their respective color no shading just unicolor".
- New module **Mining Mode** (Mining, off by default). Settings: On (the toggle key flips it), Toggle key
  (unbound), Only while mining (on: Dwarven Mines, Glacite Tunnels, Crystal Hollows, Mineshafts), Hard
  Stone + Hard Stone colour (dark grey), Gemstones. Hard Stone = the stone texture; each gem = its stained
  glass + pane edge texture in the gem's colour (OreKind colours, Onyx near-black), fully opaque.
- How: `visuals/FlatBlocks` writes flat-colour pixels straight into the block atlas on the GPU (every mip
  level, padding included). Chunks point into the atlas, so it's instant: no resource reload, no chunk
  rebuild, works the same with Sodium. Off = the sprite's own images written back (padding = nearest edge
  pixel). A resource reload makes a new atlas texture; the module sees that and paints it again.
  Minecraft's own face shading (sides darker than tops) and light still apply.
- Pure `mining/MiningModeColors`; `module/impl/MiningModeModule`. No mixin.
- Tests: MiningModeColorsTest (2). Smoke 199–200 (stone wall + red / lime glass + light blue pane, 25
  textures painted, 0 after turning it off); screenshot `mining-mode`.

### 0.5.15-alpha — AH "Same as last" (2026-12-04)
- Asked for: "a ah feature so when i put items of the same kind so like biohazard gear ... a button
  'same as last' so i dont have to put in the price everytime".
- New module **AH Same as Last** (Economy, on by default). When the sign where you type an auction's
  price opens (a sign within 10 s of the "Create BIN Auction" / "Create Auction" menu, with no other
  menu in between), buttons appear above Done: **"Same as last: 1,200,000"** (the last price you used
  for anything) and, when it differs, **"Last Biohazard: 1,200,000"** (the last price for the same set;
  setting "Same set button"). A button only types the number on the sign's first line; you still press
  Done, so nothing is clicked or sent for you.
- The price is learned when the sign closes (the first line that reads as a price: "1.2m", "1200000";
  stored as a plain number). The set is the item's SkyBlock id without the piece word (BIOHAZARD_HELMET
  and BIOHAZARD_BOOTS -> BIOHAZARD; STARRED_ is dropped too). The item is read from slot 13 of the menu,
  else the first real SkyBlock item in it. 200 sets kept, saved in module data.
- Pure `economy/AuctionPrices`; `module/impl/AuctionPriceModule`.
- Tests: AuctionPricesTest (4). Smoke 197–198 (fake Create BIN Auction menus + price signs: learns 1.2m
  for Biohazard and 900m for a Hyperion, shows both buttons on the Boots' sign, fills the line, ignores a
  sign from another menu); screenshot `ah-same-as-last`.
- Unverified live: Create Auction menu titles, the item in slot 13, that Hypixel's price sign reads line 1.

### 0.5.14-alpha — Rule Hotkeys (2026-12-04)
- Asked for: "hotkeys that only work when specific rules apply that you can change so like a build of if
  statements ... like scratch the game", "so i can use any / commands".
- New module **Rule Hotkeys** (Utilities, on by default, no rules until you make one). Block editor
  `ui/HotkeyRulesScreen` (`/polychrome hotkeys`, "Open editor" button on its settings page via the new
  `ButtonSetting`, optional key): yellow hat "when key [G] is pressed", orange if / else if / else, green
  condition blocks (click "is" to make it "not"; "and"/"or" between them), pink action blocks. ▾ changes a
  block's kind, white slots are typed into, ✕ removes, ↑ ↓ reorder, + adds. The block that would run right
  now glows yellow. Toolbar: On/Off, Run now, Copy, Delete (second click).
- Conditions: on SkyBlock, on island, in area, holding (name or SkyBlock id), also holding key, sneaking,
  in a party, slayer quest active, health below %, menu open called, sidebar shows, tab list shows.
  Actions: send any /command (Fabric client commands like /polychrome work too), say in chat, turn a
  feature on/off, do nothing.
- Rules (Hypixel): one press = at most one action, the first "if" that fits; half a second between
  actions; no wait / repeat / chain blocks. Keys don't fire with a screen open, except branches that have a
  "menu open called" block, and never while typing in a text box. "else" never runs in menus.
- Pure `hotkey/HotkeyRule` + `HotkeyFacts` (live facts read only on a key press), saved in module data.
- Tests: HotkeyRuleTest (9). Smoke 194–196 builds a rule by clicking blocks, Run now sends
  `/time set 1234` and checks the world time; screenshot `hotkey-editor`.

### 0.5.12-alpha — Route library (2026-12-02)
- A built-in library of community routes (removed in 0.5.36: no permission to share them).
- In a Mineshaft the sidebar code (`JADE_1`, `RUBY_C`, ...) picks the route (yours first, then the library's);
  leaving puts your previous route back. `mining/Mineshafts`, `RouteLibrary`, `RouteImport` (pure, tested).
- Ordered routes show the point you're at, 2 before and 4 ahead, with a line from you to the next point;
  static routes show every point. Point notes ("1-7 + Reset") are shown instead of the number.
- Routes menu (`/polychrome routes`, optional key): Library / My routes tabs, search, Show/Hide, Keep (your
  editable copy), Ordered/Static, Use here (link to this shaft), Delete (second click), Import clipboard.
- Import reads Skyblocker and Skytils codes (several routes at once), ColeWeight/SkyHanni lists, x y z lines;
  a WP: code points to waypointermod.com/converter.
- Next: the online route list (catalog file on GitHub, needs a public repo) once this is tested.

### 0.5.11-alpha — Diana helper (2026-12-01)
- Asked for: "an actual good helper for diana so a toggle for auto waypoint sharer for party when
  rare stuff and good waypoints to guess burrows and etc".
- **What was wrong:** the old guess needed two spade uses 8+ blocks apart and crossed two straight
  lines, but the trail is a curve, so the lines missed. It took the most common particle type of
  3 s (burrow and lava particles count too), polled the mouse (fast clicks got lost), never saw
  burrows, only knew "Ancestral Spade", and kept its waypoint when changing Hub lobby. `dugOut`
  looked for its text anywhere in a line, so a player writing it in guild chat counted as a dig.
  It didn't know the mobs from the November 2025 rework.
- **Guess** (`events/DianaGuess`, pure): the trail is a cubic Bezier curve with particles at equal
  steps. A least-squares cubic gives its shape. Its first control point is 4 blocks along your
  view + 3 up, so it is d = 3u + sqrt(9u² + 7) blocks away (u = start steepness), and the whole
  curve has 3d / (start speed) steps. Repeats, far-away points and one stray point are left out.
  No guess if the points aren't one curve, the end is impossible, or dropping the newest point
  moves the end by more than 2 blocks. The guess goes to the nearest grass block with room above.
- **Burrows** (`DianaParticles`, `DianaBurrows`, pure): the sparkle plus 2 particles of one type,
  within 2 s, on grass. Removed when dug (the block you clicked), when you stand there with the
  spade out for 5 s and see nothing, and on a new lobby / island. A confirmed burrow replaces the
  guess near it. Waypoint source `diana`: guess = flat 3x3 outline, burrow = exact block.
- **Auto-share** (Party Alerts, OFF by default): `party/DianaShare` (pure) decides. Own digs only
  (the whole chat line must match), once per find, 10 s between messages of a kind, 5 per 5
  minutes, never queued, nothing unless Hub + event on + a known party with someone else in it.
  If it isn't sent, the one-press share is offered as before. That share now sends the burrow's
  spot instead of where you are when you press, and forgets it when you change lobby.
- **Rules check (2026-12-01):** Hypixel's support pages refuse automated reading, so this is from
  search results that quote the Allowed Modifications page: all mods are at your own risk, automating
  player actions is disallowed, and what doesn't clearly fit an allowed category should be assumed
  disallowed. They don't mention automatic chat messages. Forum players disagree; no staff answer
  was found. So the setting says "Not Clearly Allowed", not "Disallowed".
- **Sources:** hypixelskyblock.minecraft.wiki (Mythological Ritual, Griffin Burrows, Ancestral
  Spade, King Minos, changelogs of 4 and 9 November 2025) and SkyHanni's and Skyblocker's public
  source for particle numbers, chat lines and the curve. Facts only, no code: the formula for d
  was worked out from the geometry and checked against theirs.
- `/polychrome capture` did not record particles; it now has a "Diana particles" section.
- Ideas, not built: next burrow from the arrow after digging (needs a capture first), a warp
  suggestion, a Diana profit / mob counter, highlighting the new mobs.
- Tests: `DianaTest` (13), `DianaShareTest` (7), WaypointServiceTest +1 (339 in total). Smoke
  132–135 (real click + packets: guess, 3 burrow types, capture, dig, clearing) and 165
  (auto-share, only recorded, never sent).
- Unverified live: see "Known unknowns" in `CLAUDE.md`.

## Later

### 0.6.x-beta — Live Hypixel parser fixes & stabilisation
Fix readers from the user's `/polychrome capture` files and screenshots (every "Unverified
live" note above), turn real lines into test samples.

### 1.0.0 — First full public release

## Tried and taken out
See `docs/TRIED.md` (one row per reverted or skipped feature, with what was learned).

## Hypixel rules (apply to every version)
No automation, no ESP/x-ray, only data the client already receives plus public APIs. Mobs,
players and NPCs are only ever drawn depth-tested. Since M26, fixed **places** (waypoints) may
be drawn through blocks (user request, setting on by default), never entities.
The exceptions the user asked for (all off by default, with the risk in the setting's name) are listed
in `CLAUDE.md`; since 0.5.11-alpha one of them is sending rare Diana finds to party chat.

### 0.5.23-alpha — Profile Viewer + Player Interactions (2026-12-09)
- `/pv [name]`, `/polychrome pv`, `/po pv`: `ui/ProfileScreen` tabs Gear (armor, equipment, hotbar, inventory with
  real tooltips), Accessories & Pets, Stats (skills + average, Catacombs + classes, secrets, slayers, HOTM + powder),
  Money (purse, bank, personal bank, item value, rough net worth). Profile switch button, refresh, 5 min cache.
- Data: Hypixel API with the user's own key only (`ProfileService.fetchRaw`); SkyCrypt's API is behind a Cloudflare
  check, so there is no no-key fallback. Without a key the screen explains how to get one.
- Pure `profile/ProfileData` (+ `Gear.Item` now has id, coloured lore, count) and `profile/PlayerActions`.
- Right-clicking a real player (not an NPC) then a container opening within 3 s adds a "Player Interactions" button
  (`ProfileViewerModule`, Category.PARTY); `ui/PlayerInteractionsScreen`: View Profile, Party invite/kick, Trade,
  Visit, Friend add, Copy name. One click = one command, 0.5 s gap.

### 0.5.24-alpha — Profile Viewer Compare page (2026-12-09)
- Fifth tab "Compare" in `ui/ProfileScreen`; also `/polychrome compare <name>` and "Compare with me" in Player
  Interactions. Your own profile is looked up with the same key (cached 5 min).
- Pure `profile/ProfileCompare`: stats, skills, classes, secrets, HOTM, fairy souls, slayers, purse, bank, rough net
  worth, each armor/equipment slot (item names + value), best hotbar item, accessory and pet counts. Only differences;
  both sides must know a number (hidden API parts are left out); sorted by relative gap. Green = higher.

### 0.5.25-alpha — Metal Detector solver (2026-12-09)
- Asked for before the 0.5.26 profile pages. `MetalDetectorModule` (Mining, on): in the Crystal Hollows, zone "Mines of
  Divan", each action bar "TREASURE: 12.3m" read after standing still 10 ticks is a sphere; pure `mining/MetalDetector`
  centres the readings, checks they spread sideways (not one line), least-squares x/z (+ y when readings differ in height
  by > 0.9), else two mirror heights (below shown first) until a reading from another height decides. A reading that
  misses the answer by > 2.4 m = new treasure, start over. New lobby clears. Waypoint source `metal_detector` (the
  Waypoints module's own through-walls setting applies: it's a place, not an entity). Only reads; never digs or moves.

### 0.5.26-alpha — Profile Viewer: Collections, Minions, Bestiary, Garden (2026-12-09)
- Second row of tabs in `ui/ProfileScreen`. `ProfileData` reads `collection` (biggest first, names from the item list),
  `player_data.crafted_generators` (highest tier per minion type + unique tiers), `bestiary.kills` (total + per mob).
- Garden: one more request per profile, only when the tab is opened (`ProfileService.fetchGarden`,
  `/v2/skyblock/garden?profile=`), pure `profile/ProfileGarden` (level from XP, plots, visitors, crop + composter upgrades).

### 0.5.32-alpha — Ice Path, Boulder and Water Board solvers (2026-12-14)
- Asked for: "Dungeon solvers for any room", best guess from ideas people published. With these, Puzzle Solvers +
  Puzzle Helper cover all 10 current puzzle rooms. Three new switches in Puzzle Solvers (all on).
- Rooms are found every 2 s from chests within 25 blocks (block entities of the 5x5 chunks around you) with fixed blocks
  around them; facing = the side block. Facts (shapes, gate cell, lever spots, layout signs, lever table) are from
  Skytils' public solvers (AGPL; Water Board credited there to Danker's Skyblock Mod); no code copied (CREDITS.md).
- Pure `dungeon/puzzle/IcePath`: slide until a wall, BFS over stop cells, must stop ON the gate (col 9, row 0 of the
  17x17 board 4 blocks behind the chest). Green line = next slide, HUD "face <direction> and hit it".
- Pure `dungeon/puzzle/Boulder`: our own search instead of the fixed 8-layout table: 7x6 cells of 3 blocks, BFS over box
  positions (bitmask), goal = walk from the entrance (past row 5) to the middle cell of row 0. Only buttons you can walk
  to first; if none works, any button. Yellow outline = the box, green box = the button (2 out on the far side, 1 down).
  Re-solved only when a box moves.
- Pure `dungeon/puzzle/WaterBoard`: layout from the gate blocks around the piston head 26 above the chest, lever sets
  per layout and door colour; doors left = wool in front of the chest; yellow boxes on the levers to flip for the first
  door left; levers looked for within a block of the expected spot.
- Smoke test steps 209–213 build tiny copies of the three rooms (PASS: ice 2 hits, boulder push (3,0) right, water
  layout 3 / orange / flip quartz + coal). 7 new unit tests.
- Unverified live: every room fact above (all from another mod's source), whether boxes are solid at the chest's height,
  whether Boulder's buttons can be pressed from anywhere, the water lever and timing.

### 0.5.33-alpha — fix clicks and keys after the 26.3 port (2026-12-15)
Minecraft 26.3 replaced GLFW with SDL, so every input number changed: left click is 1 (was 0), right click 3
(was 1), keys are SDL scancodes (O = 18; 79 is now Right arrow). The port only renamed methods, so the menu's on/off
switches, right-click settings, HUD editor drags, item list / storage / Forge Helper clicks and every mod key (O, C,
L, N, saved keys) stopped working. Fixed: mouse checks use `InputConstants.MOUSE_BUTTON_LEFT/RIGHT`, default keys use
`InputConstants.KEY_*`, config v4 converts saved GLFW keys (+ Rule Hotkeys keys) with pure `config/GlfwToSdl`
(`KeyMigrationTest`). Smoke steps 214–217 send real input through Minecraft's mouse/keyboard handlers (window
handle must be the real one: 0 is ignored). Smoke test 111 PASS.

### 0.5.34-alpha — most features off for new players (2026-12-15)
Only `updater`, `item_list`, `item_prices`, `safeguards` keep `enabledByDefault() = true` (93 overrides removed).
Defaults are used only when the config has no entry for a module (fresh install, or a feature added later), so
existing players keep their own on/off choices.

### 0.5.35-alpha — Updater removed (2026-12-20)
The Updater module, `/polychrome update` and the `update/` package are gone, on request. New versions come from GitHub Releases.

### 0.5.36-alpha — built-in routes removed (2026-12-20)
The route library (`RouteLibrary`, its data files, the Library tab) is gone: the routes belong to their authors and there was no permission to
share them. Your own routes, Import clipboard, and auto-loading your own route in a Mineshaft stay.
