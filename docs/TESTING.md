# Testing Polychrome on Hypixel

Polychrome reads Hypixel's own text (scoreboard, tab list, chat, item descriptions, menus).
Most of those formats were written from memory, so the real game is the real test. This
page says what to try, what you should see, and what to send when something's off.

## Before you start

1. In Horizon, open the **Polychrome** instance and press **Play**. Join Hypixel → SkyBlock.
2. Press **Right Shift** to open the menu. Most modules are on already. Tabs are grouped
   (Basics / Activities / Combat); a pink dot marks tabs for your island. Try typing
   "cookie", "always show" or "/polychrome pets" straight away: results appear, Enter opens
   the top one.
3. Optional: set a **Capture key** (General → Capture ⚙). It works even inside menus.

## Two tools for when something looks wrong

- **`/polychrome status`**: a ✔/✖ list of everything Polychrome reads, with when it last
  recognised it. ✖ "not yet" is normal for things you haven't done yet this session. If you
  *did* do the thing and it still says ✖, that's a bug.
- **`/polychrome capture`** (or the capture key): saves what Polychrome sees right now to
  `config/polychrome/captures/` inside the Horizon instance folder. Send that file (after a
  quick look: it holds your recent game messages). With a menu open, use the key.

When something's wrong, the best report is: what you did, a screenshot, and a capture made
right then.

## Checklist

Tick what works; for anything that doesn't, note it with a screenshot + capture.

### Anywhere on SkyBlock
- [ ] **Scoreboard** (right side): Polychrome's style, no odd symbols, no hypixel.net line,
      your level and profile at the bottom, a **Quest** section with your objective.
- [ ] **Skill Tracker** (top right): gain skill XP (farm, mine, fight). It shows the skill,
      progress and XP/hour after a few actions.
- [ ] **Item tooltips**: hover items. Prices at the bottom; Shift on a stack shows ×N.
      Enchanted gear shows an **Enchants:** line.
- [ ] **Held Item** box (bottom right): hold a weapon; its stats and enchants show.
- [ ] **Zoom**: hold **C**, scroll to zoom further.
- [ ] **Fullbright** (turn it on in Utilities): dark places get bright.
- [ ] **Skill Tracker, next 10**: while gaining XP, a coloured last line says e.g.
      "2h 10m to 40" (the next multiple of 10 above your level).
- [ ] **Chat filters**: `/polychrome filter add test123`, ask a friend to say "test123" in
      party chat (or wait for any line you chose): it doesn't show. `/polychrome filter list`
      shows "hid 1". `/polychrome filter clear` afterwards.
- [ ] **Timestamps**: General → Chat → Timestamps "12:34": new chat lines start with the time.
- [ ] **Rare mobs**: if you meet one (Golden Goblin, Thunder, Jawbus...), it glows gold and
      chat says "Rare mob nearby". To test without luck: `/polychrome highlight add Zombie`
      in the Hub graveyard: zombies glow green. `/polychrome highlight remove Zombie` after.
- [ ] **Command Hotkeys**: bind a key to Wardrobe (Utilities → Command Hotkeys ⚙), press it.
      Check `/equipment` and `/sbmenu` keys open the right menus too.

### Inventory and menus
- [ ] **Item list** (right of your inventory): search "hyperion", hover it: full description.
      Drag the list's left edge: it gets wider/narrower and stays that way.
- [ ] Hover a bazaar item in the list and hold **Shift**: price for 64.
- [ ] **Item Finder**: `/polychrome find enchanted`, open your inventory/storage: matching
      items get a blue outline. `/polychrome find` alone stops it.
- [ ] **Safeguards**: open a minion with **Inferno Minion Fuel** in it and click the fuel:
      nothing happens and chat says "Blocked". Holding Left Alt lets the click through
      (only do that if you really want the fuel gone).

### Hub / islands
- [ ] **NPC markers**: a ring at the feet of NPCs you can see, nothing through walls.
- [ ] `/polychrome waypoint add Test`, walk away: an arrow box at the top points back, and a
      beam with "Test 42m" stands at the spot, visible behind buildings.
- [ ] **Party waypoints**: in a party, have a friend send `x: 10, y: 70, z: 10` (or type
      `/polychrome share hello` on their side if they have Polychrome): a blue beam appears
      there for 60 s. `/polychrome share` sends yours.

### Bazaar
- [ ] Open the Bazaar (NPC or `/bz`): an **Orders: On/Off** button above the menu.
- [ ] Open **Manage Orders**: the **Bazaar Orders** window lists your orders.
- [ ] Place a small order: it appears right away. When it fills, it shows **✔ Filled**.

### Slayer
- [ ] Start a slayer quest: the scoreboard's Quest section shows it.
- [ ] Spawn the boss: a **boss bar** with its health (e.g. `1.2M / 2M ❤`) at the top.
- [ ] Kill it: the **Slayer Tracker** window counts the boss, XP, drops and profit.

### Garden
First turn on the tab widgets: `/tab` → Widgets → Pests, Composter, Visitors, Jacob's
Contest, Stats (if any are off).
- [ ] **Farming Tracker** (left): farm with a Counter/Cultivating tool: "Crops .../h" and
      "Coins .../h" fill in after ~10 s; stop for 20 s and it says "Paused".
- [ ] Open **Crop Milestones** once, close it, farm: a Milestone bar with time left.
- [ ] Hover the **Garden Level** item (Garden menu / Desk): a Garden Level bar appears.
- [ ] **Speed & Angles** (under the crosshair): yaw/pitch change as you look around.
- [ ] **Pests**: when pests spawn: a title "ൠ Pest in Plot N!", a ping, the Pests box lists
      plots, red beams stand over those plots, pests glow green.
- [ ] **Visitors**: talk to a visitor, hover **Accept Offer**: "Cost: ..." and "Copper: N
      (X coins each)". The Visitors box (top) lists who's waiting.
- [ ] **Composter** (bottom left): numbers match the tab list; if it runs out, a warning.
- [ ] **Jacob's Contest** (top centre): "Jacob's in ..." with crops; during a contest your
      amount and medal. After a contest, "Best ..." for that crop is remembered.
- [ ] **Farming Fortune** (above the hotbar): hold your farming tool: Tool / Armour /
      Other and "Next: ... for N coins".
- If a Garden number looks wrong: `/polychrome capture` with the tab list showing.

### Dwarven Mines / Crystal Hollows
Turn on the Commissions and Powders tab widgets (`/tab` → Widgets) if they're off.
- [ ] Go to the Great Ice Wall: **Ice Walkers glow cyan** (only the ones you can see).
- [ ] **Commissions** box (left): your commissions with %. Walk through a zone a commission
      names (e.g. Lava Springs), go elsewhere: that line shows "120m ↗" and a green beam.
- [ ] **Powder** box: mine for a minute: "Mithril 45k/h · +12k".
- [ ] **Pickaxe** box (bottom right): use your pickaxe ability: a countdown, then "ready".
      Hold a drill: fuel and parts.
- [ ] During a mining event: "2x Powder · 12m left" at the top.
- [ ] **Crystal Hollows**: walk into Mines of Divan / Jungle Temple etc.: a purple beam stays
      there. `/polychrome ch add Vein` marks your spot.
- [ ] **Gemstones** (Crystal Hollows): gem blocks next to air get coloured outlines; blocks
      behind walls don't.
- [ ] **Fossil** (Glacite Mineshaft): open the Fossil Excavator: one cell is outlined green.

### Combat / Slayer
- [ ] Spawn your slayer boss: a ring on the ground around it, green and full; it shrinks and
      turns yellow then red as you hit it. If no ring appears, tell me which slayer it was.
- [ ] Open the **RNG Meter** for your slayer once; after the next boss the Slayer box shows
      "RNG ..%" with bosses to go.
- [ ] During your boss: the **Boss Fight** box (above the crosshair) shows the time and
      "Health -X/s". Voidgloom: "Shield: N hits"; Inferno: "Attunement: ..."; a beacon or
      Twinclaws gives a title. After the kill, chat says the time (and "new best").
- [ ] Hit mobs: the **DPS** box (below the crosshair) shows damage per second.
- [ ] Get a rare drop: it appears in the **Drop Log** box (top left) with its value;
      `/polychrome drops` lists it.
- [ ] Open the **Bestiary** menu on a mob family page, then kill those mobs: "N kills to tier X".

### Fishing
- [ ] Hold a rod and fish: the **Sea Creatures** box (left) counts catches; "Nearby: N / 20".
- [ ] Cast: "Bobber 3.2s" under the crosshair; when "!!!" appears, a title and a ping.
- [ ] `/polychrome fishing` lists what you caught.
- [ ] Crimson Isle with a rod: "Trophy fish: N / 72" and the next one to get; catch a trophy
      fish: chat says "New trophy: ...". `/polychrome trophy` lists them.
- [ ] Near a hotspot: an orange beam with its bonus; `/polychrome hotspots` lists spots.
- [ ] `/polychrome note good spot`: a waypoint "Note: good spot" here.

### Foraging
- [ ] Hold an axe and chop (Hub forest / Park / Galatea): the Foraging box (left) shows
      "Logs .../h" after a bit, chops counted, and the Treecapitator bar refilling.
- [ ] Chopped logs get a small label; after a tree has grown back once, labels count down.
- [ ] Turn on the Stats tab widget to see "Fortune ☘...".

### Enchanting
- [ ] Chronomatron: watch the pattern; when it's your turn, the next note is outlined green.
- [ ] Ultrasequencer: after the numbers hide, the next one is outlined green.
- [ ] Superpairs: flipped cards are remembered ("Was: ..." in the tooltip); seen pairs get
      matching outlines.
- [ ] Open the Experimentation Table while on cooldown: on your island a box says
      "Experiments ready in ..."; chat tells you when they're ready.
- [ ] Hover an item or a multi-enchant book: "Enchants worth" / "Book value".

### Skills (Alchemy, pets, Carpentry, Runes)
- [ ] **Brewing**: put ingredients in a brewing stand on your island and open it while it
      brews. A "Brewing" box shows the stand with a countdown. Wait until it ends: chat says
      "Brew done at x, y, z!" with a title. Open the stand again: its line goes away.
- [ ] **Active Effects**: turn on its "Always show" setting. With a Booster Cookie or God
      Potion active, a small box (top centre, under the boss bar) shows their time left. If it says "?" or nothing, press Tab and send a
      screenshot of the bottom of the tab list, and open /effects once.
- [ ] **Pet Tracker**: with a pet out, a box (left) shows "[Lvl ..] name", the XP bar and,
      after a minute of levelling, XP/h and the times to the next and max level. Open /pets
      once: the box gains "Item: ...".
- [ ] **Pet Helper**: hover pets in /pets or the Auction House: "Held item", "XP to level
      100" and a "Pet score" line. Type `/polychrome pets`.
- [ ] **Carpentry**: craft something at a crafting table. Chat says "Carpentry: X gives N XP
      per craft" (only if you got Carpentry XP for it). The list next to the crafting menu and
      `/polychrome carpentry` rank what you've crafted by XP per coin.
- [ ] **Runes**: hover a rune: "Rune levels: I ... · II ... · III ..." and a "Fuse 2× ..."
      line. Hover gear with a rune: "Rune: ...".

### Economy
- [ ] Hover an Enchanted Diamond: "NPC sell: ..." under the prices and a "Craft: ... → sells
      ..." line.
- [ ] Browse a few bazaar or auction pages, then `/polychrome flips`: a top-10 list.
- [ ] Wait a few minutes on SkyBlock: if something is 40%+ under its usual price, a "Snipe:"
      chat line appears (may be rare). Try `/polychrome snipe add Hyperion` and `snipe list`.
- [ ] Open your ender chest, a backpack, wardrobe, /pets and the accessory bag, then
      `/polychrome networth`: totals per category.
- [ ] Open one of your minions: a box left of the menu with speed, fuel, items/day and
      profit. Open it again after 10+ minutes: "Real: ..." line. If it says "Speed: ?",
      send a screenshot of the minion's menu items' lore.
- [ ] Trade with a friend: the box left of the trade window values both sides; offer much
      less on one side to see "Lowball!".

### Everyday helpers (Phase 12)
- [ ] Open your inventory, type "aspect" in the item list's search box (right side): your
      Aspect of the End (or any match) gets a coloured outline. Clear the box: gone.
- [ ] Open your ender chest pages and backpacks once, then `/polychrome storage`: all pages
      in one screen; type to search. Also try `/polychrome storage <item>` in chat.
- [ ] Use an item ability (e.g. right-click a Hyperion / AOTV): a "Cooldowns" box with a bar.
- [ ] Play a while, go to the lobby (or log out and back in): "Session summary" / "Last
      session" in chat. `/polychrome session` anytime.
- [ ] Hold Tab on SkyBlock: clean cards instead of the player grid. If a widget looks wrong,
      send a screenshot with the setting "Show player names" on and off.

### Reduce Motion
- [ ] Visuals → Reduce Motion → turn on. Swing your sword: the arm moves in slow motion. Walk:
      no camera bounce. Take damage: no screen tilt. The Polychrome menu opens instantly.
- [ ] Turn it off: Options → Accessibility / Video show your old values again.

### Events
- [ ] **Rift**: enter the Rift: a box (left) with time left and motes/h. If the time says "?",
      send a screenshot of the sidebar.
- [ ] **Kuudra**: in a run, the box shows the phase and supplies (x/6); at the end a chat
      summary. Open the Paid Chest: value / cost / profit beside it.
- [ ] **Calendar**: Events → Event Calendar → "Always show": a box with the SkyBlock date
      (compare with your sidebar date!), next events and the mayor. Try `/polychrome events`
      and `/polychrome mayor`.
- [ ] **Diana** (when Diana is mayor): in the Hub use the Ancestral Spade, step ~10 blocks
      sideways, use it again: chat says "burrow guess at x, y, z" and an orange beam appears.
      If nothing happens, tell me (the trail's particle type is a guess).
- [ ] **Egg hunt** (spring): find a Hoppity egg: chat says "Egg spot saved". When the next egg
      appears, saved spots get beams.

### Dungeons
- [ ] **Splits** (left): during a run, times appear as you open blood, clear it, reach the
      boss. At the end, chat: "Run F7: 5:12 · 23 secrets · 4 crypts · 1 death".
- [ ] **Teammate alerts**: when someone is low or dies, a title.
- [ ] **Three Weirdos**: after they talk, chat says whose chest to open; a green beam there.
- [ ] **Blaze puzzle**: the next blaze glows green, the one after yellow.
- [ ] **Quiz** (Oruo): after the question and options, chat says "Quiz: ⓑ ..." (check it's
      right; if a question gets no answer, send a screenshot of the question).
- [ ] **Tic-Tac-Toe**: a green outline on one square of the board; after each move it moves.
      If the outline is on a bad square, try "Your mark" = X or O in Puzzle Solvers settings.
- [ ] **Ice Fill**: standing next to the ice, a light-blue line covers every ice block once.
- [ ] **Creeper Beams**: sea lanterns in matching colours with a line through the creeper.
- [ ] **Teleport Maze**: pads you used turn red; after a teleport or two one pad turns green.
- [ ] **Chest Profit**: after the boss / at Croesus, hover the chests: Value · Cost · Profit;
      the best is outlined green; "Key worth" above the menu.
- [ ] (Optional) `/polychrome apikey <your key>`, then hover a Party Finder party: members'
      Catacombs level and secrets, and a grey line with weapon + armour (or "gear hidden").
- [ ] **Party Finder**: open the Party Finder and hover a party: "Missing: ..." at the bottom.
- [ ] **Dungeon Map** (top left): rooms in colour, doors, ✔ on cleared rooms, player arrows
      with names, "Secrets / Crypts / Rooms" underneath.
- [ ] Rooms you've been in show a small **found/total** secret count; hover a room (with chat
      open) for details.
- [ ] After the boss, open a reward chest: the **Run Profit** window shows its value minus
      cost. Leave the dungeon: next time it shows "Last runs: avg ...".
- [ ] Only if you choose to turn on **Dungeon Secrets** (check Hypixel's allowed-mods list
      first): after a run or two, small pink outlines appear on secrets you've found before.

### End
- [ ] On The End island: the world gets darker and hostile mobs glow pink.

## Good to know

- Positions: Right Shift → **Edit HUD** to move or resize any box.
- Nothing here clicks or acts for you. The only things ever sent to Hypixel are a command or
  party message from a key you pressed or a command you typed.
