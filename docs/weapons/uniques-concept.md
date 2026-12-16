# Unique weapons: concept (draft for Gustav, 2026-12-16)

## The idea in 3 lines
Cut forging down to the bone: no modular parts, no rarity tiers, no generator. Keep the Bastion Forge Table (+N grinding) and Apotheosis.
About 20 hand-made unique weapons, one model each, mid to late game. Each is crafted from what a boss left behind, or tied to a moment in the story.
The 16 reference videos set the bar. Pure fantasy is allowed: coloured blades, glow, smoke, crystal, bone, machine.

## What the 16 references actually do (frame by frame, 8 angles each)
- **The blade is paper.** Edge-on (frames 2 and 6) almost every blade nearly disappears: a flat plane with a 1 px core. The 3D volume lives in the hilt and guard.
- **One idea per weapon.** Machine hilt that smokes (1), cracked crown (2), frost spray (4), chainsaw teeth (6), crystal spire (7), lava core between gold plates (12), bone and blood (13), aura spraying off the edge (15), double-ended blade (16).
- **The silhouette carries it.** You can name each one from its outline alone. Detail is big pixels, not noise.
- **Colour:** one dominant hue + one accent + dark steel. Coloured blades are normal (red, ice, teal, gold-lava). Glow is pixels outside the edge, not a stripe on it.
- **Restraint exists too:** 3 and 8 are almost plain. A few of ours may be quiet.
- Ref 10 is basically a famous game's sword: we take nothing from it. No weapon copies a reference; we take traits only.

## Build rules (reset; old PARTGEN rules no longer apply)
1. One hand-built Blockbench model per weapon (desktop + headless MCP). No generator, no shared parts, no tiers.
2. Pixel size like vanilla (16 px per block). Weapons are heroic: 1.5 to 2.5 blocks long.
3. Blade = flat plane + thin core. Spend the cubes on the hilt, guard and pommel.
4. Each weapon gets one identity idea, written in one sentence before modelling.
5. Glow = fullbright pixels in the model (NeoForge per-element light, no shader) + animated texture where it helps. Smoke and sparks = one small held-item particle hook in our mod (data-driven list).
6. Process per weapon: 3 front-view silhouette sketches → you pick → model → you review in your Blockbench → in game. You approve every step; no judges.

## How you get them
- **Crafting:** the vanilla smithing table in the Forge Hall. Template slot = the boss trophy (a new item dropped once per player by the boss), base = a material weapon, addition = a rare material. Pure datapack, no new block.
- **Upgrading:** the Bastion Forge Table (+N), unchanged. Apotheosis gems in sockets (check).
- **Behaviour (all data, no new combat code):** Better Combat move set per weapon (sword, rapier, katana, claymore, heavy axe, glaive, twin blade); one passive from Apothic Attributes (cold or fire damage, armour shred, current-HP damage; no life steal); one active = an Iron's Spells spell stored on the weapon (check that a stored spell casts from a sword in 1.21.1).

## Roster (names are placeholders)
| # | Weapon | Source | Opens | Identity idea (ref) | Move set |
|---|---|---|---|---|---|
| 1 | Bastion Oath | quest: ring 1 opened | R1 | founders' longsword, carved gold guard, oath engraved in the fuller; the quiet one (3) | sword |
| 2 | Gutspite | Orc Lord | R1 | black war cleaver, teeth on the spine, tally scratches (6) | heavy axe |
| 3 | Gravecrown | Dead King | R2 | bone-to-blood needle rapier, guard = his cracked crown (2) | rapier |
| 4 | Concord Engine-Blade | Bound beasts' brass gears + Create brass | R2 | curved blade on a brass engine hilt that puffs smoke (1) | katana |
| 5 | Hydra's Fork | Hydra (Twilight) | R2 | double-ended blade, red crackle at both tips (16) | twin blade |
| 6 | Lichglass | Lich (Twilight) | R2 | long pale nodachi with a notch, frost-blue runes (8) | katana |
| 7 | Wroughtnaut's Ruin | Ferrous Wroughtnaut (the Forged) | R2 | riveted iron greataxe, head cut from his helm, steam vents | heavy axe |
| 8 | Winter's Maw | Frostmaw | R3 | ice blade with frost spray, white fur guard, his red eye as gem (4) | claymore |
| 9 | Sunbrand | Sun Spirit (Aether) | R3 | gold plates around a flowing lava core (12) | claymore |
| 10 | Valkyrie's Verdict | Valkyrie Queen (Aether) | R3 | white-gold winged glaive | glaive |
| 11 | Heartstone Splinter | story: shard of a dead world's Heartstone | R3 | teal crystal spire with a huge crystal guard (7) | sword |
| 12 | Harbinger's Writ | Harbinger (Cataclysm) | Ch2 | asymmetric machine blade, heat-gradient edge, knuckle guard (9) | sword |
| 13 | Echo of the Deep | Warden | Ch2 | dark steel, teal aura spraying off both edges (15) | claymore |
| 14 | Maledictus' Grief | Maledictus (Cataclysm) | Ch2 | jagged bone and blood blade, wrapped grip (13) | sword |
| 15 | Remnant Glass | Ancient Remnant (Cataclysm) | Ch2 | pale stone blade on a cyan rune hilt (5) | sword |
| 16 | Scarlet Thread | Scylla (Cataclysm) | Ch2 | crimson tube blade with a black needle tip, ribbon guard (14) | rapier |
| 17 | Leviathan's Tooth | Leviathan (Cataclysm) | Ch2 | abyssal curved fang, bioluminescent spots | katana |
| 18 | Monstrosity's Slag | Netherite Monstrosity | Ch2 | cooled-slag cleaver with lava cracks | heavy axe |
| 19 | Dragonbane | Ender Dragon | Ch3 | black-purple blade with drifting end motes | claymore |
| 20 | The Unmade | the Unmaker (finale) | last | obsidian broad blade, column of glowing red rune-gems, bat-wing guard (11) | claymore |

## Launch reality (launch 2026-12-26, freeze 2026-12-23)
- Bosses reachable in Chapter 1: rows 1 to 11. Rows 12 to 20 ship with later chapters.
- Honest estimate: 1 to 2 hours of AI work + one review round from you per weapon. Before the freeze: 6 to 8 weapons is realistic, all 11 is not.
- Cut list: the forging session's heat/anvil/quench/designer work and the weapon-designer branch (PARTGEN, 108 weapons) are parked, not merged.
