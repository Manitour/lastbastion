# S05 World
Goal: a fresh world with grand terrain, the castle at 0,0 in the middle of a continent, structures sorted by ring, no locators, locked dimensions (`docs/DESIGN.md` sections 2, 4, 5, 8). After the final pass, worldgen is frozen.

## Run 1: done (details in `pack/WORLDGEN.md`)
269 structures sorted with Structurify, IDAS loot repaired, locators removed, dimension locks, spawn script, `tools/server-check.ps1` (`-Commands`, `-World`, `-Seed`), `tools/structure-rings.ps1` (`-Check`). Distances still use the old ring width of 3,000.

## Run 2: done (values and sampler data in `pack/WORLDGEN.md`)
Tectonic, Terralith, Biomes O' Plenty in the pack, `tools/seed-sampler/` built, test seed 21116. The user flew around.

## Run 2b: done (commit 765c529). The user was not happy with the result.

## Runs 2c, 2d, 3: done (values in `pack/WORLDGEN.md`)
Seed 3931107 with climate 3373 (lavender), fixed by the user on 2026-12-13. Rings 5,000 wide, warp pads out, Pocket Dimension open, overlap and ground rules. Don't change any terrain, climate or biome file.

## Run 4: last measurements before the freeze (builder, now, 45 minutes)
1. **Final config, all three samples** with `lbstruct`: ring 1 (1000 1000 2000), ring 2 (6000 -1500 1600), ring 3 (11000 1000 1600), compared with the state before task 2b. Targets: 0 overlapping pairs, surface buildings at most a third fewer, villages and several dungeons in ring 1.
2. **Large buildings:** find out why the evoker fort and the illager fort of the ring 2 sample are gone. Large ones should win over small ones. If the ground check is too strict for them, loosen it for large buildings only and let their base be filled.
3. **Ring 2 leftovers** with 5 to 7 blocks of gap: enchanting tower 6192 -976, fortified village 7396 -576, bathhouse 7089 -559, pillager camp 7040 64, washing camp 7376 -1264. Fix them only with a setting (terrain adaptation, stricter check), no new code.
4. **Hang at stop:** create a world, let it run until Tensura's Labyrinth is placed completely, stop it. Start the same world again and stop it twice more. Report which stops hang, what the thread dump shows, and whether the world loads without errors after a forced stop.
5. **Small Labyrinth portals** predicted at -1572 79 -1574 and -1673 71 -1514: do they really exist, and do they lead into the Labyrinth?
6. Update `pack/WORLDGEN.md` (max 60 lines). Say clearly if a worldgen file changed, because the user is testing at the same time.

## Rules
- **Time limit of the run**, by the clock (`date`). At the limit stop, shut down your servers, report what is missing. One server at a time, at most 3 config variants.
- Never delete `server/world-s04`. No other mods. If one breaks the pack, report it, don't swap it.
- If port 25565 is in use, the user runs the server: don't stop it. Don't commit or push.

## Done when
The user passes the checklist in a fresh world. Then: **worldgen frozen**.
