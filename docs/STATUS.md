# Status
Current: S01 Mod list (not started)
Launch: 2026-12-26 · Freeze: 2026-12-23
Local LLM: on (qwen3.6:27b via Ollama)

## Done
- S00 Setup (2026-12-10): Java 21 Temurin, Prism, packwiz in `tools/bin/`, NeoForge 21.1.268 server in `server/`, scripts fixed, user joined the local server

## Open issues
- `tools/ask-local.ps1` not yet tested with qwen3.6:27b; the first worker that uses it checks it
- Empty `pack/` subfolders are not in git (no files yet)

## Decisions
- Distribution: Prism + packwiz auto-update (pack hosted in a public GitHub repo), plus a Modrinth .mrpack export
- Workers: the manager picks the model per slice (builder Opus by default, Sonnet for simple config work; researcher Sonnet)
- Test server: local and private; join with `127.0.0.1:25565` (`localhost` gets refused)
- NeoForge version: 21.1.268 (server and Prism instance "LB-dev")
- Live server: Birdflop EU, 20 GB, run by the host friend
- Special services exist only in the castle (see docs/DESIGN.md)
- Support session "LB Support" (pinned, Sonnet, read-only) handles how-to questions
- Chapter end: slice briefs deleted, summary kept in `docs/chapters/`
