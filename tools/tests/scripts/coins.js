// S11 coin tests (from S11 part 1)
// priority: -5
;(() => {
  const $Hand = Java.loadClass('net.minecraft.world.InteractionHand')
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const $Pos = Java.loadClass('net.minecraft.core.BlockPos')
  const log = T.log
  const C = { c: 'lastbastion:copper_crown', s: 'lastbastion:silver_crown', g: 'lastbastion:gold_crown' }
  const bot = (s, name, n) => { const p = T.players[name] || T.join(s, name, n); if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() } p.setGameMode($GT.SURVIVAL); p.setInvulnerable(true); return p }
  const value = (s, p) => { let v = 0, w = { 'lastbastion:copper_crown': 1, 'lastbastion:silver_crown': 10, 'lastbastion:gold_crown': 100 }
    for (let i = 0; i < p.getInventory().getContainerSize(); i++) { let st = p.getInventory().getItem(i); v += (w[String(st.getId())] || 0) * st.getCount() }
    let ground = 0; s.getAllLevels().forEach(l => l.getAllEntities().forEach(e => { if (e && String(e.type) === 'minecraft:item') { let st = e.getItem(); ground += (w[String(st.getId())] || 0) * st.getCount() } }))
    return `carried=${v} ground=${ground} sum=${v + ground}` }
  const clearGround = s => s.runCommandSilent('kill @e[type=item]')
  const hold = (p, id, n, off) => { p.getInventory().clearContent(); p.setItemInHand(off ? $Hand.OFF_HAND : $Hand.MAIN_HAND, n ? Item.of(id, n) : Item.of('minecraft:air')) }
  const use = (p, hand, sneak) => { p.setShiftKeyDown(!!sneak); const r = String(p.gameMode.useItem(p, p.serverLevel(), p.getItemInHand($Hand[hand || 'MAIN_HAND']), $Hand[hand || 'MAIN_HAND'])); p.setShiftKeyDown(false); return r }
  const TESTS = {
    convert: s => {
      const p = bot(s, 'LBCoin', '51')
      const one = (label, f) => { clearGround(s); f(); log(`${label}: ${T.inv(p)} | ${value(s, p)}`) }
      one('9c', () => { hold(p, C.c, 9); use(p) })
      one('10c', () => { hold(p, C.c, 10); use(p) })
      one('64c x1', () => { hold(p, C.c, 64); use(p) })
      one('64c x20 spam', () => { hold(p, C.c, 64); for (let i = 0; i < 20; i++) use(p) })
      one('1s down', () => { hold(p, C.s, 1); use(p, null, true) })
      one('64g down x70', () => { hold(p, C.g, 64); for (let i = 0; i < 70; i++) use(p, null, true) })
      one('1c down', () => { hold(p, C.c, 1); use(p, null, true) })
      one('64g up', () => { hold(p, C.g, 64); use(p) })
      const fill = () => { for (let i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) p.getInventory().setItem(i, Item.of('minecraft:stone', 64)) }
      one('full 64c up', () => { hold(p, C.c, 64); fill(); use(p) })
      one('full 2s down', () => { hold(p, C.s, 2); fill(); use(p, null, true) })
      p.setGameMode($GT.CREATIVE)
      one('creative full 64c up', () => { hold(p, C.c, 64); fill(); use(p) })
      one('creative full 2s down', () => { hold(p, C.s, 2); fill(); use(p, null, true) })
      p.setGameMode($GT.SURVIVAL)
      one('both hands 10c + 10s', () => { hold(p, C.c, 10); p.setItemInHand($Hand.OFF_HAND, Item.of(C.s, 10)); use(p); use(p, 'OFF_HAND') })
      one('sword + 10s off', () => { hold(p, 'minecraft:wooden_sword', 1); p.setItemInHand($Hand.OFF_HAND, Item.of(C.s, 10)); use(p, 'OFF_HAND') })
      one('empty + 10s off', () => { hold(p, C.c, 0); p.setItemInHand($Hand.OFF_HAND, Item.of(C.s, 10)); use(p, 'OFF_HAND') })
      clearGround(s); p.getInventory().clearContent()
    },
    recipes: s => {
      let n = 0, hits = []
      s.getRecipeManager().getRecipes().forEach(h => { n++; try { h.value().getIngredients().forEach(i => { Object.keys(C).forEach(k => { if (i.test(Item.of(C[k]))) hits.push(`${h.id()} ${k}`) }) }); if (/coin|crown/.test(String(h.id()))) hits.push('name ' + h.id()) } catch (e) { hits.push('ERR ' + h.id() + String(e).slice(0, 60)) } })
      log(`recipes ${n} hits ${hits.length}: ${hits.slice(0, 12).join(', ')}`)
      try { let $SM = Java.loadClass('dev.shadowsoffire.apotheosis.affix.salvaging.SalvagingMenu'); log('salvage: ' + Object.keys(C).map(k => String($SM.findMatch(s.overworld(), Item.of(C[k])))).join(',')) } catch (e) { log('salvage ERR ' + e) }
      log('tags: ' + Object.keys(C).map(k => String(Item.of(C[k]).getTags().toList())).join(' / '))
    },
    where: s => { const p = bot(s, 'LBCoin', '51'); log(`bot ${T.where(p)} inside=${LB.castle.isInside(p.serverLevel(), p.blockPosition())} ring=${LB.openRingOf(s)} spawn=${s.overworld().getSharedSpawnPos()}`) }
  }
  Object.keys(TESTS).forEach(name => { T.tests[name] = s => [[1, () => TESTS[name](s)]] })
  T.legacy = TESTS
})()
