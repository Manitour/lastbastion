# S02 Pack
Goal: a packwiz pack built from `pack/MODLIST.md` that installs itself in Prism, syncs the local server and exports a .mrpack.
Pack URL (repo is public): `https://raw.githubusercontent.com/Manitour/lastbastion/main/pack/pack.toml`

## AI tasks (builder)
1. `packwiz init` in `pack/`: name "The Last Bastion", author "Manitour", version 0.1.0, MC 1.21.1, NeoForge 21.1.268.
2. Add `pack/.packwizignore` so `MODLIST.md`, `candidates.txt` and other notes are not part of the pack.
3. Add every mod and dependency from MODLIST.md, version pinned (Modrinth first; CurseForge-only ones with `packwiz curseforge add` and a file id). Set `side` per MODLIST. `packwiz refresh`; the mod count must match MODLIST (59 + 12).
4. Download the latest `packwiz-installer-bootstrap.jar` (github.com/packwiz/packwiz-installer-bootstrap releases) into `tools/bin/`.
5. Write `tools/sync-server.ps1`: installs the server-side mods and configs from `pack/` into `server/` (packwiz-installer-bootstrap `-g -s server`, against `packwiz serve` on localhost or a file URI) and removes mods no longer in the pack. Stops any `packwiz serve` it started.
6. Run sync, then `tools/server-check.ps1` until the server reaches "Done" with no mod errors. Fix by version pins; never drop a mod (report instead).
7. `packwiz modrinth export` into `exports/`. Check the 6 CurseForge-only mods in (a) the packwiz-installer client download and (b) the .mrpack. If one can't be distributed, list options in the report; don't remove it.
8. Settle the MODLIST UNVERIFIED items a server boot can show (FTB Teams/Chunks/XMod). Sodium+Iris with Epic Fight stays for the S03 client test.
9. Update MODLIST.md version ids if any pin changed.

## User tasks (after the manager pushes the pack)
1. Copy `tools/bin/packwiz-installer-bootstrap.jar` into a new Prism instance "Last Bastion" (MC 1.21.1, NeoForge 21.1.268), its `minecraft` folder.
2. Instance → Edit → Settings → Custom commands → Pre-launch command (exact text from the builder's report).
3. Set max memory as the report says. Play → installer downloads → main menu.
4. Start the local server, join `127.0.0.1:25565`.

## Files touched
`pack/pack.toml`, `pack/index.toml`, `pack/mods/*.pw.toml`, `pack/.packwizignore`, `pack/MODLIST.md`, `tools/sync-server.ps1`, `tools/bin/` (gitignored), `exports/` (gitignored)

## Test steps
User tasks 1 to 4. Report "pass", or the first error line / installer message.

## Done when
Prism instance installs itself from GitHub and reaches the main menu; it joins the local server; `server-check` reaches "Done".
Decision (user): no .mrpack (it would carry All Rights Reserved CurseForge jars). Players install via a Prism instance zip with no mods inside (S13); CurseForge app export to be checked in S13.
