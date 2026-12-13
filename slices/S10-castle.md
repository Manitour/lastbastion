# S10 Castle (the user builds, from 2026-12-13)
Goal: the starting castle at 0,0 with every launch room (`docs/DESIGN.md` section 9). It may look unfinished: it is the last refuge and grows with every chapter.

## Where to build
1. Prism → "Last Bastion" → Play → Singleplayer → Create New World. Name `LB-Castle`, Creative, Allow Commands on, seed `3931107`.
2. `/tp 0 120 0`, then `/gamerule doDaylightCycle false` and `/gamerule doMobSpawning false`.
3. Stay inside 400 blocks of 0,0: no structures spawn there, and exactly this part is copied into the live world later (4 region files, -512 to 511).
4. Copy the folder `saves/LB-Castle` every evening. No heavy machines, no items in chests.

## Shape: one keep plus a small walled town
Walls about 120 x 120 (fit them to the island), one gate with a bridge, the keep on the highest spot, four separate buildings below it. One big building gets dark, confusing and laggy; a full city is not doable in a week.
**Look:** foot of deepslate and stone bricks, walls of pale stone, roofs of copper (waxed, half of them oxidized), spruce beams, brass only where the old machine shows. Scaffolding, patched walls and tents of refugees tell the story and save work.

| Order | Place | Size inside | Must have |
|---|---|---|---|
| 1 | Heart plaza | 40 x 40, open sky | City heart (large brass and crystal core) in the middle, flat ground, no water or holes: the launch defense with 10+ players happens here |
| 2 | Conscription Hall (gate side) | 20 x 15 | Spawn point, rules wall, one door to the town that can be closed |
| 3 | Memory Heart | round, 30 wide, 10 high | Small copy of the heart, empty floor for three waves |
| 4 | Forge Hall | 25 x 15 | Places for 4 reforging, 4 salvaging, 4 gem cutting and 4 augmenting tables, big chimney |
| 5 | War Room (keep, ground floor) | 20 x 20 | Map table, sign wall for ring status and depot counter |
| 6 | Station outside the wall | 3 tracks, 40 long | Room for trains, depot chest beside the track with space for funnels |
| 7 | Hall of Relics (keep, first floor) | 25 x 12 | 7 niches with signs, 3 used at launch |
| 8 | The Rusty Flagon | 15 x 12 | Bar, 3 card tables |
| 9 | Market square | 8 stalls of 5 x 5 | Only if time allows |

Leave 4 or 5 empty plots (ruins, tents) for later: appraiser, Quartermaster, homes, airship dock.

## Rules of thumb
- Streets 5 wide, doors 3 wide, ceilings 5 or higher: large Tensura races must fit. No jump puzzles on the way to any room.
- From the spawn, the player should see the keep and the plaza at once. Every room has a sign and its own landmark (chimney, banner, bell).
- Waterfall with 3 to 5 water wheels on the keep side. Fewer than about 10 moving Create machines in total, few item frames and armor stands: everybody stands here at the same time.
- Light everything. Build outside shells first, rooms second, decoration last.

## Dates
Dec 14 outlines in wool, coordinates to the manager · Dec 17 walls, plaza, Conscription Hall · Dec 19 rooms 3 to 6 · Dec 20 rest, walkthrough.
Protected area (user, 2026-12-13): X -111 to 175, Z -415 to 79. Coordinates needed: spawn point, rules wall, centre of the plaza and of the Memory Heart (S08), depot chest and sign (S06).

## Done when
The user walks from the spawn to every room without help, and the manager has all coordinates.

## Set the places (S08 commands, admin, on the server that holds the real castle)
`/lb hall spawn` (stand there, look the way new players should look) · `/lb hall area <x1 y1 z1> <x2 y2 z2>` (must contain the spawn) · `/lb hall board` (look at the middle of a wall, panel about 8 x 3) · `/lb hall button`, `/lb heart button` (look at the button) · `/lb heart center`, `/lb plaza center` (stand there) · check with `/lb hall`
