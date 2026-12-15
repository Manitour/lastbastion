# MODLIST (S01, updated S02b 2026-12-12, S04b 2026-12-13) - Minecraft 1.21.1 NeoForge 21.1.268

Checked against the Modrinth API (loader neoforge, game version 1.21.1). S01 rows 2026-12-10; S02b rows 2026-12-12 (`tools/modrinth-check.ps1` plus direct version/dependency queries and jar `neoforge.mods.toml` reads). Version id = Modrinth version id. Side = Modrinth client/server value (req = required, opt = optional, unsup = unsupported); "pack side" is given in notes where it differs. CF = CurseForge only. Licenses are Modrinth license ids unless stated. Dependencies below are from Modrinth metadata plus the jar's own mods.toml where noted.

## Decisions for the user (still open)
1. **CurseForge-only mods** (no Modrinth NeoForge 1.21.1 build, packwiz curseforge source): FTB Library 2101.1.41, FTB Teams 2101.1.12, FTB Quests 2101.1.41, The Twilight Forest 4.8.3344. FTB Teams now also serves as the party system for Open Parties and Claims, so it stays.
2. **Tensura Mysticism / Ascension:** single races (and the Ascension Hyperbolic Chamber) cannot be disabled by any documented option (UNVERIFIED). Probably needs a KubeJS/datapack restriction or an in-game check. Accept the risk?
3. **Cataclysm (L_Ender's) is CC-BY-NC-ND-4.0.** Pack stays a reference list (launcher downloads, no bundled jar). Ask the author if the pack is monetised. Confirm.
4. **Beta builds in the pack:** Rhino, TerraBlender, Undergarden, Jade, Simple Voice Chat, Owo-lib, and new Open Parties and Claims 0.34.1, Sound Physics Remastered 1.5.5, Sinytra Connector 2.0.0-beta.17 (S03b). Accept betas? (Particle Rain is now a release, not alpha; Sound Physics newest is beta, not alpha.)
5. **Combat: decided (2026-12-13, S04b).** Better Combat and Combat Roll replace the old combat mod and its add-ons. `bettercombatpunchyfix` (1.0.1, beta) is not approved and not in the pack: only needed if the first-person weapon shows twice with shaders.
6. **Starcatcher: decided (2026-12-12).** 4.4 (RUmcTvmP) with the library versions it bundles: libtooltips 2.3.2, wds-selling-bin 1.6, fancytabsections 6.2.1. Not 5.0.
7. **Tensura Compat: Open Parties and Claims 2.0.0.0 (2026-04-01)** declares Tensura Reincarnated only as an unversioned dependency; our Tensura 2.0.1.5 (2026-11-06) is newer. No version conflict is declared, a real match is UNVERIFIED until the server boots and a claim blocks a skill.
8. **Rendering stack needs an in-game test:** Distant Horizons 3.4.1 with Iris 1.8.14-beta.1 (DH works only with shaders built for DH), EMF/ETF with Sodium 0.8.15, Fresh Animations, 3D Skin Layers and Not Enough Animations with Better Combat. No hard conflict is declared by any mod; runtime behaviour is UNVERIFIED.
9. **Better Combat weapon data (S04b).** Read on the booted server: 388 items with attack stats. Own data files: Better Combat, Tensura, Iron's Spells, Cataclysm, Bosses'Rise, Mysticism. Its fallback rules (by item id) cover the Aether, Twilight Forest, Undergarden, Mowzie's Mobs, Create and others. Added in `kubejs/data/<mod>/weapon_attributes/`: pig_slayer, stale_bread, khopesh, soul_render, the_annihilator, the_immolator, brontes, meat_shredder, creeper_shard, endersoul_hand, earthdive_spear, ringed_requiem. Left without data on purpose (normal vanilla hit): pickaxes, shovels, hoes, Quark pickarang and flamerang, Undying Tentacle, the two Tensura shields.
10. **Atlas (S03b, in pack):** Sinytra Connector (beta) runs Surveyor, Antique Atlas 4 and Antique Transport. The dedicated server boots without new errors; the client with Sodium, Iris and the old combat mod passed the user test (2026-12-12). Antique Transport stays (user, 2026-12-12), tracks, trains and stations off. Default key: comma (`pack/options.txt`), because M is also voice chat mute.

## Counts (S02b)
- Table rows in the pack (excluding S03b, S05, dev only and the not-added FTB XMod Compat row): 94 after S04b, of which 1 resource pack (Fresh Animations).
- Added by S02b: 17 lines that are still in the pack (3 player/camera, 8 atmosphere incl. ETF, 1 resource pack, 2 sound, 2 claims, Starcatcher) plus 6 libraries (Fzzy Config, Kotlin for Forge, CreativeCore, libtooltips, wd's Selling Bin, Fancy Tab Sections). ETF is counted under atmosphere as an EMF requirement.
- Removed: 9 pack entries (Removed section).
- CurseForge only: 4 (ftb-library-forge, ftb-teams-forge, ftb-quests-forge, the-twilight-forest).
- S03b: 7 rows, in the pack (3 both sides, 4 client only). Dev only: WorldEdit.
- S05 (2026-12-12): 6 rows, both sides: Tectonic, Terralith, Biomes O' Plenty, Lithostitched, Apollib, GlitchCore (back as a library).
- S04b (2026-12-13): 2 rows in, both sides: Better Combat, Combat Roll. Out: the old combat mod, its 5 add-ons and its Tensura datapack. No library was dropped: playerAnimator and Cloth Config are needed by both new mods.
- No mod without a usable 1.21.1 NeoForge build. Fresh Animations is a resource pack (no loader).

## Removed 2026-12-12
FTB Chunks, Serene Seasons (+ GlitchCore), Stardew Fishing, Xaero's Minimap, Xaero's World Map, Waystones (+ Balm), Sodium Extra. Check: no remaining mod needs GlitchCore or Balm (Modrinth dependency data for all 103 pinned/new versions and the mods.toml of all 74 server jars: only Serene Seasons required GlitchCore and only Waystones required Balm). Both libraries are dropped. Removed pw.toml files: ftb-chunks-forge, serene-seasons, glitchcore, stardew-fishing, xaeros-minimap, xaeros-world-map, waystones, balm, sodium-extra.

## Core and libraries
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Create | create | UjX6dr61 (6.0.10+mc1.21.1) | client opt / server req | Modrinth | Create Mod License |
| KubeJS | kubejs | GDXCpKlp (2101.7.2-build.381) | both opt | Modrinth | needs Rhino, Better Advanced Tooltips |
| Last Bastion Core | (own, not on Modrinth) | 1.3.0, jar in `pack/mods/` | both | `mod/` in this repo | S11c coin wallet in the inventory; hides the recipe book button and the ManasCore tab bar; forging (+N, Bastion Forge Table). Build: docs/CONVENTIONS.md. Credit: the Forge Table is a port of Master Forging by Jiji (MIT); its table, hammer and stone textures are reused, notice in `assets/lastbastion_core/LICENSE-masterforging.txt` in the jar |
| Rhino | rhino | SqkDvOLG (2101.2.8-build.91) | both opt | Modrinth | beta |
| Architectury API | architectury-api | xGfBrBzj (13.0.12+neoforge) | req/req | Modrinth | needed by FTB, Tensura Compat: OPAC (needs >=13.0.8) |
| FTB Library | ftb-library-forge | CF file 10116940 (2101.1.41) | both | CF only | https://www.curseforge.com/minecraft/mc-mods/ftb-library-forge ; ARR |
| FTB Teams | ftb-teams-forge | CF file 9434081 (2101.1.12) | both | CF only | not on Modrinth; required by FTB Quests; party system for Open Parties and Claims |
| FTB Quests | ftb-quests-forge | CF file 10134835 (2101.1.41) | both | CF only | https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge |
| ProgressiveStages | progressivestages | pdUKI7Vh (3.1.1) | req/req | Modrinth | ARR; Modrinth, not CF only |
| Gateways to Eternity | gateways-to-eternity | FNtkt80G (1.21.1-5.1.0) | req/req | Modrinth | needs Placebo, Apothic Attributes |
| Placebo | placebo | B5zbSVlT (1.21.1-9.9.4) | opt/opt | Modrinth | MIT |
| Lootr | lootr | SPOrIzX8 (1.21.1-1.11.38.127) | req/req | Modrinth | |
| GeckoLib | geckolib | k7D9pAsm (4.9.6) | req/opt | Modrinth | MIT |
| SmartBrainLib | smartbrainlib | O5EpeqI3 (1.16.11) | unsup/req | Modrinth | |
| TerraBlender | terrablender | 6e8GCrLb (4.1.0.8) | req/req | Modrinth | beta |
| Patchouli | patchouli | BIogJv2D (1.21.1-93-neoforge) | req/req | Modrinth | |

## Combat
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Better Combat | better-combat | VhIOvcXP (2.4.0+1.21.1-neoforge) | req/req | Modrinth | S04b; ARR (Modrinth); needs playerAnimator, Cloth Config >=15; both sides; `config/bettercombat/server.json5` holds the target rules (tag `lastbastion:only_aimed_hits`); FTB Teams support built in; its two keys are unbound |
| Combat Roll | combat-roll | FT7t1n1a (2.0.6+1.21.1-neoforge) | req/req | Modrinth | S04b; GPL-3.0; needs playerAnimator, Cloth Config; mod defaults: 1 roll, 4 s cooldown; default key R clashes with Iris, Iron's Spells, Quark and Tensura, so `options.txt` sets the key left of 1 (grave accent); its 3 enchantments are capped in `config/apotheosis/enchantments.cfg` |
| Punchy! | punchy-fpa | UdhuOSin (3.2c) | req/unsup | Modrinth | ARR, client only; has built-in Better Combat support |

## Player and camera (added S02b, all client)
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| 3D Skin Layers | 3dskinlayers | OoBtZ9io (1.12.0) | req/unsup | Modrinth | tr7zw Protective License; no required deps; its page lists Better Combat (through playerAnimator) and Shoulder Surfing as supported; shader shadows known |
| Shoulder Surfing Reloaded | shoulder-surfing-reloaded | ESA9aXtk (1.21.1-5.3.1+neoforge) | req/unsup | Modrinth | MIT; declares incompatible: Better Third Person, Nimble, Camera Utils, Customcameraview, Valkyrien Skies (none in pack); no Better Combat conflict documented, test the attack direction with the decoupled camera |
| Not Enough Animations | not-enough-animations | wu7rqD9A (1.12.8) | req/unsup | Modrinth | tr7zw Protective License; no deps; no Better Combat conflict documented (UNVERIFIED, test in third person) |

## Atmosphere (added S02b)
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Particular Reforged | particular-reforged | cmqHOCrO (1.6.2) | req/unsup | Modrinth | LGPL-3.0; optional Iris, Create |
| Subtle Effects | subtle-effects | 1Cj3QYAu (1.15.3) | req/opt | Modrinth | ARR; needs Fzzy Config [0.7.7+1.21,) |
| Particle Rain | particle-rain | DW2m22Qi (v4.0.4+1.21.1-neoforge) | req/unsup | Modrinth | MIT; release (user list says alpha) |
| Wakes Reforged | wakes-reforged | Z3Ic8n5N (1.4.1) | req/req | Modrinth | GPL-3.0; optional Create, Sable |
| LambDynamicLights | lambdynamiclights | bOIG2u1l (4.8.12+1.21.1) | req/unsup | Modrinth | Lambda License (custom); multi-loader jar with nested NeoForge runtime; Modrinth lists Fabric API as required but the NeoForge mods.toml needs only the bundled runtime (no Connector, no Fabric API); incompatible: RyoamiLights, Sodium Dynamic Lights (not in pack) |
| Distant Horizons | distanthorizons | BoqqUsRP (3.4.1-1.21.1) | opt/opt | Modrinth | LGPL-3.0; jar covers Fabric+NeoForge; mods.toml: NeoForge any, MC 1.21/1.21.1, incompatible only `ssrd` <=1.8.6; no Sodium/Iris range declared; shaders only work if built for DH; pack side client (server install optional) |
| Entity Model Features | entity-model-features | aGnXZLgh (3.3.16-neoforge-1.21) | req/unsup | Modrinth | LGPL-3.0; needs ETF [7.2.0,); no Sodium/Iris limits declared |
| Entity Texture Features | entitytexturefeatures | ds8cqZB1 (7.2.9-neoforge-1.21) | req/unsup | Modrinth | LGPL-3.0; added as required by EMF; page lists Sodium and Iris as compatible |

## Resource pack (added S02b)
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Fresh Animations | fresh-animations | HC1XRKGD (1.11.2) | req/unsup | Modrinth (resourcepack) | custom Terms of Use; file FreshAnimations_v1.11.2_1.20+.zip; no NeoForge/Forge loader (type resourcepack, 1.21.1 listed); needs EMF + ETF; installed into `resourcepacks/`; `pack/options.txt` enables it by default (`preserve = true` in index.toml: an options.txt the player already has is never overwritten) |

## Shaders (added 2026-12-13, all client, pinned, none switched on)
All contain Distant Horizons files. User's favourite so far: Photon.

| name | slug | version id | for | source |
|---|---|---|---|---|
| Photon | photon-shader | BnGklH5y (v1.4) | strong PCs | Modrinth |
| Complementary Unbound | complementary-unbound | 6R8q1g3h (r5.10.1) | strong PCs | Modrinth |
| Solas | solas-shader | IsqhVpb8 (3.9) | strong PCs | Modrinth |
| Complementary Reimagined | complementary-reimagined | fokAwHpM (r5.10.1) | medium PCs | Modrinth |
| Super Duper Vanilla | super-duper-vanilla | m7R51bAE (1.3.9.h2) | medium to weak PCs | Modrinth |
| MakeUp Ultra Fast | makeup-ultra-fast-shaders | lmC9ppNR (9.6b) | weak PCs | Modrinth |

## Sound (added S02b)
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| AmbientSounds | ambientsounds | pqik1GuX (6.3.12) | req/unsup | Modrinth | LGPL-3.0; needs CreativeCore |
| Sound Physics Remastered | sound-physics-remastered | FzWntP3D (neoforge-1.21.1-1.5.5) | req/opt | Modrinth | GPL-3.0; beta (user list says alpha: the alpha is 1.5.1); optional Cloth Config, Simple Voice Chat (both in pack) |

## Claims (added S02b)
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Open Parties and Claims | open-parties-and-claims | ZekDWLzZ (neoforge-1.21.1-0.34.1) | opt/req | Modrinth | LGPL-3.0; beta; mods.toml: NeoForge [21.0.0-beta,21.2), MC [1.21,1.21.1]; no required deps; optional Create. FTB Teams support is built in (classes `FTBTeams`, `PlayerFTBPartySystem`). Config: `pack/config/openpartiesandclaims-server.toml`, `[serverConfig]` `primaryPartySystem = "ftb_teams"` (the mod default is `argonauts_guilds`; checked by server boot). `partyOwnedClaims` (in `[serverConfig.claims]`) stays at the default false. FTB Chunks removed, so no claim system clash |
| Tensura Compat: Open Parties and Claims | tensura-compat-open-parties-and-claims | TmdF77lO (2.0.0.0) | req/req | Modrinth | ARR; needs Tensura Reincarnated, OPAC, Architectury >=13.0.8; see decision 7; also published for Fabric (ignore) |

## Atlas (added S03b)
Fabric-origin mods run on NeoForge through Sinytra Connector (jars carry `neoforge.mods.toml` requiring `connector`). All versions are Modrinth, 1.21.1. Side = the `side` in the .pw.toml.
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Sinytra Connector | connector | IITF0PRC (2.0.0-beta.17+1.21.1) | both | Modrinth | MIT; BETA; needs Forgified Fabric API. Connector Extras is not added |
| Forgified Fabric API | forgified-fabric-api | C4eskNuR (0.116.15+2.3.6+1.21.1) | both | Modrinth | Apache-2.0; ships only `c:` tags, no vanilla loot, recipes or biome changes |
| Surveyor Map Framework | surveyor | egJBsDTn (1.2.4+1.21) | both | Modrinth | LGPL-3.0+; map data and sync; `config/surveyor.toml` holds the "only explored land" rules (server side decides what is sent) |
| Antique Atlas 4 | antique-atlas-4 | 2sDsTAId (3.1.2+1.21) | client | Modrinth | LGPL-3.0+; needs Connector, FFAPI, Surveyor >=1.1.2; opens with M, the same key as Simple Voice Chat "mute microphone" |
| Antique Claims | antique-claims | iadFfoL8 (1.0.0) | client | Modrinth | ARR, modpack use allowed with credit; NeoForge native; shows claims of other players only on explored land |
| Antique Transport | antique-transport | 6D3Mb6FK (1.3.0) | client | Modrinth | LGPL-3.0+; its server part only syncs Sable ships (not in pack). Draws all tracks, trains and stations of the server, also unexplored: off in `config/antique_transport.toml`, but a player can turn it on. Its "Hide Tracks" button sits under the Antique Claims button; `kubejs/assets/antique_transport/lang/en_us.json` blanks its tooltip (delete that file if tracks are ever turned on) |
| McQoy (library) | mcqoy | nfqfeKsL (0.4.1+neo-1.21) | client | Modrinth | EUPL-1.2; NeoForge native; config screens for Surveyor and Atlas. Crashes a dedicated server (loads `Screen`). Names YACL 3.7.0 on Modrinth, no range in the jar; all YACL classes and methods it uses exist in 3.8.2 |

## RPG
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Tensura: Reincarnated | tensura-reincarnated | WuoYFS45 (2.0.1.5) | req/req | Modrinth | ARR |
| Tensura: Mysticism | tensura-mysticism | q4YA4Wke (2.2.1-neoforge) | req/req | Modrinth | see decision 2 |
| Tensura: Ascension | simply-tensura-addon | xAuGlrx9 (3.0.1) | req/req | Modrinth | see decision 2; needs ManaScore |
| Iron's Spells 'n Spellbooks | irons-spells-n-spellbooks | Gzh2DpBL (1.21.1-3.16.4) | req/req | Modrinth | |
| Apotheosis | apotheosis | veL1ccTb (1.21.1-8.9.0) | req/req | Modrinth | needs Patchouli, Placebo, Apothic x3 |
| Apothic Attributes | apothic-attributes | 64fZbLnj (1.21.1-2.11.0) | req/req | Modrinth | |
| Apothic Enchanting | apothic-enchanting | JAQJkLJ1 (1.21.1-1.6.4) | req/req | Modrinth | added, required by Apotheosis |
| Apothic Spawners | apothic-spawners | pWfxcfO2 (1.21.1-1.4.0) | req/req | Modrinth | added, required by Apotheosis |

## Dimensions, bosses, dungeons
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| The Twilight Forest | the-twilight-forest | CF file 7791610 (4.8.3344) | both | CF only | https://www.curseforge.com/minecraft/mc-mods/the-twilight-forest |
| The Undergarden | the-undergarden | sY4KZ9q3 (0.9.6) | req/req | Modrinth | beta, MIT |
| The Aether | aether | K5X5qMwG (1.21.1-1.5.10-neoforge) | req/req | Modrinth | needs Owo-lib |
| Mowzie's Mobs | mowzies-mobs | xgAXTl17 (1.8.2) | req/req | Modrinth | needs GeckoLib |
| L_Ender's Cataclysm | l_enders-cataclysm | PsPYpoCC (3.33) | req/req | Modrinth | CC-BY-NC-ND-4.0; needs Lionfish API, Curios |
| Bosses of Mass Destruction | bosses-of-mass-destruction-forge | snhDYBxP (1.3.3) | req/req | Modrinth | replaces original slug; needs GeckoLib, Cerbon's API, Cloth Config |
| Bosses Rise | bossesrise | lE9PF6Wp (2.1.2) | req/req | Modrinth | needs GeckoLib |
| IDAS | idas | AIc4TkZo (1.14.0+1.21.1-neoforge) | req/req | Modrinth | |
| Integrated API | integrated-api | wXucvJM3 (1.10.1) | req/req | Modrinth | AGPL |
| When Dungeons Arise | when-dungeons-arise | XIRJSFQ0 (2.1.68) | unsup/req | Modrinth | |
| Quark | quark | PVhkl2hW (4.1-489) | req/req | Modrinth | needs Zeta |
| Zeta | zeta | K1ud4eOu (1.1-41) | req/req | Modrinth | |
| Supplementaries | supplementaries | JuYIXjpy (1.21.1-4.1.4) | req/req | Modrinth | needs Moonlight |
| Moonlight Lib | moonlight | QApXKOnl (1.21.1-3.9.3) | req/req | Modrinth | |
| Mutant Monsters | mutant-monsters | dauEcrnZ (v21.1.1-1.21.1-NeoForge) | req/req | Modrinth | needs Puzzles Lib |
| Structurify | structurify | KDqZzIc2 (neoforge-2.0.43+mc1.21.1) | req/req | Modrinth | needs YACL |

## World
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Chunky | chunky | LuFhm4eU (1.4.23) | opt/opt | Modrinth | |
| Tectonic | tectonic | n4iyW7aB (3.0.28-neoforge-21.1) | both | Modrinth | S05, terrain shape; values in `config/tectonic.json`; needs Apollib, works with Lithostitched |
| Terralith | terralith | IY93YaEe (2.6.2) | both | Modrinth | S05, about 95 biomes; needs Lithostitched |
| Biomes O' Plenty | biomes-o-plenty | BtZKRp69 (21.1.0.14) | both | Modrinth | S05, beta; needs TerraBlender, GlitchCore |

## Castle and side activities
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Gravestone Mod | gravestone-mod | rMGJpjaM (neoforge-1.21.1-1.0.40) | req/req | Modrinth | |
| Starcatcher | starcatcher | RUmcTvmP (4.4-NEOFORGE-1.21.1) | req/req | Modrinth | mods.toml licence MIT, Modrinth lists a custom one; added S02b; see decision 6; mods.toml: NeoForge >=21.1.233, libtooltips >=2.3.1 (client), incompatible with Starcatcher Delight <3.0; needs libtooltips, wds-selling-bin, fancytabsections (also jar-in-jar, plus wdUtils 2.3 and tiny-multiblock-lib 4.0.1) |
| Exposure | exposure | tjX0GpFW (1.9.21) | req/req | Modrinth | MIT |
| Simple Voice Chat | simple-voice-chat | iR08ksVF (neoforge-1.21.1-2.6.27) | opt/opt | Modrinth | beta |
| Charta | charta | cuOxTn8V (1.2.5) | req/req | Modrinth | MPL-2.0 |
| Charta: Casino | charta-casino | Ymx4kHax (1.0.1) | req/req | Modrinth | Blackjack/Hold'em add-on |
| Easy NPC | easy-npc | T75MtLkM (7.22.2) | req/req | Modrinth | needs easy-npc-core, easy-npc-config-ui |
| Farmer's Delight | farmers-delight | XTVZDOol (1.21.1-1.3.4) | req/req | Modrinth | MIT |

## Quality of life
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| EMI | emi | 5sIPA1To (1.1.24+1.21.1+neoforge) | req/opt | Modrinth | chosen over JEI |
| Jade | jade | j3kLnyzH (15.11.0+neoforge) | opt/opt | Modrinth | beta |

## HUD (added 2026-12-15, user approved, all client)
Spiffy HUD layouts are FancyMenu layouts (`config/fancymenu/`). Facts: slices/spiffyhud-check.md.
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| FancyMenu | fancymenu | 5tFSgsvL (3.11.2-1.21.1-neoforge) | client | Modrinth | DSMSLv3.1 (custom licence, launcher downloads, no bundled jar); needs Konkrete, Melody |
| Spiffy HUD | spiffyhud | rrmTevas (3.2.0-1.21.1-neoforge) | client | Modrinth | DSMSLv3 (custom); needs FancyMenu, Konkrete >=1.9.0, Melody |
| Konkrete | konkrete | stJDU839 (1.9.9-1.21-neoforge) | client | Modrinth | library of FancyMenu and Spiffy HUD |
| Melody | melody | efcdRVZP (1.0.10-1.21-neoforge) | client | Modrinth | library of FancyMenu and Spiffy HUD |

## Performance
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| ModernFix | modernfix | bxqTIGhS (5.28.0+mc1.21.1) | opt/opt | Modrinth | |
| FerriteCore | ferrite-core | x7kQWVju (7.0.3-neoforge) | opt/opt | Modrinth | |
| Entity Culling | entityculling | pp9lpd91 (1.12.3) | req/unsup | Modrinth | client only; recommended with EMF/Fresh Animations |
| spark | spark | v5qtqRQi (1.10.124-neoforge) | opt/opt | Modrinth | |
| Sodium (client, optional) | sodium | npJ9iftz (mc1.21.1-0.8.15-neoforge) | req/unsup | Modrinth | see decision 8 |
| Iris (client, optional) | iris | KduFYu4t (1.8.14-beta.1+1.21.1-neoforge) | req/unsup | Modrinth | needs Sodium; see decision 8 |

## Added required dependencies
| name | slug | version id | side | source | needed by |
|---|---|---|---|---|---|
| Better Advanced Tooltips | better-advanced-tooltips | uPFbnD32 (2101.1.0-build.5) | any | Modrinth | KubeJS |
| ManaScore | manascore | yhLQMaxS (4.0.0.2) | req/req | Modrinth | Tensura: Ascension |
| owo-lib | owo-lib | wbdHEItB (0.12.15.6-beta.1+1.21) | req/req | Modrinth | Aether (beta) |
| Lithostitched | lithostitched | cZu4cHY3 (1.8.1-neoforge-21.1) | both | Modrinth | Terralith, Tectonic |
| Apollib | apollib | zMAIdVwq (1.2.0-neoforge-21.1) | both | Modrinth | Tectonic (>= 1.1.6) |
| GlitchCore | glitchcore | S2TfWrZR (2.1.0.2) | both | Modrinth | Biomes O' Plenty (beta) |
| Lionfish API | lionfish-api | fTRMVgyZ (3.1) | req/req | Modrinth | Cataclysm |
| Curios API | curios | 8lywiRts (9.6.1+1.21.1) | req/req | Modrinth | Cataclysm |
| Cerbon's API | cerbons-api | 5wbxkBQ1 (1.3.0) | req/req | Modrinth | BOMD |
| Cloth Config | cloth-config | izKINKFg (15.0.140+neoforge) | opt/opt | Modrinth | BOMD, Better Combat, Combat Roll; optional for Sound Physics Remastered |
| Puzzles Lib | puzzles-lib | kmN5PWk9 (21.1.66) | opt/opt | Modrinth | Mutant Monsters |
| YACL | yacl | 7TVdVtxF (3.8.2+1.21.1-neoforge) | opt/opt | Modrinth | Structurify; also McQoy (S03b) |
| Easy NPC Core | easy-npc-core | a2kHLUMF (7.22.2) | req/req | Modrinth | Easy NPC |
| Easy NPC Config UI | easy-npc-config-ui | 2dV9SxLU (7.22.2) | req/req | Modrinth | Easy NPC |
| playerAnimator | playeranimator | HJZB6bmA (2.0.4+1.21.1-forge) | req/req | Modrinth | Better Combat, Combat Roll, Iron's Spells (hard dep found by S02 server boot; beta; not listed on Modrinth) |
| Iron's Lib | irons-lib | 26w23ufT (1.21.1-2.4.0) | req/req | Modrinth | Iron's Spells (hard dep >=2 <3, found by S02 server boot) |
| Fzzy Config | fzzy-config | jRuOkBAG (0.7.7+fix1+1.21+neoforge) | req/req | Modrinth | added S02b; Subtle Effects; licence TDL-M (custom); needs Kotlin for Forge >=5.3.0 |
| Kotlin for Forge | kotlin-for-forge | 9ZlVvei8 (5.13.0) | opt/opt | Modrinth | added S02b; Fzzy Config; LGPL-2.1; jar covers 1.21.1 on forge and neoforge |
| CreativeCore | creativecore | 7vkRUaIC (2.13.58) | req/opt | Modrinth | added S02b; AmbientSounds; LGPL-3.0 |
| libtooltips | libtooltips | 8WjWgsz8 (2.3.2-NEOFORGE-1.21.1) | req/unsup | Modrinth | added S02b; Starcatcher; MIT; the version bundled in Starcatcher 4.4 (do not use 3.0 or 4.0) |
| wd's Selling Bin | wds-selling-bin | e5VBKVsh (1.6-NEOFORGE-1.21.1) | req/req | Modrinth | added S02b; Starcatcher; MIT; pinned to the bundled version (newer 2.0 = lJNLVw8K) |
| Fancy Tab Sections | fancytabsections | Nfh3zmbE (6.2.1-NEOFORGE-1.21.1) | req/unsup | Modrinth | added S02b; Starcatcher; MIT |
| FTB XMod Compat | ftb-xmod-compat | not added | both | CF | optional for FTB Quests (not a required CF dependency; S02); not in pack |

## Dev only (never in the player pack)
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| WorldEdit | worldedit | WTAFvuRx (7.3.8, 2024-10-21) | unknown/unknown | Modrinth | GPL-3.0; newest build for NeoForge 1.21.1 (7.3.9+ and 7.4.x target 1.21.11 / 26.x); jar covers Fabric+NeoForge; local server only, `tools/sync-server.ps1` must not delete it; no required deps |

## Later chapters (not listed, S02b scope)
Create Aeronautics `create-aeronautics` demX2roU (1.3.3+mc1.21.1) and Sable `sable` fg9dTRz9 (2.0.6+mc1.21.1), both NeoForge 1.21.1, need Create (S01 data, not rechecked).

## Sources
- Modrinth API v2 (project, version, versions, search endpoints), 2026-12-10 and 2026-12-12; `tools/modrinth-check.ps1`
- Jar mods.toml reads (downloaded from Modrinth into a scratch dir): skinlayers3d, notenoughanimations, shouldersurfing, distanthorizons, entity_model_features, entity_texture_features, subtle_effects, fzzy_config, lambdynlights, openpartiesandclaims (class strings for `primaryPartySystem`), tensura_opac, starcatcher, surveyor, antique_atlas, antique_transport, antique_claims, mcqoy, connector
- https://modrinth.com/mod/better-combat, https://modrinth.com/mod/combat-roll, https://modrinth.com/mod/bettercombatpunchyfix (S04b, 2026-12-13)
- https://www.curseforge.com/minecraft/mc-mods/ftb-library-forge
- https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge
- https://www.curseforge.com/minecraft/mc-mods/the-twilight-forest
- https://github.com/TeamTwilight/twilightforest
- https://trmysticism.wiki.gg/wiki/Config
- https://github.com/sisby-folk/antique-atlas
- https://connector.sinytra.org/compatibility/archive/2.0.0-beta.17+1.21.1
