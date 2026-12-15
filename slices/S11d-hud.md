# S11d Simple launch HUD
Goal: a calm, vanilla-style HUD for launch. User decision 2026-12-15: keep it simple now, full HUD rework in January. Facts: `slices/HUD-lookup.md`.

## Spec
- Vanilla layout stays: hearts, armour, hunger, air, XP, hotbar, vanilla boss bar.
- Tensura's own HUD off (`config/tensura/client/hud_config.toml`: `tensuraHud=false`, `vanillaHud=true`, ship the file in the pack). Check first: if a config key keeps only Tensura's skill slots and cooldowns, keep them; else report what is lost.
- New, drawn by Last Bastion Core: one compact text row in vanilla pixel style, right side directly above the hunger row: small icon + number per resource, e.g. `5.5k` magicules (purple), `3.2k` aura (gold), `120` mana (blue). A value the player doesn't have (max 0) is not shown. No stacked bars. Must move up together with the air bubbles when they show.
- Iron's mana bar off (cancel `irons_spellbooks:mana_overlay`), its cast bar and spell wheel stay.
- ProgressiveStages goal bar off (`progressivestages:active_goal_bar`).
- Bosses Rise roll off (`block_factorys_bosses-server.toml`, "Can players use the Roll ability" = false); Combat Roll stays.
- Quark Usage Ticker, Elytra Indicator, Hotbar Changer off in `quark-common.toml`.
- Check no other mod overlay lands on top of the new row (TF, Aether, Undergarden, Farmer's Delight, Create air).

## Files touched
`mod/` (HUD class only, don't change the wallet), `pack/config/` (tensura client, bosses, quark), `pack/index.toml`, `slices/S11d-progress.md`.

## User test steps (after the S11c wallet test, same batch if possible)
1. Join the test server: vanilla hearts and hunger, no Tensura bars, row with your resources above hunger
2. Use a skill and a spell: numbers go down and back up
3. Dive under water: the row moves above the bubbles
4. No second roll HUD; Combat Roll still works

## Done when
User passes 1 to 4; server log clean.

## Limits
Stop and report after 3 hours, or after two failed fixes of the same problem.
