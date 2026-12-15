// FORGE-grind2: Bastion Forge Table (Master Forging rules, +N). Tests: grind (sim 10k strikes per +N), grind2 (session, fee, +1, finalize, Apotheosis rarity kept, fee per level), grind3 (shatter, ice stone 50 %, fire stone, quench limit, hammer mastery)
// priority: -8
;(() => {
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const $Api = Java.loadClass('lastbastion.core.gear.GearApi')
  const $Compat = Java.loadClass('lastbastion.core.gear.compat.ApothCompat')
  const $Calc = Java.loadClass('lastbastion.core.grind.ForgeCalc')
  const $Tier = Java.loadClass('lastbastion.core.grind.HammerTier')
  const $Hand = Java.loadClass('net.minecraft.world.InteractionHand')
  const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
  const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $Map = Java.loadClass('java.util.HashMap')
  const $Sock = Java.loadClass('dev.shadowsoffire.apotheosis.socket.SocketHelper')
  const $Gems = Java.loadClass('dev.shadowsoffire.apotheosis.socket.gem.GemRegistry')
  const $Purity = Java.loadClass('dev.shadowsoffire.apotheosis.socket.gem.Purity')
  const log = T.log
  const NAME = 'LBGrind'
  const SCRAP = 'apotheosis:mysterious_scrap_metal'
  const P = () => T.players[NAME]
  const rl = id => $RL.parse(id)
  const pos = {}
  const count = (p, id) => { let n = 0; const inv = p.getInventory(); for (let i = 0; i < inv.getContainerSize(); i++) { let s = inv.getItem(i); if (String(s.getId()) === id) n += s.getCount() } return n }
  const bot = s => {
    const p = T.players[NAME] || T.join(s, NAME, '63')
    if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() }
    p.setGameMode($GT.SURVIVAL); p.getInventory().clearContent(); return p
  }
  const table = (s, p) => {
    const b = p.blockPosition().offset(2, 0, 0); pos.x = b.getX(); pos.y = b.getY(); pos.z = b.getZ()
    s.runCommandSilent(`setblock ${pos.x} ${pos.y} ${pos.z} air`)
    s.runCommandSilent(`setblock ${pos.x} ${pos.y} ${pos.z} lastbastion_core:grindstone[facing=north]`)
    return be(p)
  }
  const be = p => p.serverLevel().getBlockEntity(new $BlockPos(pos.x, pos.y, pos.z))
  // weapon on the centre, fee on slot 0 (what right-clicks do), hammer in the main hand
  const load = (p, weapon, fee) => {
    const t = be(p); t.getGridItems().set(4, weapon); if (fee > 0) t.getGridItems().set(0, Item.of(SCRAP, fee)); t.refreshRecipePreview(); t.syncToClient()
    p.getInventory().selected = 0; p.getInventory().setItem(0, Item.of('lastbastion_core:iron_forging_hammer')); return t
  }
  const strike = p => { const t = be(p); t.debugCooldown(); const h = p.getMainHandItem(); t.onHammerStrike(p, h, h.getItem()); return t }
  const st = t => `started=${t.isForgingStarted()} +${t.getForgeLevel()} (from +${t.getStartLevel()}) bar=${t.getEnhancement()} cracks=${t.getCracks()} quench=${t.getQuenchCount()}/${t.getMaxQuenchLimit()} strikes=${t.getTotalStrikes()} last=${t.getLastOutcome()}`
  // the first item of the fee tag of +N
  const feeItem = n => { const tag = $Api.data().grind().level(n).fee().get(0).tag(); const items = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries').ITEM.getTag(tag)
    let id = null; if (items.isPresent()) items.get().forEach(h => { if (id === null) id = String(h.unwrapKey().get().location()) }); return id }
  const OUT = ['GREAT', 'UP', 'HOLD', 'DOWN', 'CRACK']

  // grind: /lbgear sim for every +N (10k strikes at bar 0 vs. the table, plus sessions to the next level) and the heat curve at +0 and +5
  T.tests.grind = s => [
    [1, () => { const p = bot(s); s.runCommandSilent(`op ${NAME}`)
      for (let n = 0; n < 10; n++) s.getCommands().performPrefixedCommand(p.createCommandSourceStack(), `lbgear sim ${n} 0 10000`)
      const g = $Api.data().grind()
      for (let n = 0; n <= 5; n += 5) for (let e = 0; e <= 100; e += 25) {
        let o = $Calc.odds(g, n, e, $Tier.IRON, false, $Calc.Stone.NONE)
        log(`odds +${n} bar ${e}: great ${(o.great() * 100).toFixed(1)} up ${(o.up() * 100).toFixed(1)} hold ${(o.hold() * 100).toFixed(1)} down ${(o.down() * 100).toFixed(1)} crack ${(o.crack() * 100).toFixed(1)}`)
      }
      let ice = $Calc.odds(g, 9, 100, $Tier.IRON, false, $Calc.Stone.ICE); let fire = $Calc.odds(g, 9, 100, $Tier.IRON, false, $Calc.Stone.FIRE)
      log(`+9 bar 100 ice: crack ${ice.crack()} down ${ice.down().toFixed(3)} · fire: great ${fire.great().toFixed(3)} crack ${fire.crack().toFixed(3)}`)
      s.getCommands().performPrefixedCommand(p.createCommandSourceStack(), 'lbgear sim 9 5 10000') }],
  ]

  // grind2: invalid strike, fee missing, fee paid, strikes until +1, finalize; the weapon comes back +1. Then an Apotheosis mythic sword keeps its rarity.
  T.tests.grind2 = s => [
    [1, () => { const p = bot(s); s.runCommandSilent('kill @e[type=item]'); const t = table(s, p)
      log(`table=${t} block=${p.serverLevel().getBlockState(new $BlockPos(pos.x, pos.y, pos.z))}`)
      load(p, Item.of('minecraft:stick'), 0); strike(p); log(`stick on centre (expect not started, invalid): ${st(t)} preview=${t.getTargetPreview()}`)
      t.getGridItems().set(4, Item.of('minecraft:iron_sword')); t.refreshRecipePreview(); strike(p)
      log(`sword, no fee (expect not started): ${st(t)} preview=${t.getTargetPreview().getId()}`)
      t.getGridItems().set(0, Item.of(SCRAP, 10)); strike(p)
      log(`sword + 10 scrap (expect started, +0, scrap left 6, paid 4): ${st(t)} slot0=${t.getGridItems().get(0).getCount()} paid=${t.getPaid().size() > 0 ? t.getPaid().get(0).getCount() : 0}`) }],
    [1, () => { const p = P(); const t = be(p); let k = 0
      while (t.getForgeLevel() < 1 && t.isForgingStarted() && k < 60) { strike(p); k++ }
      log(`after ${k} strikes (expect +1): ${st(t)} hammer strikes=${p.getMainHandItem().get(Java.loadClass('lastbastion.core.grind.GrindInit').HAMMER_STRIKES.get())}`)
      const r = t.onFinalize(p); log(`finalize=${r} finishing=${t.getFinishingTicks()} centre=${t.getGridItems().get(4)}`) }],
    [40, () => { const p = P(); const t = be(p); let w = null; const inv = p.getInventory()
      for (let i = 0; i < inv.getContainerSize(); i++) if (String(inv.getItem(i).getId()) === 'minecraft:iron_sword') w = inv.getItem(i)
      log(`after the animation: sword in inventory=${w !== null} level=${w === null ? '-' : $Api.get(w).level()} (expect 1) table: ${st(t)} slot0 left=${t.getGridItems().get(0).getCount()}`) }],
    [1, () => { const p = P(); const t = be(p); const sw = Item.of('minecraft:diamond_sword'); const m = new $Map(); m.put(rl('apotheosis:mythic'), 1); $Api.rollRarity(sw, p, m)
      log(`mythic sword rarity=${$Compat.rarity(sw).map(x => String(x)).orElse('-')} level=${$Api.get(sw).level()}`)
      load(p, sw, 20); strike(p); let k = 0
      while (t.getForgeLevel() < 1 && t.isForgingStarted() && k < 60) { strike(p); k++ }
      log(`apoth session: ${st(t)}`); t.onFinalize(p) }],
    [40, () => { const p = P(); let w = null; const inv = p.getInventory()
      for (let i = 0; i < inv.getContainerSize(); i++) if (String(inv.getItem(i).getId()) === 'minecraft:diamond_sword') w = inv.getItem(i)
      log(`apoth result: level=${w === null ? '-' : $Api.get(w).level()} rarity=${w === null ? '-' : $Compat.rarity(w).map(x => String(x)).orElse('-')} (expect 1, apotheosis:mythic)`) }],
    // fee per level: start +3 (10 ring_1), climb to +4 (6 ring_2 taken), +5 fee missing (strikes blocked), R-click 9 ring_2 on, strike pays, drop and climb back costs nothing
    [1, () => { const p = P(); const t = be(p); s.runCommandSilent('kill @e[type=item]'); p.getInventory().clearContent()
      const r2 = feeItem(4); log(`ring_2 item ${r2}`)
      const sw = Item.of('minecraft:iron_sword'); $Api.set(sw, $Api.get(sw).withLevel(3))
      load(p, sw, 10); t.getGridItems().set(1, Item.of(r2, 6)); t.refreshRecipePreview(); strike(p)
      log(`+3 start (expect started, paidLevel 3, paid 10, slot0 empty): ${st(t)} paidLevel=${t.getPaidLevel()} paid=${t.getPaidCount()} slot0=${t.getGridItems().get(0).getCount()}`)
      let k = 0; while (t.getForgeLevel() < 4 && t.isForgingStarted() && k < 80) { t.debugSet(3, 99); strike(p); k++ }
      log(`climb to +4 after ${k} (expect +4, paidLevel 4, paid 16, ring_2 slot1 0): ${st(t)} paidLevel=${t.getPaidLevel()} paid=${t.getPaidCount()} slot1=${t.getGridItems().get(1).getCount()}`)
      k = 0; while (t.getForgeLevel() < 5 && t.isForgingStarted() && k < 80) { t.debugSet(4, 99); strike(p); k++ }
      const before = t.getTotalStrikes(); for (let i = 0; i < 3; i++) strike(p)
      log(`+5 without fee (expect +5, paidLevel 4, 3 strikes blocked): ${st(t)} paidLevel=${t.getPaidLevel()} blocked=${t.getTotalStrikes() === before}`)
      const h = p.getMainHandItem().copy(); p.getInventory().setItem(0, Item.of(r2, 9))
      const r = t.interactWithSlot(p, $Hand.MAIN_HAND, 2); p.getInventory().setItem(0, h)
      log(`R-click 9 ring_2 during the session (expect true, slot2 9): ${r} slot2=${t.getGridItems().get(2).getCount()} hand left=${count(p, r2)}`)
      strike(p)
      log(`strike after the fee (expect paidLevel 5, paid 25, slot2 0, strike counted): ${st(t)} paidLevel=${t.getPaidLevel()} paid=${t.getPaidCount()} slot2=${t.getGridItems().get(2).getCount()} counted=${t.getTotalStrikes() === before + 1}`)
      t.getGridItems().set(3, Item.of(r2, 12)); k = 0
      while (t.getForgeLevel() < 5 && k < 80 || k === 0) { t.debugSet(4, 99); strike(p); k++ }
      log(`down to +4 and back to +5 (expect paid 25, ring_2 slot3 still 12): ${st(t)} paidLevel=${t.getPaidLevel()} paid=${t.getPaidCount()} slot3=${t.getGridItems().get(3).getCount()}`)
      log(`finalize=${t.onFinalize(p)}`) }],
    [40, () => { const p = P(); let w = null; const inv = p.getInventory()
      for (let i = 0; i < inv.getContainerSize(); i++) if (String(inv.getItem(i).getId()) === 'minecraft:iron_sword') w = inv.getItem(i)
      log(`fee session result: level=${w === null ? '-' : $Api.get(w).level()} (expect 5)`) }],
  ]

  // grind3: shatter at +9 (weapon gone, gems 50 %, fee refund 50 %), ice stone saves cracks, fire stone used per strike, quench limit 5, hammer mastery
  T.tests.grind3 = s => [
    [1, () => { const p = bot(s); s.runCommandSilent('kill @e[type=item]'); const t = table(s, p)
      let sw = Item.of('minecraft:diamond_sword'); $Sock.setSockets(sw, 2); const gem = $Gems.INSTANCE.getValue(rl('apotheosis:core/brawlers'))
      for (let i = 0; i < 2; i++) sw = $Sock.socketGemInItem(sw, $Gems.createGemStack(gem, $Purity.PERFECT))
      $Api.set(sw, $Api.get(sw).withLevel(9))
      load(p, sw, 0)
      // the +9 fee is 16 x ring_3 material: use whatever that tag holds
      const fee = $Api.data().grind().level(9).fee().get(0)
      log(`+9 fee tag ${fee.tag().location()} x${fee.count()}`)
      const tagItems = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries').ITEM.getTag(fee.tag())
      let feeItem = null; if (tagItems.isPresent()) tagItems.get().forEach(h => { if (feeItem === null) feeItem = String(h.unwrapKey().get().location()) })
      log(`fee item ${feeItem}`)
      for (let i = 0; i < 4; i++) t.getGridItems().set(i, feeItem === null ? Item.of('minecraft:air') : Item.of(feeItem, 16))
      t.refreshRecipePreview(); strike(p); log(`+9 started: ${st(t)}`)
      t.debugSet(9, 100); let k = 0
      while (t.isForgingStarted() && k < 200) { strike(p); k++ }
      const ls = t.getLastShatter()
      log(`shatter after ${k} strikes (expect not started, centre empty): ${st(t)} centre=${t.getGridItems().get(4)} refunded ${ls[0]}/${ls[1]} gems ${ls[2]}/${ls[3]} gems in inv=${count(p, 'apotheosis:gem')}`) }],
    [5, () => { const p = P(); const t = be(p); s.runCommandSilent('kill @e[type=item]')
      load(p, Item.of('minecraft:iron_sword'), 20); strike(p)
      // ice_save 0.5: about half of the cracks are stopped (one stone each), the rest crack and keep the stone
      p.setItemInHand($Hand.OFF_HAND, Item.of('lastbastion_core:ice_stone', 64)); t.debugSet(4, 100); let k = 0; let cracked = 0
      while (t.isForgingStarted() && count(p, 'lastbastion_core:ice_stone') > 44 && k < 800) { strike(p); k++; if (t.getCracks() > 0) { cracked++; t.debugClearCracks() } if (t.getForgeLevel() !== 4 || t.getEnhancement() < 60) t.debugSet(4, 100) }
      const saved = 64 - count(p, 'lastbastion_core:ice_stone')
      log(`ice: ${k} strikes, saved ${saved} cracked ${cracked}, save rate ${(100 * saved / Math.max(1, saved + cracked)).toFixed(0)}% (expect about 50) odds +4 bar 100 ice crack ${$Calc.odds($Api.data().grind(), 4, 100, $Tier.IRON, false, $Calc.Stone.ICE).crack().toFixed(3)} vs none ${$Calc.odds($Api.data().grind(), 4, 100, $Tier.IRON, false, $Calc.Stone.NONE).crack().toFixed(3)} (expect half): ${st(t)}`) }],
    [5, () => { const p = P(); const t = be(p)
      p.setItemInHand($Hand.OFF_HAND, Item.of('lastbastion_core:fire_stone', 10)); t.debugSet(2, 30)
      for (let i = 0; i < 5; i++) strike(p)
      log(`fire: 5 strikes, stones left ${count(p, 'lastbastion_core:fire_stone')} (expect 5): ${st(t)}`)
      p.setItemInHand($Hand.OFF_HAND, Item.of('minecraft:air')); t.debugSet(3, 50)
      for (let i = 0; i < 7; i++) { p.setItemInHand($Hand.OFF_HAND, Item.of('minecraft:water_bucket')); t.onWaterQuench(p, $Hand.OFF_HAND) }
      log(`quench x7 (expect 5/5, offhand bucket): ${st(t)} offhand=${p.getOffhandItem().getId()} buff=${t.isQuenchedBuffActive()}`)
      t.onFinalize(p) }],
    [40, () => { const p = P(); const t = be(p); s.runCommandSilent('kill @e[type=item]')
      load(p, Item.of('minecraft:iron_sword'), 64); strike(p); let k = 0
      while (k < 70 && String(p.getMainHandItem().getId()) === 'lastbastion_core:iron_forging_hammer') { if (!t.isForgingStarted()) { t.getGridItems().set(4, Item.of('minecraft:iron_sword')); t.getGridItems().set(0, Item.of(SCRAP, 64)); t.refreshRecipePreview() } t.debugSet(0, 30); strike(p); k++ }
      log(`mastery after ${k + 1} strikes: hand=${p.getMainHandItem().getId()} (expect mastered_iron_forging_hammer at 60)`)
      t.onFinalize(p) }],
    [40, () => { const p = P(); const t = be(p)
      // MF hammer recipe on the table: diamond hammer from the mastered iron hammer
      const g = t.getGridItems(); const D = 'minecraft:diamond'
      g.set(0, Item.of(D)); g.set(1, Item.of('minecraft:diamond_block')); g.set(2, Item.of(D)); g.set(3, Item.of(D)); g.set(4, p.getMainHandItem().copy()); g.set(5, Item.of(D)); g.set(7, Item.of('minecraft:obsidian'))
      t.refreshRecipePreview(); log(`hammer recipe preview=${t.getTargetPreview().getId()} hammerRecipe=${t.isHammerRecipe()}`); strike(p) }],
    [40, () => { const p = P(); log(`diamond hammer in inventory=${count(p, 'lastbastion_core:diamond_forging_hammer')} (expect 1)`) }],
  ]
})()
