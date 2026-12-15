# S11c Wallet (Last Bastion Core mod)
Goal: coins live in a wallet shown in the inventory screen, not in slots. Inventory looks clean. User approved our own mod, 2026-12-15.

## Wallet spec (user's design, binding)
- New small NeoForge 1.21.1 mod, modid `lastbastion_core`, source in `mod/` (Gradle, JDK 21, NeoForge 21.1.268). Built jar goes into `pack/mods/` and the packwiz index; client and server.
- Survival inventory screen only: a small panel centred under the 2x2 crafting grid, where the recipe book and progression map buttons were. One coin icon per coin type (ids from `s11_coins_config.js`) with its count.
- Mouse over any coin + **scroll up**: every coin of every type in the player's inventory goes into the wallet.
- Mouse over a coin + **scroll down**: 1 coin of that type comes out into the inventory; Shift = 10. Inventory full: nothing comes out (never drop on the ground).
- Server is authoritative: client sends a packet (deposit / withdraw type, amount), server checks and moves the items, wallet syncs back to the client.
- Wallet saved per player (data attachment), kept on death and on dimension change.
- Income and rewards still go to the inventory. Create shops are unchanged (players take coins out first).
- Large counts must fit in the panel (e.g. 1.2k).
- Admin command to read a player's wallet (`/lb wallet <player>`) for support.

## Also in this slice
- Coin textures a little smaller (about 2 px margin on each side), same style.
- Remove the vanilla recipe book button from the inventory screen.
- Find which mod adds the grass-block tab bar (Page 1 of 1, top left of the inventory) and the yellow progression map button; turn them off by config if possible, else hide them in our mod. Report which mods they were.

## Files touched
`mod/` (new), `pack/mods/`, `pack/index.toml`, `pack/kubejs/assets/lastbastion/textures/`, configs of the button mods, `docs/CONVENTIONS.md` (how to build the mod).

## AI tasks
Build the mod, test server side on `C:/lastbastion-ai/server` (deposit/withdraw by fake packets or a test command, save and restart, death). Check the server log with `tools/logscan.ps1`.

## User test steps (one batch)
1. Prism updates, game starts, join the test server
2. Inventory: no tab bar, no map button, no recipe book; panel under the crafting grid
3. Scroll up over a coin: all coins go in. Scroll down: 1 comes out; Shift: 10
4. Full inventory + scroll down: nothing lost. Die outside the castle: wallet kept. Relog: wallet kept
5. Coins look a little smaller

## Done when
User passes steps 1 to 5; server log clean.

## Limits
Stop and report after 4 hours, or after two failed fixes of the same build problem.
