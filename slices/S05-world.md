# S05 World
Goal: a fresh world with grand terrain, the castle at 0,0 in the middle of a continent, structures sorted by ring, no locators, locked dimensions (`docs/DESIGN.md` sections 2, 4, 5, 8). After the final pass, worldgen is frozen.

## Run 1: done (details in `pack/WORLDGEN.md`)
269 structures sorted with Structurify, IDAS loot repaired, locators removed, dimension locks, spawn script, `tools/server-check.ps1` (`-Commands`, `-World`, `-Seed`), `tools/structure-rings.ps1` (`-Check`). Distances still use the old ring width of 3,000.

## Run 2: done (values and sampler data in `pack/WORLDGEN.md`)
Tectonic, Terralith, Biomes O' Plenty in the pack, `tools/seed-sampler/` built, test seed 21116. The user flew around.

## Run 2b: tuning (builder, now, 45 minutes)
User's verdict: mountains are right in height and jaggedness, the even ground is nice. Change:
1. **More water on land:** more rivers, plus more lakes, bays or wetlands (`ridge_scale` up, `ocean_offset` slightly down, Tectonic's wetland region). No long sea crossings inside the continent.
2. **A little fewer mountains, and less flat land:** more rolling hills in place of plains and plateaus (`erosion_scale`, `flat_terrain_skew`, region selector). Peak height and jaggedness stay.
3. **Slightly smaller biomes:** the plain at spawn filled the whole view. Temperature and vegetation scale from 0.12 to about 0.15, TerraBlender region size from 5 to 4.
4. **Plateaus rise more gently,** only plateaus, not mountains. In Tectonic's data the steep step is in `density_function/region/club/plateau_spline.json` (ridges 0.3 to 0.4 and the mirrored side) and the tiers in `region/spade/`. Override the files in `pack/kubejs/data/tectonic/...`, spread the step over about twice the distance, and confirm that the override wins over Tectonic's and Terralith's overlays.
5. **Measure, same 200 seeds, old against new:** share of rivers and lakes within 5,000, mountains, flat land, plateau area, steepest plateau slope, peak height, connected land within 15,000 (at least 2% of seeds must still reach 85%).
6. **Maps:** let the sampler draw PNG maps (10,000 x 10,000 around 0,0, height shading, water, biome colours with a legend) of seed 21116, old and new values, into `exports/maps/`.
7. `packwiz refresh`, `tools/sync-server.ps1`, boot to Done. Pick a new test seed if 21116 no longer has connected land and a mountain next to 0,0.

Then the user flies again. Repeat until he likes it.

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
