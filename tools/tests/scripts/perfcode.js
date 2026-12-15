// Speed review P2 to P4, measured on our code alone: the handlers before (copied from the R1 state) and after (as in the pack), each
// wrapped like LB.safe, called with real events and entities in the same run. Before and after take turns, 9 rounds of 20,000 calls each,
// and the best round of each counts (the machine is shared, so its load changes from second to second).
// "perfcode". No fight runs while it measures, as on a normal day.
// priority: -12
;(() => {
  const $Grief = Java.loadClass('net.neoforged.neoforge.event.entity.EntityMobGriefingEvent')
  const $Join = Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')
  const $Type = Java.loadClass('net.minecraft.world.entity.EntityType')
  const $Bolt = Java.loadClass('net.minecraft.world.entity.LightningBolt')
  const log = T.log
  const N = 20000
  const once = (f, n) => {
    const t0 = Date.now()
    for (let i = 0; i < n; i++) f()
    return (Date.now() - t0) * 1000 / n
  }
  // [before, after] in us per call
  const compare = (before, after, n) => {
    const best = [1e9, 1e9]
    for (let round = 0; round < 9; round++) {
      best[0] = Math.min(best[0], once(before, n || N))
      best[1] = Math.min(best[1], once(after, n || N))
    }
    return best
  }
  let errors = 0
  const safe = handler => event => { try { handler(event) } catch (e) { if (errors++ < 3) log(`perfcode error ${e}`) } }
  const make = (level, type, x, y, z) => { const e = type['create(net.minecraft.world.level.Level)'](level); e.setPos(x, y, z); return e }

  T.tests.perfcode = s => [[1, () => {
    const level = s.overworld()
    const IDS = LB.sites.IDS
    const fights = {}        // s08: no defense running
    const bossFights = {}    // s09: no boss fight running
    const failed = null
    const typeOf = entity => String(entity.type)
    // --- griefing ---
    const old08 = safe(event => { const entity = event.getEntity(); if (entity && entity.getTags().contains('lb_event')) event.setCanGrief(false) })
    const old09 = safe(event => {
      const entity = event.getEntity()
      if (!entity || entity.level.isClientSide()) return
      if (IDS.some(id => LB.sites.isIn(entity.level.getServer(), id, entity))) event.setCanGrief(false)
    })
    const new08 = safe(event => {
      if (!fights.heart && !fights.city) return
      const entity = event.getEntity()
      if (entity && entity.getTags().contains('lb_event')) event.setCanGrief(false)
    })
    let boxes = null
    const contains = (box, x, y, z) => x >= box.x1 && x < box.x2 + 1 && y >= box.y1 && y < box.y2 + 1 && z >= box.z1 && z < box.z2 + 1
    const new09 = safe(event => {
      const entity = event.getEntity()
      if (!entity) return
      if (boxes === null) {
        if (entity.level.isClientSide()) return
        let server = entity.level.getServer()
        boxes = IDS.map(id => LB.sites.arenaOf(server, id)).filter(box => box !== null)
      }
      const x = entity.getX()
      for (let i = 0; i < boxes.length; i++) {
        let box = boxes[i]
        if (x < box.x1 || x >= box.x2 + 1) continue
        if (!contains(box, x, entity.getY(), entity.getZ()) || entity.level.isClientSide()) continue
        if (LB.levelId(entity.level) === 'minecraft:overworld') event.setCanGrief(false)
        return
      }
    })
    const villager = make(level, $Type.VILLAGER, 160.5, 80, -40.5)
    const box = LB.sites.arenaOf(s, 'orc_lord')
    const orc = make(level, $Type.VILLAGER, (box.x1 + box.x2) / 2, box.y1 + 2, (box.z1 + box.z2) / 2)
    ;[['outside every arena', villager], ['inside the orc arena', orc]].forEach(c => {
      let g = new $Grief(level, c[1])
      let r = compare(() => { old08(g); old09(g) }, () => { new08(g); new09(g) })
      log(`PERF griefing, mob ${c[0]}: before ${r[0].toFixed(2)} us, after ${r[1].toFixed(2)} us per event (2 handlers each)`)
    })
    // --- entity join (the danger handler at LOWEST is the same before and after) ---
    const DISPLAY = 'lb_hall_display'
    const hallDisplay = safe(event => { if (!event.loadedFromDisk()) return; const entity = event.getEntity(); if (!entity.getTags().contains(DISPLAY)) return })
    const oldBolt = safe(event => { if (failed === null || event.getLevel().isClientSide()) return })
    const oldLeft = safe(event => { if (event.loadedFromDisk() && event.getEntity().getTags().contains('lb_event')) event.setCanceled(true) })
    const oldBoss = safe(event => {
      const entity = event.getEntity()
      const level = event.getLevel()
      if (level.isClientSide()) return
      if (typeOf(entity) === 'irons_spellbooks:dead_king_soul') return
      if (event.loadedFromDisk()) {
        let tags = entity.getTags()
        if (tags.isEmpty()) return
        if (tags.contains('lb_boss_fight')) event.setCanceled(true)
        else IDS.forEach(id => { if (tags.contains(`lb_story_${id}`)) log('never') })
        return
      }
      const type = typeOf(entity)
      IDS.forEach(id => { let fight = bossFights[id]; if (!fight) return })
    })
    const newDefense = safe(event => {
      if (event.loadedFromDisk() && event.getEntity().getTags().contains('lb_event')) event.setCanceled(true)
      if (failed === null || event.getLevel().isClientSide()) return
    })
    const isFighting = () => { for (let i = 0; i < IDS.length; i++) if (bossFights[IDS[i]]) return true; return false }
    const newBoss = safe(event => {
      const entity = event.getEntity()
      const type = typeOf(entity)
      if (type === 'irons_spellbooks:dead_king_soul') return
      if (event.loadedFromDisk()) {
        if (event.getLevel().isClientSide()) return
        let tags = entity.getTags()
        if (tags.isEmpty()) return
        if (tags.contains('lb_boss_fight')) event.setCanceled(true)
        else IDS.forEach(id => { if (tags.contains(`lb_story_${id}`)) log('never') })
        return
      }
      if (!isFighting()) return
    })
    const item = make(level, $Type.ITEM, 160.5, 80, -40.5)
    const stand = make(level, $Type.ARMOR_STAND, 160.5, 80, -40.5)
    stand.addTag('lbt_perf')
    ;[['fresh item', new $Join(item, level, false)], ['stand with a tag from disk', new $Join(stand, level, true)]].forEach(c => {
      let j = c[1]
      let r = compare(() => { hallDisplay(j); oldBolt(j); oldLeft(j); oldBoss(j) }, () => { hallDisplay(j); newDefense(j); newBoss(j) })
      log(`PERF entity join, ${c[0]}: before ${r[0].toFixed(2)} us (4 handlers), after ${r[1].toFixed(2)} us (3 handlers)`)
    })
    // --- the orc provoke list: 500 armour stands stand in for the entities of 30 players ---
    s.runCommandSilent('forceload add 0 0')
    for (let i = 0; i < 500; i++) { let e = make(level, $Type.ARMOR_STAND, 2 + (i % 12), 200, 2 + Math.floor(i / 12) % 12); e.addTag('lbt_perf'); e.setNoGravity(true); level.addFreshEntity(e) }
    let count = 0
    level.getAllEntities().forEach(e => { count++ })
    const list = []
    level.getAllEntities().forEach(e => { if (list.length < 21) list.push(e) })
    let r = compare(() => { let found = []; level.getAllEntities().forEach(e => { if (e && e.getTags().contains('lb_boss_fight')) found.push(e) }) },
      () => list.filter(e => !e.isRemoved()), 20)
    log(`PERF orc provoke search, once a second in an orc fight: walk over ${count} entities ${r[0].toFixed(0)} us (${(r[0] / count).toFixed(2)} us per entity), list of 21 ${r[1].toFixed(0)} us`)
    s.runCommandSilent('kill @e[type=armor_stand,tag=lbt_perf]')
    s.runCommandSilent('forceload remove 0 0')
  }]]
})()
