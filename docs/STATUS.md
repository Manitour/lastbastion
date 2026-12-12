# Status
Current: S05 World (not started; ask the user about the Nether in ring 2, DESIGN section 5)
Launch: 2026-12-26 · Freeze: 2026-12-23
Local LLM: on (qwen3.6:27b via Ollama)

## Done
- S00 Setup (2026-12-10): Java 21 Temurin, Prism, packwiz in `tools/bin/`, NeoForge 21.1.268 server in `server/`, scripts fixed, user joined the local server
- S01 Mod list (2026-12-10): `pack/MODLIST.md` approved as written (59 mods + 12 deps; 6 CurseForge only)
- S02 Pack (2026-12-12): packwiz pack on GitHub, Prism instance "Last Bastion" installs itself through the pre-launch command, `tools/sync-server.ps1` fills `server/` from the pack
- S02b Mod swap (2026-12-12): 97 mods + Fresh Animations per the approval list; the user passed the combined S02/S02b client and server test
- S03 Stability (2026-12-12): user passed the play test: no crash, 600 FPS, TPS 20, median MSPT 7.4 with one player. Broken datapack files fixed, Distant Horizons radius 128. Iron's Spells first-person settings stay `true` (no clash found in the code)
- S03b Atlas (2026-12-12): Antique Atlas 4 through Sinytra Connector, shows only explored land plus claims; user passed the client test at 600 FPS (MSPT not reported). Surveyor settings are enforced by the server (`surveyor.toml`)
- S04 Base configs (2026-12-12): user passed the test. Races, Apotheosis, Lootr, graves, fishing, default keys, team claims. Final evolutions are blocked by script until `/stage grant <player> lastbastion:late_ring`

## Open issues
- `tools/ask-local.ps1` not yet tested with qwen3.6:27b; the first worker that uses it checks it
- `tools/modrinth-check.ps1` is refused by the permission check (`-ExecutionPolicy Bypass`); workers query the Modrinth API directly
- S13: check whether a CurseForge app export is possible for players
- S12: set server view distance 8 and simulation 6 on the live server too (locally `sync-server.ps1` does it)
- Voice chat: noise suppression doesn't load on the user's PC; audio untested (S12)
- S04 limits: no "Too Expensive" at the anvil; explosions make spawners unstable; IDAS containers without a loot table are first come, first served; Lootr's 7 days count only while the server runs
- S05: 10 IDAS loot tables fail to load (unknown item IDs, probably from mods not in the pack) in 5 structures: Archmages Tower, Dread Citadel, Enchanting Tower, Haunted Manor, Labyrinth. Switch these structures off or fix their loot before worldgen freezes
- S12: delete ProgressiveStages' 50 example stages on the live server (`config/progressivestages/stages`; some lock the enchanting table)
- S12 closed test: two-player checks from S04 step 7 if the user tested alone. Claims made before joining a team stay personal; only team owner and officers can claim
- A mod added later needs its enchantments in `apotheosis/enchantments.cfg`, or their max level rises
- S12 closed test: every modded armour set and Tensura size in battle mode, Fresh Animations on zombies/skeletons/piglins, Tensura skills still hurt mobs inside the castle claim
- S12 closed test: atlas tiles in modded biomes (63 have no tile of their own: Twilight Forest, Undergarden, Aether, Tensura, Mysticism); the S03b test reported none missing
- S13: the player instance zip must contain `packwiz-installer.jar` and use `--bootstrap-no-update` in the pre-launch command; otherwise GitHub's limit (60 requests per hour per IP) blocks the start with a 403 (seen 2026-12-12)
- Key defaults (atlas on comma, lock-on unbound) reach only fresh installs; the user's own instance keeps its old keys

## Decisions
- Antique Transport stays, with tracks, trains and stations switched off (they ignore exploration; a player can turn them on in his own config); user, 2026-12-12
- Distribution: Prism + packwiz auto-update (pack hosted in a public GitHub repo). No .mrpack. Players get a Prism instance zip without mods inside
- Mod list: the user's approval list of 2026-12-12 is binding (details in `slices/S02b-modswap.md`); libraries an approved mod requires need no extra approval
- Mowzie's Mobs 1.8.2 stays although two attack animations are broken in the mod itself (Umvuthi "supernova", Elokosa "attack_single"); user, 2026-12-12
- Apotheosis gems with life steal or overheal (guardian, royalty, blood_lord) are out for now; undo: delete the file in `pack/kubejs/data/apotheosis/gems/`; user, 2026-12-12
- Land claims belong to teams (`partyOwnedClaims = true`); user, 2026-12-12
- Claims: Open Parties and Claims instead of FTB Chunks. No Waystones, no Xaero maps, no seasons. Fishing: Starcatcher
- Later chapters: Create Aeronautics + Sable, Deeper and Darker, Eternal Starlight
- Workers: the manager picks the model per slice (builder Opus by default, Sonnet for simple config work; researcher Sonnet)
- Test server: local and private; join with `127.0.0.1:25565` (`localhost` gets refused)
- NeoForge version: 21.1.268 (server and Prism instance "LB-dev")
- Live server: Birdflop EU, 20 GB, run by the host friend
- Special services exist only in the castle (see docs/DESIGN.md)
- Support session "LB Support" (pinned, Sonnet, read-only) handles how-to questions
- Chapter end: slice briefs deleted, summary kept in `docs/chapters/`
