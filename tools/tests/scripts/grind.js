// FORGE-grind B: Bastion Grindstone server (menu, roll, needle judging, double or nothing, break, rune, chat). Tests: grind, grind2, grind3
// priority: -8
;(() => {
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const $Api = Java.loadClass('lastbastion.core.gear.GearApi')
  const $Menu = Java.loadClass('lastbastion.core.grind.GrindMenu')
  const $Roll = Java.loadClass('lastbastion.core.grind.GrindRoll')
  const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
  const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $Sock = Java.loadClass('dev.shadowsoffire.apotheosis.socket.SocketHelper')
  const $Gems = Java.loadClass('dev.shadowsoffire.apotheosis.socket.gem.GemRegistry')
  const $Purity = Java.loadClass('dev.shadowsoffire.apotheosis.socket.gem.Purity')
  const log = T.log
  const NAME = 'LBGrind'
  const P = () => T.players[NAME]
  const box = p => p.containerMenu.container()
  const wpn = p => box(p).getItem(0)
  const lvl = p => { const w = wpn(p); return w.isEmpty() ? 'EMPTY' : `+${$Api.get(w).level()} fails=${$Api.get(w).fails()}` }
  const pos = {}
  const count = (p, id) => { let n = 0; const inv = p.getInventory(); for (let i = 0; i < inv.getContainerSize(); i++) { let s = inv.getItem(i); if (String(s.getId()) === id) n += s.getCount() } return n }
  const open = (s, p) => {
    const b = p.blockPosition().offset(2, 0, 0); pos.x = b.getX(); pos.y = b.getY(); pos.z = b.getZ()
    s.runCommandSilent(`setblock ${pos.x} ${pos.y} ${pos.z} lastbastion_core:grindstone`)
    p.openMenu($Menu.provider(p.serverLevel(), new $BlockPos(pos.x, pos.y, pos.z)))
    return p.containerMenu
  }
  const bot = s => {
    const p = T.players[NAME] || T.join(s, NAME, '63')
    if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() }
    p.setGameMode($GT.SURVIVAL); p.getInventory().clearContent(); return p
  }
  const shut = p => p.doCloseContainer() // what the server does when the client closes the screen
  const st = p => `state=${p.containerMenu.state()} weapon=${lvl(p)}`
  const oddsLine = p => { const o = p.containerMenu.computeOdds(); return `odds target=${o.target()} s=${o.success()} same=${o.same()} down=${o.down()} brk=${o.brk()} fails=${o.fails()} rune=${o.runeOk()} cost=${o.cost()} have=${o.have()} reason=${o.blockReason()}` }
  // A strike the server believes (fake players have ping 0, so the window is server time -150 .. +100 ms) at the wanted grade, or null.
  const strikeAt = (p, grade) => {
    const m = p.containerMenu; const sp = m.spin(); const now = Number(m.serverElapsedMs())
    for (let e = now - 140; e <= now + 90; e += 5) {
      if (e < 0) continue
      if ($Roll.grade($Roll.needleAt(sp.sweepMs(), e), sp.perfectStart(), sp.perfectLen(), sp.goodLen()) === grade) return e
    }
    return null
  }

  // grind: card, Grind with a strike before the needle moves (no bonus), walk away, PERFECT strike, forged strike, timeout, close during spin.
  T.tests.grind = s => [
    [1, () => { const p = bot(s); s.runCommandSilent(`op ${NAME}`); s.runCommandSilent('kill @e[type=item]'); open(s, p)
      log(`menu=${p.containerMenu} ${st(p)}`); log(`empty: ${oddsLine(p)}`)
      box(p).setItem(0, Item.of('minecraft:iron_sword')); log(`sword, no materials: ${oddsLine(p)}`)
      p.getInventory().add(Item.of('apotheosis:mysterious_scrap_metal', 64)); log(`sword + 64 scrap: ${oddsLine(p)}`) }],
    [2, () => { const p = P(); const m = p.containerMenu; m.start(p); const sp = m.spin()
      log(`started: ${st(p)} scrap=${count(p, 'apotheosis:mysterious_scrap_metal')} (expect 60) spin=${sp} serverElapsed=${m.serverElapsedMs()}`)
      m.strike(p, 0); log(`strike(0) before the needle moved (expect rejected, no bonus, SUCCESS, offer): ${st(p)}`) }],
    [2, () => { const p = P(); const m = p.containerMenu; m.answerDouble(p, false); log(`walked away (expect state 0, +1): ${st(p)}`) }],
    [2, () => { const p = P(); const m = p.containerMenu; m.start(p); log(`start +2: ${st(p)} scrap=${count(p, 'apotheosis:mysterious_scrap_metal')} (expect 54)`) }],
    [30, () => { const p = P(); const m = p.containerMenu; const e = strikeAt(p, $Roll.PERFECT)
      if (e === null) { log(`no PERFECT spot in the window at ${m.serverElapsedMs()} ms, wait`); return 'again' }
      log(`PERFECT strike at ${e} ms (server ${m.serverElapsedMs()} ms, needle ${$Roll.needleAt(m.spin().sweepMs(), e)}, zone ${m.spin().perfectStart()}+${m.spin().perfectLen()})`)
      m.strike(p, e); log(`after PERFECT (expect success had 100, +2, offer): ${st(p)}`); m.answerDouble(p, false) }],
    [2, () => { const p = P(); const m = p.containerMenu; m.start(p) }],
    [30, () => { const p = P(); const m = p.containerMenu; const e = Number(m.serverElapsedMs()) + 400
      log(`forged strike from the future at ${e} ms (server ${m.serverElapsedMs()}): expect not counted`); m.strike(p, e); log(`after: ${st(p)}`); if (p.containerMenu.state() === 2) m.answerDouble(p, false) }],
    [2, () => { const p = P(); const m = p.containerMenu; $Api.set(wpn(p), $Api.get(wpn(p)).withLevel(3).withFails(0)); m.start(p); log(`start +4, no strike: ${st(p)}`) }],
    [100, () => { const p = P(); log(`after 5 s (expect still spinning, state 1): ${st(p)}`) }],
    [90, () => { const p = P(); log(`after 9.5 s (expect timeout result: No strike): ${st(p)}`); if (p.containerMenu.state() === 2) p.containerMenu.answerDouble(p, false) }],
    [2, () => { const p = P(); const m = p.containerMenu; $Api.set(wpn(p), $Api.get(wpn(p)).withLevel(0)); const before = count(p, 'apotheosis:mysterious_scrap_metal'); m.start(p)
      log(`start +1 then close the screen: ${st(p)} scrap ${before} -> ${count(p, 'apotheosis:mysterious_scrap_metal')}`); shut(p)
      log(`closed: container open=${p.hasContainerOpen()} swords in inventory=${count(p, "minecraft:iron_sword")} scrap=${count(p, "apotheosis:mysterious_scrap_metal")}`)
      let found = 'none'; const inv = p.getInventory(); for (let i = 0; i < inv.getContainerSize(); i++) { let x = inv.getItem(i); if (String(x.getId()) === 'minecraft:iron_sword') found = `+${$Api.get(x).level()}` }
      log(`sword back in the inventory (expect +1, the roll happened): ${found}`) }],
  ]

  // grind2: break at +10 tries (gems pop, remnant, chat for all), rune saves, double or nothing chain, offer timeout.
  const tries = { n: 0, out: {} }
  T.tests.grind2 = s => [
    [1, () => { const p = bot(s); s.runCommandSilent('kill @e[type=item]'); open(s, p); tries.n = 0
      p.getInventory().add(Item.of('apotheosis:arcane_sands', 64)); p.getInventory().add(Item.of('apotheosis:arcane_sands', 64)); p.getInventory().add(Item.of('apotheosis:arcane_sands', 64))
      let sw = Item.of('minecraft:diamond_sword'); $Sock.setSockets(sw, 3); const gem = $Gems.INSTANCE.getValue($RL.parse('apotheosis:core/brawlers'))
      for (let i = 0; i < 3; i++) { if (gem) sw = $Sock.socketGemInItem(sw, $Gems.createGemStack(gem, $Purity.PERFECT)) }
      $Api.set(sw, $Api.get(sw).withLevel(9)); box(p).setItem(0, sw); log(`diamond sword +9 with gems=${$Api.gemCount(sw)}: ${oddsLine(p)}`) }],
    [2, () => { const p = P(); const m = p.containerMenu
      if (wpn(p).isEmpty()) { log(`BROKE after ${tries.n} tries: arcane_sands=${count(p, 'apotheosis:arcane_sands')} gems in inventory=${count(p, 'apotheosis:gem')} items dropped=${p.serverLevel().getEntitiesOfClass(Java.loadClass('net.minecraft.world.entity.item.ItemEntity'), p.getBoundingBox().inflate(6)).size()}`); return }
      if (tries.n >= 40) { log('no break in 40 tries'); return }
      if (m.state() === 2) m.answerDouble(p, false)
      $Api.set(wpn(p), $Api.get(wpn(p)).withLevel(9).withFails(0)); tries.n++
      const before = count(p, 'apotheosis:arcane_sands'); m.start(p); m.strike(p, -1)
      log(`try ${tries.n}: sands ${before} -> ${count(p, 'apotheosis:arcane_sands')} ${st(p)}`); return 'again' }],
    [2, () => { const p = P(); const m = p.containerMenu; tries.n = 0
      let sw = Item.of('minecraft:iron_sword'); $Api.set(sw, $Api.get(sw).withLevel(9)); box(p).setItem(0, sw); box(p).setItem(1, Item.of('lastbastion_core:protection_rune', 3))
      p.getInventory().add(Item.of('apotheosis:arcane_sands', 64)); log(`rune test: ${oddsLine(p)}`) }],
    [2, () => { const p = P(); const m = p.containerMenu
      if (m.state() === 2) m.answerDouble(p, false)
      if (wpn(p).isEmpty()) { log('rune test: weapon broke (BAD)'); return }
      const runes = box(p).getItem(1).getCount()
      if (runes < 3) { log(`rune used up once after ${tries.n} tries (expect 2 left, sword +8): runes=${runes} ${st(p)}`); return }
      if (tries.n >= 40) { log('no save in 40 tries'); return }
      $Api.set(wpn(p), $Api.get(wpn(p)).withLevel(9).withFails(0)); tries.n++; m.start(p); m.strike(p, -1); log(`rune try ${tries.n}: runes=${box(p).getItem(1).getCount()} ${st(p)}`); return 'again' }],
    [2, () => { const p = P(); const m = p.containerMenu; if (m.state() === 2) m.answerDouble(p, false); box(p).setItem(1, Item.of('minecraft:air'))
      p.getInventory().add(Item.of('apotheosis:mysterious_scrap_metal', 64)); $Api.set(wpn(p), $Api.get(wpn(p)).withLevel(0).withFails(0)); tries.n = 0
      m.start(p); m.strike(p, -1); log(`chain: paid try at +1: ${st(p)} (expect state 2)`) }],
    [2, () => { const p = P(); const m = p.containerMenu
      if (m.state() !== 2) { log(`chain over after ${tries.n} doubles: ${st(p)}`); return }
      tries.n++; m.answerDouble(p, true); log(`double ${tries.n} accepted: ${st(p)} spin=${m.spin()}`); m.strike(p, -1); log(`double ${tries.n} result: ${st(p)}`); return 'again' }],
    [2, () => { const p = P(); const m = p.containerMenu
      if (wpn(p).isEmpty()) box(p).setItem(0, Item.of('minecraft:iron_sword'))
      $Api.set(wpn(p), $Api.get(wpn(p)).withLevel(0)); m.start(p); m.strike(p, -1); log(`offer timeout: ${st(p)} (expect 2)`) }],
    [205, () => { const p = P(); log(`after 205 ticks (expect state 0, +1): ${st(p)}`) }],
    [2, () => { const p = P(); const m = p.containerMenu; $Api.set(wpn(p), $Api.get(wpn(p)).withLevel(0)); m.start(p); m.strike(p, -1)
      log(`offer, then take the weapon out: ${st(p)}`); p.getInventory().add(box(p).removeItem(0, 1)); box(p).setChanged() }],
    [2, () => { const p = P(); log(`after taking it (expect state 0, weapon EMPTY): ${st(p)}`); shut(p) }],
  ]

  // grind3: /lbgear sim against the table, /reload with a changed grind.json (pack override), sim again. Delete the override afterwards.
  const pc = (p, line) => p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), line)
  const F = 'kubejs/data/lastbastion/forging/'
  T.tests.grind3 = s => [
    [1, () => { const p = bot(s); s.runCommandSilent(`op ${NAME}`); pc(p, 'lbgear sim 8 0 10000'); pc(p, 'lbgear sim 10 25 10000'); pc(p, 'lbgear sim 3 2 10000')
      p.getInventory().setItem(0, Item.of('minecraft:iron_sword')); p.getInventory().selected = 0; pc(p, 'lbgear set 7') }],
    [2, () => { const p = P(); log(`held +7 attack damage=${p.getAttributeValue(Java.loadClass('net.minecraft.world.entity.ai.attributes.Attributes').ATTACK_DAMAGE)} (expect 7.56)`)
      JsonIO.write(F + 'grind.json', { levels: [
        { success: 100, cost: [{ tag: 'lastbastion:grind_material/ring_1', count: 4 }] }, { success: 90 }, { success: 80 }, { success: 70 }, { success: 60, down: 10 },
        { success: 50, down: 20 }, { success: 40, down: 25, break: 5 }, { success: 55, down: 20, break: 25, cost: [{ tag: 'lastbastion:grind_material/ring_3', count: 8 }] }, { success: 20, down: 35, break: 15 }, { success: 10, down: 40, break: 20 }],
        needle: { perfect: { size: 80, bonus: 15 }, max_bonus: 12 } })
      s.runCommandSilent('reload') }],
    [100, () => { const p = P(); log('after reload: expect +8 success 55 down 20 break 25, perfect bonus 12 (capped)'); pc(p, 'lbgear sim 8 0 10000') }],
  ]
})()
