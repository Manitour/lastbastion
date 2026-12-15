# FORGE-grind2: grindstone rebuilt as Master Forging (analysis)
Source: MF 1.0.0 (Forge 1.20.1, author "Jiji", license MIT in mods.toml, no LICENSE file in jar). Disassembly in scratchpad `mfdis/`; SRG names resolved with Prism 1.20.1 mcp_config mappings. MF is Forge 1.20.1, so we port the logic; the jar cannot be used.

## A) MF mechanics (defaults)
- Controls: L-click table with hammer = first strike starts forging (rolls start), next strikes enhance. R-click with hammer = finalize. Sneak+R-click = retrieve items. R-click with water bucket = quench (bucket -> empty bucket, except in creative). Items go into a 3x3 grid on the table top by R-click per slot.
- State: quality tier (Rough, Fine, Rare, Epic, Legendary, Mythic, ??) + enhancement 0..100 per tier. Gain >= 100 with tier < max: -100, tier+1 (loops). At the max tier, capped at 100. Below 0: tier-1 and enhancement = max(0, 100+value); at Rough it clamps to 0.
- Start: enhancement = clamp(15+rand(0..31)+hammerLevel, 10, 55). Quality is weighted-rolled (we drop that part).
- Step sizes (config): Up +17..24, Great +45..55, Down -16..25, Hold 0. Crack: cracks+1, no change in enhancement; maxCracks=2, the 2nd crack shatters.
- Base odds by tier (great/up/hold/down/crack): Rough .24/.58/.13/.045/.005, Fine .21/.56/.14/.08/.01, Rare .19/.52/.15/.125/.015, Epic .16/.45/.16/.16/.07, Legendary .14/.40/.16/.20/.10, Mythic .12/.35/.15/.24/.14, ?? .10/.30/.15/.27/.18.
- Heat curve, t=enh/100. Tiers below Epic: crack += (enh<93 ? .02t^2 : .02+.26*((enh-92)/8)^1.5), down += .12t+.15t^2.5. Epic and up: crack += .06t+.5t^3, down += .08t+.08t^2.
- Stability S = hammer.stab*0.65 + (quench buff ? 0.12 : 0). crack = max(minC, crack-0.65S), minC .005 (low tiers) / .01 (Epic and up); down = max(.02, down-0.35S). If crack+down > .9, both are scaled to .9 total. pos = max(.1, 1-crack-down). great' = g + hammer.great*0.45 + (buff ? .04 : 0); hold' = max(.05, h - hammer.stab*0.2); great, up and hold share pos in the ratio great':u:hold'.
- Ice Stone (offhand): crack is moved into down (HUD). On a strike it rolls normal odds, and on CRACK it turns that into DOWN, consumes 1 stone, plays GLASS_BREAK (pitch 1.5) and spawns 25 SNOWFLAKE. Fire Stone (offhand): moves 50% of crack into great and 50% of down into up. Consumes 1 stone per strike, FIRECHARGE_USE (.65/1.2), 16 FLAME.
- Roll: r = clamp(rand + (rand-.5)*.03, 0, .9999), checked in the order great, up, hold, down, crack.
- Quench: needs enh>0 and quenchCount < 5 + hammer bonus. enh -= 1..10 (config quenchReduceMin/Max), sets the buff for the next strike. FIRE_EXTINGUISH + LAVA_EXTINGUISH, 22 CLOUD + 8 CAMPFIRE_COSY_SMOKE. Limit reached: NOTE_BLOCK_BASS (.8/.6) + chat.
- Shatter: LARGE_SMOKE 30 + LAVA, ANVIL_DESTROY (1.2/.8) + SHIELD_BREAK (1.2/.7). Item lost; each material refunded at 50% (brokenRefundChance). Chat "Salvaged x/y".
- Hammers (stab / great / startBonus / quench+ / mastery strikes to evolve): Iron 0/0/0/+0/60 -> Mastered Iron .05/.03/.01/+0. Diamond .09/.06/.02/+1/150 -> Mastered .14/.09/.035/+1. Netherite .19/.13/.045/+2/300 -> Mastered .25/.18/.06/+3. Evolution is automatic at N strikes; the next hammer is forged on the table.
- Sounds per outcome: start ANVIL_USE; great ANVIL_USE 1.45 + AMETHYST_BLOCK_CHIME 1.2/1.2; up ANVIL_USE .9/1.2; hold ANVIL_PLACE .8/.95 + 10 SMOKE; down ANVIL_LAND .9/.55 + 6 ANGRY_VILLAGER; crack ITEM_BREAK .65 + GLASS_BREAK .8/.6 + 14 LAVA; invalid ANVIL_HIT .5/1.6. Finalize ANVIL_USE 1.2/.95 + BELL_RESONATE; Mythic and up add UI_TOAST_CHALLENGE_COMPLETE + 40 END_ROD + a client totem animation of the item; below that, 25 WAX_OFF. Tier-up (ascension) in spawnQualityStrikeSparks/playAscensionEffect uses ELECTRIC_SPARK, WAX_ON, FIREWORK, ENCHANT, TOTEM_OF_UNDYING, DRAGON_BREATH, SOUL_FIRE_FLAME, WITCH, BEACON_ACTIVATE, END_PORTAL_SPAWN, TOTEM_USE, PLAYER_LEVELUP (more particles per higher tier).
- Chat (lang keys, colours): first_strike YELLOW, great GOLD, up GREEN, tier-up GOLD/GREEN BOLD + "X to Y", hold GRAY, down GOLD, ice save AQUA BOLD, crack_warning RED BOLD "(n/2) another crack shatters", quench, finalize, shattered. Outcome colours: great #FFD700, up #55FF55, hold #DDDDDD, down #FF8C00, crack #FF2222. Tier colours: #9E9E9E, #55FF55, #55FFFF, #FF55FF, #FFAA00, #FF3333, #AA0000.
- HUD (ForgingHudOverlay, only while looking at a table): before start, a 94 px "Ready to Forge: <item>" box + hint line. While forging, a 218 px panel: item icon at (6,22), name + quality badge, multiplier %, "Ice/Fire" tag, cracks n/2, quench n/limit, buff marker; a 100 px enhancement bar with ticks at 25/50/75/85, coloured by tier, text "Enhancement x / 100" at 0.74 scale; summary "Success x% (Great y%)" + "Crack z%"; holding Shift shows the full line Great/Up/Hold/Down/Crack. Shake on hit (14 ticks), glow on tier-up. Exact pixel offsets: port from `mfdis/com_masterforging_client_ForgingHudOverlay.class.txt`.
- Table: locked while forging (message.table_locked, cannot be broken). The renderer draws the 3x3 grid items flat on top, plus a hovering preview of the result and the hammer; offsets are in ForgingTableRenderer (port 1:1).

## B) Mapping to The Last Bastion
- Tier = our +N. Each +N has its own 0..100 heat bar (MF loop). Bar >= 100 gives +N+1 (rest carries over). Bar < 0 gives +N-1 with the bar at 100+x; at +0 it clamps to 0. At +10 the bar is capped and only finalize is possible.
- Odds rows (base odds + curve): +0,+1 Rough; +2 Fine; +3,+4 Rare; +5 Epic; +6 Epic; +7 Legendary; +8 Mythic; +9 ??. The low-tier curve applies up to +4, the Epic curve from +5. Gains unchanged (Up 17..24, Great 45..55), so about 4 to 5 strikes per level early on and many more late, like MF. Keep all numbers in `data/lastbastion/forging/grind.json` (reload).
- Session: put the weapon (our forged weapon or an Apotheosis drop, any item GearApi accepts) on the centre slot and the fee (existing `grind_material/ring_1..3` tags, count from grind.json per current +N) on the outer slots. The fee is consumed at the first strike. The bar starts at clamp(15+rand32+hammerLevel, 10, 55). Finalize writes +N via GearApi; the bar is discarded.
- Keep: gear/** (GearApi, WeaponData +N, GearAttributes damage bonus, ApothCompat/ApothImpl, GearTooltip, /lbgear), announce_from 7 (GearApi.announce on finalize at >= +7), the +10 title (GearApi title packets), grind_material tags, tests/scripts/grind.js (rewrite for the new rules).
- Remove: GrindMenu, GrindScreen, GrindNet + GrindClientNet payloads, GrindClientState, needle, failstacks, rune, double or nothing, the menu-based BastionGrindstoneBlock flow (the block id `lastbastion_core:grindstone` can stay and become the table with a block entity).
- New: forging table block + block entity + BER + HUD overlay; items iron/diamond/netherite forging hammer + 3 mastered variants (6); ice_stone, fire_stone; lang keys (EN, our wording, +N instead of quality); sound/particle hooks; table recipe (MF: iron block, anvil, blast furnace, smooth stone, lava bucket).
- Stones are crafted (user decision, no ore world gen). Proposal (2 per craft, since they are consumables):
  Ice Stone: shaped `PZP/ZBZ/PZP`, P=minecraft:packed_ice, Z=create:zinc_nugget, B=minecraft:blue_ice. Optional: Create mixing (no heat) blue_ice + 2 zinc_nugget -> 2 ice_stone.
  Fire Stone: shaped `CBC/BMB/CBC`, C=create:cinder_flour, B=minecraft:blaze_powder, M=minecraft:magma_cream. Optional: Create mixing (heated) cinder_flour + blaze_powder + magma_cream -> 2 fire_stone.
  Hammers: MF recipes (iron), and diamond/netherite upgraded on the table from a mastered hammer (MF rule), or a plain smithing upgrade if that is simpler.
- Textures: MF textures (table side/top, 6 hammers, ice/fire stone) are MIT and may be reused. Ship `LICENSE-masterforging.txt` (MIT text, "Copyright (c) Jiji, Master Forging") next to the assets and credit it in the pack credits. Ore textures are not needed.

## Decisions (user 2026-12-15: "just like Master Forging, only +N instead of rarities")
1. Shatter like MF: the weapon is destroyed, 50% fee refund; Apotheosis gems pop at 50% (existing ApothCompat code).
2. Cracks: 2 per session, like MF.
3. The full hammer chain: 6 hammers with mastery at 60/150/300 strikes, next hammer forged on the table like MF.
4. The fee is charged per session at the first strike (grind.json counts).
5. No tier extras: +N gives damage only.
6. Copy the look 1:1: the HUD offsets, the renderer, the sounds and the particles come from the mfdis bytecode. Reuse the MF textures and ship the MIT notice.

## Build rules
- NeoForge 1.21.1, follow docs/CONVENTIONS.md. Keep the mod id and the block id `lastbastion_core:grindstone`, named "Bastion Forge Table" in EN.
- Delete the removed classes cleanly. Bump mod_version to 1.3.0, copy the jar to pack/mods (delete 1.2.0), run packwiz refresh.
- Stone recipes: KubeJS or datapack under pack/. Create mixing only if create is loaded.
- Tests: rewrite tools/tests/scripts/grind.js (sim 10k strikes per +N, compare to the table), shatter, ice stone, fire stone, quench limit, Apotheosis weapon keeps its rarity and gains +N.

## Done when
Server tests pass on an AI server copy, and gradlew runClient shows the table, the HUD, the strike sounds and the finalize without errors.
User test: 1 place the table, put a sword and the fee on it · 2 L-click with the iron hammer until +1 · 3 ice stone in the offhand saves a crack · 4 water quench · 5 R-click finalize: the sword shows +N and more damage · 6 an Apotheosis drop keeps its rarity.
