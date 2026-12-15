# FORGE-grind merge progress (A + B + C)
Done: merged C (7c46c9e) into A+B; en_us.json keeps both blocks (106 keys, no duplicates) + gui...grind.block.6 (data not loaded).
Bridges are direct now: GrindNet S2C -> private GrindNet.ClientHook (only behind FMLEnvironment.dist.isClient()) -> typed
GrindClientState.accept(GrindOdds/Spin/ResultPayload); GrindClientNet sends GrindNet records; GrindClient registers GrindInit.MENU.
GrindScreen: AbstractContainerScreen<GrindMenu>, slot positions from the menu (B's 26,26 / 26,58 / 8,140 / 8,198), needle = GrindRoll.needleAt,
grade = GrindRoll.grade, bonus = GrindRoll.gradeBonus, rune ghost = GrindInit.PROTECTION_RUNE.
mod_version 1.2.0, jar in pack/mods (1.1.2 removed), packwiz refresh done.
Tested on C:/lastbastion-ai/server-forgeB (merged jar as lastbastion_core-forge-test.jar): grind, grind2, grind3, gear all as expected,
only old errors; grind3's kubejs/data/lastbastion/forging/grind.json deleted afterwards.
Open: client checks (screen, needle, fx, tooltip) are user steps.
Fix (2026-12-15): ApothCompat split, all Apotheosis/Placebo refs in compat/ApothImpl (only touched after loaded()); ApothCompat.class has 0 shadowsoffire refs. Jar 1.2.0 replaced in pack/mods, refresh done, gear+grind rerun on server-forgeB OK.
