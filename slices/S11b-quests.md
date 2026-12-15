# S11 part 2: Quest file chapter 1
Goal: a first version of FTB Quests chapter 1 that a new player can follow from the hall to the Orc War Camp. The user edits it afterwards in the FTB Quests editor; the AI writes the first version (decision 2026-12-14).

## Content
Design: `docs/DESIGN.md` section 13. Texts: `docs/texts/4-quests-chapter1.md` (draft, not approved: shorten where needed, keep the tone), story `docs/texts/2-story-book.md`.
Chapters or groups: Conscription · The Bastion (visit every castle room) · First steps (gear, Create andesite age) · Ring 1 (Labyrinth trial, a dungeon, Orc War Camp, depot deliveries) · Coming next (Dead King and Frostmaw teasers, locked or info only).

## Rules
1. Use only hooks that exist: advancements `lastbastion:conscripted`, `first_defense`, `orc_lord`, `dead_king`, `frostmaw`; item, kill, dimension, location and checkmark tasks. Castle rooms as location tasks: the coordinates don't exist yet, so use checkmark tasks with a `TODO location` note in the description, listed in the report.
2. Every quest must be doable in ring 1 with what is in the pack (check items, recipes, loot and the ring locks against `C:/lastbastion-ai/review/exploits.md`). The "Station" quest must not promise trains in ring 1 if they are not possible.
3. Rewards: crowns (S11 part 1) and small useful items, no end-game gear, nothing that skips a ring. Coins from quests are the main income: aim at about 3 silver for the whole chapter plus about 1 silver per hour of normal play elsewhere (see `s11_coins_config.js`), and say which numbers you would change in the coin config.
4. Each quest: short title, 1 to 3 short lines, one clear task. No walls of text. English. Lang keys only if FTB Quests needs them.
5. Quest file in the format FTB Quests 2101.1.41 writes itself (check the folder and file names by letting the AI server write an empty book first). One chapter file per group.
6. Team progress: quests are shared by FTB Teams party; check that a player without a party still progresses.

## Files touched
`pack/config/ftbquests/` (new), packwiz index. Nothing else; report needed script hooks instead of writing them.

## Test by the builder (AI server only)
Server check clean, the book loads without errors, a mock player completes the first 5 quests and gets the rewards, an item task and a kill task count.

## Done when
The user opens the book in game, follows chapter 1 without help and fixes texts in the editor.
