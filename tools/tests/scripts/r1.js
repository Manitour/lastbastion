// R1 review fixes: mock-player tests (2026-12-15). Run with tools/tests/run.ps1 on a copy of the AI test world (hall at 155 73 -64, sites placed).
// priority: 0
;(() => {
  const $Heightmap = Java.loadClass('net.minecraft.world.level.levelgen.Heightmap$Types')
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
  const $Type = Java.loadClass('net.minecraft.world.entity.EntityType')
  const $Spawn = Java.loadClass('net.minecraft.world.entity.MobSpawnType')
  const $Join = Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')
  const $Bolt = Java.loadClass('net.minecraft.world.entity.LightningBolt')
  const $OpenPac = Java.loadClass('xaero.pac.common.server.api.OpenPACServerAPI')
  const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const log = T.log
  const pos = (x, y, z) => new $BlockPos(x, y, z)
  const levelOf = (s, id) => { let found = null; s.getAllLevels().forEach(l => { if (LB.levelId(l) === id) found = l }); return found }
  // A player with a race and the rules accepted, in survival.
  const bot = (s, name, n) => {
    const p = T.players[name] || T.join(s, name, n)
    if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() }
    if (LB.hall.spawnOf(s) && !LB.hall.hasAccepted(s, p)) LB.hall.tryAccept(p)
    p.setGameMode($GT.SURVIVAL)
    return p
  }
  let bolts = []
  const visual = b => b.saveWithoutId(new (Java.loadClass('net.minecraft.nbt.CompoundTag'))()).getAllKeys() + ' fire=' + b.server.overworld().getBlockState(b.blockPosition()).getBlock()
  let boltList = []
  NativeEvents.onEvent($Join, e => { const b = e.getEntity(); if (b instanceof $Bolt && !e.getLevel().isClientSide()) boltList.push(b) })
  NativeEvents.onEvent(Java.loadClass('net.neoforged.bus.api.EventPriority').LOWEST, $Join, e => { const m = e.getEntity(); if (m.getTags().contains('lbt_dim')) log(`lbt_dim joins ${LB.levelId(e.getLevel())} fromDisk=${e.loadedFromDisk()} judged=${m.getPersistentData().getBoolean('lb_judged')} canceled=${e.isCanceled()} type=${m.getSpawnType()}`) })
  T.r1 = { bot: bot, levelOf: levelOf }
  const claimAt = (s, x, z) => {
    const c = $OpenPac.get(s).getServerClaimsManager().get($RL.parse('minecraft:overworld'), x >> 4, z >> 4)
    if (!c) return 'none'
    const cfg = $OpenPac.get(s).getPlayerConfigManager().getServerClaimConfig()
    return `server=${c.getPlayerId()} sub=${c.getSubConfigIndex()}`
  }
  const TP = 'teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'
  const F = { x: 151, y: 121, z: -48 } // a floor in the air over the castle
  Object.assign(T.tests, {
    r1info: s => [[1, () => {
      const l = s.overworld()
      log(`spawn=${l.getSharedSpawnPos().toShortString()} ring=${LB.openRingOf(s)} frozen=${LB.isFrozen(s)} hall=${JSON.stringify(LB.hall.spawnOf(s))}`)
      LB.sites.IDS.forEach(id => log(`${id}: home=${JSON.stringify(LB.sites.homeOf(s, id))} altar=${JSON.stringify(LB.sites.altarOf(s, id))} pause=${LB.sites.site(s, id).getLong('pause')}`))
      log(`ledger keys ${LB.ledger(s).getAllKeys()} copy keys=${s.getCommandStorage().get('lastbastion:ledger').getAllKeys()}`)
      log(`danger stats ${JSON.stringify({ searches: LB.danger.stats.searches, tries: LB.danger.stats.tries, cells: LB.danger.stats.size })}`)
    }]],
    // castle 2 and ender chests: a reader gets a copy of the book that goes when he closes the lectern; ender chests open
    r1castle: s => [
      [1, () => {
        s.runCommandSilent(`fill ${F.x - 3} ${F.y - 1} ${F.z - 3} ${F.x + 3} ${F.y - 1} ${F.z + 3} stone`)
        s.runCommandSilent(`setblock ${F.x - 1} ${F.y} ${F.z - 2} lectern[has_book=true]{Book:{id:"minecraft:written_book",count:1,components:{"minecraft:written_book_content":{title:{raw:"Rules"},author:"admin",pages:[{raw:"hello"}]}}}}`)
        s.runCommandSilent(`setblock ${F.x + 1} ${F.y} ${F.z - 2} ender_chest`)
        const p = bot(s, 'LBTester', '02'); p.teleportTo(F.x + 0.5, F.y, F.z + 0.5); T.track(p); p.getInventory().clearContent()
      }],
      [20, () => { const p = T.players.LBTester; log(`lectern click: ${T.click(p, F.x - 1, F.y, F.z - 2, 'UP')} menu=${p.containerMenu}`) }],
      [2, () => { const p = T.players.LBTester; p.containerMenu.clickMenuButton(p, 3); log(`after take: inv=${T.inv(p)} lectern has book=${s.overworld().getBlockState(pos(F.x - 1, F.y, F.z - 2)).getValue(Java.loadClass('net.minecraft.world.level.block.LecternBlock').HAS_BOOK)}`) }],
      [2, () => { const p = T.players.LBTester; p.closeMenu(); log(`after close: inv=${T.inv(p)}`) }],
      [2, () => { const p = T.players.LBTester; log(`ender chest click: ${T.click(p, F.x + 1, F.y, F.z - 2, 'UP')} menu=${p.containerMenu}`); p.closeMenu() }],
      [2, () => { const p = T.players.LBTester; p.getInventory().setItem(p.getInventory().selected, Item.of('create:wrench')); log(`wrench on stone: ${T.click(p, F.x, F.y - 1, F.z + 2, 'UP')}`); p.getInventory().clearContent() }]
    ],
    // structure.md: the accept button with a wrench (refused by the castle) does not accept
    r1accept: s => [
      [1, () => { s.runCommandSilent('lb hall reset LBNew'); const p = T.join(s, 'LBNew', '07'); if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() } }],
      [20, () => { const p = T.players.LBNew; const b = LB.hall.posOf(s, 'accept'); p.teleportTo(b.x + 0.5, b.y, b.z - 1.5); p.getInventory().setItem(p.getInventory().selected, Item.of('create:wrench')); log(`wrench click: ${T.click(p, b.x, b.y, b.z, 'NORTH')} accepted=${LB.hall.hasAccepted(s, p)}`) }],
      [2, () => { const p = T.players.LBNew; const b = LB.hall.posOf(s, 'accept'); p.getInventory().clearContent(); log(`hand click: ${T.click(p, b.x, b.y, b.z, 'NORTH')}`) }],
      [5, () => { const p = T.players.LBNew; log(`accepted=${LB.hall.hasAccepted(s, p)} at ${T.where(p)} inv=${T.inv(p)}`); T.leave(s, 'LBNew'); s.runCommandSilent('lb hall reset LBNew') }]
    ],
    // castle 1: a monster judged in the Nether survives a trip into the castle zone; a fresh natural one there does not
    r1dim: s => [
      [1, () => { const p = bot(s, 'LBTester', '02'); p[TP](levelOf(s, 'minecraft:the_nether'), 10.5, 80, 10.5, 0, 0) }],
      [60, () => {
        const nether = levelOf(s, 'minecraft:the_nether')
        const z = $Type.ZOMBIFIED_PIGLIN['spawn(net.minecraft.server.level.ServerLevel,net.minecraft.core.BlockPos,net.minecraft.world.entity.MobSpawnType)'](nether, pos(12, 80, 12), $Spawn.NATURAL)
        if (!z) return log('nether spawn refused')
        z.addTag('lbt_dim'); z.setPersistenceRequired()
        log(`nether mob judged=${z.getPersistentData().getBoolean('lb_judged')} health=${z.getMaxHealth()}`)
        const $DT = Java.loadClass('net.minecraft.world.level.portal.DimensionTransition'); z.changeDimension(new $DT(s.overworld(), new (Java.loadClass('net.minecraft.world.phys.Vec3'))(F.x, F.y, F.z), Java.loadClass('net.minecraft.world.phys.Vec3').ZERO, 0, 0, $DT.DO_NOTHING))
        const fresh = $Type.ZOMBIE['spawn(net.minecraft.server.level.ServerLevel,net.minecraft.core.BlockPos,net.minecraft.world.entity.MobSpawnType)'](s.overworld(), pos(F.x, F.y, F.z + 2), $Spawn.NATURAL)
        log(`fresh natural zombie in the castle zone: ${fresh ? (fresh.isRemoved() ? 'removed' : 'ALIVE') : 'refused'}`)
        T.players.LBTester[TP](s.overworld(), F.x, F.y, F.z, 0, 0)
      }],
      [20, () => {
        const found = []; s.overworld().getAllEntities().forEach(e => { if (e && e.getTags().contains('lbt_dim')) found.push(e) })
        log(`after the trip: ${found.length ? found.map(e => `${e.type} alive=${e.isAlive()} at ${e.blockPosition().toShortString()}`).join(', ') : 'GONE'}`)
        found.forEach(e => e.discard())
      }]
    ],
    // B4 and B5: Labyrinth claims; out of the Labyrinth onto the hall spawn
    r1lab: s => [
      [1, () => { s.runCommand('lb labyrinth protect'); LB_BOSSES.labyrinth.places.forEach(pl => log(`claim at ${pl}: ${claimAt(s, pl[0], pl[1])} / +16: ${claimAt(s, pl[0] + 16, pl[1] + 16)} / +40: ${claimAt(s, pl[0] + 40, pl[1])}`)); log(`castle claim at hall: ${claimAt(s, 155, -64)} arena: ${claimAt(s, 4044, 108)}`) }],
      [1, () => { s.runCommand('lb labyrinth free'); LB_BOSSES.labyrinth.places.forEach(pl => log(`after free ${pl}: ${claimAt(s, pl[0], pl[1])}`)); s.runCommand('lb labyrinth protect') }],
      [1, () => { const p = bot(s, 'LBTester', '02'); const lab = levelOf(s, 'tensura:labyrinth'); log(`labyrinth level ${lab}`); p[TP](lab, 0.5, 100, 0.5, 0, 0) }],
      [40, () => { const p = T.players.LBTester; const h = LB.hall.spawnOf(s); log(`in ${LB.levelId(p.serverLevel())}`); p[TP](s.overworld(), h.x, 130, h.z, 0, 0) }],
      [5, () => { const p = T.players.LBTester; log(`after the way out: ${LB.levelId(p.serverLevel())} ${T.where(p)}`) }]
    ],
    // F1: a failed gate throws only harmless lightning (uses the S08 test "left")
    // regression: the city defense starts, opens a gate with monsters, and stops
    r1city: s => [
      [1, () => { const p = bot(s, 'LBTester', '02'); p.setInvulnerable(true); const c = LB.hall.posOf(s, 'plaza'); p.teleportTo(c.x + 0.5, c.y, c.z + 0.5); T.track(p); const r = LB.defense.startCity(s, 'small'); log(`city start: ${r && r.error ? r.error.getString() : 'ok'}`) }],
      [900, () => { let g = 0, m = 0; s.overworld().getAllEntities().forEach(e => { if (e && String(e.type).indexOf('gateways:') === 0) g++; if (e && e.getTags().contains('lb_event')) m++ }); log(`city after 45 s: gates ${g}, event mobs ${m}`); LB.defense.stopCity(s) }],
      [40, () => { let g = 0; s.overworld().getAllEntities().forEach(e => { if (e && String(e.type).indexOf('gateways:') === 0) g++ }); log(`city stopped: gates ${g}`); T.leave(s, 'LBTester') }]
    ],
    r1bolts: s => [
      [1, () => { log(`bolts so far: ${boltList.map(b => b.blockPosition().toShortString() + ' visual=' + visual(b)).join(' | ') || 'none'}`); const p = bot(s, 'LBTester', '02'); p[TP](s.overworld(), 300.5, 100, 300.5, 0, 0) }],
      [20, () => { const p = T.players.LBTester; LB.defense.calmBolt(p); const b = Java.loadClass('net.minecraft.world.entity.EntityType').LIGHTNING_BOLT.create(s.overworld()); b.setPos(p.getX(), p.getY(), p.getZ()); s.overworld().addFreshEntity(b); const c = Java.loadClass('net.minecraft.world.entity.EntityType').LIGHTNING_BOLT.create(s.overworld()); c.setPos(p.getX() + 30, p.getY(), p.getZ()); s.overworld().addFreshEntity(c) }],
      [5, () => log(`bolts: ${boltList.map(b => b.blockPosition().toShortString() + ' visual=' + visual(b)).join(' | ')}`)]
    ]
  })
})()
