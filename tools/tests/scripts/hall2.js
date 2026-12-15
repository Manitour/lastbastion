// S08 defense bot and event tests (from S08). Tests: tidy left renew castledeath bot1 bot2 bot3
// priority: -1
;(() => {
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const ents = s => { const o = []; s.overworld().getAllEntities().forEach(e => { if (e && e.getTags().contains('lb_event') && String(e.type) !== 'gateways:normal_gateway') o.push(e) }); return o }
  const gates = s => { let n = 0; s.overworld().getAllEntities().forEach(e => { if (e && String(e.type).indexOf('gateways:') === 0) n++ }); return n }
  const kit = (s, p) => { const u = p.getUuid(); s.runCommandSilent(`clear ${u}`); s.runCommandSilent(`item replace entity ${u} weapon.mainhand with wooden_sword`); s.runCommandSilent(`item replace entity ${u} weapon.offhand with shield`) }
  const bot = (s, style) => {
    const p = T.join(s, 'LBBot' + style, '2' + style)
    const C = { x: 155.5, z: -35.5 }
    let t = 0, min = 20, hits = 0, started = false, wave = 0, eaten = 0
    if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() }
    LB.hall.tryAccept(p); p.setInvulnerable(false); p.setHealth(p.getMaxHealth()); kit(s, p); p.teleportTo(C.x, 73, C.z - 9)
    T.log(`bot${style} maxhp=${p.getMaxHealth()} dmg=${p.getAttributeValue('minecraft:generic.attack_damage')}`)
    LB.hall.state(s).putLong('heart_pause', 0)
    p.teleportTo(C.x, 73, C.z - 9)
    const r = LB.defense.startHeart(s, p); if (r) return T.log('bot start: ' + r.getString())
    const step = () => { try { step2() } catch (e) { T.log('BOT ERROR ' + e); T.leave(s, 'LBBot' + style) } }
    const step2 = () => {
      t++
      let gate = gates(s)
      if (gate && !started) started = true
      if (!p.isAlive() || !gate || t > 6000) { T.log(`BOT${style} END alive=${p.isAlive()} hp=${p.getHealth().toFixed(1)} eaten=${eaten} min=${min.toFixed(1)} hits=${hits} seconds=${(t / 20).toFixed(0)} left=${ents(s).map(m => m.type + '/' + m.getHealth().toFixed(0)).join(',')}`); if (!p.isAlive()) T.respawn(s, 'LBBot' + style); T.leave(s, 'LBBot' + style); return s.runCommandSilent('say LBTEST-DONE bot' + style) }
      min = Math.min(min, p.getHealth()); if (t === 40) T.log('BOT hand=' + p.getMainHandItem().getId() + ' dmg=' + p.getAttributeValue('minecraft:generic.attack_damage') + ' speed=' + p.getAttributeValue('minecraft:generic.attack_speed'))
      let best = null, bd = 1e9
      let mobs = ents(s).filter(m => m.isAlive())
      mobs.forEach(m => { let d = Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ()); if (d < bd) { bd = d; best = m } })
      if (style === '3' && best) { let blocking = bd < 4.5 && p.getAttackStrengthScale(0.5) < 0.8; if (blocking && !p.isUsingItem()) { p.setYaw(Math.atan2(-(best.getX() - p.getX()), best.getZ() - p.getZ()) * 180 / Math.PI); p.startUsingItem('off_hand') } else if (!blocking && p.isUsingItem()) p.stopUsingItem(); if (p.getHealth() < 14 && bd > 4 && eaten < 8 && t % 40 === 0 && p.getFoodData().getFoodLevel() < 20) { eaten++; p.getFoodData()['eat(int,float)'](5, 0.6) } }
      if (best) {
        let ready = p.getAttackStrengthScale(0.5) >= 0.95
        let reach = 2.9
        if (ready && bd < reach) { p.setYaw(Math.atan2(-(best.getX() - p.getX()), best.getZ() - p.getZ()) * 180 / Math.PI); p['attack(net.minecraft.world.entity.Entity)'](best); p['resetAttackStrengthTicker()'](); hits++; if (hits < 6) T.log('BOT hit ' + best.type + ' hp now ' + best.getHealth()) }
        else {
          let dx = 0, dz = 0
          if (ready || style === '1') { dx = best.getX() - p.getX(); dz = best.getZ() - p.getZ(); if (bd < 2.3) { dx = 0; dz = 0 } }
          else {
            mobs.forEach(m => { let ax = p.getX() - m.getX(), az = p.getZ() - m.getZ(), d = Math.max(0.5, Math.hypot(ax, az)); if (d < 5) { dx += ax / (d * d * d); dz += az / (d * d * d) } })
            let cx = p.getX() - C.x, cz = p.getZ() - C.z
            if (Math.hypot(cx, cz) > 10) { dx += -cx * 0.04 - cz * 0.04; dz += -cz * 0.04 + cx * 0.04 }
          }
          let l = Math.hypot(dx, dz)
          if (l > 0.001) { let nx = p.getX() + dx / l * 0.21; let nz = p.getZ() + dz / l * 0.21; if (Math.hypot(nx - C.x, nz - C.z) < 14) p.setPos(nx, 73, nz) }
        }
      }
      s.scheduleInTicks(1, step)
    }
    step()
  }
  const items = p => T.inv(p) + ' curios=' + String(p.server.runCommand ? '' : '')
  const tests = {
    tidy: s => [
      [1, () => {
        const ps = LB.ledger(s).getCompound('players'); const keys = []; ps.getAllKeys().forEach(k => keys.push(String(k)))
        T.log('players in ledger ' + keys.join(' ')); keys.filter(k => k.startsWith('00000000-0000-4000')).forEach(k => ps.remove(k))
        const left = []; ps.getAllKeys().forEach(k => left.push(String(k))); T.log('left: ' + left.join(' '))
        LB.hall.state(s).remove('heart_pause')
        s.runCommandSilent('forceload remove 128 -80 175 40'); s.runCommand('forceload query')
        T.log('spawn ' + s.overworld().getSharedSpawnPos().toShortString() + ' radius ' + s.getGameRules().getInt(Java.loadClass('net.minecraft.world.level.GameRules').RULE_SPAWN_RADIUS) + ' ledger ' + LB.ledger(s))
      }]],
    left: s => [
      [1, () => { const p = T.join(s, 'LBTester', '02'); T.log('accepted ' + LB.hall.hasAccepted(s, p)); p.setInvulnerable(true); p.teleportTo(152.5, 73, 10.5); const q = T.join(s, 'LBLocked', '05') }],
      [10, () => T.cmd(T.players.LBTester, 'lb defense start')],
      [660, () => { T.log('fight gates=' + gates(s) + ' mobs=' + ents(s).length); T.players.LBTester.teleportTo(400, 90, 400) }],
      [500, () => T.log('25 s away gates=' + gates(s))],
      [160, () => { T.log('33 s away gates=' + gates(s) + ' mobs=' + ents(s).length); T.leave(s, 'LBTester'); T.leave(s, 'LBLocked') }]
    ],
    renew: s => [
      [1, () => { const p = T.join(s, 'LBTester', '02'); s.runCommandSilent('gamemode survival LBTester') }],
      [10, () => s.runCommand('tensura reset LBTester everything')],
      [10, () => { const p = T.players.LBTester; T.log('after tensura reset: ' + String(p.containerMenu) + ' inv=' + T.inv(p)); s.runCommand('lb hall reset LBTester') }],
      [10, () => { const p = T.players.LBTester; T.log('after hall reset: ' + String(p.containerMenu) + ' at ' + T.where(p)); p.closeMenu(); T.cmd(p, 'rules accept') }],
      [10, () => { const p = T.players.LBTester; T.log('accept without race: accepted=' + LB.hall.hasAccepted(s, p)); p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu(); T.cmd(p, 'rules accept') }],
      [10, () => { const p = T.players.LBTester; T.log('accepted=' + LB.hall.hasAccepted(s, p) + ' inv=' + T.inv(p) + ' invulnerable=' + p.isInvulnerable()); T.leave(s, 'LBTester') }]
    ],
    castledeath: s => [
      [1, () => { const p = T.join(s, 'LBTester', '02'); p.setInvulnerable(false); T.cmd(p, 'clear @s'); T.cmd(p, 'item replace entity @s armor.chest with diamond_chestplate[enchantments={levels:{"minecraft:vanishing_curse":1}}]'); T.cmd(p, 'item replace entity @s weapon.offhand with shield[damage=30]'); T.cmd(p, 'give @s diamond 5'); T.cmd(p, 'xp set @s 12 levels'); T.cmd(p, 'curios replace ring 0 @s with irons_spellbooks:mana_ring'); p.teleportTo(155.5, 73, -44.5) }],
      [90, () => { const p = T.players.LBTester; T.log('before ' + T.inv(p) + curios(p)); p.attack(p.damageSources().generic(), 10000); T.log(`alive=${p.isAlive()}`) }],
      [5, () => { T.leave(s, 'LBTester') }],
      [20, () => { const p = T.join(s, 'LBTester', '02'); T.log(`back while dead: alive=${p.isAlive()}`); }],
      [20, () => { const p = T.respawn(s, 'LBTester'); T.log('after ' + T.inv(p) + curios(p) + ' at ' + T.where(p)) }],
      [5, () => { const p = T.players.LBTester; T.cmd(p, 'curios list'); T.cmd(p, 'execute in minecraft:the_nether run tp @s 10 80 10') }],
      [5, () => { T.cmd(T.players.LBTester, 'lb hall reset LBTester') ; T.log('reset in nether: ' + T.where(T.players.LBTester) + ' ' + T.players.LBTester.serverLevel()) }],
      [5, () => { T.cmd(T.players.LBTester, 'execute in minecraft:the_nether run tp @s 10 80 10') }],
      [25, () => { T.log('locked, sent to nether: ' + T.where(T.players.LBTester) + ' ' + T.players.LBTester.serverLevel()); T.cmd(T.players.LBTester, 'rules accept'); T.log('kit again ' + T.inv(T.players.LBTester)); T.leave(s, 'LBTester') }]
    ]
  }
  const $Curios = Java.loadClass('top.theillusivec4.curios.api.CuriosApi')
  const curios = p => { const o = []; const h = $Curios.getCuriosInventory(p); if (!h.isPresent()) return ' nocurios'; const e = h.get().getEquippedCurios(); for (let i = 0; i < e.getSlots(); i++) { let st = e.getStackInSlot(i); if (!st.isEmpty()) o.push(st.getId()) } return ' curios=' + o.join(',') }
  Object.assign(T.tests, tests)
  ;['1', '2', '3'].forEach(k => { T.tests['bot' + k] = s => [[1, () => bot(s, k)]] })
})()
