# Polychrome style guide

Based on the Horizon client (looked at on 2026-10-31: title screen, "Join a Friend",
"Play Multiplayer", welcome dialog). Horizon's menus are vanilla Minecraft 26.x through
and through, so Polychrome should feel like a part of vanilla that happens to be very
well organised, not like a foreign skin.

## What Horizon looks like

| Element | What we saw |
|---|---|
| Background | The world/panorama behind every menu, blurred. Nothing is painted over it except where content sits. |
| Lists / content areas | Darkened band (translucent black) between a header and footer, each separated by a 1px light line. |
| Buttons | Vanilla stone-gray button sprites, 20px tall. Disabled = darker gray, gray text. Hovered/focused = 1px white outline. |
| Text fields | Solid black fill, 1px light-gray border; focused field gets a white border. Label in gray above the field. |
| Dialog boxes | Solid black rectangle with a 1px gray border, centred text. |
| Corners | Square. Exception (0.5.7, asked for): the Forge Helper panels are slightly rounded (`ui/Round`, 2 px). |
| Text | Vanilla font only, white with drop shadow. Secondary text gray. Titles centred at the top. |
| Colour | Almost none. The only colour on screen is in icons (server signal bars are blue). |

## Polychrome rules

**Font:** only the vanilla Minecraft font (`Minecraft.getInstance().font`). Never ship or load a custom font.

**Grid:** everything sits on a 4px grid (in GUI pixels, so it scales with GUI Scale).
- Outer margin 8, gap between cards 4, padding inside cards 6.
- Row/button height 20 (vanilla), card height 36.
- Sidebar width 96.

**Corners:** square, like vanilla. (A 1px "notched" corner is allowed on cards for a hint of softness: skip the four corner pixels of the border.)

**Colours** (ARGB). Defined once in `ui/Theme.java`; never hard-code colours elsewhere.

| Token | Value | Use |
|---|---|---|
| `BACKDROP` | `0x99000000` | Darkened band behind the whole menu (vanilla list background feel) |
| `PANEL` | `0xC0101010` | Sidebar and main panel |
| `CARD` | `0xA0000000` | Module cards, HUD element backgrounds |
| `CARD_HOVER` | `0xB0202020` | Card under the mouse |
| `BORDER` | `0xFF555555` | 1px borders (vanilla-ish gray) |
| `BORDER_FOCUS` | `0xFFFFFFFF` | Focused field / hovered button outline (vanilla) |
| `TEXT` | `0xFFFFFFFF` | Primary text (with shadow) |
| `TEXT_DIM` | `0xFFA0A0A0` | Descriptions, labels (vanilla gray) |
| `TEXT_DISABLED` | `0xFF6A6A6A` | Greyed-out "Coming soon" cards |
| `ACCENT` | `0xFFE85CC8` | Polychrome pink: toggle "on", selected sidebar tab bar, progress bars |
| `SEPARATOR` | `0x40FFFFFF` | Header/footer lines |

One accent colour only. Everything else is black/gray/white, like Horizon.

**Buttons:** use the vanilla `Button` widget (it already draws the stone sprite and white hover outline). Don't redraw buttons ourselves.

**Text fields:** use the vanilla `EditBox` (black fill, gray border, white when focused).

**Toggle switch** (vanilla has none, so this is ours): 20×10 track, black fill + 1px `BORDER`; knob 8×8. Off: knob left, gray. On: knob right, track filled `ACCENT`.

**Sidebar:** category names as plain text rows, 20 tall. Selected row: 2px `ACCENT` bar on the left and white text; others `TEXT_DIM`, white on hover.

**Cards:** `CARD` fill, 1px `BORDER`. Name in white, description below in `TEXT_DIM` (one line, cut with "..."). Toggle on the right, gear button (small vanilla button with "⚙"-like glyph from the vanilla font, falls back to "..." if missing) left of it.

**"Coming soon" cards:** same layout, all text `TEXT_DISABLED`, no toggle, small "Coming soon" label in `TEXT_DISABLED` where the toggle would be.

**Background:** let vanilla draw its menu blur (`renderBackground`) when not in a world; in a world, vanilla's in-game blur/darken. Then our `BACKDROP` behind the panel.

## Motion

Cheap and short. Every animation is a single `float` moved toward its target each frame
(`value += (target - value) * min(1, delta * speed)`). No objects created per frame.

| What | Duration (approx) |
|---|---|
| Menu open: fade in + panel slides up 6px | 150 ms |
| Card hover: fill fades `CARD` → `CARD_HOVER` | 100 ms |
| Toggle: knob slides, track fades to accent | 120 ms |
| Sidebar selection bar slides to new row | 120 ms |

## Popups (dropdowns, colour picker)

Drawn over the settings list: `0xF0101010` fill, 1px `BORDER_FOCUS` outline, always kept inside
the panel (opens upwards when there's no room below). Dropdown rows are 14px; the selected row
has the 2px `ACCENT` bar like the sidebar, hovered rows `0x40FFFFFF`. The colour picker is
128×118: a 116×60 saturation/brightness square, an 8px hue bar, the preset swatches, a vanilla
EditBox for the hex code and a preview. Esc or a click outside closes it.

## HUD elements

Small dark box with 4px padding and a 2px `ACCENT` bar on the left, 10px line height, vanilla
font with shadow; first line `TEXT`, the rest `TEXT_DIM` (`TextBoxElement`). Background opacity
is a per-module setting. Progress bars: 2px tall in `ACCENT` on a `0x60000000` track.

HUD edit mode: no blur in game (light `0x50000000` tint so you still see the world), faint
centre lines, 1px outline per element (`0x80FFFFFF`, hovered `BORDER_FOCUS`, selected
`ACCENT`), a name + size label above the hovered element, snap guides in `ACCENT`, and two
vanilla buttons (Reset all, Done) in the middle with the hints underneath. Elements snap within
4px to screen edges (2px inset), the centre lines and other elements' edges and middles.

## Round 2 elements (M9–M16)

- **Item list edge:** the 1px `SEPARATOR` line left of the panel turns into a 2px `ACCENT` bar
  with the left-right resize cursor while hovered or dragged.
- **Tooltips drawn by Polychrome over a screen** (item list, dungeon map hover) use vanilla's
  tooltip style; they're drawn immediately because Fabric's after-render event comes after the
  screen's own tooltip pass.
- **Text boxes** (Scoreboard, Held Item, Bazaar Orders, Slayer Tracker, Run Profit) are all
  `TextBoxElement`s, so they share the box style above. Values use Hypixel's colour codes
  (gold coins, green/red profit, blue/gold/pink enchants) so they read like the game.
- **Boss bar:** label centred above (white, shadow), a 5px bar on a `0xB0000000` track with a
  `0x50FFFFFF` outline and a faint highlight on top; bar colour from the boss (mapped to
  calmer tones) or the setting.
- **Dungeon map:** `0x99000000` box with a 1px `0x40FFFFFF` outline; rooms in a fixed palette
  (data colours, not theme colours: entrance green, blood red, puzzle purple, fairy pink, trap
  orange, miniboss yellow, unopened grey), checkmarks as vanilla-font ✔ / ✖ / ?, player arrows
  green (you) / white, names and secret counts at half scale.
- **World markers** (NPCs, waypoints, dungeon secrets): thin depth-tested lines plus
  vanilla-font labels in `DisplayMode.NORMAL`; walls always hide them.
- **Buttons we add to Hypixel menus** (Bazaar "Orders: On/Off"): a plain vanilla `Button`
  14px tall above the menu's top-left corner. They only change Polychrome settings.

## Party Menu (0.5.0)

`PANEL` box with a 1px `BORDER` and a soft sheen across the header (`0x22FFFFFF` fading to
clear), a 2px `ACCENT` bar beside the title, status line in `TEXT_DIM`, `SEPARATOR` under the
header. Member rows are `CARD` (hover `CARD_HOVER`), 20px: online dot ● (green / red / grey =
unknown), ♔ gold for the leader, ◆ `ACCENT` for moderators, name (`TEXT_DIM` when offline), "you"
in `TEXT_DISABLED`. All actions are vanilla `Button`s 16px tall; a risky one reads "Sure?" while
armed. The last action shows briefly in `ACCENT` top right ("Sent /p warp").

## When the reference screenshots arrive

If you add screenshots of a different "Horizon Client" (a PvP/utility client) to `reference/`,
update the colour table and corner rule above; all colours live in `Theme.java`, so the GUI
changes in one place.
