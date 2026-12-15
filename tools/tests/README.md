# Mock-player tests (AI test server only)

Scripted tests with fake players for the AI test server `C:/lastbastion-ai/server`. Never copy anything from here into `pack/` or onto the live server.

- `mock/lbmock-1.jar`: a tiny NeoForge mod (source `mock/Mock.java`) that adds fake players: join, leave, respawn, and it records what they are sent (chat, titles, screens).
- `scripts/mock.js`: the global `T` (join, leave, respawn, click, cmd, where, inv, log) and the step runner. Every test is `T.tests.<name> = server => [[ticks, () => { ... }], ...]`; a step that returns `'again'` runs again a second later.
- `scripts/*.js`: the tests. `r1.js` (R1 fixes: r1info r1castle r1accept r1dim r1lab r1bolts), `bosses.js` (fight_<boss>_<players>, e.g. fight_frostmaw_3), `speed.js` (crowd), `hall.js` and `hall2.js` (S08 hall, defense: left, bot1 to bot3, ...), `coins.js` and `coins2.js` (S11), `perf.js` and `perfcode.js` (speed: cost of our event handlers, event rates), `ledger.js` (ledger version: `oldledger`, stop, then `newledger` in a second run on the same copy), `claims.js` (castle and arena claims), `wallet.js` (S11c wallet: `walletA`, stop, then `walletB` in a second run on the same copy). Most expect the AI test world with the hall at 155 73 -64 and the three boss sites placed.

`tools/server-check.ps1` first runs `node tools/script-check.js` over the pack and these test scripts.

Run (from `C:/lastbastion`, the AI server must be stopped and synced with `tools/sync-server.ps1`):

    cp -r C:/lastbastion-ai/server/world C:/lastbastion-ai/server/world-test    # work on a copy
    powershell -NoProfile -ExecutionPolicy Bypass -File tools/tests/run.ps1 -World world-test -Tests "r1info r1castle fight_orc_lord_2"

Far from spawn the fake players keep no chunks loaded (they send no movement packets): pass `-Before "forceload add x1 z1 x2 z2"` for boss arenas, as in `-Before "forceload add 4016 80 4072 136" -Tests "fight_orc_lord_2_nowaves"`. With waves (`fight_orc_lord_2`) two bots did not clear the first wave in 300 s (twice, 2026-12-15): for the boss use `_nowaves` (it kills the orcs every 3 s).

`run.ps1` copies the jar and the scripts in, boots the server through `tools/server-check.ps1`, runs `/lbtest <names>` (one after the other), waits for `LBTEST-ALL-DONE`, then removes jar and scripts again. Test lines start with `LBT` in the output. Delete the world copy afterwards.
