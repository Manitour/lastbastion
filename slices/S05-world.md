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

## Run 3: world rules and seed (builder, only after the user likes the terrain)
1. Ring width 5,000. First ring distances: 400, 5,000, 10,000, 15,000. Nether divided by 8, ring 4 from 1,875. Sorting stays. Add the structures of the new mods (`-Check`).
2. Tensura warp pads: no recipe, no loot, none in the world. In a village structure, replace only the pad. Iron's Pocket Dimension: unlocked.
3. Check the three new mods for locators.
4. Seed search, as fast as possible: compiled Java on all CPU cores but two, cheapest test first, stop a seed at its first failed must-have, finer grid only for survivors, results saved so that it can run for hours in the background. Stages: continent shape, terrain at 0,0, biomes, structures, real worlds for the best 3.
   - **Must (user):** rings 1 to 3 on one continent: the land connected to 0,0 covers at least 85% of the area within 15,000 (bays and lakes are fine, no ring is cut off by sea). Fortress at 0,0 as described in run 2c (river island in a small valley inside a C-shaped mountain range).
   - **Must (bosses and progress):** open, fairly flat land between 3,000 and 4,500 (Orc War Camp); a snowy biome between 10,000 and 15,000 (Frostmaw); Ancient Forest, a village and the Labyrinth entrance within 5,000.
   - **Nice:** a river or lake at the foot of the mountain, a dark or swampy biome in ring 2 (Catacombs), a coast shortly after 15,000. The waterfall itself is built by hand.
5. Proof with `/locate structure` for 2 structures per ring, `pack/WORLDGEN.md` updated (max 60 lines).

## Rules
- **60 minutes per run**, by the clock (`date`). At the limit stop, shut down your servers, report what is missing. One server at a time, at most 3 config variants.
- Never delete `server/world-s04`. No other mods. If one breaks the pack, report it, don't swap it.
- If port 25565 is in use, the user runs the server: don't stop it. Don't commit or push.

## Done when
The user passes the checklist in a fresh world and has picked the seed. Then: **worldgen frozen**.
