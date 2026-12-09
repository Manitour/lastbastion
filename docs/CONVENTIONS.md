# Conventions (for workers)

## Versions (pinned)
Minecraft 1.21.1 · NeoForge 21.1.x (latest stable, the same on client and server) · Java 21 · Create 6.0.10 · KubeJS 2101.x with Rhino

## Machine
Windows, 32 GB RAM. Claude Code runs commands in Git Bash. Use repo-relative paths.
Run helper scripts exactly like this (pre-approved):
`powershell -NoProfile -ExecutionPolicy Bypass -File tools/<script>.ps1 <args>`
Run packwiz exactly like this (pre-approved):
`tools/bin/packwiz.exe --pack-file pack/pack.toml <command>`

## Layout
- `pack/` packwiz root: `pack.toml`, `index.toml`, `mods/*.pw.toml`, `config/`, `defaultconfigs/`, `kubejs/`
- `pack/MODLIST.md`: every mod with name, Modrinth slug, version, side and why it's in
- `server/` local test server (gitignored). Its mods and configs come only from `pack/`, via `tools/sync-server.ps1` (created in S02)
- `exports/` .mrpack builds (gitignored)
- `tools/` scripts · `tools/bin/` binaries (gitignored)
- `slices/` briefs · `docs/` plan, status, design

## Mods
- Modrinth first. A .mrpack can't contain CurseForge-only mods: flag them in MODLIST.md and let the manager ask the user.
- Add mods with packwiz and pin the version (check the flag name once with `modrinth add --help`).
- Client-only mods get `side = "client"` in their .pw.toml.
- Adding or removing a mod needs the user's approval (through the manager).

## KubeJS
- Scripts go in `pack/kubejs/startup_scripts/lb/`, `server_scripts/lb/` and `client_scripts/lb/`. One feature per file. First line: `// Sxx <feature>`.
- Namespace `lastbastion` for items, blocks, tags and data.
- Persistent server state lives in `server.persistentData.lb` (the war ledger). Never keep state only in script variables.
- Rhino: methods with clashing vanilla names resolve to vanilla. Read data components with `stack.get('minecraft:...')`.
- Datapack content goes under `pack/kubejs/data/<namespace>/...` (gateways, structure sets, loot tables, advancements).

## Testing
- After any change that loads in game, run `tools/server-check.ps1`. It boots the local server headless, stops it after "Done" and prints only errors.
- Read logs only through `tools/logscan.ps1` (`-Max` caps the lines). Never open a full log or crash report.
- Client-side checks are the user's job: write them as test steps.
- Never connect to or change the live server (Birdflop).

## Optional local model
If `docs/STATUS.md` says `Local LLM: on`, use `tools/ask-local.ps1` for bulk flavor text (quest text, lore, names) and to summarise long text. Check its output before using it; never use it for code.

## Reports
Max 12 lines (builder) or 10 lines (researcher). English.
