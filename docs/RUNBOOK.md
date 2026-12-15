# Live server runbook (Birdflop EU, 20 GB, run by the host friend)
For the user and the host. Anything not confirmed is marked `(check)`. "Admin" = op with permission level 2 in game. Never use `/reload` with players on: it ends boss fights and defenses.

## 1. Install (once)
1. Java 21, NeoForge **21.1.268**, Minecraft 1.21.1 (pinned in `pack/pack.toml`). Same NeoForge on clients.
2. Server files = the server side of the pack. Locally `tools/sync-server.ps1` does this; the host does the same with packwiz-installer (a Java jar, no PowerShell needed): in the server folder run
   `java -jar packwiz-installer-bootstrap.jar -g -s server <URL of pack.toml>`
   (`-s server` = server-side mods only, `-g` = no window). Files come from `tools/bin/`. URL of the public pack.toml: `(check)`, not in the repo.
3. After the install the `mods/` folder holds exactly the mods whose side is not `client` in `pack/mods/*.pw.toml`. Delete every other jar by hand: the installer removes only what it installed itself. Config, `kubejs/`, `defaultconfigs/` come with the pack.
4. **Dev only, NOT on the live server: WorldEdit** (`worldedit-mod-7.3.8.jar`). The sync script adds it locally; a live host who installs by hand never adds it. No Voice Chat port needed beyond the host's UDP port for simple-voice-chat `(check)`.
5. Accept the EULA (`eula.txt`: `eula=true`). Start once, let it stop, then do section 2 before the first real start.

## 2. `server.properties`
Set these (the first four are exactly what `sync-server.ps1` sets):
| key | value |
|---|---|
| `view-distance` | 8 |
| `simulation-distance` | 6 (5 if MSPT p95 is over 45) |
| `spawn-protection` | 0 (vanilla 16 blocks every click in the hall: the accept button then does nothing) |
| `level-seed` | 3931107 (only read when the world is created; do not change after) |
| `max-players` | 32 (sync-server does not set it, the AI server has 20) |
| `white-list` and `enforce-whitelist` | true; add players with `/whitelist add <name>` |
| `online-mode` | true |
| `allow-nether` | true (the Nether opens with ring 2) |
| `difficulty` | **open, the user decides** (local tests ran on easy) |
| `level-name` | `world` for the launch world; the test world gets its own folder name, e.g. `world-test` `(check)` |
Keep `network-compression-threshold=256`, `sync-chunk-writes=true`, `entity-broadcast-range-percentage=100`. Ops: `/op <user>` for the user and the host only.

## 3. JVM line (from `C:/lastbastion-ai/review/speed.md`)
Heap 14 GB, at most 16 GB: the 20 GB container also needs 2 to 4 GB for metaspace, threads and buffers; a heap at the limit gets the process killed.
```
-Xms14G -Xmx14G -XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=200 -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:+AlwaysPreTouch -XX:G1NewSizePercent=40 -XX:G1MaxNewSizePercent=50 -XX:G1HeapRegionSize=16M -XX:G1ReservePercent=15 -XX:G1HeapWastePercent=5 -XX:G1MixedGCCountTarget=4 -XX:InitiatingHeapOccupancyPercent=20 -XX:G1MixedGCLiveThresholdPercent=90 -XX:G1RSetUpdatingPauseTimePercent=5 -XX:SurvivorRatio=32 -XX:+PerfDisableSharedMem -XX:MaxTenuringThreshold=1
```
Generational ZGC (`-XX:+UseZGC -XX:+ZGenerational`) only with 6 or more dedicated cores: ask the host. Put the line where Birdflop takes JVM flags `(check: panel field or user_jvm_args.txt)`. After 1 hour of the closed test: `/spark health`, `/spark gc`. Target: young pauses under 50 ms, no full GC.

## 4. Pregeneration (Chunky, before any player joins)
- Why: Terralith and Tectonic generating while players explore is the biggest lag source. Rings 1 to 3 are 30,000 x 30,000 blocks (3.5 million chunks): very roughly **17 to 26 hours and 25 GB** (STATUS). Ask the host for the disk space first. Ring 1 alone is about 1/9 of it: roughly 2 to 3 hours and 3 GB (my arithmetic from the same figures, `(check)`).
- No players online. **Never use `/locate` far away** (blocks the server up to 150 s).
- **One run, no restart in between**: Structurify forgets its overlap list at a restart, and structures could overlap across the seam.
- Commands, as admin in the console (Chunky 1.4.23; syntax `(check)` with `/chunky help`):
  1. `/chunky world minecraft:overworld`
  2. `/chunky center 0 0`
  3. `/chunky shape square`
  4. `/chunky radius 5000` (ring 1; it is the half-width, so 10,000 x 10,000). Concentric (default) pattern works from the middle out, so ring 1 is finished first `(check)`.
  5. `/chunky start`; watch with `/chunky progress`; `/chunky pause` and `/chunky continue` are fine. Then queue ring 2 and 3 (`/chunky radius 15000`, `/chunky start`) in the same run if time allows.
- If the server must restart: `/chunky continue` after it, accept the Structurify risk, note it.

## 5. First start of a world (in this order)
1. Pack installed, section 2 done, then a **full restart** (stop, start). Wait for "Done". Altar clicks and scripts need a real restart, not `/reload`.
2. Check the log: `logs/kubejs/server.log` has no red line starting with `ALARM Last Bastion: these scripts did not load` (it names them), and no red `THE WAR LEDGER IS LOST`.
3. Join as admin. `/lb castle set -111 -415 175 79` (X1 Z1 X2 Z2; the protected area from STATUS), then `/lb castle` shows it.
4. Castle places (S08, from `slices/S10-castle.md`; stand in the Overworld, the user knows the spots):
   `/lb hall spawn` (stand in the hall, look the way new players should look) · `/lb hall area <x1 y1 z1> <x2 y2 z2>` (must contain the spawn) · `/lb hall board` (look at the middle of a wall) · `/lb hall button` and `/lb heart button` (look at the button) · `/lb heart center` and `/lb plaza center` (stand there).
   Depot (S06): `/lb depot set` and `/lb depot sign` (look at the chest and the sign) `(check: S06 brief)`.
5. `/lb labyrinth protect` (server claims at both Labyrinth entrances; once).
6. `/lb boss place orc_lord`, `/lb boss place dead_king`, `/lb boss place frostmaw`. Spots (STATUS): Orc War Camp 4044 108, Catacombs -5912 1384, Frostmaw 12440 -6856. `/place` can block the server for a moment: do it with nobody on. The area must be generated (pregeneration first). Then `/lb boss sign <id>` at the Hall of Relics `(check: S10 rooms exist)`.
7. Delete the example stages: in `config/progressivestages/stages` only `late_ring`, `later_chapters`, `ring_2`, `ring_3` stay. Everything else goes (the mod can write about 50 examples, some lock the enchanting table). Restart if you deleted any `(check)`.
8. Check: `/lb status` (ring 1, keys open), `/lb hall` (all places green, no red spawn-protection line), `/lb boss` (three arenas and altars set). Then join with a second, non-op account: accept the rules at the button.
9. `/lb ledger new` is **not** part of a first start; it is only for a frozen world (section 8). One exception: the first start of a world that never had players shows red `THE WAR LEDGER IS LOST` (its `level.dat` came from a world that already ran, so it does not count as new): `/lb ledger new`, then a full restart.

## 6. Switch from the test world to the launch world
Make a new world folder; never reuse the test folder. Everything below lives in the world folder unless noted:
- Ledger (rings, keys, depot, boss first kills, players, coins): `world/kubejs_persistent_data.nbt` and its copy `world/data/command_storage_lastbastion.dat`.
- Places and sites (hall, heart, plaza, castle, arenas, altars, Labyrinth claims): all inside that ledger, so new world = set them again (section 5).
- Claims and parties: `world/data/openpartiesandclaims/`; teams `world/ftbteams/`; quest progress `world/ftbquests/`.
- Player data: `world/playerdata`, `advancements`, `stats`; loot containers (Lootr, IDAS): `world/data`, `world/idas`; Easy NPC: `world/easy_npc`; the built castle and everything else: `region/`, `DIM-1`, `DIM1`, `dimensions/`.
- Not in the world, so it carries over and must be right for launch (check before the switch): `ops.json`, `whitelist.json` (remove testers), `banned-*.json`, `server.properties`, all of `config/`, `kubejs/` (rings in `s06_rings_config.js`, bosses in `s09_bosses_config.js`), `config/progressivestages/stages`, `defaultconfigs/`.
- The scripts treat a world as new only when the game time in `level.dat` is 0. Launch world = the pregenerated world itself (it got its own ledger at its first start), or a new folder without an old `level.dat`. If `level.dat` must come along (seed, spawn, game rules), see section 5 point 9.
- Reset a test world on purpose: delete both `world/kubejs_persistent_data.nbt` and `world/data/command_storage_lastbastion.dat` while stopped (one alone comes back from the other).
- Copy into the launch world only the pregenerated terrain and the castle region files (4 files, -512 to 511 `(check: S10)`), never `playerdata`, `data/`, `ftb*`, the ledger or `kubejs_persistent_data.nbt`. Pregenerated terrain from the test world can be reused only if seed and Structurify settings are unchanged `(check)`.
- After the first start of the launch world redo section 5 in full, then `/lb status` must show ring 1 with no keys and no player in `/lb boss` first kills.

## 7. Daily
- Backup: stop the server, copy the whole world folder (plus `config/`, `kubejs/`, `whitelist.json`, `ops.json`) to a dated folder. Keep 7 daily and 1 weekly `(check with host: disk, Birdflop backup tool)`. A running backup next to the autosave can corrupt the ledger: if the server must stay up use `/save-off`, `/save-all flush`, copy, `/save-on` `(check)`.
- Always keep a copy of `world/kubejs_persistent_data.nbt` taken right after a stop. Ledger lost or broken: the server freezes borders and saves (alarm in the log). Put the file back while stopped, or admin `/lb ledger new` (resets rings and keys, last resort).
- Update the pack: the host runs the installer from section 1 again with the server stopped, then the removal of foreign jars, then a full restart. Every push to `main` is live for players at their next start; the server is updated by hand, so client and server can differ for a while. **Open: a `live` branch that the host follows and the user merges into after the closed test? The user decides.**
- Restart: once a day at a quiet hour; warn in chat first. Never restart during a boss fight or the city defense (`/lb boss` shows running fights).

## 8. Emergency
- **Hangs at "Saving worlds" on stop** (seen on some new test worlds, cause unknown): wait 2 minutes, check CPU and disk; then kill from the Birdflop panel. On the next start check `/lb status` and the log for the ledger line. Write down the time and what was running.
- **Watchdog crash (server tick over 60 s)**: restore nothing at once; start again, check `/lb status`, ledger and keys of the last hour may be gone (the ledger is saved with the world). Typical cause: a far `/locate` or Chunky next to players. Read only the first lines of `crash-reports/` and send them to the user.
- **Ring opened by mistake**: `/lb close <ring>` (2 to 7; sends players home from it). The ring reopens by itself when both keys are done (mode auto): `/lb mode admin` first, `/lb mode auto` later. A key by mistake: `/lb key <ring> <key> off`.
- **Boss fight stuck** (no boss, bar, or players locked): `/lb boss reset <orc_lord|dead_king|frostmaw>`; the first kill stays stored. Stuck city defense: `/lb defense stop`. Tutorial player stuck: `/lb hall reset <player>`.
- **Frozen world** (red "WAR LEDGER IS LOST"): stop the server, put the ledger backup back; only if there is none, `/lb ledger new`.
- **Admin builds in the castle**: `/oclaims admin-mode`.
