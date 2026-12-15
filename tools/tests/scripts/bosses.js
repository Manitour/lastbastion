// R1 boss fights with mock players: "fight_<boss>_<players>", e.g. fight_orc_lord_2. The bots chase the boss (or the nearest monster),
// hit with full swings, eat when hungry and come back 5 s after a death. Logs the boss health, every hit on a player, the time to kill.
// priority: -10
;(() => {
  const $Monster = Java.loadClass('net.minecraft.world.entity.monster.Enemy')
  const $Mob = Java.loadClass('net.minecraft.world.entity.Mob')
  const $Incoming = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent')
  const $Post = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Post')
  const $Prio = Java.loadClass('net.neoforged.bus.api.EventPriority')
  const $SP = Java.loadClass('net.minecraft.server.level.ServerPlayer')
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const log = T.log
  const GEAR = {
    1: ['armor.head with iron_helmet', 'armor.chest with iron_chestplate', 'armor.legs with iron_leggings', 'armor.feet with iron_boots', 'weapon.mainhand with iron_sword', 'weapon.offhand with shield'],
    2: ['armor.head with iron_helmet[enchantments={levels:{"minecraft:protection":2}}]', 'armor.chest with diamond_chestplate[enchantments={levels:{"minecraft:protection":2}}]',
      'armor.legs with iron_leggings[enchantments={levels:{"minecraft:protection":2}}]', 'armor.feet with iron_boots[enchantments={levels:{"minecraft:protection":2}}]',
      'weapon.mainhand with diamond_sword[enchantments={levels:{"minecraft:sharpness":2}}]', 'weapon.offhand with shield'],
    3: ['armor.head with diamond_helmet[enchantments={levels:{"minecraft:protection":3}}]', 'armor.chest with diamond_chestplate[enchantments={levels:{"minecraft:protection":3}}]',
      'armor.legs with diamond_leggings[enchantments={levels:{"minecraft:protection":3}}]', 'armor.feet with diamond_boots[enchantments={levels:{"minecraft:protection":3}}]',
      'weapon.mainhand with diamond_sword[enchantments={levels:{"minecraft:sharpness":3}}]', 'weapon.offhand with shield']
  }
  let run = null // the running fight test
  NativeEvents.onEvent(Java.loadClass('net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent'), e => { const m = e.getEntity(); if (!e.getLevel().isClientSide() && m.getTags().contains('lb_boss_fight')) log(`fight entity leaves: ${m.type} reason=${m.getRemovalReason()} health=${m.getHealth ? m.getHealth() : '-'} at ${m.blockPosition().toShortString()}`) })
  NativeEvents.onEvent(Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDeathEvent'), e => { try { let m = e.getEntity(); if (m.getTags().contains('lb_boss_fight')) log(`fight entity dies: ${m.type} by ${e.getSource().type().msgId()} / ${e.getSource().getActual()}`) } catch (x) { log('death ' + x) } })
  NativeEvents.onEvent(Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$Failed'), e => { const g = e.getEntity(); log(`gate failed: ${g.getFailureReason()} at ${g.blockPosition().toShortString()} wave ${g.getWave ? g.getWave() : '?'}`) })
  const deadSince = {}
  NativeEvents.onEvent($Prio.LOWEST, $Incoming, e => { try { incoming(e) } catch (x) { log('incoming ' + x) } })
  const incoming = e => {
    if (!run || !(e.getEntity() instanceof $SP) || run.names.indexOf(String(e.getEntity().getGameProfile().getName())) < 0) return
    const id = String(e.getSource().type().msgId())
    if (id === 'inWall' || id === 'fall' || id === 'cramming' || id === 'outsideBorder') return e.setCanceled(true) // the bots walk through blocks; test worlds have ring 1 open
    run.raw.push(e.getAmount())
  }
  NativeEvents.onEvent($Prio.LOWEST, $Post, e => { try { post(e) } catch (x) { log('post ' + x) } })
  const post = e => {
    if (!run) return
    const who = e.getEntity()
    if (who instanceof $SP && run.names.indexOf(String(who.getGameProfile().getName())) >= 0) {
      let by = e.getSource().getActual()
      let key = `${by ? by.type : '-'}/${e.getSource().type().msgId()}`
      let h = run.hits[key] || (run.hits[key] = { n: 0, max: 0, sum: 0, maxRaw: 0 })
      h.n++; h.sum += e.getNewDamage(); h.max = Math.max(h.max, e.getNewDamage()); h.maxRaw = Math.max(h.maxRaw, e.getOriginalDamage())
      run.minHealth = Math.min(run.minHealth, who.getHealth())
    } else if (run.fight && who === run.fight.boss) run.dealt += e.getNewDamage()
  }
  // Logs in the arena (the Orc Lord may break them: tensura:breakable_by_monster)
  const LOGS = Java.loadClass('net.minecraft.tags.BlockTags').LOGS
  const countLogs = (s, id) => {
    const a = LB.sites.arenaOf(s, id)
    const pos = new (Java.loadClass('net.minecraft.core.BlockPos$MutableBlockPos'))()
    let n = 0
    for (let x = a.x1; x <= a.x2; x++) for (let z = a.z1; z <= a.z2; z++) for (let y = a.y1; y <= a.y2; y++) if (s.overworld().getBlockState(pos.set(x, y, z))['is(net.minecraft.tags.TagKey)'](LOGS)) n++
    return n
  }
  // R1 part 3 (fresh B1): a player outside the arena hits the boss every 2 s; the hit must not count.
  const outsiderHit = (s, id, boss) => {
    const a = LB.sites.arenaOf(s, id)
    const p = T.players.LBOut || T.r1.bot(s, 'LBOut', 'bf')
    p.setInvulnerable(true)
    p['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'](s.overworld(), a.x2 + 3.5, boss.getY(), (a.z1 + a.z2) / 2, 0, 0)
    const before = boss.getHealth()
    if (!p.getMainHandItem().getId().includes('sword')) p.setItemInHand(Java.loadClass('net.minecraft.world.InteractionHand').MAIN_HAND, Item.of('minecraft:diamond_sword'))
    p['attack(net.minecraft.world.entity.Entity)'](boss); p['resetAttackStrengthTicker()']()
    run.outsider++
    if (run.outsider <= 3) log(`outsider (in arena: ${LB.sites.isIn(s, id, p)}) hits with a diamond sword: boss health ${before.toFixed(1)} -> ${boss.getHealth().toFixed(1)}`)
  }
  const fightTest = (id, n, skipWaves, outsider) => s => {
    const names = []
    for (let i = 1; i <= n; i++) names.push('LBFight' + i)
    const ring = LB_BOSSES.bosses[id].ring
    const altar = LB.sites.altarOf(s, id)
    const home = LB.sites.homeOf(s, id)
    run = { names: names, hits: {}, raw: [], minHealth: 99, deaths: 0, dealt: 0, swings: 0, fight: null, t: 0, bossAt: 0, outsider: outsider ? 0 : -1 }
    const place = (p, i) => { p['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'](s.overworld(), altar.x + 0.5 + (i - 1) * 2 - 2, altar.y + 1, altar.z + 0.5 + 3, 0, 0); T.track(p) }
    const dress = p => {
      s.runCommandSilent(`clear ${p.getGameProfile().getName()}`)
      GEAR[ring].forEach(g => s.runCommandSilent(`item replace entity ${p.getGameProfile().getName()} ${g}`))
      s.runCommandSilent(`give ${p.getGameProfile().getName()} cooked_beef 32`)
      p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20)
    }
    const drive = () => {
      if (!run) return
      run.t++
      let fight = LB.bosses.fights[id]
      if (run.t <= 3 || run.t % 100 === 0) { let g = fight && fight.gate, b = fight && fight.body; log(`t=${run.t} fight=${fight ? fight.stage : 'none'} gate=${g ? (g.isRemoved() ? 'removed ' + g.getRemovalReason() : 'ok wave ' + g.getWave()) : '-'} body=${b ? (b.isRemoved() ? 'removed ' + b.getRemovalReason() : 'ok') : '-'} boss=${fight && fight.boss ? fight.boss.getHealth() : '-'}`) }
      if (fight && fight.boss && !run.fight) { run.fight = fight; run.bossAt = run.t; log(`boss up after ${(run.t / 20).toFixed(0)} s: ${fight.boss.type} health ${fight.boss.getMaxHealth().toFixed(0)} attack ${fight.boss.getAttributeValue('minecraft:generic.attack_damage').toFixed(1)} armor ${fight.boss.getArmorValue()} players counted ${fight.players}`) }
      if (!fight || run.t > 20 * 300) {
        let hits = Object.keys(run.hits).map(k => `${k}: ${run.hits[k].n} hits, max ${run.hits[k].max.toFixed(1)} (raw ${run.hits[k].maxRaw.toFixed(1)}), sum ${run.hits[k].sum.toFixed(0)}`).join('; ')
        let boss = run.fight ? run.fight.boss : null
        log(`FIGHT ${id} x${n} END after ${(run.t / 20).toFixed(0)} s, boss phase ${run.bossAt ? ((run.t - run.bossAt) / 20).toFixed(0) : '-'} s, boss ${boss ? (boss.isAlive() ? 'ALIVE ' + boss.getHealth().toFixed(0) : 'dead') : 'none'}, still running=${!!fight}`)
        log(`   damage to boss ${run.dealt.toFixed(0)} in ${run.swings} swings; deaths ${run.deaths}; lowest health ${run.minHealth.toFixed(1)}; max raw incoming ${run.raw.length ? Math.max.apply(null, run.raw).toFixed(1) : 0}`)
        log(`   hits: ${hits}`)
        if (id === 'orc_lord') log(`   logs in the arena: ${run.logs} before, ${countLogs(s, id)} after`)
        if (fight) LB.bosses.reset ? LB.bosses.reset(s, id) : null
        names.forEach(name => { if (T.players[name] && !T.players[name].isAlive()) T.respawn(s, name); T.leave(s, name) })
        if (T.players.LBOut) T.leave(s, 'LBOut')
        LB.sites.site(s, id).putLong('pause', 0)
        run = null
        return s.runCommandSilent('say LBFIGHT-DONE')
      }
      if (skipWaves && fight.stage === 'waves' && run.t % 60 === 0) s.runCommandSilent('kill @e[type=tensura:orc,tag=lb_boss_fight]')
      let target0 = fight.boss && fight.boss.isAlive() ? fight.boss : null
      if (run.outsider >= 0 && target0 && run.t % 40 === 0) { try { outsiderHit(s, id, target0) } catch (x) { log('outsider ' + x); run.outsider = -1 } }
      names.forEach((name, i) => {
        let p = T.players[name]
        if (!p) return
        if (!p.isAlive()) {
          if (!deadSince[name]) { deadSince[name] = run.t; run.deaths++; log(`${name} died at ${(run.t / 20).toFixed(0)} s`) }
          if (run.t - deadSince[name] > 100) { delete deadSince[name]; p = T.respawn(s, name); dress(p); place(p, i + 1) }
          return
        }
        if (run.t % 10 === 0) T.track(p)
        if (p.getFoodData().getFoodLevel() < 14 && run.t % 40 === 0) p.getFoodData()['eat(int,float)'](8, 0.8)
        let target = target0, best = 1e9
        if (!target) s.overworld().getEntitiesOfClass($Mob, p.getBoundingBox().inflate(40), m => m.isAlive() && m instanceof $Monster && LB.sites.isIn(s, id, m)).forEach(m => { const d = m.distanceToSqr(p); if (d < best) { best = d; target = m } })
        if (!target) return
        let dx = target.getX() - p.getX(), dz = target.getZ() - p.getZ(), d = Math.hypot(dx, dz)
        let reach = 2.2 + target.getBbWidth() / 2
        p.setYaw(Math.atan2(-dx, dz) * 180 / Math.PI)
        if (d <= reach + 0.5 && Math.abs(target.getY() - p.getY()) < 4) {
          if (p.getAttackStrengthScale(0.5) >= 0.95) { p['attack(net.minecraft.world.entity.Entity)'](target); p['resetAttackStrengthTicker()'](); if (target === target0) run.swings++ }
        } else {
          let step = Math.min(0.28, d - reach)
          p.setPos(p.getX() + dx / d * step, target.getY(), p.getZ() + dz / d * step)
        }
      })
      s.scheduleInTicks(1, drive)
    }
    return [
      [1, () => { LB.sites.site(s, id).putLong('pause', 0); names.forEach((name, i) => { const p = T.r1.bot(s, name, 'b' + i); p.setInvulnerable(false); dress(p); place(p, i + 1) }) }],
      [80, () => { const p = T.players[names[0]]; log(`${id} x${n}: player health ${p.getMaxHealth()} armor ${p.getArmorValue()} attack ${p.getAttributeValue('minecraft:generic.attack_damage').toFixed(1)} at ${T.where(p)}`); names.forEach((name, i) => place(T.players[name], i + 1)); if (id === 'orc_lord') run.logs = countLogs(s, id); const r = LB.fights ? null : (LB.bosses.fights[id] ? null : LB.bosses.start(s, id, p)); log(`start: ${r ? r.getString() : (LB.bosses.fights[id] ? 'ok' : 'no fight')}`); if (r) { run = null; return } drive() }],
      [20, () => run ? 'again' : null]
    ]
  }
  ;['orc_lord', 'dead_king', 'frostmaw'].forEach(id => [1, 2, 3].forEach(n => { T.tests[`fight_${id}_${n}`] = fightTest(id, n) }))
  // The Orc Lord alone: the waves are killed by command
  ;[2, 3].forEach(n => { T.tests[`fight_orc_lord_${n}_nowaves`] = fightTest('orc_lord', n, true) })
  // With a third player outside the arena who hits the boss (must not count)
  T.tests.fight_dead_king_2_outsider = fightTest('dead_king', 2, false, true)
})()
