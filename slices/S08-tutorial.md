# S08 Tutorial and first defense
Goal: a new player joins, picks a race, accepts the rules, gets his kit and fights a first defense, without help and without an admin (`docs/DESIGN.md` section 10). Worldgen is frozen: touch no worldgen, climate or Structurify file.

## User tasks
Done (2026-12-13): flow below and `docs/texts/3-rules-board.md` approved. No coordinates needed: every place is set in game with a command, now in a test hall, later in the real castle.

## AI tasks (builder, Opus, 75 minutes by the clock)
1. **Places, set by command** (admin only, stored in `server.persistentData.lb`, shown by `/lb hall`): `/lb hall spawn` (player position and view, also world spawn with radius 0; check `s05_world_spawn.js`), `/lb hall area <x1 y1 z1> <x2 y2 z2>`, `/lb hall board` (rules panel on the wall the admin looks at), `/lb hall button` (the button he looks at becomes "accept"), `/lb heart button` and `/lb heart center` (Memory Heart), `/lb plaza center` (city heart). Without a hall spawn the whole flow is off, so singleplayer stays normal.
2. **First join:** teleport to the hall spawn, Tensura's race screen opens by itself. Until a player has accepted, he stays in the hall: the area is checked once per second, outside means back to the spawn with one line why. Others can't let him out by holding the door open.
3. **Rules panel:** one or two `text_display` entities with the text of `docs/texts/3-rules-board.md`, readable from 8 blocks. Running the command again replaces the old panel. `/rules` shows the same text in chat, for everybody.
4. **Accept:** the button, or `/rules accept`. No race yet: no accept, reopen the race screen if Tensura has a way, else say what to do. Accepting gives the kit exactly once (wooden sword, shield, 8 bread, FTB Quests book), a title and a sound, and frees the player. Full inventory: drop the rest at his feet.
5. **Memory Heart:** Gateway `lastbastion:memory_heart`, three waves beatable alone with the kit (tune): 4 zombies; 3 zombies and 2 skeletons; 2 spiders and 1 "Breaker" (husk, iron armour, double health). The button starts it at the centre, one at a time, 60 s pause after it. Everybody may repeat it; the reward (8 iron ingots, 5 levels, tune) comes once per player.
6. **City heart (launch day):** `/lb defense start [small|medium|large]`, `/lb defense stop`. Gateway at the plaza centre in three sizes for 5, 10 and 15+ players, default by the number of players within 100 blocks. Wave 3 has 1 to 3 ravagers and one named captain. The commander speech runs before wave 1 (title or chat, a few seconds per line).
7. Texts for 5 and 6 from `docs/texts/6-first-defense.md`, in the lang file. Wave, victory and defeat lines go only to players within 100 blocks.
8. **Fair fights:** event monsters drop no items and no XP, don't burn in daylight, break nothing and disappear on stop, defeat or server restart. Death inside the protected castle area keeps items and levels, no gravestone.
9. **Quest hooks (S11):** advancements `lastbastion:conscripted` (rules accepted) and `lastbastion:first_defense` (either event won, for every player near it). No other state needed for quests.
10. `/lb hall reset <player>` puts a player back to "new" (kit, flags, advancements), for tests.
Numbers and lists go into `s08_tutorial_config.js` in the style of `s07_danger_config.js`.

## Files touched
`pack/kubejs/server_scripts/lb/s08_*.js`, `s06_commands.js` (only to add commands), `s05_world_spawn.js` (only the spawn point), `pack/kubejs/data/lastbastion/` (gateways, advancements), `pack/kubejs/assets/lastbastion/lang/`, packwiz index.

## Test by the builder
`tools/server-check.ps1` clean. In `server/world` only: build a plain test hall, a test Memory Heart (round, 30 wide) and a flat plaza with `/fill` inside the protected area, at least 100 blocks from 0,0, and set all places. Mock player: leaving before accepting fails, accept without a race fails, kit comes once, relog and restart keep the state, both Gateways run to the end and fail cleanly, death keeps items. Ring 1 state stays. Never delete `server/world-s04`. If port 25565 is in use, the user runs the server: don't stop it. No commit, no push.
Report the coordinates of the test places and the full command list for the real castle (used in S10 and S12).

## Done when
The user runs the whole flow as a new player in the test hall. The real places are set in S10, the event with 2 to 3 players is tested in S12.

## Test places (`server/world`, floor at y 72)
Hall spawn 155 73 -64, area 145 72 -71 to 165 79 -57, panel 155 76 -72, button 162 74 -71, door 155 73 -56 · Memory Heart centre 155 73 -36, button 151 74 -48, entrance 155 73 -52 · Plaza centre 152 73 2
