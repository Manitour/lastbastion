# S09 Story bosses
Goal: the Orc War Camp, the Dead King and Frostmaw can be fought in their own protected arena, and the first kill of each turns the warriors' key of its ring (`docs/DESIGN.md` sections 3 and 4). Worldgen is frozen: placing things with commands is fine, changing worldgen, climate or Structurify files is not.

## User tasks
Only the test. No camp building: the AI places a usable camp, the user may improve it later in creative.

## AI tasks (builder, Opus, 90 minutes by the clock)
1. **Spots (Overworld, see `pack/WORLDGEN.md`):** Orc War Camp 4044 108, Catacombs -5912 1384, Frostmaw 12440 -6856.
2. **Setup by command**, because it is repeated on the live world: `/lb boss place <orc_lord|dead_king|frostmaw>` places the site (Catacombs and Frostmaw with `/place structure`) and stores its arena; `/lb boss arena <id> <x1 y1 z1> <x2 y2 z2>` corrects it, `/lb boss altar <id>` makes the block the admin looks at the altar, `/lb boss` shows everything, `/lb boss reset <id>` clears a running fight. Stored in `server.persistentData.lb`. Placing twice must not stack two sites.
3. **Orc War Camp:** first check whether a Tensura orc structure can be placed there as the camp. If not, a simple one from blocks: palisade, 4 to 6 tents, fires, an altar in the middle, at least 30 x 30 free ground to fight. Follow the terrain, no floating parts. The altar starts a Gateway: three waves of orcs, then the Orc Lord with tripled health.
4. **Dead King and Frostmaw:** use the mods' own boss and its own way to start, if it works after `/place`. After a kill the altar brings the boss back for groups that come later. All altars: one fight at a time, 20 minutes pause after a kill (tune), and the story boss never despawns during a fight with players near.
5. **Strength:** health grows by 40 % per extra player in the arena at the start, at most 6 times (tune). The S07 distance scaling does not touch these bosses.
6. **First kill:** counts only inside the arena, only for the story boss (a natural or spawned one elsewhere gives loot only), and turns the key through `LB.turnKey`. Store the names of all players in the arena and the date. Repeat kills: loot, no key, no announcement to everybody.
7. **Relics:** `/lb boss sign <id>` fills the sign the admin looks at with boss, names and date; it updates by itself after the first kill (pattern: the depot sign of S06). Used in the Hall of Relics (S10).
8. **Arena protection:** nobody breaks or places blocks, no explosion or mob grief, same mechanism as the castle (S07), but PvP rules stay as outside. Fighting, spells and gravestones must work: a player who dies there must get his items back.
9. **Quest hooks (S11):** advancements `lastbastion:orc_lord`, `lastbastion:dead_king`, `lastbastion:frostmaw` for every player in the arena at any kill, also repeat kills.
10. **Texts:** names, summon, half health, death and chat lines from `docs/texts/5-bosses-and-rings.md` part A, to players in the arena; the first-kill line to everybody. New lang keys only, don't reorder the file.
Numbers and lists go into `s09_bosses_config.js` in the style of `s08_tutorial_config.js`.

## Files touched
`pack/kubejs/server_scripts/lb/s09_*.js`, `pack/kubejs/data/lastbastion/` (gateway, advancements, structure), `lang/en_us.json` (add only), packwiz index. s06 to s08 files: only a small hook if there is no other way, and name it in the report.

## Test by the builder (AI server only, never `server/`)
Check script clean. Place all three sites in a copy of the world. Mock players: one full fight each, key turns once, second kill turns nothing, kill outside the arena turns nothing, restart in mid-fight leaves no boss or gateway behind, block breaking fails, death returns the items, ring 2 opens after Orc Lord plus depot, the sign fills. Time how long `/place` blocks the server.

## Done when
The user beats or kills each boss once in his test and the keys turn. Real strength with several players is tuned in S12.
