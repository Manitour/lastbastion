# Plan: Chapter 1 Lite (launch 2026-12-26)

Every slice ends with a user test. A slice is done only when the user reports "pass".
Revised 2026-12-14 after a review by Fable. The castle (user) is the bottleneck, so everything else works around it.
Worldgen freezes after S05: any later change to structures or biomes needs a new world.

| Slice | Days | Goal | Done when |
|---|---|---|---|
| S00 Setup | Dec 10 | Tools, repo, private local test server | Server starts and stops via script; the user joins on `localhost` |
| S01 Mod list | Dec 10–11 | Verified launch mod list | The user approves `pack/MODLIST.md` |
| S02 Pack | Dec 11–12 | packwiz pack, Prism auto-update, .mrpack export, server synced from the pack | Prism instance installs itself; game reaches the menu; server reaches "Done" |
| S02b Mod swap | Dec 12–13 | Pack matches the user's approval list of Dec 12 | Client updates itself and joins the local server |
| S03 Stability | Dec 12–13 | No crashes, acceptable performance | 20-minute play test without crash; spark report OK |
| S03b Atlas | Dec 14, max half a day | Sinytra Connector with Antique Atlas 4, Surveyor, Antique Claims and Antique Transport | Atlas opens, shows claims, no new crash in a 20-minute test |
| S04 Base configs | Dec 13–14 | Races, Apotheosis, Lootr, graves, fishing, combat defaults | Config checklist passes in game |
| S04b Combat swap | Dec 14, half a day | Better Combat instead of Epic Fight | Weapon checklist passes in game |
| S05 World | Dec 14–15 | Spawn at 0,0, structures per ring, no locators, dimension locks | Checklist passes in a fresh world; **worldgen frozen** |
| S06 Rings | Dec 15–17 | War ledger, border per ring, two keys, announcements, admin commands | Test run opens ring 2 correctly |
| S07 Danger and castle rules | Dec 17 | Mob scaling, safe zone, castle protection, station rules | Checklist passes |
| S08 Tutorial | Dec 18 | First-join flow, rules, starter kit, first defense (Memory Heart and launch event) | A new player runs the full flow |
| S09 Story bosses | Dec 14–16 | Orc War Camp, Dead King and Frostmaw arenas wired to the ledger | Each first kill counts once; repeat kills don't |
| S10 Castle | Dec 14–21 | Castle placed with all launch rooms and stations | Walkthrough passes |
| S11 Quests and coins | Dec 15–17 | FTB Quests chapter 1, coins, Create shops | A new player can follow chapter 1 |
| S12 Live server and closed test | Dec 16–21 | Pack on Birdflop, pregeneration, closed test with 2–3 players | Closed test passes; spark OK on the host |
| S13 Freeze and launch prep | Dec 14–23 | Final export, player install guide, backups, launch event dry run | A friend installs from the guide alone |
| Buffer | Dec 24–25 | Bug fixes only | — |
| Launch | Dec 26 | First defense with everyone | — |

## Day plan
| Day | AI | User |
|---|---|---|
| Dec 14 | Scripts, AI server, S09, install guide draft | Castle outlines; host friend: 25 GB disk, start date, second world folder possible? |
| Dec 15 | S11 coins and shops | Test S09, one sample quest chapter in the editor (10 min), castle |
| Dec 16 | S11 quest file, S12 runbook with a reset list; pregeneration on the host in one run, ring 1 first (17 to 26 h) | Test coins, castle |
| Dec 17 | Fable reviews all scripts, Opus fixes | Castle walls, plaza, hall |
| Dec 18–19 | Fixes, player instance zip | Castle rooms 3 to 6; evening of Dec 19: castle copy into the test world on the host, set the places |
| Dec 20–21 | Fixes from the closed test (keep 30 % of the weekly limit, it resets Dec 21 17:00 UTC) | Closed test on a **separate test world** (same seed), finish the castle. Dec 20: decide the fallback |
| Dec 22 | Fable reviews changed files | Final castle into the pregenerated launch world, set the places, a friend installs from the guide |
| Dec 23 | Freeze, export, backup | Dry run of the launch event |

## Who does what, per slice (rough)
- User-heavy: S00, S10 (castle building), S11 (checks and edits the generated quests), S12 (host friend), all tests.
- AI-heavy: S01 (researcher), S02–S09 (builder), S13 (guide text).

## Fallback
Behind schedule on Dec 20: launch with ring 1 and the Orc War Camp only. Rings 2 and 3 open one week later.
S03b fails or runs over: launch without the atlas and Connector, and ask the user about the native NeoForge ports.

## After launch (January, in this order)
1. Appraiser, shady dealer, Quartermaster and tokens
2. Upgrade gamble with the Anvil of Fate, sockets at the anvil (check overlap with the Forge Table +N first)
3. Residents and refugees
4. Herald and rumor board
5. Airships, once tested
(Forge add-on and custom weapons dropped by the user on 2026-12-17; only the Forge Table +N stays.)
7. Chapter 2: rings 4 and 5
