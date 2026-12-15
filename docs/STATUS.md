# Status
Current (2026-12-16): user's focus is forging. Forging part 2 (Drafting Table, forge, shaping, quench, rarity; core 1.4.0) on branch `claude/forging-8efd32`, user-tested with bugs, parked in `slices/FORGE-bugs.md`. Weapon designer (kitbash 3D parts, decisions and data in `docs/weapons/`) on branch `claude/weapon-designer-5bab30`: part generator `tools/partgen/`, resume from `slices/PARTGEN-progress.md`. S07b castle claim for forge blocks: uncommitted on main, AI test passed, user in-game check open. User asks Fiverr modellers for 5 reference parts. Launch work waiting: S12 live server and closed test with `docs/RUNBOOK.md` (host friend: disk, start date, pregeneration ring 1 first). Open user decisions: email in old commits (clean or leave), live difficulty. HUD parked until January (three Spiffy layouts rejected, kept in `C:/lastbastion-ai/backup/spiffy-layouts/`; FancyMenu and Spiffy HUD stay installed, unused). Open AI test: ledger freeze and restore (`tools/tests/run.ps1 -Tests r3ledger`, needs 7 GB free RAM). Install guide draft `docs/INSTALL-GUIDE.md` (open points at its end, S13). The user builds the castle (S10, `slices/S10-castle.md`) in singleplayer. **Worldgen is frozen since 2026-12-13**
Launch: 2026-12-26 · Freeze: 2026-12-23
## Done
- Forge Table (2026-12-15, merged from `claude/forging-8efd32` at ebc9d4b): Master Forging style grinding for +N, core 1.3.0, fee per level (ring 2 from +4, ring 3 from +7), ice stone saves 50 % of cracks. User passed. Forging session continues (heat, anvil, quench, designer, Apotheosis as one system), brief `slices/FORGE-design.md`
- S11c Wallet (2026-12-15): own mod Last Bastion Core 1.1.2 (source `mod/`): coin wallet under the crafting grid (scroll up stores all coins, down takes 1, Shift 10, kept on death, `/lb wallet`), smaller coins, ManasCore tab bar, Apothic Attributes button, progression map button and recipe book hidden. Bosses Rise roll and Quark hotbar helpers off. User passed the test
- Older slices (S00 to S11): `docs/STATUS-archive.md`

## Open issues
- S09 limits: bosses only killed by command so far. Orc Lord (600 health, 55 damage, heals about 10 per second) is probably too hard for one player: tune after the user test in `s09_bosses_config.js`. The first kill is stored for good (no key twice per world). Scripts must never load chunks directly (deadlock with the S07 spawn event). Altar clicks need a full restart, not `/reload`. Untested (S12): spells, PvP, 3 or more players S07 fix in the same commit: tamed monsters lose the distance bonus
- FPS without shaders: 280 to 300 (user, 2026-12-13, new terrain, a test server was running beside it); S03 had 600. Measure again without a server running. With shaders: no number yet. Freezes under a second every few seconds in singleplayer (2026-12-13): suspected Java memory cleanup (8 GB, default G1) plus Distant Horizons on 16 threads; user tries 12 GB, generational ZGC and a lower Distant Horizons CPU load. If it helps, put both into the player instance (S13)
- S08 limits: untested are two real players (S12), the hall door as a non-admin, ravagers trampling. Memory Heart wave 2 stays as it is (user passed it, 2026-12-13; a simple bot with the kit won 2 of 4 on easy): watch it in the closed test. Event kills count for the soul star of Bosses of Mass Destruction (1 per 50 kills). The places are saved with the world, so set them again on the live server (commands in `slices/S10-castle.md`). Local difficulty is easy; the live difficulty is not decided
- S12: some test servers with a brand-new world hung at "Saving worlds" on stop. Run 4 could not reproduce it (7 stops of 4 worlds, 1 to 14 s); S06 saw it once more (1 of 7 boots of a new world, 6 repeats clean); cause unknown, watch it on the live server. Structurify forgets its overlap list at a restart, so pregenerate in one run. A far `/locate` blocks the server for up to 150 s: never use it on the live server
- S06 limits: the ledger is saved with the world, so a crash loses keys and deliveries since the last save. The ledger overrides `/stage` and `/worldborder` at a restart. Still untested (S12): singleplayer, Create trains at the depot, a survival player who logs in outside the border. For S09/S11: `LB.turnKey`, `LB.state`, `LB.onDepotBatch`; numbers in `s06_rings_config.js`. Twilight Forest border is 8 times the Overworld (its scale), Undergarden 1/4, Aether 1/1
- S07 limits: only melee damage scales with distance, not arrows, spells or explosions. Ender pearls, gem case, library, XP bottles, clipboard and linked controller are blocked in the castle. Shop owners must lock their Create network. Admins build in the castle with `/oclaims admin-mode`. Singleplayer worlds get no protection until `/lb castle set`
- S12, untested from S07: trains through the castle, Create shop purchase, Easy NPC dialogs, two real players (PvP), Tensura skills and Better Combat sweeps in the castle, MSPT with many players
- S04b limits: farm animals can be hit by a sweep, tamed Tensura mobs too while their owner is offline; the team rule needs two players (S12). Roll key: left of 1 on new installs, existing players set it by hand; Tensura has its own dodge on V
- Punchy's jar asks AI tools not to analyse its code: workers leave that jar alone
- Text drafts for castle, tutorial, quests, bosses and NPCs are in `docs/texts/` (checked against the design; the user approved only the rules board)
- `tools/modrinth-check.ps1` is refused by the permission check (`-ExecutionPolicy Bypass`); workers query the Modrinth API directly
- S13: check whether a CurseForge app export is possible for players
- S12: set server view distance 8 and simulation 6 on the live server too (locally `sync-server.ps1` does it)
- Voice chat: noise suppression doesn't load on the user's PC; audio untested (S12)
- S04 limits: no "Too Expensive" at the anvil; explosions make spawners unstable; IDAS containers without a loot table are first come, first served; Lootr's 7 days count only while the server runs
- S12: rings 1 to 3 are now 30,000 x 30,000 blocks (3.5 million chunks): very roughly 17 to 26 hours of pregeneration and 25 GB. Ask the host friend about disk space; pregenerate ring 1 first
- S12: delete ProgressiveStages' 50 example stages on the live server (`config/progressivestages/stages`; some lock the enchanting table)
- S12 closed test: two-player checks from S04 step 7 if the user tested alone. Claims made before joining a team stay personal; only team owner and officers can claim
- A mod added later needs its enchantments in `apotheosis/enchantments.cfg`, or their max level rises
- S12 closed test: every modded armour set and Tensura size with Better Combat swings, Fresh Animations on zombies/skeletons/piglins, Tensura skills still hurt mobs inside the castle claim
- S12 closed test: atlas tiles in modded biomes (63 have no tile of their own: Twilight Forest, Undergarden, Aether, Tensura, Mysticism); the S03b test reported none missing
- S13: the player instance zip must contain `packwiz-installer.jar` and use `--bootstrap-no-update` in the pre-launch command; otherwise GitHub's limit (60 requests per hour per IP) blocks the start with a 403 (seen 2026-12-12)
- Key defaults (atlas on comma, roll left of 1) reach only fresh installs; the user's own instance keeps its old keys

## Decisions
- Coins (user, 2026-12-15): about 1 silver per hour of normal play, monster coins capped at 20 copper per player and day; both stay changeable in `s11_coins_config.js`
- HUD (user, 2026-12-15): our own resource row rejected, Tensura's HUD back. FancyMenu + Spiffy HUD (+ Konkrete, Melody) approved; the user designs the HUD and menus himself in game, layout ships in `pack/config/fancymenu/`. Bosses Rise roll and Quark hotbar helpers off. Full HUD rework in January
- Review answers (user, 2026-12-14): no craftable gateways, bosses hard but doable for 2 to 3 players, no Traveler as starting skill, liberated rings 70 % fewer monsters, packages allowed in the castle, email out of all public commits (new commits done, old ones: cleaned copy in `C:/lastbastion-ai/backup/rewrite`, force-push still open), seed and story stay public (details `slices/R1-review-fixes.md`)
- New workflow (user, 2026-12-14): `server/` is the user's, AI tests only on `C:/lastbastion-ai/server`; one game-code worker at a time; the AI writes the first quest file; closed test on a separate world; no AI-generated houses (he may stamp his own with Create schematics)
- A ring opens by itself as soon as both keys are done (`openMode` auto, switchable); user, 2026-12-13
- **Worldgen frozen**: no change to seed, terrain, climate, biomes, structure sets or Structurify, and no mod that adds worldgen to the Overworld or the Nether; user, 2026-12-13
- Story boss spots (user passed them, 2026-12-13): Orc War Camp 4044 108, Catacombs -5912 1384, Frostmaw 12440 -6856; Labyrinth entrance by hand at -1800 82 -1848. Manager's defaults: the small natural Labyrinth portal at -1671 78 -1511 (tested, it works) and the exit pads in Gazel's arena stay
- Shaders: all six stay for now, Photon is the favourite so far; user, 2026-12-13
- World: seed 3931107 with climate 3373 "lavender", terrain mods Tectonic, Terralith, Biomes O' Plenty with the values in `pack/WORLDGEN.md`. No more terrain or climate changes; user, 2026-12-13
- Better Combat and Combat Roll replace Epic Fight and all its add-ons; user and host friend, 2026-12-13
- Rings are 5,000 blocks wide each (ring 1 to 5,000, ring 7 to 35,000); new blocks and large biomes wanted, Tectonic liked; Biomes O' Plenty preferred over Biomes We've Gone; water is fine but no long empty sailing (Tectonic `ocean_offset`: default -0.8, above -0.45 no deep oceans, above -0.2 none; `continents_scale` default 0.13, higher = smaller oceans). Approved: Tectonic, Terralith and Biomes O' Plenty together. Castle at 0,0 in the middle of a continent; user, 2026-12-12
- Tensura warp pads: no recipe and none in the world (trains stay important). Iron's Pocket Dimension spell: unlocked from the start; user, 2026-12-12
- The Nether opens with ring 2; user, 2026-12-12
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
- NeoForge version: 21.1.268. **The user plays and tests in the Prism instance "Last Bastion"**; "LB-dev" is the empty one from S00, without mods
- Live server: Birdflop EU, 20 GB, run by the host friend
- Special services exist only in the castle (see docs/DESIGN.md)
- Support session "LB Support" (pinned, Sonnet, read-only) handles how-to questions
