# S03b Atlas
Goal: Antique Atlas 4 runs through Sinytra Connector, shows explored land and Open Parties and Claims claims, and causes no new crash. Budget: half a day, then fall back.

## User tasks
None before the AI tasks. Then the play test below.

## AI tasks (builder)
1. **Add** the 7 mods in `pack/MODLIST.md`, section "S03b", with packwiz at the pinned version ids: Sinytra Connector, Forgified Fabric API, Surveyor, Antique Atlas 4, Antique Claims, Antique Transport, McQoy. All are approved. Don't add Connector Extras or any native NeoForge port of Atlas or Surveyor.
2. **Sides:** Surveyor, Connector, Forgified Fabric API and McQoy (if it loads there) on both sides. Atlas and Antique Claims client only. Antique Transport as its jar needs. If Connector or Surveyor breaks the dedicated server, make the whole set client only and say so in the report.
3. **No locators** (DESIGN): check the Surveyor and Atlas configs in the jars. The map shows only land the player explored himself; structures appear only once found; no shared server-wide map, no revealed structures or players of other teams. Ship the needed values. Player-changeable client settings use the same preserve mechanism as S03.
4. **YACL:** McQoy names YACL 3.7.0, the pack has 3.8.2. Check the jar for a hard range or removed classes. Don't change the YACL version: report it.
5. **Conflict check:** compare the server log before and after for new mixin, recipe, tag and registry errors, above all from Create, KubeJS, Epic Fight, Sodium and Iris. Also check that the Fabric API part doesn't change vanilla loot, recipes or biomes.
6. `packwiz refresh`, `tools/sync-server.ps1`, `tools/server-check.ps1` reaches "Done" without new errors. Note boot time before and after.
7. Move the S03b rows in `pack/MODLIST.md` to "in pack", with the final sides.

## Rules
- Adding, removing or changing the version of any other mod is not allowed: report it with the reason.
- If port 25565 is in use, the user runs the server: don't stop it, do the pack side and report.
- Don't commit or push: the manager does that. Everything of this slice must be undoable with one `git revert`.
- Stop and report after two failed fix attempts on the same Connector crash.

## Files touched
`pack/mods/`, `pack/config/`, `pack/defaultconfigs/`, `pack/MODLIST.md`, `pack/index.toml`, `pack/pack.toml`, `tools/` only if a script needs a fix.

## Test steps (user, about 25 minutes)
1. Start the local server, then Prism → "Last Bastion" → Play (first start is slower) → join `127.0.0.1:25565`.
2. Open the atlas; walk about 300 blocks; the map grows only where the user was.
3. Claim a chunk in the claims screen; the claim shows in the atlas.
4. Play 20 minutes: battle mode, a spell, a small Create machine, a train track or boat, the Nether, shader on and off.

## Done when
The atlas opens, shows explored land and claims, reveals nothing unexplored, and 20 minutes pass without a new crash or a clear FPS drop against S03 (600 FPS, MSPT 7.4).
Fails or runs over: revert the slice, launch without atlas and Connector, ask the user about the native NeoForge ports.
