# S02b Mod swap
Goal: the pack matches the user's approval list of 2026-12-12. That list is the approval for every add and remove below, and for any library an added mod requires.

## Remove
FTB Chunks · Serene Seasons (+ GlitchCore) · Stardew Fishing · Xaero's Minimap · Xaero's World Map · Waystones (+ Balm) · Sodium Extra (not on the list). Drop a library only if nothing else needs it.

## Add
- Epic Fight: Epic Fight Compat · Epic Fight Weapons Compat · Epic Fight x Iron's Spells (community port) · Tensura Epic Fight datapack · Epic Fight - Auto Combat
- Player and camera: 3D Skin Layers · Shoulder Surfing Reloaded · Not Enough Animations
- Atmosphere: Particular Reforged · Subtle Effects · Particle Rain (alpha) · Wakes Reforged · LambDynamicLights · Distant Horizons · Entity Model Features · Entity Texture Features · Fresh Animations (resource pack)
- Sound: AmbientSounds · Sound Physics Remastered (alpha)
- Claims: Open Parties and Claims (beta) · Tensura Compat: Open Parties and Claims
- Fishing: Starcatcher + its 3 libraries
- Dev only, local server, never in the player pack: WorldEdit

## Not in this slice
- S03b: Sinytra Connector, Forgified Fabric API, Surveyor, Antique Atlas 4, Antique Claims, Antique Transport
- Later chapters: Create Aeronautics + Sable, Deeper and Darker, Eternal Starlight
- Denied: Better Combat setup, Visuality, Tensura Compat: FTB, native Atlas and Surveyor ports

## AI tasks
1. (researcher) Resolve version id, side, source, required dependencies and known conflicts for every mod under Add and S03b. Update `pack/MODLIST.md`.
2. (builder) Apply remove and add with packwiz, versions pinned. Client-only mods get `side = "client"`. Resource pack goes to `resourcepacks/`, enabled by default.
3. (builder) Open Parties and Claims uses FTB Teams as its party system.
4. (builder) WorldEdit goes into the local server without entering the pack; `tools/sync-server.ps1` must not delete it.
5. (builder) `packwiz refresh`, sync, `tools/server-check.ps1` reaches "Done" without mod errors.

## Choices (manager, 2026-12-12)
- Iron's Spells add-on: the original author's official Modrinth build (3.1.0), not the CurseForge port.
- Starcatcher: 4.4 with its matching libraries. 5.0 came out today; don't use it. Correct MODLIST.md.
- Tensura datapack: the repo is public. Put its files in `kubejs/data/` only if its license allows redistribution; otherwise let `sync-server.ps1` install it into the server world's `datapacks/` and note it for S12.
- The user may be running the local server (port 25565). If so, don't stop it: finish the pack side and report.

## Test steps
Prism instance "Last Bastion" → Play (updates itself) → main menu → join `127.0.0.1:25565` → draw a weapon, cast a spell, open the claims screen.

## Done when
The client updates itself and joins the local server, and the pack contains exactly the approved mods plus required libraries.
