<p align="center">
  <img src="docs/images/banner.svg" alt="Polychrome" width="800">
</p>

<p align="center">
  A fast, clean client-side Fabric mod for <b>Hypixel SkyBlock</b>.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-26.3-e85cc8?style=flat-square&labelColor=101010" alt="Minecraft 26.3">
  <img src="https://img.shields.io/badge/Loader-Fabric-e85cc8?style=flat-square&labelColor=101010" alt="Fabric">
  <img src="https://img.shields.io/badge/Status-alpha-e85cc8?style=flat-square&labelColor=101010" alt="Alpha">
  <a href="LICENSE"><img src="https://img.shields.io/badge/Licence-MIT-e85cc8?style=flat-square&labelColor=101010" alt="MIT licence"></a>
</p>

<p align="center">
  <a href="../../releases"><b>Download</b></a> ·
  <a href="docs/FEATURES.md">All features</a> ·
  <a href="docs/USAGE.md">How to use it</a> ·
  <a href="docs/DEVELOPING.md">Build it yourself</a>
</p>

<p align="center">
  <img src="docs/images/menu.png" alt="The Polychrome menu with feature cards and toggles" width="800">
</p>

## What it does

Every feature is its own switch, and most start off, so you only run what you want.

| Area | Highlights |
|---|---|
| **Items & economy** | Searchable list of every SkyBlock item, bazaar / lowest BIN / average prices in tooltips, raw craft cost, Forge Helper, net worth, AH snipe alerts |
| **Mining** | Commissions, powder per hour, numbered mining routes, Crystal Hollows waypoints, Metal Detector solver, Scatha timer |
| **Dungeons** | Dungeon map, puzzle solvers, splits, chest profit, Party Finder details |
| **Combat & slayer** | Slayer profit and RNG meter, boss health ring, DPS, drop log, bestiary |
| **Garden, fishing & foraging** | Crops and coins per hour, pests, visitors, Jacob's Contest, sea creatures, trophy fish, tree timers |
| **Party & events** | Party menu, shared Diana mobs, burrow guess, event calendar, profile viewer |
| **Interface** | Movable HUD, restyled scoreboard, boss bar and tab list, all storage on one screen, dark menus, your own hotkey rules |

See [all features](docs/FEATURES.md) for the full list.

## Screenshots

| | |
|:---:|:---:|
| <img src="docs/images/item-prices.png" alt="Item tooltip with prices"><br>**Item Prices** | <img src="docs/images/forge-helper.png" alt="Forge Helper panels beside the Forge"><br>**Forge Helper** |
| <img src="docs/images/storage.png" alt="All storage pages on one screen"><br>**Storage on one screen** | <img src="docs/images/party.png" alt="Party menu with one-click commands"><br>**Party Menu** |
| <img src="docs/images/rule-hotkeys.png" alt="If / else block editor for hotkeys"><br>**Rule Hotkeys** | <img src="docs/images/routes.png" alt="Mining routes menu"><br>**Mining Routes** |

<sub>Taken in a test world with sample data.</sub>

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) **0.20.1 or newer** for Minecraft **26.3**.
2. Download the Polychrome jar from [Releases](../../releases).
3. Put it in your `mods` folder together with [Fabric API](https://modrinth.com/mod/fabric-api) for 26.3.
4. Start the game and press **Right Shift** to open the menu.

`/polychrome guide` explains every part of the mod in game. `/poly` and `/po` work too.

> [!NOTE]
> This is an alpha. Some features read Hypixel text that hasn't been checked on the live server yet,
> so a few boxes may stay empty or show wrong values.

## Hypixel rules

Polychrome is built to stay within Hypixel's allowed-modifications rules:

- **No automation.** It never clicks, moves, attacks, buys, sells, or sends chat/commands for you.
  The only things ever sent are a command or party message from a key you pressed (Command
  Hotkeys, "Share my spot") or a command you typed.
  Exception: the opt-in setting "Auto-share rare finds" (off by default) can send one party-chat
  message by itself.
- **No seeing mobs or players through walls.** No ESP or x-ray: mob and NPC highlights are
  depth-tested, so blocks hide them. Only **waypoints** (fixed places you saved or a party
  member sent) can show through blocks, like in other common SkyBlock mods; turn that off with
  Waypoints → "Show through blocks".
  Exception: two opt-in settings marked **"[Use at Own Risk — Hypixel Disallowed]"** (Party
  Highlights and Commission Blocks "Through walls", both off by default) break this rule. Turning one on
  can get your account banned.
- **Only data you already have:** tab list, scoreboard, action bar, chat, item data, entities in view, plus public APIs (Hypixel's bazaar API, public price services).

As with any mod, use it at your own risk; Hypixel decides what is allowed. The software is
provided "as is", without warranty (see [LICENSE](LICENSE)); the authors are not responsible for bans or
lost items.

## Privacy, credits and licence

- The authors collect nothing: [PRIVACY.md](PRIVACY.md) lists what the mod sends and stores.
- [CREDITS.md](CREDITS.md) lists third-party data, services and references.
- Our own code is [MIT](LICENSE). Third-party data (such as the built-in mining routes) is not covered.

Made by **senlxng**.

<sub>Not an official Minecraft product. Not approved by or associated with Mojang, Microsoft or Hypixel Inc.</sub>
