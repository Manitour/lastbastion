# World generation (S05)
Not frozen yet: the seed and the proof in a fresh world wait for the decision about a terrain mod.

## Seed
Open. Wanted: land at 0,0 without ocean or high mountains within 300; Ancient Forest, a village and the Labyrinth entrance within 3,000; snow between 6,000 and 9,000.
One command tests a seed and keeps the world as `server/world-<seed>`:
`powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1 -World world-<seed> -Seed <seed> -Commands "locate biome tensura:ancient_forest; locate structure #minecraft:village; locate structure tensura:labyrinth/labyrinth_tree"`

## Terrain (S05 run 2, for the user test; not frozen)
Tectonic, Terralith, Biomes O' Plenty. Test seed `21116`. Values in `config/tectonic.json` (changed from the default):
`ocean_offset` -0.3 (-0.8), `continents_scale` 0.04 (0.13), `erosion_scale` 0.2 (0.25), `vertical_scale` 1.25 (1.125), `elevation_boost` 0.2 (0), `max_y` 384 (320, or the peaks are cut off), temperature and vegetation scale 0.12 (0.25). `config/terrablender.toml`: `overworld_region_size` 5 (3); without it the biomes hardly grow.
Tectonic makes sea along closed lines between continents, so a sea always separates two continents. Only a small `continents_scale` puts rings 1 to 3 on one continent. Above an `ocean_offset` of -0.45 there are no deep oceans, so no Terralith Skylands and no Tectonic islands.
Seed sampler (local, not in the pack): `bash tools/seed-sampler/build.sh`, then `tools/server-check.ps1 -Commands "lbsample cfg cfg <first seed> <count>; lbhill cfg_cfg 85 900 2000 6000"`. Commands are explained in its source. `tools/sync-server.ps1` removes it from the server.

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
