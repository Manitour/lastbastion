# World generation (S05)
Not frozen yet: the user still judges the terrain, then come the seed and the proof in a fresh world.

## Seed
Open. Wanted: land at 0,0 without ocean or high mountains within 300; Ancient Forest, a village and the Labyrinth entrance within 3,000; snow between 6,000 and 9,000.
One command tests a seed and keeps the world as `server/world-<seed>`:
`powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1 -World world-<seed> -Seed <seed> -Commands "locate biome tensura:ancient_forest; locate structure #minecraft:village; locate structure tensura:labyrinth/labyrinth_tree"`

## Terrain (S05 run 2b, for the user test; not frozen)
Tectonic, Terralith, Biomes O' Plenty. Test seed `21116`: 90.5% connected land within 15,000, ground y 73 at 0,0, peak y 267 at 0 -160.
`config/tectonic.json` (run 2 in brackets): `ocean_offset` -0.33 (-0.3), `ridge_scale` 0.32 (0.25), `flat_terrain_skew` 0.2 (0.1), temperature and vegetation scale 0.15 (0.12). Same as run 2: `continents_scale` 0.04, `erosion_scale` 0.2, `vertical_scale` 1.25, `elevation_boost` 0.2, `max_y` 384. `config/terrablender.toml`: `overworld_region_size` 4 (5).
A scale only changes how often something comes, not its share of the land. The shares come from 13 files in `kubejs/data/tectonic`, written by `node tools/seed-sampler/terrain-data.js` (knobs explained inside). They win over Tectonic and Terralith (`/lbres` shows "KubeJS File Resource Pack"). Check them after a Tectonic update.
- Rivers: more of them, same width. Lakes between the hills, larger ponds in the wetlands.
- Rolling hills in every climate except hot desert low land. Mountain belts about 9% narrower, same heights.
- Plateau step over 0.28 of the ridge noise (was 0.1), tiers over 0.35 (was 0.15), border between plateau and low land 2.5 times as wide.

| Seeds 1 to 200, land within 5,000 | Run 2 | Run 2b |
|---|---|---|
| Rivers / lakes and wetland | 9.3% / 3.6% | 12.7% / 5.3% |
| Water met on a straight line, per 1,000 blocks | 1.5 | 1.9 |
| Mountain belts / above y 130 | 36.1% / 29.9% | 33.1% / 27.1% |
| Flat (6 blocks or less within 40) / rolling hills | 21.2% / 22.6% | 11.2% / 30.8% |
| Plateau region / plateau above y 95 | 27.8% / 8.0% | 24.3% / 6.5% |
| Plateau rise over 16 blocks: steepest 5% / 1% / highest | 22 / 37 / 108 | 14 / 23 / 59 |
| Highest point per seed, middle / highest | 334 / 367 | 332 / 367 |
| Seeds with 85% connected land within 15,000 (2,000 seeds) | 4.2% | 3.8% |
| Straight walk through one biome, mean (seed 21116) | 259 | 220 |

Tectonic makes sea along closed lines between continents, so only a small `continents_scale` puts rings 1 to 3 on one continent. Above an `ocean_offset` of -0.45 there are no deep oceans, so no Terralith Skylands and no Tectonic islands.
Seed sampler (local, not in the pack): `bash tools/seed-sampler/build.sh`, then `tools/server-check.ps1 -World world-tmp -Seed 21116 -Commands "lbsample cfg cfg 1 200; lbstat 1 200; lbmap <name> 10"`. Maps land in `exports/maps/`. Other commands are explained in the source. `tools/sync-server.ps1` removes it.

Climate (run 2d, seed 3931107): `kubejs/data/tectonic/.../__constants/noise/temperature.json` and `vegetation.json` use own noises `lastbastion:temperature_<n>` and `vegetation_<n>` (in the pack: 3373). Another n in both files and file names gives another climate on the same land. Search: `lbclimate search 1 60` on a pack without these 4 files; check: `lbclimate map <name>`.

## Structures per ring
Source: `tools/structure-rings.txt` (all 269 structures). `tools/structure-rings.ps1` turns it into `config/structurify.json`; with `-Check` it lists structures of new mods that are not in the table.
Distances are square, like the border. Each ring starts 130 blocks late, because a structure can reach back. A structure without a line starts at ring 1.

| Start | Overworld | Nether | What |
|---|---|---|---|
| Castle zone | 0 to 560 | | nothing (free up to 400, structures included) |
| Ring 1 | 560 | 70 | Villages (vanilla, goblin, dwarf, lizardmen), vanilla basics, trial chambers, Ancient Forest trees, Labyrinth entrance, small Dungeons Arise and IDAS buildings, Tensura wizard towers, Iron's mangrove hut, mountain and pyromancer tower, Apotheosis towers. Nether: fortress, bastion, IDAS camps |
| Ring 2 | 3,130 | 505 | Iron's Catacombs (Dead King), Evoker Fort, icebreaker; Wroughtnaut, Umvuthi, Sculptor; mansion, monument, stronghold; orc village (has an Orc Lord), spider and ant nests; galleon; medium Dungeons Arise; IDAS castle, mines, pyramid, manor, tinkers. Nether: battleground, ancient portal |
| Ring 3 | 6,130 | 880 | Frostmaw, ice spider den, ancient city (Warden); Dungeons Arise: foundry, 3 heavenly ships, Keep Kayra, Kisegi, mechanical nest, plague asylum, Shiraz; IDAS: museum, labyrinth, nexus, pillager fortress, ruins of the deep. Nether: necromancer's spire |
| Ring 4 | 9,130 | 1,255 | all of Cataclysm, Bosses of Mass Destruction and Bosses'Rise; Charybdis; halo tower; portals to Hell and the Elemental Realm. Nether: Ignis, Netherite Monstrosity, Nether Gauntlet, Underworld Knight, Iron's citadel |
| No limit | | | Twilight Forest, Aether, Undergarden, End and Hell structures: their dimension is locked as a whole |
| Off | | | IDAS Archmages Tower, Dread Citadel, Siren's Cove (need Ars Nouveau or Ice and Fire), Supplementaries road signs |

**For S06:** Minecraft does not scale the border. With a border of 12,000 the Nether is open up to 6,000 Nether blocks, so the ring 4 Nether bosses at 1,255 are in reach. S06 must set the Nether border itself (overworld size / 8), after every change of the overworld border.

## Dimension locks (ProgressiveStages, `config/progressivestages/stages`)
Message: "This dimension is sealed. It opens with: Ring 2". Scope is the whole server: one grant opens it for everybody. Creative mode bypasses the lock.

| Stage | Dimensions |
|---|---|
| open | Overworld, Tensura's Labyrinth |
| `lastbastion:ring_2` | Nether, Twilight Forest, Undergarden |
| `lastbastion:ring_3` | Aether |
| `lastbastion:later_chapters` (nobody gets it) | End, Tensura Hell and boss_area (Gazel fight, admin command), Hyperbolic Chamber, Mysticism Elemental Realm and Kamui, Iron's Pocket Dimension |

## Removed locators (`kubejs/server_scripts/lb/s05_no_locators.js`)
- Search tags emptied: vanilla explorer, treasure and village maps, Tensura dwarf maps, Dungeons Arise maps, Cataclysm eyes, soul star, void lily, Quark soul bead, Wayward Compass, road signs, dolphins.
- Maps, quills and soul beads taken out of 22 loot tables. No recipe for Cataclysm eyes, Wayward Compass and Iron's furled maps. Iron's wizards don't sell furled maps, and furled maps don't open.
- Config: Quark Pathfinder's Quill off; Supplementaries adventurer maps, quills and road signs off.
- Still works: ender eyes, Twilight Forest magic map, soul star on the Night Lich's altar, lodestone and recovery compass.
- Consequence: buried treasure (Heart of the Sea) is only found by luck.

## Spawn and IDAS
- `s05_world_spawn.js` sets the world spawn to the surface at 0,0 with spawn radius 0, once per world (`server.persistentData.lb.spawn_set`).
- 10 IDAS loot tables with items of missing mods are repaired in `kubejs/data/idas/`. The normal game only uses them with those mods installed.

## Live server (S12)
Copy `config/` and `kubejs/` of the pack before the first start, set `level-seed`, and check the log for "World spawn set to 0" and "Loaded 4 stage definitions".
A new mod: run `tools/structure-rings.ps1 -Check`, add its dimensions to a stage, and search it for maps and compasses.
