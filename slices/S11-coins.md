# S11 part 1: Coins and shops
Goal: coins exist, players earn them, and a player can run a shop with them. The quest file is part 2 (brief of its own, Dec 16).

## User tasks
- Test S11 coins (about 10 min): earn, convert, buy in a shop. One sample quest chapter in the FTB Quests editor (10 min).

## AI tasks (builder, Opus, limit 75 min)
1. **Items:** `lastbastion:copper_crown`, `silver_crown`, `gold_crown` (KubeJS startup script, stack 64), names in the lang file, three own 16x16 textures (drawn by script, readable in the hotbar, clearly different in shape mark and colour, no copied art). Item tag `lastbastion:coins`.
2. **Change money:** 10 to 1, up and down. Right-click: 10 of the held coin become 1 of the next. Sneak right-click: 1 becomes 10 of the lower one. Must never lose or duplicate coins: full inventory (drop at the feet), both hands, spam clicks, creative, lag. No crafting recipes, no smelting, no other mod may recycle them (check Create crushing and Apotheosis salvaging).
3. **Depot payout:** hook `LB.onDepotBatch`. The player who delivers gets coins per batch. Deliveries without a player (funnel, train): nothing is paid in person; report what the hook offers, invent no new system.
4. **Rare drops:** hostile mobs killed by a player in rings 2 and 3 (distance as in `s07_danger.js`), not from spawners, gateways or the boss fights, if that can be told apart cheaply. Looting has no effect.
5. **Numbers** in `s11_coins_config.js`, style of `s08_tutorial_config.js`. Anchor: ordinary work earns about 1 silver in 10 minutes. First values: depot batch 5 copper (check the batch sizes in `s06_rings_config.js` and scale per good if they differ a lot), ring 2 mobs 4 % for 1 to 2 copper, ring 3 mobs 6 % for 1 to 3 copper.
6. **Shops:** Create 6 table cloth shops need no code. Check from Create's own data and the S07 castle rules which blocks a shop in the castle needs (table cloth, stock link, packager, stock ticker, shopping list) and whether the S07 protection lets a visitor buy there. Report problems; a rule change in s07 only if it is one list entry.
7. **Command** `/lb coins give <player> <copper|silver|gold> <n>` (op), plus `/lb coins` (shows the numbers).
8. **Client copy tool:** new items must exist on the client too, and clients update only from `main`. Write `tools/sync-client.ps1`: copies `pack/kubejs/` (only files listed in `pack/index.toml`) into the Prism instance "Last Bastion", refuses while that instance runs, deletes nothing. The user runs it himself: write it, test it against a temporary folder (`-InstanceDir`), never against the real instance.

## Files touched
New: `startup_scripts/lb/s11_coins.js`, `server_scripts/lb/s11_*.js`, textures and models under `pack/kubejs/assets/lastbastion/`, item tag under `data/lastbastion/`, `tools/sync-client.ps1`. Lang file: add only. packwiz index. S06 to S09 files are waiting for or have passed user tests: do not change them (exception in point 6).

## Test by the builder (AI server only, never `server/`, the user may be testing there)
Check script clean. Mock players: convert up and down with 9, 10, 64 coins and with a full inventory (count before and after), a depot batch pays once, 500 kills per ring give about the set rate, ring 1 gives nothing. If the check refuses because of too little memory, the user is playing: do the parts without a server first.

## Done when
The user earns coins at the depot, changes them both ways and buys something in a table cloth shop in the castle.
