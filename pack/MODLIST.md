# MODLIST (S01) - Minecraft 1.21.1 NeoForge

Checked 2026-12-10 against the Modrinth API (loader neoforge, game version 1.21.1, newest version by date). `tools/modrinth-check.ps1` was not run (permission denied); the same query was done with direct GETs. Version id = Modrinth version id. Side = Modrinth client/server value.
CF = CurseForge only (no Modrinth NeoForge 1.21.1 build). Licenses are Modrinth license ids unless stated.

## Decisions for the user
1. **FTB Library / Teams / Quests / Chunks are CurseForge only** (not on Modrinth). Seen on CurseForge: FTB Library 2101.1.41 (7 Dec 2026), FTB Quests 2101.1.33. FTB Teams and FTB Chunks versions UNVERIFIED. All Rights Reserved. FTB Quests also needs FTB XMod Compat (2101.1.9+ per CF changelog; exact dependency UNVERIFIED). Need CF download in the pack build (packwiz curseforge source, may need an API key/manual download). Accept?
2. **The Twilight Forest is CurseForge only** (no Modrinth project). CF build 4.8.3344 (file id 7791610, 21 Mar 2026). License: repo says All Rights Reserved except Java code under the repo LICENSE (type UNVERIFIED). Accept CF?
3. **Epic Fight X Punchy! Neo is CurseForge only**, All Rights Reserved, `punchy_epicfight_neoforge.jar`, uploaded 21 Mar 2026, 1.21.1 NeoForge, needs Punchy! and Epic Fight. Punchy! itself is on Modrinth as `punchy-fpa` (the plain slug `punchy` has no NeoForge 1.21.1 build). Accept CF?
4. **Apotheosis 8.9.0 hard-requires Apothic Enchanting and Apothic Spawners** (Modrinth required deps, verified). They cannot be dropped; they are in the list. Gateways to Eternity also requires Apothic Attributes + Placebo. Alternative: drop Apotheosis and Gateways. Keep?
5. **Tensura Mysticism: single races cannot be disabled by any documented option.** Races: Sculk Worm, Dragonoid, Direwolf, Insect (6 subspecies), Lesser Spirit, Lesser Angel, Phantom, Wyrm. Wiki says only evolution/stats are configurable in `config/.../race/*.toml`; a toggle is UNVERIFIED. Forgotten race: not listed on the Modrinth page. Probably needs a KubeJS/datapack restriction or a check in-game. Accept the risk?
6. **"Ascension" = Tensura: Ascension (slug `simply-tensura-addon`, v3.0.1)**, Modrinth, All Rights Reserved. It adds 6 race lines (Angel, Frog, Kitsune, Fledgling, Djinn, Cursed Mariner, Monkey) and 4 skills; no Hyperbolic Chamber found in its description. Disabling races/chamber: no documented option (UNVERIFIED). It needs ManaScore. Keep for the mob-stat config?
7. **Cataclysm (L_Ender's) is CC-BY-NC-ND-4.0.** Referencing it in a pack (downloaded from Modrinth/CF by the launcher, not redistributed in a jar) is generally fine. Redistributing a bundled jar is not allowed (ND). Rule used: pack stays a reference list. Ask the mod author if the pack is monetised. Confirm.
8. **Bosses of Mass Destruction**: original slug has no NeoForge 1.21.1 build; replaced by `bosses-of-mass-destruction-forge` 1.3.3 (LGPL-3.0). Needs Cerbon's API and Cloth Config. OK?
9. **Several mods only have a beta build:** Rhino, TerraBlender, Undergarden, Serene Seasons, Jade, Simple Voice Chat, Owo-lib, GlitchCore. Accept betas?
10. **Fishing mod:** Stardew Fishing 3.8 (MIT) and Starcatcher 4.4 (custom license, needs libtooltips, wds-selling-bin, fancytabsections) both exist. Pick one. Serene Seasons compatibility of either is UNVERIFIED. Recommendation: Stardew Fishing (fewer dependencies). Pick.
11. **EMI chosen over JEI** (EMI 1.1.24 present). JEI 19.76.1.484 exists if a mod needs it. None of the required deps above need JEI.
12. **Client performance:** Sodium (mc1.21.1-0.8.15, Polyform Shield) + Iris (1.8.14-beta.1, needs Sodium) + Sodium Extra are available. Compatibility with Epic Fight first-person and Punchy! is UNVERIFIED; needs an in-game test. Include?
13. **Charta casino add-on = `charta-casino`** v1.0.1 (MPL-2.0), requires Charta. Included.
14. **Entity Culling** has a custom license (tr7zw Protective), client only. Fine for reference. Keep?
15. **WorldEdit 7.3.8** (GPL) is dev only; its Modrinth NeoForge 1.21.1 build is old (Oct 2024). Keep out of the pack. After launch: `create-aeronautics` 1.3.3 + `sable` 2.0.6 both have NeoForge 1.21.1 builds (needs Create).

## Counts (59 candidate lines)
- OK on Modrinth as written: 50
- Resolved to another Modrinth slug: 3 (progressivestages, simply-tensura-addon, bosses-of-mass-destruction-forge)
- CurseForge only: 6 (ftb-library, ftb-teams, ftb-quests, ftb-chunks, the-twilight-forest, epic-fight-x-punchy-neo)
- Not available at all: 0 (the original `punchy` and `bosses-of-mass-destruction` slugs have no NeoForge 1.21.1 build; replacements found)
- Added dependencies: 16 (below). Punchy! (punchy-fpa) added as a Modrinth replacement.

## Core and libraries
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Create | create | UjX6dr61 (6.0.10+mc1.21.1) | client opt / server req | Modrinth | Create Mod License |
| KubeJS | kubejs | GDXCpKlp (2101.7.2-build.381) | both opt | Modrinth | needs Rhino, Better Advanced Tooltips |
| Rhino | rhino | SqkDvOLG (2101.2.8-build.91) | both opt | Modrinth | beta |
| Architectury API | architectury-api | xGfBrBzj (13.0.12+neoforge) | req/req | Modrinth | needed by FTB |
| FTB Library | ftb-library-forge | CF file 10116940 (2101.1.41) | both | CF only | https://www.curseforge.com/minecraft/mc-mods/ftb-library-forge ; ARR |
| FTB Teams | ftb-teams-forge | CF file 9434081 (2101.1.12) | both | CF only | not on Modrinth; required by FTB Quests |
| FTB Quests | ftb-quests-forge | CF file 10134835 (2101.1.41) | both | CF only | https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge |
| FTB Chunks | ftb-chunks-forge | CF file 10122163 (2101.1.25) | both | CF only | not on Modrinth |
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
| Epic Fight | epic-fight | 8HHhJt6i (21.17.3.1) | req/req | Modrinth | GPL-3.0+, not CF only |
| Punchy! | punchy-fpa | UdhuOSin (3.2c) | req/unsup | Modrinth | ARR, client only |
| Epic Fight X Punchy! Neo | epic-fight-x-punchy-neo | CF file 7789794 (punchy_epicfight_neoforge.jar) | client | CF only | https://www.curseforge.com/minecraft/mc-mods/epic-fight-x-punchy-neo ; ARR |

## RPG
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Tensura: Reincarnated | tensura-reincarnated | WuoYFS45 (2.0.1.5) | req/req | Modrinth | ARR |
| Tensura: Mysticism | tensura-mysticism | q4YA4Wke (2.2.1-neoforge) | req/req | Modrinth | see decision 5 |
| Tensura: Ascension | simply-tensura-addon | xAuGlrx9 (3.0.1) | req/req | Modrinth | see decision 6; needs ManaScore |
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
| Serene Seasons | serene-seasons | pHEgQQUE (10.1.0.9) | req/req | Modrinth | beta; needs GlitchCore |

## Castle and side activities
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| Waystones | waystones | EpHwPiaA (21.1.48+neoforge-1.21.1) | req/req | Modrinth | needs Balm |
| Balm | balm | b9HO7oBA (21.0.68+neoforge-1.21.1) | opt/opt | Modrinth | |
| Gravestone Mod | gravestone-mod | rMGJpjaM (neoforge-1.21.1-1.0.40) | req/req | Modrinth | |
| Stardew Fishing | stardew-fishing | O7sS0wbs (3.8) | req/req | Modrinth | MIT; see decision 10 |
| Starcatcher (alternative) | starcatcher | RUmcTvmP (4.4-NEOFORGE-1.21.1) | req/req | Modrinth | NOT in pack (S02 used Stardew Fishing per recommendation); pick one; needs libtooltips, wds-selling-bin, fancytabsections |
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
| Xaero's Minimap | xaeros-minimap | irjR7dHk (neoforge-1.21.1-26.6.0) | req/opt | Modrinth | ARR |
| Xaero's World Map | xaeros-world-map | SnQ4SoDe (neoforge-1.21.1-1.47.0) | req/opt | Modrinth | ARR |

## Performance
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| ModernFix | modernfix | bxqTIGhS (5.28.0+mc1.21.1) | opt/opt | Modrinth | |
| FerriteCore | ferrite-core | x7kQWVju (7.0.3-neoforge) | opt/opt | Modrinth | |
| Entity Culling | entityculling | pp9lpd91 (1.12.3) | req/unsup | Modrinth | client only |
| spark | spark | v5qtqRQi (1.10.124-neoforge) | opt/opt | Modrinth | |
| Sodium (client, optional) | sodium | npJ9iftz (mc1.21.1-0.8.15-neoforge) | req/unsup | Modrinth | decision 12 |
| Iris (client, optional) | iris | KduFYu4t (1.8.14-beta.1+1.21.1-neoforge) | req/unsup | Modrinth | needs Sodium |
| Sodium Extra (optional) | sodium-extra | EFEzBx1v (mc1.21.1-0.9.7+neoforge) | req/unsup | Modrinth | optional |

## Added required dependencies
| name | slug | version id | side | source | needed by |
|---|---|---|---|---|---|
| Better Advanced Tooltips | better-advanced-tooltips | uPFbnD32 (2101.1.0-build.5) | any | Modrinth | KubeJS |
| ManaScore | manascore | yhLQMaxS (4.0.0.2) | req/req | Modrinth | Tensura: Ascension |
| owo-lib | owo-lib | wbdHEItB (0.12.15.6-beta.1+1.21) | req/req | Modrinth | Aether (beta) |
| Lionfish API | lionfish-api | fTRMVgyZ (3.1) | req/req | Modrinth | Cataclysm |
| Curios API | curios | 8lywiRts (9.6.1+1.21.1) | req/req | Modrinth | Cataclysm |
| Cerbon's API | cerbons-api | 5wbxkBQ1 (1.3.0) | req/req | Modrinth | BOMD |
| Cloth Config | cloth-config | izKINKFg (15.0.140+neoforge) | opt/opt | Modrinth | BOMD |
| Puzzles Lib | puzzles-lib | kmN5PWk9 (21.1.66) | opt/opt | Modrinth | Mutant Monsters |
| YACL | yacl | 7TVdVtxF (3.8.2+1.21.1-neoforge) | opt/opt | Modrinth | Structurify |
| GlitchCore | glitchcore | S2TfWrZR (2.1.0.2) | req/req | Modrinth | Serene Seasons (beta) |
| Easy NPC Core | easy-npc-core | a2kHLUMF (7.22.2) | req/req | Modrinth | Easy NPC |
| Easy NPC Config UI | easy-npc-config-ui | 2dV9SxLU (7.22.2) | req/req | Modrinth | Easy NPC |
| playerAnimator | playeranimator | HJZB6bmA (2.0.4+1.21.1-forge) | req/req | Modrinth | Iron's Spells (hard dep found by S02 server boot; beta; not listed on Modrinth) |
| Iron's Lib | irons-lib | 26w23ufT (1.21.1-2.4.0) | req/req | Modrinth | Iron's Spells (hard dep >=2 <3, found by S02 server boot) |
| (Starcatcher only) libtooltips / wds-selling-bin / fancytabsections | libtooltips, wds-selling-bin, fancytabsections | iWg5mSSM / lJNLVw8K / Nfh3zmbE | any | Modrinth | only if Starcatcher is chosen |
| FTB XMod Compat | ftb-xmod-compat | not added | both | CF | optional for FTB Quests (not a required CF dependency; S02); not in pack |

## Dev only / after launch
| name | slug | version id | side | source | notes |
|---|---|---|---|---|---|
| WorldEdit | worldedit | WTAFvuRx (7.3.8, Oct 2024) | dev | Modrinth | not in pack |
| Create Aeronautics | create-aeronautics | demX2roU (1.3.3+mc1.21.1) | req/req | Modrinth | after launch; needs Create + Sable |
| Sable | sable | fg9dTRz9 (2.0.6+mc1.21.1) | req/req | Modrinth | after launch |

## Sources
- Modrinth API v2 (project, version, search endpoints), 2026-12-10
- https://www.curseforge.com/minecraft/mc-mods/epic-fight-x-punchy-neo
- https://www.curseforge.com/minecraft/mc-mods/ftb-library-forge
- https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge
- https://www.curseforge.com/minecraft/mc-mods/the-twilight-forest
- https://github.com/TeamTwilight/twilightforest
- https://trmysticism.wiki.gg/wiki/Config
