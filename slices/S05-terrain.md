# S05 Terrain mods: findings (2026-12-12)
Extracted by the manager from a stopped researcher run. Measured means: our server mods plus the terrain mod, one seed, local PC, 2,601 chunks with Chunky. One seed only, so distances are examples.

| Setup | Version | Needs | Pregen 2,601 chunks | Ancient Forest | Our structures found |
|---|---|---|---|---|---|
| Terralith | 2.6.2 (NeoForge) | Lithostitched | 44 s | 326 blocks | WDA, IDAS, Cataclysm, village: yes |
| Tectonic | 3.0.28 | Apollib | 53 s | 659 blocks | yes |
| Terralith + Tectonic | same | both | 69 s | 357 blocks | yes |
| Biomes O' Plenty | 21.1.0.14, beta only | GlitchCore, TerraBlender | 37 s | 404 blocks | yes |
| Oh The Biomes We've Gone | 2.6.4 | several libraries | 46 s | 724 blocks | yes |
| Regions Unexplored | 0.6.3 | Lithostitched | not finished | not checked | not checked |
| Lithosphere, Geophilic, WWOO | 1.9, 3.7, 2.6.7 | WWOO: Cristel Lib | not tested | not checked | not checked |

No run without a terrain mod was finished, so the extra cost against vanilla is unknown.

## Confirmed
- Every tested setup reached "Done". Tensura's biomes (Ancient Forest, Barren Land, Miasmic Plains) still generated in all five.
- Terralith and the mod version of Tectonic are officially compatible (both mod pages).
- Terralith: about 95 new biomes, vanilla blocks only, no new items. It fills vanilla `has_structure` tags.
- Tectonic 3: continents thousands to tens of thousands of blocks wide, deeper oceans, huge mountains (mod page).
- Antique Atlas guesses tiles for unknown biomes from their tags. A Terralith tile pack exists (`antiqueatlas-terralith`), with known wrong tiles.

## Only reported or estimated
- Distant Horizons with Terralith: one user reported heavy TPS lag, others only slower LOD generation. Check in the user test.
- Pregeneration of 18,000 x 18,000 blocks at the measured speed: Terralith about 6 h, with Tectonic about 9 h. The host may differ.
- Biomes O' Plenty and Biomes We've Gone add wood sets and items (recipes, EMI, Create compatibility not checked).

## Not checked
Share of ocean in ring 1, Terralith's own structures in the ring table, client FPS.
