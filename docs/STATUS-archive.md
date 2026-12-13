# Status archive
- S00 Setup (2026-12-10): Java 21 Temurin, Prism, packwiz in `tools/bin/`, NeoForge 21.1.268 server in `server/`, scripts fixed, user joined the local server
- S01 Mod list (2026-12-10): `pack/MODLIST.md` approved as written (59 mods + 12 deps; 6 CurseForge only)
- S02 Pack (2026-12-12): packwiz pack on GitHub, Prism instance "Last Bastion" installs itself through the pre-launch command, `tools/sync-server.ps1` fills `server/` from the pack
- S02b Mod swap (2026-12-12): 97 mods + Fresh Animations per the approval list; the user passed the combined S02/S02b client and server test
- S03 Stability (2026-12-12): user passed the play test: no crash, 600 FPS, TPS 20, median MSPT 7.4 with one player. Broken datapack files fixed, Distant Horizons radius 128. Iron's Spells first-person settings stay `true` (no clash found in the code)
- S03b Atlas (2026-12-12): Antique Atlas 4 through Sinytra Connector, shows only explored land plus claims; user passed the client test at 600 FPS (MSPT not reported). Surveyor settings are enforced by the server (`surveyor.toml`)
- S04 Base configs (2026-12-12): user passed the test. Races, Apotheosis, Lootr, graves, fishing, default keys, team claims. Final evolutions are blocked by script until `/stage grant <player> lastbastion:late_ring`
- S04b Combat swap (2026-12-13): Better Combat and Combat Roll instead of Epic Fight; user passed the test
- S05 World (2026-12-13): seed 3931107 with climate 3373, rings of 5,000 blocks, structure rules without overlaps, dimension locks, warp pads out, six shaders; user passed, worldgen frozen. Details in `pack/WORLDGEN.md`
