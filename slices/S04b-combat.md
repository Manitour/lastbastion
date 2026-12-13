# S04b Combat swap
Goal: Better Combat replaces Epic Fight (decided by the user and the host friend, 2026-12-13). Starts after S05 run 2d, because both change `pack/`.

## User tasks
None before the AI tasks. Combat Roll is approved (user, 2026-12-13).

## AI tasks (builder)
1. **Out:** Epic Fight, Epic Fight Mod Compat, Epic Fight Weapons Compat, Epic Fight x Iron's Spells, Epic Fight X Punchy! Neo, Epic Fight Auto Combat, and the Tensura Epic Fight datapack (`pack/kubejs/data/tensura/capabilities/`, `pack/kubejs/data/minecraft/capabilities/`, its licence text). Remove leftover configs, key defaults and scripts that belong only to Epic Fight. Drop a library only if nothing else needs it.
2. **In:** Better Combat 2.4.0+1.21.1-neoforge (needs playerAnimator and Cloth Config, both in the pack), pinned, both sides. Combat Roll 2.0.6+1.21.1-neoforge, pinned, both sides.
3. **Keep:** Punchy!, Not Enough Animations, 3D Skin Layers, Shoulder Surfing Reloaded. Read their descriptions and Better Combat's for known conflicts and report them. `bettercombatpunchyfix` (beta) is not approved: only mention it if it is needed.
4. **Weapons:** built-in Better Combat data exists in Tensura (148 files), Iron's Spells (19), Cataclysm (10), Bosses'Rise (5) and Mysticism (2). List all other melee weapons of the pack without data, see which ones Better Combat's fallback rules cover, and write missing `weapon_attributes` files into `pack/kubejs/data/`.
5. **Balance and safety:** attacks don't hit team members, villagers or pets by accident (Better Combat's target settings), and claims still protect. Combat Roll: one roll with a cooldown for everyone; its enchantments go into `apotheosis/enchantments.cfg`, or their max level rises. Apotheosis affixes and Iron's Spells weapons keep their stats.
6. **Keys:** no default key clashes with the atlas (comma) and voice chat (M). Defaults only, players keep their own keys.
7. Update `pack/MODLIST.md`, `packwiz refresh`, `tools/sync-server.ps1`, `tools/server-check.ps1` reaches "Done" without new errors. No Epic Fight mention left in the pack.

## Rules
- Time limit 45 minutes by the clock. No other mods. Don't touch worldgen files. Don't commit or push.

## Test steps (user, about 10 minutes)
1. Start the game: no missing-mod message, the world loads.
2. Hit with a vanilla sword, a Tensura katana and great sword, a Cataclysm and an Iron's Spells weapon: combo swings, several mobs hit at once.
3. First person (Punchy) with and without shaders: the weapon shows once.
4. Change the Tensura race to a small and a large one and wear modded armour: animations look right.
5. Dodge with the roll key: it works, and the cooldown shows.
6. Cast a spell, use a bow, a shield and a Create tool: nothing is blocked.
7. FPS compared with before.

## Done when
The user passes the checklist.
