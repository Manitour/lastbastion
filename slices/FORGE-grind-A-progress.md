# FORGE-grind A progress (gear core)
Done: stub commit b40c3f8; then WeaponData, GearData (+ validation), GearApi (all methods + weaponClass, gemCount, setSimHandler), ApothCompat (category, rarity, gems),
GearReload (data/lastbastion/forging, last good kept per file), GearDataSyncPayload (OnDatapackSyncEvent), GearAttributes (+N and quality),
ForgeRecords (SavedData lastbastion_forge), /lbgear set|info|top|sim, client GearTooltip, lang block, tags, default JSON, CONVENTIONS mod lines.
Attribute event: NeoForge ItemAttributeModifierEvent. Apothic Attributes fires its StackAttributeModifiersEvent from inside it and keeps our modifiers.
Tested (own copy C:/lastbastion-ai/server-forgeA, port 25571, jar lastbastion_core-forge-test.jar; tests gear + gear2 in tools/tests/scripts/gear.js):
iron sword 6.0 -> +7 7.56 -> +7 fine 7.938; mythic sword +10 = x1.5 with affixes; bow +5 arrow_damage 1.15 (id exists);
isWeapon: vanilla, Tensura, Iron's weapons yes (crossbow = class ranged, Iron's staffs count as melee); shield, pickaxe, stick no.
rollRarity once; popGems 100 % gives all gems back, sockets stay; recordMax title + glint + top; /reload: changed grind applied, broken file kept last good.
Sync payload and component encode/decode checked by /lbgear info (2254 bytes, ok). server-check on that copy: only old errors.
Open: tooltip and client sync are only testable in a client (user steps); held weapon stats refresh after /reload only on the next item change.
/lbgear sim needs grind (B: GearApi.setSimHandler). No mod_version bump (last builder does it).
