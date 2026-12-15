# R1 progress
Part 1 (bugs, 2026-12-15 00:35-02:10) finished and reported: all A, B, short C; tests kept in tools/tests (run.ps1, README). Regression then green.
Part 2 (builder 2, 02:07-03:05) finished, report sent. Speed 2-4 and structure 1-4 done, structure 5 in part. Tested on AI copies (deleted after):
- speed (tests/scripts/perfcode.js, old vs new handler code in one run, best of 9): griefing outside arenas 28.3 -> 6.1 us/event, inside an
  arena 15.6 -> 10.8, join fresh entity 10.8 -> 6.9, join from disk 19.8 -> 18.6; orc provoke walk 3.8 us per entity -> list of 21 < 50 us.
  Rates with 2 players at the orc camp: griefing 160-380/s, join 3-7/s. spark not used (shared machine, timings 2x noisy).
- structure 1: tools/script-check.js (+ script-check/Parse.java), run first by server-check.ps1; const-in-block fixed (castle, danger, tests).
- structure 2: s00_core.js; alarm tested (castle class broken on the AI copy -> only s07_castle missing, red ALARM line).
- structure 3: ledger version 2 + MIGRATIONS; old shape written then migrated (sums kept), hall reset keeps unpaid; backup restore keeps version.
- structure 4: castle/arenas via LB.claims (558 + 47 chunks unchanged, clear/set same, breaks refused).
- structure 5 part: LB.writeSign, LB.levelOf, LB.depot.containers (dye kept). Skipped LB.spots (lists check different things), LB.ringAt (changes coins).
- regression green: rings open/close + borders, depot pay (5 + 15 copper), castle clicks, accept + kit, heart x2 + death, city start/stop,
  Orc Lord (nowaves) / Dead King / Frostmaw 2p won, coins convert, ledger backup. Final server-check 27/27 clean, packwiz index refreshed.
Note: fight_orc_lord_2 with waves: bots never clear wave 1 (test limit, README); arena griefing kept the palisade (629/629).
Part 3 (builder 3, from 03:45; fresh.md + coins.md + 2 quest hooks). All below in pack, server-check clean, script-check clean:
- fresh: B1 boss can't be hurt by players outside its arena (lang boss.from_outside), B2 frozen -> hall displays kept, B3+C3 RUNBOOK, C0 raid.stop
  in EntityJoin, C1 try around relic signs, C2 lectern copies swept at login + toss cancelled, C6 hall only from tensura:labyrinth, C8 CONVENTIONS.
- coins: B1 s11_income per chest (credit = share of chest gain + depot takes, s06_depot batch.taken; proportional batch share), C7 settle on
  logout, B2 OPAC itemUseProtectionExceptionList, B4 mobs.dailyCap 20 (lb.players.<uuid>.drops; raid mobs none), C6 locked overflow, C9 held click.
- hooks: advancements lastbastion:depot_food, lastbastion:depot_alloy (first paid batch). Tests: tools/tests/scripts/coins3.js (depot2p, coins3),
  bosses.js fight_dead_king_2_outsider. Skipped: coins B3 + C5 (user), fresh C4 C5 C7 C9.
- tested green: depot2p (2 players, partner, basket, logout, alloy, hooks), coins3/r3drops (cap 20 then stop, coins reach the ground),
  C9, locked overflow, convert, r1castle, r1accept, renew, left, r1city, r1lab, claims, r3ledger (normal world); bosses: Dead King 2p + outsider
  (outsider hits 0 damage, action bar shown), Orc Lord nowaves 2p, Frostmaw 2p all won. packwiz refreshed. DONE except: ledger restore/freeze
  run not done (boot OOM 10:02, then only 6.4 GB free RAM). AI server clean (no lock, no world-r3, no test scripts).
