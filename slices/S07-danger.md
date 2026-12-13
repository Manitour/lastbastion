# S07 Danger and castle rules
Goal: monsters get stronger with distance, the castle zone is quiet, liberated rings are safer, the castle can't be damaged but every service in it works (`docs/DESIGN.md` sections 8 and 9). Worldgen is frozen: touch no worldgen, climate or Structurify file.

## User tasks
Done (2026-12-13): protected area X -111 to 175, Z -415 to 79 (about 287 x 495 blocks, castle, station and spare land).

## AI tasks (builder, Opus, 75 minutes by the clock)
1. **Scaling:** hostile mobs (vanilla and modded) get +5 % max health and +3 % attack damage per 1,000 blocks beyond 300 from 0,0. Distance = the larger of |x| and |z| (square, like the border), times the coordinate scale of the dimension, so a Nether mob at 1,000 counts as 8,000. Set once per mob as a modifier that survives a restart and never stacks; health full after it. Not scaled: bosses (tag `c:bosses` plus a list in the config; S09 tunes them), tamed or player-owned mobs, Tensura subordinates.
2. **Castle zone:** no natural hostile spawns within 300 blocks of 0,0 in the Overworld and nowhere inside the protected area (it reaches further north), including mobs that mods spawn by their own spawner (check Tensura, patrols, phantoms, sieges). Must still work there: Gateways (first defense), `/summon`, spawn eggs, spawners.
3. **Liberated rings:** once the next ring is open (`LB.state`), 90 % fewer natural hostile spawns in the older rings. Same mapping to rings for the Nether and the other dimensions. Spawners, Gateways and structures' own guards stay. `/lb close` takes it back.
4. **Castle protection:** server claim through Open Parties and Claims, default X -111 to 175, Z -415 to 79 (the user's corners, rounded outward to whole chunks). `/lb castle set <x1> <z1> <x2> <z2>`, `/lb castle clear`, `/lb castle` (shows it); admin only, stored in `server.persistentData.lb`, applied again after a restart. Moving it must not leave old chunks claimed.
5. **Rules inside the protection:** no PvP (also Iron's spells, Tensura skills, Better Combat sweeps), no block breaking or placing, no explosion, fire or mob grief. Monsters can still hurt players and players can hurt monsters. Armour stands, item frames and paintings are safe.
6. **Stations and services** work for everybody inside the protection: doors, buttons, levers, the depot chest (put in), all Apotheosis stations, anvil, enchanting table, crafting table, lectern, bed, Charta card tables, Easy NPC characters, Create shops (table cloth, stock ticker), seats, and boarding trains. Player trains may drive in and out. Other chests, pots and display items stay closed.
7. `/openpac` admin mode must let the admins build there. Write the exact command into the report.
8. **Cost:** the spawn event runs very often. Return early for anything that is not hostile, and compare the median MSPT (spark) with the script on and off.
All numbers and lists go into one file `s07_danger_config.js` in the style of `s06_rings_config.js`.

## Files touched
`pack/kubejs/server_scripts/lb/s07_*.js`, `s06_commands.js` (only to add the castle command), `pack/config/openpartiesandclaims-server.toml`, `pack/kubejs/data/`, `pack/kubejs/assets/lastbastion/lang/`, packwiz index.

## Test by the builder
`tools/server-check.ps1` clean. Then with `-Commands` or a mock player: health and damage of a zombie at 0, 5,000, 10,000 and in the Nether; spawn counts inside 300, in ring 1 before and after `/lb open 2`; a mock player fails to break a block in the claim and opens a station. Leave `server/world` in ring 1 with the default castle area set. Never delete `server/world-s04`. If port 25565 is in use, the user runs the server: don't stop it. No commit, no push.

## Done when
The user passes the checklist. Two-player checks (PvP, trade at a shop) wait for S12.
