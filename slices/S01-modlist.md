# S01 Mod list
Goal: a verified launch mod list the user approves.

## AI tasks (researcher)
1. Run `tools/modrinth-check.ps1 -List pack/candidates.txt`.
2. Resolve every "NOT A SLUG" line by picking the right candidate, and check it again.
3. For mods without a Modrinth NeoForge 1.21.1 version: check CurseForge, note "CurseForge only" and the license.
4. Answer the open questions in `pack/candidates.txt` (lines starting with `#?`).
5. Add required dependencies that are missing from the list.
6. Write `pack/MODLIST.md`: one table per group from the candidates file, columns name | slug | version id | side | source | notes. Put every problem in a short "Decisions for the user" list at the top.

## User task
Read the "Decisions for the user" list in `pack/MODLIST.md` and cut what you don't want. Reply with your choices, or "approve".

## Done when
The user approves the list.
