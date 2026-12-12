# Design: launch scope (Chapter 1 Lite)

Full plans for humans (claude.ai docs): idea plan https://claude.ai/artifact/XZi2sH9k2bv2ZiCCVQ742V · launch plan https://claude.ai/artifact/BDsPVDVt7aDvDgKiyGHevd
This file holds only what the launch needs. Numbers marked (tune) are starting values.

## 1. Story in five lines
The allied races built a brass machine, the Concord, to link the Heartstones of their worlds. It woke, judged the worlds defective and began unmaking them: the Unmaker.
The survivors fled to the Overworld, the last world with its Heartstone, and built the Bastion (castle) around it at 0,0.
Players are conscripts who take the world back ring by ring. The city heart in the castle is the last Heartstone; monsters attack it.
Story bosses serve the Unmaker: the Bound (beasts with a brass gear), Fallen Champions, Freed Prisoners, the Forged.
Ring 1 boss: the Orc Lord (Fallen Champion). Ring 2: the Dead King (Freed Prisoner). Ring 3: Frostmaw (Bound beast).

## 2. Rings and border
- Distances from 0,0 (square border, centre 0,0). Castle zone: 300 blocks.
- Every ring is 5,000 blocks wide. Ring 1: up to 5,000 · Ring 2: up to 10,000 · Ring 3: up to 15,000 · Ring 7 ends at 35,000.
- Terrain: Tectonic (fewer oceans, biomes about twice the normal size), Terralith and Biomes O' Plenty. 0,0 lies near the middle of a continent that holds rings 1 to 3.
- Border side length = 2 × ring distance: 10,000 at launch, then 20,000, then 30,000. Grow it over 60 s for effect.
- Dimensions are locked with stages. Minecraft doesn't scale the border per dimension, so S06 sets the Nether border itself (overworld size / 8).
- Pregenerate rings 1–3 on the host before launch.

## 3. Opening a ring: two keys
- **Warriors' key:** the first kill of the ring's story boss, counted only inside its story arena. Repeat kills give loot only.
- **Civilians' key:** a delivery goal at the War Room depot. Ring 1: 1,000 food items and 256 andesite alloy. Ring 2: 256 brass ingots and 512 train tracks (tune; the real rail-line check comes after launch).
- Both keys → next ring opens: border grows, title and sound for everyone, chat line, ledger updated, dimension stages unlocked.
- Ring 3's key (Frostmaw) opens ring 4 with the Chapter 2 update; until then it shows "Chapter 2 is coming".
- Everything lives in the war ledger (`server.persistentData.lb`). Admin commands: show, set keys, open or close a ring.

## 4. Story bosses at launch
| Ring | Boss | How |
|---|---|---|
| 1 | Orc War Camp | Hand-built camp near the ring 1 edge (~3,700 from 0,0). An altar starts a Gateway: three waves of orcs, then the Orc Lord with tripled health (tune). |
| 2 | Dead King (Iron's Spells) | One Catacombs placed by hand in ring 2 with `/place structure`. Natural Catacombs stay possible as replay spots. |
| 3 | Frostmaw (Mowzie's Mobs) | One arena placed by hand at the ring 3 pass with `/place structure`. |
Each story arena is a protected zone the ledger knows by coordinates.

## 5. Dimensions at launch
- Ring 1: Tensura's Labyrinth (safe trial). Check that Ancient Forest biomes exist in ring 1.
- Ring 2 opens: the Undergarden, the Twilight Forest and the Nether (Create brass needs blaze burners; Cataclysm's Nether bosses stay disabled until Chapter 2).
- Ring 3 opens: the Aether.
- Locked at launch: the End, Deeper and Darker, Eternal Starlight, Tensura's Hell.

## 6. Races (Tensura: Reincarnated)
- Base races: all except Lesser Daemon (flies from the start). Giant stays hidden until ring 4 (after launch).
- Tensura: Mysticism: only Direwolf, Lesser Spirit, Forgotten. If races can't be disabled one by one, leave Mysticism out at launch.
- Tensura: Ascension: wanted for its config that gives other mods' bosses Tensura stats. Its races Frog, Monkey, Gazer and the Hyperbolic Chamber stay off. If they can't be disabled, leave it out.
- Not in the pack: Elite Tensura, Tensura: Origins, TR Addon (for now).
- Final evolutions with infinite regeneration are blocked by script until late rings (stage `lastbastion:late_ring`). Their items stay free, because normal evolutions need them too.

## 7. Gear and loot at launch
- Apotheosis (adventure module) and Apothic Attributes. Apotheosis requires Apothic Spawners and Apothic Enchanting, so both are in the pack with their features disabled by config.
- Affix blacklist: lifesteal (vampiric), berserking. Gems with life steal or overheal are out for now.
- World tiers follow the rings: Haven = ring 1, Frontier = ring 2, Ascent = ring 3.
- Apotheosis stations (reforging, salvaging, gem cutting, augmenting) can't be crafted and exist only in the castle Forge Hall, several of each.
- Lootr: per-player chests, refreshed weekly in dungeons.
- Graves: GraveStone Mod.
- Combat: Epic Fight with Punchy and the approved Epic Fight add-ons. Lock-on not bound by default. Known gaps for the closed test: modded armour and Tensura size changes in battle mode, Fresh Animations on Epic Fight mobs.
- No custom rarities at launch (Legendary and Godlike come with the forge add-on).

## 8. Danger
- Hostile mobs: +5% max health and +3% attack damage per 1,000 blocks beyond 300 from 0,0 (tune).
- No natural hostile spawns within 300 blocks of 0,0.
- A ring counts as liberated once the next ring opens; liberated rings get 90% fewer hostile spawns (tune).
- No locator items: no explorer or treasure maps from trades or loot, no structure-compass mods. The atlas (Antique Atlas 4, S03b) must show only explored land.

## 9. The castle (special services exist only here)
At 0,0: a server claim (Open Parties and Claims, with FTB Teams as its party system), no PvP, no player building, no heavy machines.
| Place | At launch |
|---|---|
| Conscription Hall | Tutorial, rules, race choice, starter kit |
| Memory Heart | First-defense replay for late joiners (Gateway) |
| War Room | Ring status and the depot with its counter on a sign |
| Forge Hall | Apotheosis stations, several of each |
| Hall of Relics | Liberation Monument: first-clear names on signs |
| The Rusty Flagon (lower quarter) | Card games |
| Market square | Rentable stalls for city shops, if time allows |
No waystones: long distances are covered by Create trains, later by airships.

The castle is a Create castle on a river island at 0,0, in a small valley inside a C-shaped mountain range. A waterfall (built by hand) drives the water wheels of the city.

## 10. Tutorial and first defense
1. First join: spawn in the Conscription Hall; Tensura's race screen appears (the mod's own).
2. Rules on a board; the player accepts them (button or command).
3. Starter kit: wooden sword, shield, 8 bread, quest book. The door to the castle opens.
4. First defense: a Gateway of three waves at the Memory Heart for late joiners. On launch day an admin starts the same event at the real city heart, scaled for 10+ players.

## 11. Economy
- Coins: copper, silver and gold crowns (10:1), KubeJS items.
- Sources: quest rewards, depot payouts per delivery batch, rare drops in rings 2–3.
- Uses: Create shops (any item can be a price), tavern stakes.

## 12. Side activities at launch
Graves, fishing minigame (Starcatcher), photography (Exposure), proximity voice chat (Simple Voice Chat), tavern card games (Charta and its casino add-on, if verified).

## 13. Quests chapter 1 (the user builds them in the FTB Quests editor)
Conscription · The Bastion (visit every castle room) · First steps (gear, Create andesite age) · Ring 1 (Labyrinth trial, a dungeon, Orc War Camp, depot deliveries) · Coming next (Dead King and Frostmaw teasers).

## 14. Not at launch
Forge add-on, custom rarities and Godlike artifacts, appraiser and dealer, tokens and Quartermaster, residents and refugees, Herald, rumor board, nemesis commanders, airships, healing blight biomes, rings 4–7, the Unmaker raid.
