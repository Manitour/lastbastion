// Speed review P1/P5: the crowd check of liberated rings. "crowd": opens ring 2 (ring 1 liberated), two players 500 blocks apart at night for
// 3 minutes; logs spawn tries that reached the crowd check (= searches before the cache), searches done, the cost of one uncached search, MSPT.
// priority: -11
;(() => {
  const $Mob = Java.loadClass('net.minecraft.world.entity.Mob')
  const $AABB = Java.loadClass('net.minecraft.world.phys.AABB')
  const log = T.log
  const stats = () => LB.danger.stats
  const oldSearch = (s, p) => {
    const l = s.overworld(); const r = 192
    const t0 = Date.now()
    let n = 0
    for (let i = 0; i < 20; i++) n = l.getEntitiesOfClass($Mob, new $AABB(p.getX() - r, l.getMinBuildHeight(), p.getZ() - r, p.getX() + r, l.getMaxBuildHeight(), p.getZ() + r), m => LB.danger.kindOf(m) !== 0 && !m.isPersistenceRequired() && !m.requiresCustomPersistence()).size()
    return `${n} mobs, ${((Date.now() - t0) * 1000 / 20).toFixed(0)} us per search`
  }
  let base = null
  const show = (s, label) => {
    const st = stats()
    const mobs = []; ['LBSpeed1', 'LBSpeed2'].forEach(n => { if (T.players[n]) mobs.push(oldSearch(s, T.players[n])) })
    log(`${label}: tries ${st.tries - base.tries}, searches ${st.searches - base.searches}, cells ${st.size}, mspt ${(s.getAverageTickTimeNanos() / 1e6).toFixed(1)}, around players: ${mobs.join(' / ')}`)
  }
  T.tests.crowd = s => {
    const steps = [[1, () => {
      s.runCommand('lb open 2'); s.runCommandSilent('time set midnight'); s.runCommandSilent('gamerule doDaylightCycle false')
      const a = T.r1.bot(s, 'LBSpeed1', 'c1'); const b = T.r1.bot(s, 'LBSpeed2', 'c2')
      ;[a, b].forEach(p => { p.setInvulnerable(true); p.setGameMode(Java.loadClass('net.minecraft.world.level.GameType').SURVIVAL) })
      a['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'](s.overworld(), 1500.5, 120, 1500.5, 0, 0); b['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'](s.overworld(), 2000.5, 120, 1500.5, 0, 0); T.track(a); T.track(b)
      base = { tries: stats().tries, searches: stats().searches }
    }]]
    for (let i = 1; i <= 9; i++) steps.push((n => [400, () => { ['LBSpeed1', 'LBSpeed2'].forEach(n => { const p = T.players[n]; p.teleportTo(p.getX(), Math.max(p.getY(), s.overworld().getHeight(Java.loadClass('net.minecraft.world.level.levelgen.Heightmap$Types').MOTION_BLOCKING, Math.floor(p.getX()), Math.floor(p.getZ())) + 1), p.getZ()); T.track(p) }); show(s, `${n * 20} s`) }])(i))
    steps.push([1, () => { T.leave(s, 'LBSpeed1'); T.leave(s, 'LBSpeed2'); s.runCommandSilent('gamerule doDaylightCycle true') }])
    return steps
  }
})()
