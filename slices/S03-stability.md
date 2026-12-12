# S03 Stability
Goal: the pack runs 20 minutes without a crash, at acceptable performance, on the local server and the user's client.

## User tasks
None before the AI tasks. Then the play test below.

## AI tasks (builder)
1. **Baseline:** scan the last server log and the Prism client log ("Last Bastion" instance) of the passed S02b test with `tools/logscan.ps1`. Sort what it finds into: crash risk, broken content (recipes, loot, models, mixins), harmless noise.
2. **Fix** crash risks and broken content by config or datapack. Adding, removing or changing the version of a mod is not allowed here: report it with the reason, the manager asks the user.
3. **Iron's Spells in first person:** check in the jar whether `showFirstPersonArms` and `showFirstPersonItems` exist, and whether they clash with Punchy/Epic Fight. If so, ship both as `false`.
4. **Performance defaults**, only where a default is clearly bad for 10+ players: Distant Horizons (no server-side LOD generation, moderate client quality), Particle Rain and Subtle Effects density, server view and simulation distance.
5. **Load test without a player:** start the local server, generate radius 500 around 0,0 with Chunky, read `spark tps` and `spark health` during and after it. Report TPS, MSPT (95th percentile) and memory.
6. `packwiz refresh`, `tools/sync-server.ps1`, `tools/server-check.ps1` reaches "Done" without new errors.

## Rules
- Client settings a player may change (options, client configs) must not be overwritten on every update: use `preserve = true` in `index.toml` or a default-only mechanism, and note in the report which one.
- No uploads: spark results stay local (`--save-to-file`), never a spark.lucko.me link.
- If port 25565 is in use, the user runs the server: don't stop it, do the pack side and report.
- Race, loot, grave and combat balance belongs to S04. Don't touch it.

## Files touched
`pack/config/`, `pack/defaultconfigs/`, `pack/kubejs/` (fixes only), `pack/index.toml`, `pack/pack.toml`, `tools/` if a script needs a fix.

## Test steps (user, about 25 minutes)
1. Start the local server, then Prism → "Last Bastion" → Play → join `127.0.0.1:25565`.
2. `/spark profiler start --timeout 1200 --save-to-file` in the server window, then play 20 minutes: explore new land, fight in battle mode, cast a spell, build a small Create machine, visit the Nether and the Twilight Forest.
3. Look for: Iris shader on and off with Distant Horizons; arms and held items in first person; Shoulder Surfing, 3D Skin Layers, Not Enough Animations, Auto Combat and Fresh Animations in battle mode.
4. At the end `/spark tps` in the server window; note FPS from F3.

## Done when
20 minutes without a crash on client and server, median MSPT under 40, client at 60 FPS or a value the user accepts, and no visual bug the user calls blocking.
