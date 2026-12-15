# R1 Review fixes (S05 to S09, before the S09 test)
Source: six reviews of 2026-12-14, full reports with fixes in `C:/lastbastion-ai/review/<name>.md` (read only the items named here). The manager checked the items marked * in the code. Bugs first, then the optimizations of part 2 (from `speed.md`, `structure.md`, not written yet).

## Decisions of the user (2026-12-14)
- All recipes `gateways:*` go; our own gates and the Apotheosis gates stay.
- Bosses: 2 to 3 players with the gear of that ring have a hard time, "doable but hard". Not made for one player, no one-hit kills on a player in iron armour at full health. More players scale up. Orc Lord and Frostmaw start from the numbers in `bosses.md`, then check the sums for 2 and 3 players. All numbers in the config.
- Tensura skill Traveler leaves the starting skills.
- Liberated rings: 70 % fewer monsters (was 90).
- Packages may be taken and opened in the castle.

## A: must be fixed
1. rings 1: the ledger resets when `kubejs_persistent_data.nbt` is unreadable. Never touch border and stages when `lb` is missing on a world that isn't new (loud log line and op message); mirror the ledger to a second file (write to temp, then rename), restore by command.
2. * rings 2: `s06_depot.js:148` `isLoaded` can deadlock the server: use `getChunkSource().getChunkNow(...)`. Search all scripts for the same pattern.
3. * tutorial F2, rings 3: `s05_world_spawn.js` loads chunk 0,0 from a script: drop it, fixed y; test with a brand-new world (known: new worlds sometimes hung).
4. tutorial F3: `spawn-protection=0` in `sync-server.ps1` and the S12 checklist; warning in `/lb hall` when it is above 0.
5. castle 1: monsters that change dimension are judged again and deleted: mark a judged mob, skip owned mobs.
6. exploits A1: remove the recipes `gateways:*` and the blaze rods from the pyromancer tower chest.

## B: fix
- * Liberation only in the Overworld (castle 3, exploits B2). Distance scaling not in Labyrinth and Kamui.
- tutorial F1: no real lightning at a failed gate (also the orc gate). F4, F6.
- bosses F1 (invulnerable), F2 (Dead King soul), F3 (`stealable_ice_crystal = false`), F4 (palisade), F5 (kills outside: no loot or a pause), F6 (count players when the boss appears and raise the health when more come), F7 (vault), boss bar after `/reload`. Boss numbers: see Decisions.
- exploits B3 (EP for the boss, no endless wave farming, short pause after a lost fight), B4 (server claims for both Labyrinth entrances by command), B5 (hall spawn after the Labyrinth).
- castle 2 (lectern copies), 4 (anvils never break in the castle), ender chests open in the castle.
- rings 4 (lunch basket), 5, 6.
- pack B1: clean key set in `pack/options.txt`; B4: Tensura magic against Protection.
- An admin's creative kill does not turn a key (exploits C).

## C: only if it is one or two lines
The rest of the C lists. Skip what needs new systems and say so.

## Not for the builder (manager)
pack B2 (S09 and S11 share index and lang: commit together), B3 (branch `live` for players), B5 (clean instance zip, S13), mail address in commits.

## Done when
Each A and B item has a test on the AI server with mock players or a reason why not. S06 to S08 regression: rings, depot, tutorial, both events still pass. Report names everything the user must test again.

## From S11 part 1 (built 2026-12-14, tested with a mock player)
- `create:package` in the entity group "Castle" and `#create:packages` in its item group, so buyers can pick up and open their goods (side effect: anybody can take packages lying in the castle).
- Income is low (depot about 155 copper per ring in total, ring 2 about 170 kills per silver): decide together with the quest rewards in part 2.
- Run the new S11 scripts through the same review once the fixes are in.

## Part 2 (after R1, one builder, from `structure.md` and `speed.md`)
1. Speed items 2 to 4 (griefing handlers, fight mob list, join handlers), measured with the report's counters and spark scenarios.
2. Structure steps 1 to 3 (keep tests plus `tools/script-check.js`, core file plus admin alarm, saved data version); steps 4 and 5 only if time and the regression allow.
3. Then one fresh review of the whole diff, and the combined S09/S11 user test.
Open for the user: spawn brake under load (speed item 6) or ServerCore, Lithium, Clumps; Distant Horizons threads and Java settings against the freezes. S12: `max-players=32`, server JVM line from `speed.md`. Chapter 2: ring 4 can't open by itself (ring 3 has no goods).

## Part 3 (after the fresh reviews, one builder): `fresh.md` and `coins.md` in C:/lastbastion-ai/review/
- coins B1 (credit only what the chest gained, share a batch in proportion), B2 (crowns in `itemUseProtectionExceptionList`), B4 (a cap per player and day on drops; raids not counted), short C items.
- coins B3 economy numbers: wait for the user's anchor; meanwhile keep the config numbers.
- Morning test: before `tools/sync-client.ps1` the user backs up `saves/` (it copies the new scripts into the instance with the castle world).
- fresh B1 (boss damage from players outside the arena), B2 (frozen ledger must not delete hall displays), B3 (RUNBOOK: launch world and the real ALARM line), C0 (raid stop in the join handler), C1, C2, C6 and other one-line C items.
