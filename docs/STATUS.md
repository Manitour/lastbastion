# Status
Current: S00 Setup (not started)
Launch: 2026-12-26 · Freeze: 2026-12-23
Local LLM: off

## Done
—

## Open issues
—

## Decisions
- Distribution: Prism + packwiz auto-update (pack hosted in a public GitHub repo), plus a Modrinth .mrpack export
- Workers: the manager picks the model per slice (builder Opus by default, Sonnet for simple config work; researcher Sonnet)
- Test server: local and private (127.0.0.1); the user plays on it
- Live server: Birdflop EU, 20 GB, run by the host friend
- Special services exist only in the castle (see docs/DESIGN.md)
