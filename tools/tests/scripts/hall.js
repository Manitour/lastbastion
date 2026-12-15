// S08 tutorial and defense tests (from S08), on the AI test world with the hall at 155 73 -64
// priority: 0
;(() => {
  const $RaceAPI = Java.loadClass('io.github.manasmods.manascore.race.api.RaceAPI')
  const $Vec3 = Java.loadClass('net.minecraft.world.phys.Vec3')
  const H = { x: 155, z: -36, r: 15 }
  const build = server => {
    const c = line => server.runCommandSilent(line)
    c('forceload add 128 -80 175 40')
    for (let z = -74; z <= 24; z += 33) c(`fill 132 73 ${z} 174 88 ${Math.min(24, z + 32)} air`)
    for (let z = -74; z <= 24; z += 33) c(`fill 132 72 ${z} 174 72 ${Math.min(24, z + 32)} stone_bricks`)
    c('fill 132 73 -74 174 73 -74 stone_brick_wall'); c('fill 132 73 24 174 73 24 stone_brick_wall')
    c('fill 132 73 -74 132 73 24 stone_brick_wall'); c('fill 174 73 -74 174 73 24 stone_brick_wall')
    // hall
    c('fill 144 72 -72 166 80 -56 stone_bricks hollow'); c('fill 145 72 -71 165 72 -57 polished_andesite')
    ;[148, 155, 162].forEach(x => [-68, -64, -60].forEach(z => c(`setblock ${x} 79 ${z} glowstone`)))
    c('setblock 155 73 -56 oak_door[half=lower,facing=north]'); c('setblock 155 74 -56 oak_door[half=upper,facing=north]')
    c('setblock 162 74 -71 stone_button[face=wall,facing=south]')
    // memory heart
    for (let x = -16; x <= 16; x++) for (let z = -16; z <= 16; z++) {
      let r = Math.sqrt(x * x + z * z)
      if (r > 16.3) continue
      c(`setblock ${H.x + x} 72 ${H.z + z} polished_blackstone`)
      if (r > 15.3 && !(z < 0 && Math.abs(x) <= 1)) c(`fill ${H.x + x} 73 ${H.z + z} ${H.x + x} 78 ${H.z + z} polished_blackstone_bricks`)
    }
    c('setblock 155 72 -36 crying_obsidian'); c('setblock 151 73 -48 polished_blackstone'); c('setblock 151 74 -48 stone_button[face=floor,facing=north]')
    ;[[145, -36], [165, -36], [155, -26], [155, -46]].forEach(p => c(`setblock ${p[0]} 72 ${p[1]} glowstone`))
    // plaza
    c('fill 134 72 -17 172 72 22 smooth_stone'); c('setblock 152 72 2 crying_obsidian')
    ;[[140, -10], [164, -10], [140, 14], [164, 14]].forEach(p => c(`setblock ${p[0]} 72 ${p[1]} glowstone`))
  }
  const look = (p, x, y, z, tx, ty, tz) => {
    const dx = tx - x, dy = ty - (y + 1.62), dz = tz - z
    const yaw = Math.atan2(-dx, dz) * 180 / Math.PI, pitch = -Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180 / Math.PI
    p.teleportToLevel(p.server.overworld(), x, y, z, yaw, pitch)
  }
  const ents = server => { const o = []; server.overworld().getAllEntities().forEach(e => { if (e) o.push(e) }); return o }
  const mobs = server => ents(server).filter(e => e.getTags().contains('lb_event') && String(e.type) !== 'gateways:normal_gateway')
  const gates = server => ents(server).filter(e => String(e.type).indexOf('gateways:') === 0)
  const loose = server => ents(server).filter(e => (String(e.type) === 'minecraft:item' || String(e.type) === 'minecraft:experience_orb') && e.getX() > 130 && e.getZ() < 30 && e.getZ() > -80)
  const show = server => loose(server).map(e => (String(e.type) === 'minecraft:item' ? `${e.getItem().getCount()}x${e.getItem().getId()}` : 'XP') + '@' + e.blockPosition().toShortString() + '/age' + e.age).join(', ')
  const desc = server => mobs(server).map(m => `${m.type}/${m.getHealth()}/${m.isOnFire() ? 'FIRE' : ''}@${m.blockPosition().toShortString()}/t=${m.getTarget() ? m.getTarget().getName().getString() : '-'}`).join('; ')
  const kill = (server, p) => mobs(server).forEach(m => { m.invulnerableTime = 0; m.attack(p.damageSources().playerAttack(p), 1000); m.invulnerableTime = 0; if (m.isAlive()) m.attack(p.damageSources().playerAttack(p), 10000) })
  const adv = (p, id) => p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(id)).isDone()
  const menu = p => String(p.containerMenu).replace(/@.*/, '').split('.').pop()
  const race = p => { const r = $RaceAPI.getRaceFrom(p).getRace(); return r.isPresent() ? String(r.get().getRaceId ? r.get().getRaceId() : r.get()) : 'none' }
  const state = p => `${p.getName().getString()} at ${T.where(p)} race=${race(p)} menu=${menu(p)} accepted=${LB.hall.hasAccepted(p.server, p)} conscripted=${adv(p, 'lastbastion:conscripted')} first=${adv(p, 'lastbastion:first_defense')} inv=${T.inv(p)}`
  const pick = p => { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() }
  const block = (server, x, y, z) => { const BP = Java.loadClass('net.minecraft.core.BlockPos'); return String(server.overworld().getBlockState(new BP(x, y, z))) }

  const tests = {
    loose: s => [[1, () => T.log('LOOSE ' + show(s))]],
    build: s => [[1, () => build(s)], [40, () => T.log('built')]],
    places: s => [
      [1, () => { const a = T.join(s, 'LBAdmin', '01'); a.setGameMode(Java.loadClass('net.minecraft.world.level.GameType').CREATIVE); look(a, 155.5, 73, -63.5, 155.5, 74.6, -71) }],
      [5, () => { const a = T.players.LBAdmin; T.log(`admin ${T.where(a)}`); T.cmd(a, 'lb hall spawn'); T.cmd(a, 'lb hall area 145 72 -71 165 79 -57') }],
      [5, () => { const a = T.players.LBAdmin; look(a, 155.5, 73, -63.5, 155.5, 76.5, -71); T.cmd(a, 'lb hall board') }],
      [5, () => { const a = T.players.LBAdmin; T.cmd(a, 'lb hall board'); T.cmd(a, 'lb hall button'); look(a, 162.5, 73, -66, 162.5, 74.5, -70.95); T.cmd(a, 'lb hall button') }],
      [5, () => { const a = T.players.LBAdmin; look(a, 151.5, 73, -45.5, 151.5, 74.05, -47.5); T.log('hit ' + String(a.pick(12, 1, false).getBlockPos())); T.cmd(a, 'lb heart button') }],
      [5, () => { const a = T.players.LBAdmin; look(a, 155.5, 73, -35.5, 155.5, 74.6, -30); T.cmd(a, 'lb heart center') }],
      [5, () => { const a = T.players.LBAdmin; look(a, 152.5, 73, 2.5, 152.5, 74.6, 10); T.cmd(a, 'lb plaza center') }],
      [20, () => { s.runCommandSilent('lb hall'); ents(s).filter(e => e.getTags().contains('lb_hall_display')).forEach(e => T.log(`display ${T.where(e)} yaw ${e.getYaw()} ${e.getText ? '' : ''}`)); T.log(`shared spawn ${s.overworld().getSharedSpawnPos().toShortString()} ang ${s.overworld().getSharedSpawnAngle()}`); T.leave(s, 'LBAdmin') }]
    ],
    accept: s => [
      [1, () => { const p = T.join(s, 'LBTester', '02'); T.log(`joined: ${state(p)}`) }],
      [30, () => { const p = T.players.LBTester; T.log(`after 30: ${state(p)}`); T.cmd(p, 'rules'); T.cmd(p, 'rules accept'); T.log(`no race: ${state(p)}`); p.teleportTo(155.5, 73, -54.5) }],
      [25, () => { const p = T.players.LBTester; T.log(`outside: ${state(p)}`); T.log(`click heart: ${T.click(p, 151, 74, -48, 'UP')}`); p.closeMenu(); T.log(`click w/o race: ${T.click(p, 162, 74, -71, 'SOUTH')} menu=${menu(p)}`) }],
      [40, () => { const p = T.players.LBTester; pick(p); T.log(`race chosen: ${state(p)}`); T.log(`click: ${T.click(p, 162, 74, -71, 'SOUTH')}`); T.log(`accepted: ${state(p)}`) }],
      [40, () => { const p = T.players.LBTester; T.click(p, 162, 74, -71, 'SOUTH'); T.cmd(p, 'rules accept'); T.log(`again: ${state(p)}`); p.teleportTo(155.5, 73, -54.5) }],
      [45, () => { const p = T.players.LBTester; T.log(`free: ${state(p)}`); T.leave(s, 'LBTester') }],
      [10, () => { const p = T.join(s, 'LBTester', '02'); T.log(`relog: ${state(p)}`) }],
      [5, () => { const p = T.join(s, 'LBFull', '03'); for (let i = 0; i < 36; i++) p.getInventory().setItem(i, Item.of('minecraft:dirt', 64)); p.getInventory().setItem(0, Item.of('minecraft:bread', 60)) }],
      [30, () => { const p = T.players.LBFull; pick(p); T.cmd(p, 'rules accept'); T.log(`full: ${state(p)}`); T.log(`dropped: ${loose(s).map(e => `${e.getItem().getCount()}x${e.getItem().getId()}`).join(',')}`) }],
      [5, () => { T.cmd(T.players.LBFull, 'lb hall reset LBFull'); T.log(`reset: ${state(T.players.LBFull)}`); loose(s).forEach(e => e.discard()); T.leave(s, 'LBFull'); T.leave(s, 'LBTester') }]
    ],
    relog: s => [[1, () => { const p = T.join(s, 'LBTester', '02'); T.log(`after restart: ${state(p)}`); T.cmd(p, 'rules accept'); T.log(`after restart: ${state(p)}`); T.leave(s, 'LBTester') }]]
  }
  const fight = (s, kind, rounds) => {
    const steps = []
    const p = () => T.players.LBTester
    for (let i = 1; i <= 3; i++) {
      let w = i
      steps.push([rounds, () => { const h = kind === "heart" ? [155.5, 73, -44.5] : [152.5, 73, 10.5]; p().teleportTo(h[0], h[1], h[2]); T.log(`${kind} wave ${w}: gates=${gates(s).length} ${desc(s)}`) }])
      steps.push([60, () => { T.log(`${kind} wave ${w} later: hp=${p().getHealth()} ${desc(s)}`); kill(s, p()); T.log(`left ${mobs(s).length}`) }])
    }
    steps.push([60, () => { T.log(`${kind} over: gates=${gates(s).length} mobs=${mobs(s).length} loose=${show(s)} ${state(p())}`) }])
    return steps
  }
  tests.heart = s => [
    [1, () => { s.runCommandSilent('time set noon'); const p = T.join(s, 'LBTester', '02'); p.teleportTo(155.5, 73, -44.5); p.setInvulnerable(true); T.log(`start ${state(p)}`) }],
    [10, () => { T.log(`click ${T.click(T.players.LBTester, 151, 74, -48, 'UP')}`) }]
  ].concat(fight(s, 'heart', 130), [
    [5, () => { T.click(T.players.LBTester, 151, 74, -48, 'UP'); T.log(`during pause gates=${gates(s).length}`); LB.hall.state(s).putLong('heart_pause', 0) }],
    [30, () => { T.click(T.players.LBTester, 151, 74, -48, 'UP'); T.log(`second run gates=${gates(s).length}`) }]], fight(s, 'heart', 130), [
    [5, () => { LB.hall.state(s).putLong('heart_pause', 0) }],
    [30, () => { const p = T.players.LBTester; p.setInvulnerable(false); p.getInventory().setItem(9, Item.of('minecraft:diamond', 3)); T.click(p, 151, 74, -48, 'UP') }],
    [140, () => { const p = T.players.LBTester; T.log(`before death ${state(p)} mobs=${mobs(s).length}`); p.attack(p.damageSources().generic(), 10000); T.log(`alive=${p.isAlive()} rule=${s.getGameRules().getBoolean(Java.loadClass('net.minecraft.world.level.GameRules').RULE_KEEPINVENTORY)}`) }],
    [10, () => { const p = T.respawn(s, 'LBTester'); T.log(`respawned ${state(p)} loose=${show(s)}`) }],
    [80, () => { T.log(`after defeat gates=${gates(s).length} mobs=${mobs(s).length}`); const b = []; for (let x = 140; x <= 170; x++) for (let z = -52; z <= -20; z++) for (let y = 73; y < 80; y++) if (block(s, x, y, z).indexOf('grave') >= 0) b.push(`${x} ${y} ${z}`); T.log(`graves in arena: ${b.length}`); T.leave(s, 'LBTester') }]
  ])
  tests.wild = s => [
    [1, () => { const p = T.join(s, 'LBTester', '02'); p.teleportTo(190.5, 73, -44.5) }],
    [40, () => { const p = T.players.LBTester; T.log(`wild before ${state(p)}`); p.attack(p.damageSources().generic(), 10000) }],
    [10, () => { const p = T.respawn(s, 'LBTester'); T.log(`wild after ${state(p)}`); T.leave(s, 'LBTester') }]
  ]
  const city = size => s => [
    [1, () => { s.runCommandSilent('time set noon'); const p = T.join(s, 'LBTester', '02'); p.teleportTo(152.5, 73, 10.5); p.setInvulnerable(true); T.cmd(p, `lb defense start${size}`); T.cmd(p, `lb defense start`) }],
    [500, () => T.log(`speech over gates=${gates(s).length}`)]
  ].concat(fight(s, 'city', 190), [[400, () => T.leave(s, 'LBTester')]])
  tests.city = city('')
  tests.medium = city(' medium')
  tests.large = city(' large')
  tests.stop = s => [
    [1, () => { const p = T.join(s, 'LBTester', '02'); p.setInvulnerable(true); p.teleportTo(152.5, 73, 10.5); T.cmd(p, 'lb defense start large') }],
    [100, () => { T.cmd(T.players.LBTester, 'lb defense stop'); T.cmd(T.players.LBTester, 'lb defense stop') }],
    [500, () => { T.log(`stopped in the speech: gates=${gates(s).length}`); T.cmd(T.players.LBTester, 'lb defense start medium') }],
    [700, () => { T.log(`fight: gates=${gates(s).length} mobs=${mobs(s).length}`); T.cmd(T.players.LBTester, 'lb defense stop'); T.log(`stopped: gates=${gates(s).length} mobs=${mobs(s).length}`) }],
    [20, () => T.cmd(T.players.LBTester, 'lb defense start small')],
    [700, () => { T.log(`fight: gates=${gates(s).length} mobs=${mobs(s).length}`); T.players.LBTester.teleportTo(400, 90, 400) }],
    [700, () => { T.log(`everybody left: gates=${gates(s).length} mobs=${mobs(s).length}`); T.players.LBTester.teleportTo(152.5, 73, 10.5) }],
    [20, () => T.cmd(T.players.LBTester, 'lb defense start small')],
    [700, () => T.log(`stop the server now: gates=${gates(s).length} mobs=${mobs(s).length}`)]
  ]
  tests.leftovers = s => [[100, () => T.log(`after restart: forced gates=${gates(s).length} mobs=${mobs(s).length}`)], [1, () => { const p = T.join(s, 'LBTester', '02'); p.teleportTo(152.5, 73, 10.5) }], [60, () => { T.log(`after restart with player: gates=${gates(s).length} mobs=${mobs(s).length}`); T.leave(s, 'LBTester') }]]

  Object.assign(T.tests, tests)
})()
