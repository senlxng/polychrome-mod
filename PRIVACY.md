# Privacy

**Short version:** Polychrome's authors collect nothing. There is no server of ours, no analytics
and no tracking. Everything the mod stores stays on your computer.

## What is sent, and where

| Sent to | What | When |
|---|---|---|
| `api.hypixel.net` | Nothing personal for prices or items. For the Profile Viewer / Compare: the player you look up, plus **your own API key** if you set one | When those features are on or you open a profile |
| `api.mojang.com` | A player name, to turn it into a UUID | When you look up a player |
| `sky.coflnet.com` | A player UUID for recent auctions and bids. Otherwise nothing personal | Profile Viewer, price lists |
| `hysky.de`, `raw.githubusercontent.com` | Nothing personal (only the mod name as the user agent) | Price lists, item recipes |

Your API key is only ever sent to `api.hypixel.net`. It is never sent anywhere else and never
included in the source code.

## What is stored on your computer

- `config/polychrome.json` and `config/polychrome/`: settings, HUD positions, learned waypoints,
  routes, trackers, price caches, and your API key if you set one.
- `/polychrome capture` files: copies of chat, scoreboard and tab lines **you chose to record**.
  They can contain other players' names and messages. Check them before sharing them with anyone.

Delete those files to remove everything. Turning a module off stops its downloads.

## Messages sent in game

Polychrome sends chat or commands only when you press a key, click or type a command. The one
exception is the opt-in "Auto-share rare finds" setting (off by default), which can send a single
party-chat message.
