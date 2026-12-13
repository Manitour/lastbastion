# World generation (S05)
**Frozen since 2026-12-13.** Don't change anything described here. Don't change any file named here after that.

## Final values
- Seed `3931107` (`tools/sync-server.ps1` puts it into `server/server.properties`). The castle island is at 0,0. Ring width 5,000.
- Climate `3373` (lavender): `kubejs/data/tectonic/worldgen/density_function/__constants/noise/temperature.json` and `vegetation.json` use the noises `lastbastion:temperature_3373` and `vegetation_3373`.
- Terrain: `config/tectonic.json`, `config/terrablender.toml` and 13 files in `kubejs/data/tectonic`, written by `node tools/seed-sampler/terrain-data.js` (knobs explained inside).
- Structures: `config/structurify.json` (from `tools/structure-rings.txt`) and `kubejs/data/*/worldgen/structure_set` (from `tools/structure-sets.js`).

## Create the world on the live server (S12)
1. Copy `config/` and `kubejs/` of the pack. Set `level-seed=3931107`. Delete the old world folder. Start.
2. The log must show "World spawn set to 0", "Loaded 4 stage definitions", "Enabled structure overlap prevention" and "Changed settings of 268 structures".
3. Let a new world run a few minutes before the first stop. The hang at "Saving worlds" did not come back in 7 stops of 4 new worlds (1 to 14 s), also not right after the Labyrinth was placed. If it hangs, end the process: a world that was killed while it built chunks loaded again without errors.
4. Pregenerate in one go without a restart. Structurify remembers the places of buildings only until the server stops, so buildings on both sides of a restart can still touch.

## Structures per ring
Source: `tools/structure-rings.txt` (all 297 structures). `tools/structure-rings.ps1` writes `config/structurify.json`; with `-Check` it lists structures of new mods that have no line.
Distances are square, like the border. Each ring starts 130 blocks late, because a structure can reach back.

| Start | Overworld | Nether | What |
|---|---|---|---|
| Castle zone | 0 to 560 | | nothing (free up to 400, structures included) |
| Ring 1 | 560 | 70 | all villages except orcs, vanilla basics, small Dungeons Arise, IDAS and Terralith buildings, wizard towers, Apotheosis towers. Nether: fortress, bastion |
| Ring 2 | 5,130 | 755 | Catacombs (Dead King), Evoker Fort, Wroughtnaut, Umvuthi, Sculptor, mansion, orc village, nests, Terralith mage towers, spire and frosted dungeon. Nether: battleground |
| Ring 3 | 10,130 | 1,380 | Frostmaw, ice spider den, ancient city, the largest Dungeons Arise and IDAS buildings. Nether: necromancer's spire |
| Ring 4 | 15,130 | 2,005 | Cataclysm, Bosses of Mass Destruction, Bosses'Rise, Charybdis, portals to Hell and the Elemental Realm. Nether: all boss arenas |
| Off | | | 5 warp pad ruins, 3 IDAS buildings that need missing mods, road signs |

**For S06:** Minecraft does not scale the border, so S06 must set the Nether border itself (overworld size / 8) after every change. Ring 4 starts at 1,875 Nether blocks.

## Overlap and ground
- Structurify keeps structures apart (claims of 16 blocks, padding 1) (not mineshafts, buried treasure, strongholds, Ancient Forest trees and other dimensions). Underground structures have padding 0 (`pad` lines), so they block the surface only where they really are. The first one generated wins.
- So that large ones win, 17 sets of small buildings (and the underground ones of Terralith) avoid the places of villages and large buildings (`tools/structure-sets.js`, tag `lastbastion:large`) on a tighter grid. Never let two sets avoid each other: chunk generation then hangs. The script checks this. No two sets share spacing and salt.
- 166 surface structures need fairly flat and dry ground (`flat` lines: 8 to 64 blocks of difference). A failed place gets two more tries in its grid cell (`tries` lines). The share of wet spots may be very small: one corner in a pond removed the illager fort, so it has a `wet` line.
- Measured before and after: ring 1 (2,000 from 1000 1000) 59 and 54 surface structures, 2 and 0 overlapping pairs; ring 2 (1,600 from 6000 -1500) 57 and 43, 5 and 0; ring 3 (1,600 from 11000 1000) 48 and 38, 1 and 0. Ring 1 sample: 5 dwarf villages, a monastery, an illager campsite, no vanilla village.
- Air under finished buildings in ring 2 (floor columns with more than 1 block): evoker fort 6996 -1294 13 % (worst 15), forest den 7376 -1264 28 % (worst 8), fortified village 7396 -576 9 % (worst 10). None under the enchanting tower, bathhouse, pillager camp and illager fort: the game fills them.

## Dimension locks (`config/progressivestages/stages`)
Message: "This dimension is sealed. It opens with: Ring 2". One grant opens it for everybody. Creative mode bypasses the lock.
- Open: Overworld, Tensura's Labyrinth, Iron's Pocket Dimension. `lastbastion:ring_2`: Nether, Twilight Forest, Undergarden. `lastbastion:ring_3`: Aether.
- `lastbastion:later_chapters` (nobody gets it): End, Tensura Hell and boss_area (Gazel), Hyperbolic Chamber, Elemental Realm, Kamui.

## Removed
- **Locators** (`s05_no_locators.js`): search tags emptied, maps, quills and soul beads out of 22 loot tables, no recipes for Cataclysm eyes, Wayward Compass and furled maps. Terralith, Tectonic and Biomes O' Plenty have none: their cartographer chests hold only empty maps and normal compasses. Still works: ender eyes, Twilight Forest map, lodestone and recovery compass.
- **Warp pads** (`s05_warp_pads.js`): no recipes, ruins off, and the dwarf village tower (`kubejs/data/tensura/structure`) has stone slabs instead of the pad. Left: the exit pads in Gazel's arena, in the locked dimension `tensura:boss_area`.
- 10 IDAS loot tables with items of missing mods are repaired in `kubejs/data/idas/`.

## Story places (coordinates only, nothing is placed)
- Labyrinth entrance, ring 1: `/place structure tensura:labyrinth/labyrinth_tree -1800 82 -1848` (Ancient Forest). Its portal leads to the Labyrinth.
- Second entrance, natural: a small portal in an Ancient Forest tree at -1671 78 -1511 (a pig that stepped in came out in the Labyrinth). The other predicted one (-1572 79 -1574) has no portal block.
- Orc War Camp: 4044 108 (forested field, y 68 to 72, no structures near).
- Catacombs: -5912 1384 (marsh and swamp, y 70 to 95, only a mineshaft and a cottage near). `/place` worked there at y 0.
- Frostmaw: 12440 -6856 (snowy coniferous forest, y 64 to 66), second choice 12440 -5128 (cold desert). `/place` worked at both, but failed at 11480 1112.

## Seed sampler (local, not in the pack)
`bash tools/seed-sampler/build.sh`, then start a test world. `lbspot` finds building sites, `lbportal` Labyrinth trees, `lbstruct` counts overlaps and gaps (before the game fills the ground), `lbbase` measures the air left under a finished building, `lbwhy` shows why a place of a structure set stays empty, `lbfind` finds a block, `lbclimate map` and `lbmap` draw maps into `exports/maps/`. `tools/sync-server.ps1` removes it.
A new mod: run `tools/structure-rings.ps1 -Check`, add its dimensions to a stage, and search it for maps and compasses.
