# Tried features

Features that were built (or sketched), then taken out because they weren't what was wanted,
didn't work out, or turned out not to be possible. Kept here so they aren't tried again by
accident, and so a future attempt can start from what was learned.

| Feature | What it was | When | What happened | Why / what we learned |
|---|---|---|---|---|
| Polychrome Sky | A pixel-art "POLYCHROME" skybox | M42, 2026-11-09 | Built, then removed | Didn't like it. Strong stylised looks didn't land |
| Monet Look | A Claude Monet painterly screen effect | M42, 2026-11-09 | Built, then removed | Asked for first, then dropped for a clean, glossy look (Glossy Look stayed) |
| Modern menu | Dark-glass, sleek redesign of the Right Shift menu | M42, 2026-11-09 | Sketch rejected | Not the wanted style |
| Cozy brush-stroke menu | Menu restyled with painted brush strokes | M42, 2026-11-09/10 | Liked as a sketch, built into the menu, then reverted | Didn't hold up in use; the menu is the M41 one again |
| Mouse Tweaks | Mouse Tweaks-style inventory shortcuts | M42, 2026-11-09/10 | Built, then reverted | Taken out with the rest of that round (only Glossy Look and Focus Mode kept) |
| Seasonal Colours | Colours following the SkyBlock season | M42, 2026-11-09/10 | Built, then reverted | Taken out with the rest of that round |
| Fast Travel Map | Right-click the map painting in the Hub: rings over the islands you've unlocked (size by importance), click one = one `/warp`. Version 1: our own painted map screen. Version 2: glowing blue rings floating in front of Hypixel's real painting (No Man's Sky style) | M43, 2026-11-19 | Both versions built and passing the smoke test; reverted after the first live look. Never committed, so the code is gone | Not as wanted. Learned: right-clicking the Hub painting is detected fine on Hypixel; which drawn island is which on Hypixel's art isn't known and would need placing by hand |
| 0.5.2–0.6.1 round | 0.5.2 Goblin Raid fix + Etherwarp Preview + Dwarven Carpets; 0.5.3 Tab List overhaul (friends/guild lists, cards, compact players); 0.6.0 Pure OLED black + Forest Green UI, AH Sell Helper, Portfolio & Investing, Co-op Hub; 0.6.1 smooth rounded corners (SDF textures), Inter font (then Minecraft font + hover tooltips) | 2026-11-20 .. 2026-11-22 | All built and passing build + smoke test, then rolled back to 0.5.1-alpha on request (never committed; the rebuilt 0.5.1 jar is byte-identical to the original). A copy of that work is in `~/polychrome-backups/polychrome-0.6.1-before-rollback.tgz` | The user chose to go back to 0.5.1. Learned: rounded GUI shapes work well as 9-sliced SDF textures with a linear sampler; a bundled TTF font was not wanted (Minecraft font only); long descriptions are better read through a hover tooltip |
| Focus Mode | Darker world, fully lit mobs/players and a glossy screen effect, anywhere (M42) | M42 2026-11-09, removed 0.5.2 2026-11-22 | Built, kept for a while, then removed | User didn't like it as it was. Idea for a new one later: textures greyed / darker and simple like a performance mode, Mithril cyan and Titanium in another colour so you see what to mine |
| Commission / event marker beams | A beam over each commission's area and the event's area | 0.5.2, 2026-11-22 | Replaced in 0.5.3 by text-only markers (name + distance) | The user found the beam through blocks annoying: "just text" |
| Water Board / Boulder solvers | Dungeon puzzle solvers | M41, 2026-11-02 | Not built | Need a solution table per room layout that can't be worked out from what the client sees; not guessed |
| Glacite Map | HUD map of ores/gems and walked tunnels in the Base Camp / Glacite Tunnels | 0.5.5 2026-11-26 (tunnels 0.5.10), removed 0.5.13 2026-12-03 | Removed on request | User asked to remove it |
| Storage pages beside an open page | 0.5.17: other ender chest pages / backpacks drawn small and read-only to the left of an open page | 0.5.17 2026-12-04, replaced 0.5.21 2026-12-05 | Replaced by the big storage view | The user wanted it "like in other skyblock mods": one big screen with all pages, the open one usable, click to open another |
