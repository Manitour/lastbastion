# S06 Rings
Goal: the war ledger. It knows every ring and its two keys, opens the next ring (border, dimensions, world tier, show for everyone) and is run by admin commands (`docs/DESIGN.md` sections 2, 3, 5, 7). Worldgen is frozen: touch no worldgen, climate or Structurify file.

## User decision (2026-12-13)
When both keys are turned the next ring opens at once: `openMode` = `auto` is the default. Build `admin` too (ledger says "ready", an admin starts the opening) as a switch.

## AI tasks (builder, Opus, 75 minutes by the clock)
1. **Ledger** in `server.persistentData.lb`: open ring (starts at 1), per ring both keys with time and name, depot counters, depot and sign positions. All numbers (ring sizes, goals, growth time, openMode) in one file at the top level of `kubejs/config/` or one script, with comments. S09 and S11 need small functions: turn a key, read the state, "depot batch delivered" event.
2. **Border:** Overworld side 10,000 / 20,000 / 30,000, centre 0,0, grows over 60 s. The Nether gets 1/8 of it, reapplied after every Overworld change and every server start (vanilla copies the Overworld border to all dimensions). The client only knows the Overworld border: send Nether players the right one on login, respawn and dimension change, or they rubber-band at an invisible wall.
3. **Other dimensions:** read the coordinate scale of the Twilight Forest, Undergarden, Aether and Labyrinth. A portal built at the ring edge must not lead outside the border. Set their border if needed.
4. **Opening a ring:** stages `lastbastion:ring_2` and `lastbastion:ring_3` (ProgressiveStages, one grant opens for all), Apotheosis world tier for everybody (Haven, Frontier, Ascent), also for players who join later. Title, sound and a chat line for all. Ring 3's keys lead to "Chapter 2 is coming" and open nothing.
5. **Depot:** an admin looks at a container and registers it (several containers and several signs allowed, e.g. one at the station and one in the War Room). Every few seconds the script takes the goods the current ring still needs; the rest stays inside. Must work with hoppers, Create funnels and trains. A registered sign shows the counters. Ring 1: 1,000 food and 256 andesite alloy. Ring 2: 256 brass ingots and 512 train tracks. Food counts per item with at least 4 hunger points and no harmful effect. Chat line at 25, 50, 75 and 100 %.
6. **Commands:** `/lb status` for everyone. Admins (level 2): `/lb key <ring> <warriors|civilians> <on|off>`, `/lb open <ring>`, `/lb close <ring>`, `/lb depot set|sign|add <item> <n>|reset`, `/lb mode <admin|auto>`. `close` puts border, stages and tier back and moves players outside the border to 0,0.
7. Restart safety: a stop during border growth ends in the final size; keys, counters and stages survive.

## Files touched
`pack/kubejs/server_scripts/lb/s06_*.js`, maybe `pack/kubejs/startup_scripts/lb/`, `pack/kubejs/assets/lastbastion/lang/`, packwiz index.

## Test by the builder
`tools/server-check.ps1` clean, then with `-Commands`: both keys of ring 1, open, status, border of Overworld and Nether, restart, status again, close. Never delete `server/world-s04`. If port 25565 is in use, the user runs the server: don't stop it. No commit, no push.

## Test steps (user)
1. `/lb status`: ring 1, both keys open. Fly to 5,000: border there.
2. Register a chest and a sign, put in bread and andesite alloy by hand and by Create funnel: sign counts, berries stay in the chest.
3. Turn the warriors' key, fill the depot (`/lb depot add`), open ring 2: title, sound, border at 10,000 after 60 s.
4. Survival mode: the Nether works, its border is at 1,250, no rubber-banding. The Aether is still sealed.
5. Restart the server: `/lb status` unchanged. `/lb close 2`: back to ring 1.

## Done when
The user passes the test steps: a test run opens ring 2 correctly.
