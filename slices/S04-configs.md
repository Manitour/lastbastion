# S04 Base configs
Goal: races, Apotheosis, Lootr, graves, fishing and combat start with the launch values from `docs/DESIGN.md` (sections 6, 7 and 12).

## User tasks
None before the AI tasks. Then the checklist below. Decided by the user: teams own land claims (`partyOwnedClaims = true`).

## AI tasks (builder)
1. **Races, Tensura:** all base races selectable except Lesser Daemon and Giant (Giant returns with ring 4, after launch).
2. **Races, Mysticism:** only Direwolf, Lesser Spirit and Forgotten. **Ascension** (`simply-tensura-addon`; confirm that this is the mod): Frog, Monkey, Gazer and the Hyperbolic Chamber off; its boss stats config stays on for other mods' bosses. Cover every way to get a race: the selection screen, random choice, reset items, commands for non-admins. If a race can't be switched off, don't remove the mod: report it.
3. **Final evolutions** with infinite regeneration: find them in the jars and lock their evolution items behind a ProgressiveStages stage that nobody gets at launch (suggested name `late_ring`). List the races and items in the report.
4. **Apotheosis:** Apothic Spawners and Apothic Enchanting features off, so vanilla spawners and enchanting behave normally. Affixes lifesteal (vampiric) and berserking never roll on loot, reforging or boss gear. World tier starts at Haven, and players can't raise it themselves (S06 raises it per ring).
5. **Apotheosis stations** (reforging, salvaging, gem cutting, augmenting, all tiers): no crafting recipe, not in loot. They stay available with `/give`, for the castle in S10. EMI shows no recipe for them.
6. **Lootr:** per-player chests, refresh every 7 real days, no decay. Check that dungeon chests of When Dungeons Arise, IDAS and Cataclysm convert.
7. **GraveStone:** a grave holds all items including Curios, only the owner (and admins) can open it, it never expires.
8. **Starcatcher:** the minigame replaces vanilla fishing; no treasure or explorer maps in its loot.
9. **Combat and keys:** Epic Fight lock-on has no key by default. The atlas gets a free default key instead of M (voice chat mute). Both only as defaults: a player's own key choice must survive pack updates (same preserve mechanism as S03).
10. `packwiz refresh`, `tools/sync-server.ps1`, then `tools/server-check.ps1` reaches "Done" without new errors. Check each value in the server's generated configs after the boot: a mod may reset a wrong key silently.

## Rules
- Adding or removing a mod is not allowed: report it with the reason.
- World-independent configs go in `pack/config/`, per-world ones in `pack/defaultconfigs/`. They must reach an existing world too, or the report says that a fresh world is needed.
- Scripts follow `docs/CONVENTIONS.md`, one feature per file, first line `// S04 <feature>`.
- If port 25565 is in use, the user runs the server: don't stop it, do the pack side and report. Don't commit or push.

## Files touched
`pack/config/`, `pack/defaultconfigs/`, `pack/kubejs/`, `pack/index.toml`, `pack/pack.toml`, `tools/` only if a script needs a fix.

## Test steps (user, about 20 minutes)
1. `/give @s tensura:character_reset_scroll`, use it: no Giant, Lesser Daemon, Frog, Monkey, Gazer. `/tensura edit race @s set tensura:demon_slime` is refused.
2. EMI: the 4 Apotheosis tables have no recipe; `/give @s apotheosis:reforging_table` works. An enchanting table opens the vanilla menu.
3. Hold a sword, `/apoth reforge apotheosis:mythic` 10 times: never life steal or overheal.
4. `/locate structure dungeons_arise:bandit_towers`: a chest opens as a Lootr chest. Die in survival with a Curios item: the grave returns everything.
5. Right-click a vanilla fishing rod, cast again: minigame.
6. Rename the instance's `options.txt`, start: lock-on unbound, atlas on comma. Rename it back.
7. Two players (else S12): own loot per player, a stranger can't break the grave, `/openpac-claims claim` lets teammates build but no outsider.

## Done when
The user passes every point of the checklist in game.
