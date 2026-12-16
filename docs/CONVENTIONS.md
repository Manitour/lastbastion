# Conventions (for workers)

## Versions (pinned)
Minecraft 1.21.1 · NeoForge 21.1.x (latest stable, the same on client and server) · Java 21 · Create 6.0.10 · KubeJS 2101.x with Rhino

## Machine
Windows, 32 GB RAM. Claude Code runs commands in Git Bash. Use repo-relative paths.
Run helper scripts exactly like this (pre-approved):
`powershell -NoProfile -ExecutionPolicy Bypass -File tools/<script>.ps1 <args>`
Run packwiz exactly like this (pre-approved):
`tools/bin/packwiz.exe --pack-file pack/pack.toml <command>`

## Layout
- `pack/` packwiz root: `pack.toml`, `index.toml`, `mods/*.pw.toml`, `config/`, `defaultconfigs/`, `kubejs/`
- `pack/MODLIST.md`: every mod with name, Modrinth slug, version, side and why it's in
- `C:/lastbastion-ai/server` AI test server (outside the repo, port 25566), the default of all scripts. Its mods and configs come only from `pack/`, via `tools/sync-server.ps1`
- `server/` the user's own server (gitignored, port 25565). Never change, start or stop it; only the manager fills it, with `tools/sync-server.ps1 -ServerDir server`
- `exports/` .mrpack builds (gitignored)
- `tools/` scripts · `tools/bin/` binaries (gitignored)
- `slices/` briefs · `docs/` plan, status, design

## Mods
- Modrinth first. A .mrpack can't contain CurseForge-only mods: flag them in MODLIST.md and let the manager ask the user.
- Add mods with packwiz and pin the version (check the flag name once with `modrinth add --help`).
- Client-only mods get `side = "client"` in their .pw.toml.
- Adding or removing a mod needs the user's approval (through the manager).

## KubeJS
- Scripts go in `pack/kubejs/startup_scripts/lb/`, `server_scripts/lb/` and `client_scripts/lb/`. One feature per file. First line: `// Sxx <feature>`.
- Namespace `lastbastion` for items, blocks, tags and data.
- Persistent server state lives in `server.persistentData.lb` (the war ledger). Never keep state only in script variables.
- Rhino: methods with clashing vanilla names resolve to vanilla. Read data components with `stack.get('minecraft:...')`.
- Datapack content goes under `pack/kubejs/data/<namespace>/...` (gateways, structure sets, loot tables, advancements).

## Code map (server_scripts/lb)
| file (priority) | job | adds | saved under `lb.` | test (tools/tests/scripts) |
|---|---|---|---|---|
| s00_core (200) | texts, `LB.safe`, alarm, ledger (copy, freeze, version), players, titles, commands | everything shared | `version`, `players.<uuid>` | ledger.js, r1.js |
| s00_claims (85) | Open Parties and Claims server claims | `LB.claims` | - | r1.js (r1lab) |
| s06_ledger (90), s06_commands (70) | rings, keys, borders, stages, `/lb` | `LB.rings` (+ same names on LB) | `ring`, `mode`, `rings` | r1.js |
| s06_depot (80) | depot chests and signs | `LB.depot` | `depot` | coins2.js |
| s07_castle (75), s07_danger (60) | castle claim and rules; mob scaling, quiet zone | `LB.castle`, `LB.danger` | `castle` | r1.js, speed.js |
| s08_tutorial (50), s08_defense (45) | hall, rules, kit, respawn; Memory Heart and city defense | `LB.hall`, `LB.defense` | `hall`, `spawn_set`, `players` | hall.js, hall2.js |
| s09_sites (44), s09_bosses (43) | boss sites, arenas, relic signs; boss fights | `LB.sites`, `LB.bosses` | `bosses`, `labyrinth` | bosses.js |
| s11_coins (38), s11_income (37) | coins, `/lb coins`; pay for deliveries and kills; quest hooks `depot_food`, `depot_alloy` | `LB.coins`, `LB.income` | `players.<uuid>.unpaid`, `.drops` | coins.js, coins2.js |
- A feature calls another one only through `LB.<part>` and never reads its saved data. A file sets its `LB.<part>` as its last step: the core warns admins when one is missing. At the top level of a file only `LB` and `LB_<NAME>` (configs).
- Priority bands: 200 core, 100 configs, 90-37 features in load order, commands below their feature. Event handlers: castle rules HIGHEST, mob scaling LOWEST.
- Hand-overs from startup scripts (they run once, /reload never adds a listener twice): `global.lbSpawn`, `global.lbAltar`, `global.lbFights`.
- Rhino: `const` only directly in a function body; in a loop, `try` or `if` block use `let` (Rhino keeps one `const` per function: first value or "redeclaration"). A closure inside `for (let i ...)` sees the last `i`: copy it into a `let` first. No `{...a}`, `[...a]`, `(...args)`, `class`. KubeJS runs all our handlers of one event and priority, also after one cancelled it: check `event.isCanceled()`.
- Never load a chunk from a script (`getChunkNow`, `LB.isLoaded`); the killer is `source.getActual()`. Every native handler goes through `LB.safe`.
- `node tools/script-check.js` checks parse, Rhino traps, top-level names, lang keys and config data in a second; `tools/server-check.ps1` runs it first.
- Saved data: change its shape only with a new entry in `MIGRATIONS` (s00_core.js). Names that never change after launch: keys under `lb`, advancement and item ids (`lastbastion:*`), stages `lastbastion:ring_*`, gateway ids, claim groups `castle`, `arena`, `labyrinth`, modifier ids `lastbastion:distance_*` and `lastbastion:story_boss_*`, entity tags `lb_event`, `lb_boss_fight`, `lb_story_<id>`, `lb_hall_display`, `lb_no_loot`, the key `lb_judged` in a mob's NeoForge data, command storage `lastbastion:ledger`.

## Last Bastion Core (own mod, `mod/`)
- Java code that KubeJS can't do (S11c: coin wallet in the inventory screen, recipe book button and ManasCore tab bar hidden). Modid `lastbastion_core`, package `lastbastion.core`, client-only code in `lastbastion.core.client`.
- Build (Gradle wrapper, first run downloads about 1 GB, then 30 s): `cd mod && ./gradlew build --console=plain -q`. The jar is `mod/build/libs/lastbastion_core-<version>.jar`.
- Release: raise `mod_version` in `mod/gradle.properties`, build, delete the old jar from `pack/mods/`, copy the new one there, then `tools/bin/packwiz.exe --pack-file pack/pack.toml refresh`. Plain jars in `pack/mods/` go to client and server; `tools/sync-server.ps1` keeps them.
- Coin ids live twice: `LB_COINS.coins` (s11_coins_config.js) and `Coins.IDS` (mod). Change both. The wallet is the player attachment `lastbastion_core:wallet` (never rename). Tests: `tools/tests/scripts/wallet.js` (`walletA`, restart, `walletB`).
- Forge Table code (design brief FORGE-design.md is in git history): one package per builder (`gear`, `grind`, `smith`, `design`), each with `XxxInit.register(modBus)`; other packages call gear only through `GearApi`, Apotheosis only through `gear.compat.ApothCompat` (compileOnly, pinned 8.9.0). The weapon component `lastbastion_core:weapon` and modifier ids `lastbastion_core:grind_<n>`, `quality_<id>` never change. Stats are computed in `ItemAttributeModifierEvent` (also reaches Apotheosis' own event), never baked into the stack.
- Forging balance: defaults in `mod/src/main/resources/data/lastbastion/forging/` (`stats`, `quality`, `grind`.json); to tune, copy one to `pack/kubejs/data/lastbastion/forging/` and `/reload` (a broken file keeps the last good one, one error line). `/lbgear info` shows the held weapon, the loaded data and a sync check. Tests: `tools/tests/scripts/gear.js` (`gear`, `gear2`), `grind.js` (`grind` sim, `grind2` session and Apotheosis, `grind3` shatter, stones, quench, mastery, hammer recipe).
- Forge Table (`grind`, block id `lastbastion_core:grindstone`): a port of Master Forging (MIT, Jiji). Session state lives in `ForgeTableBlockEntity` and reaches the client through the block entity update tag (no own payloads); odds in `ForgeCalc` (server, HUD and `/lbgear sim level hammer n`), +N looks in `ForgeLook`. Fee: each +N row once per session, the first time the session reaches that level (`paidLevel`); a missing fee keeps the level and blocks strikes, fee items can be added during a session, shatter refunds over all paid fees. Ice stone: stops a crack with chance session ice_save (0.5).

## Testing
- After any change that loads in game, run `tools/server-check.ps1`. It boots the AI server headless, stops it after "Done" and prints only errors.
- One run at a time per server folder: "Another run is busy" means wait and try again. The next run cleans up after a killed one; never stop a java process yourself.
- Two workers at once: the second uses its own copy of the AI server, with its own `server-port`, through `-ServerDir <absolute path>`.
- Read logs only through `tools/logscan.ps1` (`-Max` caps the lines). Never open a full log or crash report.
- Client-side checks are the user's job: write them as test steps.
- Never connect to or change the live server (Birdflop).

## Optional local model
If `docs/STATUS.md` says `Local LLM: on`, use `tools/ask-local.ps1` for bulk flavor text (quest text, lore, names) and to summarise long text. Check its output before using it; never use it for code.

## Reports
Max 12 lines (builder) or 10 lines (researcher). English.
