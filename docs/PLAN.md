# Plan: Chapter 1 Lite (launch 2026-12-26)

Every slice ends with a user test. A slice is done only when the user reports "pass".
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
| S09 Story bosses | Dec 18–19 | Orc War Camp, Dead King and Frostmaw arenas wired to the ledger | Each first kill counts once; repeat kills don't |
| S10 Castle | Dec 19–20 | Castle placed with all launch rooms and stations | Walkthrough passes |
| S11 Quests and coins | Dec 20–21 | FTB Quests chapter 1, coins, Create shops | A new player can follow chapter 1 |
| S12 Live server and closed test | Dec 21–22 | Pack on Birdflop, pregeneration, closed test with 2–3 players | Closed test passes; spark OK on the host |
| S13 Freeze and launch prep | Dec 23 | Final export, player install guide, backups, launch event dry run | A friend installs from the guide alone |
| Buffer | Dec 24–25 | Bug fixes only | — |
| Launch | Dec 26 | First defense with everyone | — |

## Who does what, per slice (rough)
- User-heavy: S00, S10 (castle building), S11 (quests in the FTB Quests editor), S12 (host friend), all tests.
- AI-heavy: S01 (researcher), S02–S09 (builder), S13 (guide text).

## Fallback
Behind schedule on Dec 20: launch with ring 1 and the Orc War Camp only. Rings 2 and 3 open one week later.
S03b fails or runs over: launch without the atlas and Connector, and ask the user about the native NeoForge ports.

## After launch (January, in this order)
1. Forge add-on v1: forging minigame and rarity roll, replacing the Apotheosis stations
2. Appraiser, shady dealer, Quartermaster and tokens
3. Upgrade gamble with the Anvil of Fate, sockets at the anvil
4. Residents and refugees
5. Herald and rumor board
6. Airships, once tested
7. Chapter 2: rings 4 and 5
