# Developing Polychrome

## Build

Needs **Java 25**. Minecraft **26.3**, Fabric Loader 0.20.1, Fabric API 0.169.4+26.3.

```bash
./gradlew build
```

The mod ends up in `build/libs/polychrome-<version>+26.3.jar` (`mod_version` in `gradle.properties`; see "How versions work" in [PLAN.md](PLAN.md)).

If Java 25 isn't installed, either install it once:

```bash
brew install --cask temurin@25
```

or point Gradle at the Java that comes with your Minecraft launcher, e.g.:

```bash
JAVA_HOME="$HOME/Library/Application Support/horizon-launcher/minecraft/runtime/java-runtime-epsilon/mac-os-arm64/java-runtime-epsilon/jre.bundle/Contents/Home" ./gradlew build
```

## Commands

| Command | What it does |
|---|---|
| `./gradlew build` | Compile, run unit tests, make the jar |
| `./gradlew test` | Unit tests only |
| `./gradlew runClient` | Start a test Minecraft with the mod (offline account, files in `run/`) |
| `./gradlew runSmokeTest` | Start the test game and check every feature by itself: menu, colour picker, dropdown, HUD edit mode, SkyBlock reading, skills, quests, prices, item info, item list (resize, tooltips), fullbright, zoom, command hotkeys, scoreboard, boss bar, bazaar orders, slayer tracker, dungeon map, secret learning and markers, run profit, NPC line of sight, End visuals. Screenshots go to `run/screenshots/`, results to the log (`[smoketest] ... PASS`), plus a per-module cost line. It creates a flat test world in `run/saves/` each time. |
| `./gradlew runSmokeTest -Pcompat` | The same, with Sodium, Lithium, ImmediatelyFast and Iris loaded (dev game only; they're never in the jar). Put a shader pack in `run/shaderpacks/` and set it in `run/config/iris.properties` to test with shaders. |

Adding a module: create a class in `module/impl` that extends `Module` (implement
`TickListener` / `LocationListener` for events), then add one line to `Modules.registerAll()`.
To add an "Upcoming" card, add a line to `UpcomingFeatures.LIST` (the Upcoming tab only shows
while that list has something in it).

Showing something on screen: in the module's constructor call
`addHud(new TextBoxElement("id", "Name", x, y, "preview line", ...))` and call
`setLines(...)` from `onTick`. It becomes movable in HUD edit mode and its position is saved.
For custom drawing, extend `HudElement` instead.

SkyBlock info: read `SkyblockContext.island()`, `.zone()`, `.purse()`, etc. anywhere; they
are plain field reads. The parsers live in `skyblock/` and have tests in `src/test`.

## Finding slow code

1. Turn on **Debug Overlay** in the menu. It shows how many microseconds each enabled
   module costs per tick and per frame.
2. For deeper profiling install [spark](https://modrinth.com/mod/spark), then in game:
   - `/sparkc profiler start` → play for 30–60 s → `/sparkc profiler stop`
   - Open the link it prints and search for `dev.senlxng` to see Polychrome's share.
   - `/sparkc tickmonitor` shows tick spikes live.

## Compatibility (tested 2026-11-02, milestones 1–41)

Every smoke-test check passes in all three setups:

| Setup | Result |
|---|---|
| Polychrome + Fabric API only | all 67 checks pass |
| + Sodium 0.9.2, Lithium 0.25.3, ImmediatelyFast 1.16.5, Iris 1.11.4 (shaders off) | all 67 pass; all six mixins apply (incl. the Diana particle and Reduce Motion swing mixins added in M37/M39), zoom, fullbright, markers, glow and puzzle outlines behave the same |
| + the same with Iris + Complementary Reimagined r5.9.3 (last run 2026-11-01, 30 checks) | all pass (the dungeon secret test needed a timing fix at the lower frame rate); NPC and secret markers draw depth-tested; End Visuals keeps the pink mobs and skips darkening; Fullbright says once that it has no visible effect |

## What it costs

Measured by the smoke test with every module on (built-in profiler, smoothed; a game tick
has 50,000 µs, a frame at 60 FPS about 16,600 µs):

- **Per game tick, all modules together:** about 25–50 µs. The biggest are Item Prices (4–6),
  Boss Bar (5–7, after caching its labels and only scanning for slayer bosses during a slayer
  quest), Dungeon Map (2–6) and Skill Tracker (1–3, after skipping unchanged rebuilds).
- **Per frame (HUD boxes, tooltips, world markers):** about 2–5 µs normally; with a boss bar
  on screen (the Ender Dragon's in the test) up to ~25 µs.
- **Item list panel while an inventory is open:** about 80–140 µs per frame, almost all of it
  Minecraft drawing the visible item icons (about 350 µs with a shader pack). Opening a chest
  adds about 0.05–0.1 ms.
- Disabled modules have no listeners at all. The mixins return after one boolean check when
  their feature is off.

Mixins: everything uses Fabric API events except six small mixins (`mixin/`): the lightmap
(End Visuals darkening, Fullbright), mob render state (End Visuals glow), the camera's field of
view (Zoom), the mouse (Zoom: scroll to zoom, slower turning), particle packets (Diana
Burrows reads them in the Hub with a spade on your hotbar; otherwise one boolean check) and
the arm swing length (Reduce Motion; one boolean check when off). The glow itself is a normal
render layer added through Fabric's `LivingEntityRenderLayerRegistrationCallback`; the vanilla
scoreboard and boss bar are swapped through Fabric's HUD element registry.

## Where the data comes from

With **Item Prices** turned on, Polychrome downloads public price lists (no account or API key
is sent, only the mod name as user agent):

| Price | Source | How often |
|---|---|---|
| Bazaar buy / sell | Hypixel's public API, `api.hypixel.net/v2/skyblock/bazaar` | every 60 s |
| Lowest BIN | `hysky.de/api/auctions/lowestbins` (run by the Skyblocker team) | every 60 s |
| Average price | Coflnet, `sky.coflnet.com/api/prices/neu` | every 10 min |

Off Hypixel it only downloads once at startup. The last lists are saved in
`config/polychrome/cache/` so prices show right away next time. Turning the module off stops
all downloads.

With **Item List** turned on:

| Data | Source | How often |
|---|---|---|
| All items (name, rarity, category, NPC price, head textures) | Hypixel's public API, `api.hypixel.net/v2/resources/skyblock/items` | once a day |
| Recipes and wiki links | NotEnoughUpdates item repo on GitHub (`raw.githubusercontent.com`) | only when you open an item, cached a week |
