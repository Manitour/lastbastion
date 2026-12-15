# FORGE-grind2 progress
MF source: decompiled with Vineflower + SRG->mojmap (scratchpad mfsrc/, tools/srg.js). Code: mod/.../grind (ForgeTableBlock/BlockEntity, ForgeCalc, ForgeLook, HammerTier, ForgeHammerItem, ForgeStoneItem, client/ForgeHud, ForgeTableRenderer, GrindClient).
Done: mod 1.3.0 (old menu/needle/rune/double classes deleted), grind.json new shape (levels look+odds+fee, gains, session, hammers), lang EN, MF textures + LICENSE-masterforging.txt, recipes (table, 3 hammers in mod; stones + Create mixing in pack/kubejs/data/lastbastion/recipe/forge), jar in pack/mods, packwiz refresh, MODLIST credit, CONVENTIONS lines.
Tested (server-forgeB, synced with sync-server): server-check clean (only old errors); grind (sim 10k per +N matches table), grind2 (fee, +1, finalize, mythic rarity kept), grind3 (shatter + 50 % refund + gems, ice saves 10 cracks, fire 1/strike, quench 5/5, mastery at 60, diamond hammer forged on table), gear OK. gear2 not rerun.
runClient: reached the title screen, 0 ERROR lines, no missing model/texture; closed. In-game look (HUD, BER, sounds) not seen: user steps.
Open: user client checks; balance (+5..+9 shatter about 50-64 % per level with MF odds).
