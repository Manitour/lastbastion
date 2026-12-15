// Speed review P2 to P4: cost of our handlers on the events that fire most, measured by posting real NeoForge events N times.
// "perf": griefing (villager outside every arena, villager inside the Orc Lord arena), entity join (fresh item, stand loaded from disk with a tag),
// and the cost of one walk over every Overworld entity (what tagged() did once a second in an orc fight). The numbers include the listeners of
// other mods, which stay the same: compare before and after. "rates": counts griefing and join events per second for 60 s around the players.
// priority: -12
;(() => {
  const $Bus = Java.loadClass('net.neoforged.neoforge.common.NeoForge').EVENT_BUS
  const $Grief = Java.loadClass('net.neoforged.neoforge.event.entity.EntityMobGriefingEvent')
  const $Join = Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')
  const $Type = Java.loadClass('net.minecraft.world.entity.EntityType')
  const log = T.log
  const N = 100000
  const time = (label, n, f) => {
    f() // warm
    const t0 = Date.now()
    for (let i = 0; i < n; i++) f()
    const us = (Date.now() - t0) * 1000 / n
    log(`PERF ${label}: ${us.toFixed(2)} us per call (${n} calls)`)
    return us
  }
  const make = (level, type, x, y, z) => {
    const e = type['create(net.minecraft.world.level.Level)'](level)
    e.setPos(x, y, z)
    return e
  }
  T.tests.perf = s => [[1, () => {
    const level = s.overworld()
    const empty = time('loop + one java call', N, () => level.isClientSide())
    const outside = make(level, $Type.VILLAGER, 160.5, 80, -40.5)
    const box = LB.sites.arenaOf(s, 'orc_lord')
    const inside = box ? make(level, $Type.VILLAGER, (box.x1 + box.x2) / 2, box.y1 + 2, (box.z1 + box.z2) / 2) : null
    const g1 = new $Grief(level, outside)
    time('griefing post, mob outside arenas', N, () => $Bus.post(g1))
    const g2 = inside ? new $Grief(level, inside) : null
    if (g2) time('griefing post, mob inside the orc arena', N, () => $Bus.post(g2))
    else log('PERF no orc arena placed')
    const item = make(level, $Type.ITEM, 160.5, 80, -40.5)
    const j1 = new $Join(item, level, false)
    time('join post, fresh item', N, () => $Bus.post(j1))
    const stand = make(level, $Type.ARMOR_STAND, 160.5, 80, -40.5)
    stand.addTag('lbt_perf')
    const j2 = new $Join(stand, level, true)
    time('join post, stand from disk with a tag', N, () => $Bus.post(j2))
    let count = 0
    level.getAllEntities().forEach(e => { count++ })
    const walk = time(`walk of all ${count} overworld entities with a tag check`, 200, () => {
      const found = []
      level.getAllEntities().forEach(e => { if (e && e.getTags().contains('lb_boss_fight')) found.push(e) })
    })
    log(`PERF walk: ${count ? (walk / count).toFixed(2) : '-'} us per entity (loop overhead ${empty.toFixed(2)} us per call)`)
    // What s09 does since P3: a list of the fight's own entities (21 = the orc waves), the removed ones filtered out.
    const list = []
    level.getAllEntities().forEach(e => { if (list.length < 21) list.push(e) })
    time(`list of ${list.length} fight entities, removed ones dropped`, 2000, () => list.filter(e => !e.isRemoved()))
  }]]

  // Events per second while the tests run.
  const rate = { grief: 0, join: 0, since: 0 }
  NativeEvents.onEvent($Grief, e => { rate.grief++ })
  NativeEvents.onEvent($Join, e => { rate.join++ })
  ServerEvents.tick(event => {
    const now = event.server.getTickCount()
    if (now % 1200 !== 0) return
    if (rate.since) log(`RATE per second over ${((now - rate.since) / 20).toFixed(0)} s: griefing ${(rate.grief * 20 / (now - rate.since)).toFixed(0)}, entity join ${(rate.join * 20 / (now - rate.since)).toFixed(0)}`)
    rate.grief = 0; rate.join = 0; rate.since = now
  })
})()
// "wait": one minute of nothing, so steps that run on their own (the depot test) finish before the server stops.
T.tests.wait = s => [[1200, () => T.log('waited 60 s')]]
