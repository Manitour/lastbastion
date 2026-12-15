# FORGE-grind B progress (grind server)
Done: grind/{GrindInit,BastionGrindstoneBlock,GrindMenu,GrindNet,GrindRoll}.java, loot table + mineable tag, lang block (end of en_us.json), tools/tests/scripts/grind.js (grind, grind2, grind3).
Block extends vanilla GrindstoneBlock (face/facing; C ships blockstate/models). Item protection_rune (stack 16). Menu id lastbastion_core:grindstone, slots 0 weapon (26,26), 1 rune (26,58), inv (8,140), hotbar (8,198).
S2C payloads go into the client's open GrindMenu (odds()/spin()/result()) and to grind.client.GrindClientState.accept(payload) by reflection (client dist only).
Needle: GrindRoll.needleAt(sweepMs, elapsed) starts at the left edge; strike window per brief; timeout = timeout_ms + max(ping,50) + grace on the server.
Decisions: break in a double chain refunds 30 % of the paid try that started the chain; double "nothing" keeps fails; rune "always" mode consumes every try.
Personal chat line per try gives the "why" ("PERFECT timing (+10 %) → success had 58 %, rolled SUCCESS").
Tested (own copy C:/lastbastion-ai/server-forgeB, port 25572): sim 8 0 10000 = 29.95/29.78/30.39/9.88 vs 30/30/30/10; reload changes sim; set 7 dmg 7.56;
strike before start = not counted; forged future strike = not counted; PERFECT strike +10 %; timeout rolls; close during spin rolls; break pops gems + 30 % refund + chat to all; rune saves once; double chain, offer timeout.
Fixed: taking the weapon during an offer left an empty same-object stack (walk-away not detected). Last server-check (via run.ps1 grind): only old errors.
Open: client-side checks are user steps; no mod_version bump.
