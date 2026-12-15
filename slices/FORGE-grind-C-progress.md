# FORGE-grind C progress (grind client)
Done: grind/client GrindScreen (odds card, needle, result), GrindFx (shake, flash, sparks, gems), GrindClientState (view records + listener),
GrindClientNet (C2S send), GrindClient (screen registration), gui.lastbastion_core.grind.* lang keys,
blockstate/item model grindstone (vanilla grindstone model, face+facing like vanilla), protection_rune item model + 16x16 texture.
Wiring to B without B's classes: S2C handlers in GrindNet must call `GrindClientState.accept(payload)` inside enqueueWork (reads record
components by the brief's names); C2S payloads are built by reflection by class name (grind.<Name> or GrindNet$<Name>);
the screen is registered for menu id lastbastion_core:grindstone (else first lastbastion_core menu with "grind" in its path).
Assumptions: ringTier 0 poor/1 good/2 PERFECT; blockReason 1 no weapon, 2 not a weapon, 3 already +10, 4 materials, 5 busy;
slot 0 weapon, slot 1 rune; block has vanilla grindstone properties face+facing.
Tested: gradlew build clean. Not tested in game (needs B's server part and a client).
Open: after merge with B, check the accept() call in GrindNet and run the user steps.
