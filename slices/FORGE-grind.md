# FORGE-grind Grindstone (sketches 1+2+5+6)
Goal: a Bastion Grindstone where a player gambles a weapon from +0 to +10: odds card, one timing spin, a loud result, double or nothing. Read `slices/FORGE-design.md` first: its ids and signatures are binding.

## Rules (binding; every number lives in `grind.json`)
- Block `lastbastion_core:grindstone`, no recipe (Forge Hall only), menu without block inventory (items return on close, no hoppers). Slots: 0 weapon, 1 protection rune (`lastbastion_core:protection_rune`, tag `lastbastion:protection_runes`). Materials are taken from the player's inventory; the card shows have/need.
- Table per target level +1..+10: success 100/90/80/70/60/50/40/30/20/10 · down one level 0/0/0/0/10/20/25/30/35/40 (Idea Plan table) · break 0/0/0/0/0/0/5/10/15/20 · rest = stays. Cost per try, win or lose: +1..+4 4/6/8/10 of `grind_material/ring_1`, +5..+7 6/9/12 of `ring_2`, +8..+10 8/12/16 of `ring_3`.
- Failstacks: +2 % success per fail on this item, max 25, reset to 0 on success. Ring bonus and failstacks eat "stays" first, then "down", never "break".
- Rune: break becomes down one level; used up only when it saves.
- Flow: Grind button -> server checks, takes the materials, locks the slots, starts the spin -> strike -> roll -> result. Closing the screen or a timeout counts as a strike with no bonus: the roll always happens.
- Timing needle (user tested prototypes 2026-12-15, binding): a horizontal bar with labelled zones `poor | good | PERFECT | good | poor`, a needle that bounces left-right-left constantly and fast (one way about 0.55 s), a 0.8 s "ready..." pause before it moves, space or click to strike. PERFECT +10 %, good +5 %, poor 0. The PERFECT zone sits at a random spot each spin. 20 Hz ticks are too coarse for this speed, so the client sends `GrindStrikePayload(int elapsedMs)` measured from when the needle started; the server accepts it only if it lies within its own elapsed time (ticks x 50) minus `max(ping, 50) + grace_ms` and plus `grace_ms`, else no bonus. The bonus is capped at +10 % either way. Timeout (no strike) = poor, roll happens. All timings in `grind.json` (`needle{sweep_ms,ready_ms,perfect,good,timeout_ms,grace_ms}`).
- Clarity (user feedback, binding): the card shows the odds before the Grind button and what PERFECT/good add; the result says why, e.g. "PERFECT timing → success had 58 %, rolled SUCCESS".
- Break: weapon is destroyed; each socketed gem pops out at 50 % (`GearApi.popGems`), the rest are lost; 30 % of this try's materials (at least 1) come back as the remnant. Gems and remnant go to the inventory, else drop at the block.
- Chat line to all for every finished try with target +7 or higher (player, item name, result). Reaching +10: `GearApi.recordMax`.
- Double or nothing: after a success below +10 the server offers one free retry for the next level, valid 200 ticks, weapon locked. Walk away = button, taking the weapon, closing, or timeout. Accept = new spin, no materials, rune and failstacks ignored. Roll: break = max(table break x 2, 10 %) + 5 % per earlier link; success = table success x 0.75 + ring bonus, capped at 100 - break; rest = "nothing": back to the level before the chain started. Double success offers again, max 3 links. So +1..+6 always carries at least 10 % break.

## Payloads (package grind, class `GrindNet`; ints in permille)
C2S: `GrindStartPayload()`, `GrindStrikePayload(int elapsedMs)`, `GrindDoublePayload(boolean accept)`. The server reads everything from the open menu.
S2C: `GrindOddsPayload(target, success, same, down, brk, fails, runeOk, List<ItemStack> cost, List<Integer> have, byte blockReason)` on every slot or inventory change · `GrindSpinPayload(int sweepMs, int readyMs, int perfectStart, int perfectLen, int goodLen, int timeoutMs, boolean isDouble)` (zones in permille of the bar) · `GrindResultPayload(byte outcome, int level, int fails, byte ringTier, int gemsOut, int gemsLost, List<ItemStack> remnant, boolean doubleOffer, int dblSuccess, int dblBreak, int dblNothingLevel)`. Outcomes: 0 success, 1 stays, 2 down, 3 saved by rune, 4 break, 5 nothing.

## AI tasks
- **Builder A (gear, starts first):** stub commit (design section 7), then `WeaponData`, `GearApi`, `ApothCompat` (weapon check, gems), data loader and sync, attribute hook for +N, tooltip, tags and default JSON, `/lbgear`. Settle the attribute event question (design section 8) and report which event is used.
- **Builder B (grind server):** block, block item, rune item, menu, `GrindNet`, pure `GrindRoll.roll(data, target, fails, bonusPermille, rune, random)` and `rollDouble(...)`, spin and offer state in the menu (server only), break handling, chat line. Wire `/lbgear sim` to `GrindRoll`.
- **Builder C (grind client):** `GrindScreen` with three states: odds card (bar up/stays/down/break, failstacks, rune slot, cost, one Grind button), timing needle, result (screen shake, sparks, popped gems, remnant, double-or-nothing buttons with its odds). Drawn with fills and vanilla sprites; block model reuses the vanilla grindstone, one 16x16 rune texture. Sounds are played by the server at the block.

Files: `mod/src/main/java/lastbastion/core/{gear,grind}/**`, `mod/src/main/resources/{assets,data}/**`, `mod/build.gradle`, `mod/gradle.properties`, `pack/kubejs/data/lastbastion/{forging,tags/item}/**`, `pack/mods/`, `docs/CONVENTIONS.md` (mod section), `tools/tests/scripts/` (grind test).

## AI checks (AI server only)
`/lbgear sim 8 0 10000` within 1 % of the table; `/lbgear set 7` changes the held sword's attack damage; change `grind.json`, `/reload`, sim shows the new numbers; an empty strike packet before `startTick` gives no bonus; `tools/server-check.ps1` clean.

## User test steps
1. Prism updates, join the test server, `/give @s lastbastion_core:grindstone`, place it
2. Put in an iron sword with ring 1 materials in the inventory: the card shows 100 % and the cost
3. Grind, stop the needle in PERFECT: the sword becomes +1 and its damage rises in the tooltip
4. Take double or nothing three times in a row, then walk away once
5. `/lbgear set 7`, socket a gem, grind without a rune until it breaks: gems pop or vanish, a few materials return, chat line for all
6. Same with a rune in the slot: the break becomes -1 and the rune is used up
7. Close the screen during the spin: materials are gone, the roll still happened
8. `/lbgear set 9`, grind to +10: glow, title, `/lbgear top` lists you

## Done when
User passes steps 1 to 8, AI checks pass, server log clean. Limits: stop and report after 6 hours per builder or two failed fixes of the same problem.
