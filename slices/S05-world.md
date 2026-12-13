# S05 World
Goal: a fresh world with grand terrain, the castle at 0,0 in the middle of a continent, structures sorted by ring, no locators, locked dimensions (`docs/DESIGN.md` sections 2, 4, 5, 8). After the final pass, worldgen is frozen.

## Run 1: done (details in `pack/WORLDGEN.md`)
269 structures sorted with Structurify, IDAS loot repaired, locators removed, dimension locks, spawn script, `tools/server-check.ps1` (`-Commands`, `-World`, `-Seed`), `tools/structure-rings.ps1` (`-Check`). Distances still use the old ring width of 3,000.

## Run 2: done (values and sampler data in `pack/WORLDGEN.md`)
Tectonic, Terralith, Biomes O' Plenty in the pack, `tools/seed-sampler/` built, test seed 21116. The user flew around.

## Run 2b: done (commit 765c529). The user was not happy with the result.

## Run 2c: fantasy terrain and island fortress (builder, now, 10 minutes)
- **Terrain, manager's choice:** `erosion_scale` 0.2 to 0.26 (more and smaller valleys, each framed by mountains), mountain belts stay narrow, peaks as high and jagged as now. `ridge_scale` 0.32 to 0.27 and about half of the pond maze (fewer, clearer rivers). Flat land back up to about 15%. Temperature and vegetation multiplier 1.0 to 1.2 (stronger contrasts between realms), both scales 0.14. Everything else as in run 2b.
- **Fortress at 0,0:** an island of roughly 100 to 300 blocks across, closed ring of river around it, river at most 48 blocks wide. Around it a small valley (mountains start about 250 to 900 blocks from 0,0) and a C-shaped range: mountains in at least 65% of all directions, with one clear opening.
- Rings 1 to 3 connected by land as before (at least 85%).

## Run 2d: new climate for seed 3931107 (builder, now, 30 minutes)
The user loves the shape of 3931107 (moat island, C-shaped range, `exports/maps/fort-3931107.png`) but it lies deep in snow. Keep seed and shape, change only the climate.
- **How:** `tectonic:__constants/noise/temperature` and `vegetation` use the noises `minecraft:temperature` and `minecraft:vegetation`. Override both files in `pack/kubejs/data/tectonic/` so that they use own noises (`lastbastion:temperature_<n>`, same parameters as Terralith's). A noise's random numbers come from world seed plus its name, so every name gives another climate on the same land. Search thousands of names in memory, write only the winner into the pack. `temperature_index` and `vegetation_index` follow the climate, so check island, river ring and mountains again for each finalist.
- **Must:** no snow or ice biome within 2,000 except high mountains; inviting open biomes within 500 (flower meadow, cherry, lavender, orchard, light forest; not jungle, swamp, desert, dark forest); Ancient Forest, Labyrinth entrance (`tensura:labyrinth/labyrinth_tree`, only in Ancient Forest) and a village within 5,000; snowy land between 10,000 and 15,000.
- **Nice:** the world gets harsher further out; the castle mountains stay green at the foot; at least 10 land biomes in ring 1.
- **Result:** the best 3 climates with clearly different styles. For each a biome map of the middle 2,400 blocks and of 10,000 blocks in `exports/maps/climate-<n>*.png`, and the distances from a real boot with `/locate`.

## Run 3: world rules (builder, starts when S04b is finished, 60 minutes)
Fixed by the user on 2026-12-13: seed 3931107 with climate 3373 (lavender). Don't change any terrain, climate or biome file.
1. **Seed** into `server/server.properties`, and `tools/sync-server.ps1` keeps it.
2. **Ring width 5,000.** First ring distances: 400, 5,000, 10,000, 15,000. Nether divided by 8, ring 4 from 1,875. Sorting stays. Sort the structures of Terralith, Tectonic and Biomes O' Plenty (`-Check` lists them).
3. **Tensura warp pads:** no recipe, no loot, none in the world. In a village structure, replace only the pad. **Iron's Pocket Dimension:** unlocked.
4. **Locators:** check the three terrain mods for items, trades and loot that point to biomes or structures.
5. **Labyrinth:** no natural entrance in ring 1 (nearest 8,737). Test whether `/place structure tensura:labyrinth/labyrinth_tree` gives a working entrance and suggest a spot between 1,000 and 3,000 blocks from 0,0.
6. **Story boss spots:** suggest coordinates for the Orc War Camp (open, fairly flat, 3,000 to 4,500 out), the Catacombs (ring 2, dark or swampy) and Frostmaw (low snowy land, 10,000 to 15,000). Coordinates only, place nothing.
7. **Proof** in a fresh world: `/locate structure` for 2 structures per ring, village in ring 1, locks and spawn still work, Done without new errors.
8. `pack/WORLDGEN.md` updated (max 60 lines): final values, seed, climate, how to recreate the world on the live server. Delete `server/world-21116`, `server/world-21116-run2b` and `server/world-climate-3373`, keep `server/world-s04`.

## Rules
- **60 minutes per run**, by the clock (`date`). At the limit stop, shut down your servers, report what is missing. One server at a time, at most 3 config variants.
- Never delete `server/world-s04`. No other mods. If one breaks the pack, report it, don't swap it.
- If port 25565 is in use, the user runs the server: don't stop it. Don't commit or push.

## Done when
The user passes the checklist in a fresh world. Then: **worldgen frozen**.
