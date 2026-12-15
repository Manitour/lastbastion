# S12 part 1: Live server runbook (writer, Sonnet, docs only)
Goal: one checklist the user and the host friend follow to bring the pack onto the live server (Birdflop EU, 20 GB) and run the closed test, and later the launch world. Plain steps, exact names, no explanations unless a step can go wrong.

## Write `docs/RUNBOOK.md` (max 150 lines)
1. Install: NeoForge version, server files from the pack (`tools/sync-server.ps1` does it locally: describe the same result for the host, who has no PowerShell), dev-only mods that must NOT go to the live server (WorldEdit).
2. `server.properties` values: everything `sync-server.ps1` sets plus `spawn-protection=0`, `max-players=32`, difficulty (open: the user decides), whitelist on.
3. JVM line from `C:/lastbastion-ai/review/speed.md`.
4. Pregeneration: Chunky in one run, ring 1 first (Structurify forgets its overlap list at a restart), time and disk estimate from `docs/STATUS.md`, no players online, no far `/locate`.
5. First start of a world, in order: full restart after the pack is installed, `/lb castle set`, the S08 place commands (`slices/S10-castle.md`), `/lb labyrinth protect`, the three `/lb boss place` commands, server claims, delete ProgressiveStages' example stages, check with `/lb status`, `/lb hall`, `/lb boss`.
6. Reset list for the switch from the test world to the launch world: what lives in the world (ledger, places, boss sites, claims, quest progress, player data) and what in config, so nothing from the test leaks into launch.
7. Daily: backup (what, where, how many), update the pack (`main` vs a `live` branch: note it as open), restart, the ledger backup and `/lb ledger new`.
8. Emergency: server hangs at "Saving worlds", watchdog crash, a ring opened by mistake (`/lb close`), a boss fight stuck (`/lb boss reset`).
Read facts from `docs/STATUS.md`, `docs/CONVENTIONS.md`, `tools/sync-server.ps1`, the slice briefs and `slices/R1-progress.md`; mark every fact you could not confirm with `(check)`. Change no other file.
