# S05 World
Goal: a fresh world with grand terrain, the castle at 0,0 in the middle of a continent, structures sorted by ring, no locators, locked dimensions (`docs/DESIGN.md` sections 2, 4, 5, 8). After the final pass, worldgen is frozen.

## Run 1: done (details in `pack/WORLDGEN.md`)
269 structures sorted with Structurify, IDAS loot repaired, locators removed, dimension locks, spawn script, `tools/server-check.ps1` (`-Commands`, `-World`, `-Seed`), `tools/structure-rings.ps1` (`-Check`). Distances still use the old ring width of 3,000.

## Run 2: terrain test (builder, now)
1. **Mods** (approved by the user on 2026-12-12): Tectonic 3.0.28, Terralith 2.6.2, Biomes O' Plenty 21.1.0.14 and the libraries they require. Through packwiz, pinned, both sides, listed in `pack/MODLIST.md`. Earlier test data: `slices/S05-terrain.md`.
2. **Sampler:** a local tool, never in the pack, that judges a seed without generating chunks: build the noise for a seed (`RandomState` with the overworld noise settings of the running server) and sample continentalness on a coarse grid. Output per seed: land share within 5,000 and 15,000, distance from 0,0 to the nearest ocean. Many seeds per server start. Measure seeds per minute. Check two seeds against really generated chunks.
3. **Tectonic config** (option names from its source: `ocean_offset` default -0.8, above -0.45 no deep oceans, above -0.2 none; `continents_scale` default 0.13, higher = smaller continents and seas; temperature and vegetation scale: lower = larger biomes, preset Large Biomes 0.06; islands noise). The user wants: grand mountains, seas and bays that fit in but no long empty sailing, large biomes of about twice the normal size. Choose the values with the sampler over at least 200 seeds: on average about 70 to 80% land, sea crossings mostly under 1,500 blocks. Terralith's Skylands need deep oceans: say whether they survive.
4. **Test seed:** the best one from the sampler, with 0,0 well inside a continent.
5. `packwiz refresh`, `tools/sync-server.ps1`, boot to "Done". Check with `/locate biome` that Tensura's Ancient Forest and at least one biome each of Terralith and Biomes O' Plenty exist within 5,000. Chunky speed for 50 x 50 chunks.

## User test after run 2 (creative single player, so that Distant Horizons shows the far terrain)
Create a world with the test seed, fly around, judge water, mountains, biome size and FPS. The user can change Tectonic's values himself in its config screen. Repeat until he likes it.

## Run 3: world rules and seed (builder, only after the user likes the terrain)
1. Ring width 5,000. First ring distances: 400, 5,000, 10,000, 15,000. Nether divided by 8, ring 4 from 1,875. Sorting stays. Add the structures of the new mods (`-Check`).
2. Tensura warp pads: no recipe, no loot, none in the world. In a village structure, replace only the pad. Iron's Pocket Dimension: unlocked.
3. Check the three new mods for locators.
4. Seed search, as fast as possible: compiled Java on all CPU cores but two, cheapest test first, stop a seed at its first failed must-have, finer grid only for survivors, results saved so that it can run for hours in the background. Stages: continent shape, terrain at 0,0, biomes, structures, real worlds for the best 3.
   - **Must (user):** rings 1 to 3 on one continent: the land connected to 0,0 covers at least 85% of the area within 15,000 (bays and lakes are fine, no ring is cut off by sea). 0,0 at the foot of a mountain: within 300 blocks a steep side rises at least 100 blocks above the foot, and on the other side there is buildable ground of about 200 x 200 for the city.
   - **Must (bosses and progress):** open, fairly flat land between 3,000 and 4,500 (Orc War Camp); a snowy biome between 10,000 and 15,000 (Frostmaw); Ancient Forest, a village and the Labyrinth entrance within 5,000.
   - **Nice:** a river or lake at the foot of the mountain, a dark or swampy biome in ring 2 (Catacombs), a coast shortly after 15,000. The waterfall itself is built by hand.
5. Proof with `/locate structure` for 2 structures per ring, `pack/WORLDGEN.md` updated (max 60 lines).

## Rules
- **60 minutes per run**, by the clock (`date`). At the limit stop, shut down your servers, report what is missing. One server at a time, at most 3 config variants.
- Never delete `server/world-s04`. No other mods. If one breaks the pack, report it, don't swap it.
- If port 25565 is in use, the user runs the server: don't stop it. Don't commit or push.

## Done when
The user passes the checklist in a fresh world and has picked the seed. Then: **worldgen frozen**.
