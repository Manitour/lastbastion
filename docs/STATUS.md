# Status
Current: S02 Pack (not started)
Launch: 2026-12-26 · Freeze: 2026-12-23
Local LLM: on (qwen3.6:27b via Ollama)

## Done
- S00 Setup (2026-12-10): Java 21 Temurin, Prism, packwiz in `tools/bin/`, NeoForge 21.1.268 server in `server/`, scripts fixed, user joined the local server
- S01 Mod list (2026-12-10): `pack/MODLIST.md` approved as written (59 mods + 12 deps; 6 CurseForge only)

## Open issues
- `tools/ask-local.ps1` not yet tested with qwen3.6:27b; the first worker that uses it checks it
- Empty `pack/` subfolders are not in git (no files yet)
- `tools/modrinth-check.ps1` is refused by the permission check (`-ExecutionPolicy Bypass`); workers query the Modrinth API directly
- 6 CurseForge-only mods (FTB ×4, Twilight Forest, Epic Fight X Punchy! Neo): S02 must check packwiz download and .mrpack export
- MODLIST items marked UNVERIFIED (FTB Teams/Chunks/XMod versions, Sodium+Iris with Epic Fight) get checked in S02/S03

## Decisions
- Distribution: Prism + packwiz auto-update (pack hosted in a public GitHub repo), plus a Modrinth .mrpack export
- Workers: the manager picks the model per slice (builder Opus by default, Sonnet for simple config work; researcher Sonnet)
- Test server: local and private; join with `127.0.0.1:25565` (`localhost` gets refused)
- NeoForge version: 21.1.268 (server and Prism instance "LB-dev")
- Live server: Birdflop EU, 20 GB, run by the host friend
- Special services exist only in the castle (see docs/DESIGN.md)
- Support session "LB Support" (pinned, Sonnet, read-only) handles how-to questions
- Chapter end: slice briefs deleted, summary kept in `docs/chapters/`
