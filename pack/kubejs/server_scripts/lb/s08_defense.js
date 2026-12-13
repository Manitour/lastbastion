// S08 first defense: the Memory Heart for everybody and the city heart on launch day, both as Gateways. Numbers: s08_tutorial_config.js
// priority: 45
//
// A fight lives only in memory: a restart or /reload ends it, and its monsters disappear. Monsters and gates carry the tag EVENT_TAG.
// State: lb.hall.heart_pause = end of the pause in milliseconds.
(() => {
  const $GatewayRegistry = Java.loadClass('dev.shadowsoffire.gateways.gate.GatewayRegistry')
  const $WaveStarted = Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$WaveStarted')
  const $WaveSpawned = Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$WaveEntitySpawned')
  const $GateCompleted = Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$Completed')
  const $GateFailed = Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$Failed')
  const $EntityJoin = Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')
  const $MobGriefing = Java.loadClass('net.neoforged.neoforge.event.entity.EntityMobGriefingEvent')
  const $LivingDrops = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDropsEvent')
  const $ExperienceDrop = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent')
  const $Converted = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingConversionEvent$Post')
  const $EventPriority = Java.loadClass('net.neoforged.bus.api.EventPriority')
  const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')

  const CONFIG = LB_TUTORIAL
  const EVENT_TAG = 'lb_event'
  const lb = LB
  const hall = lb.hall
  const text = lb.text

  // kind ('heart' or 'city') => { kind, center, gate, emptySince }. gate is null during the speech.
  const fights = {}
  const isEventMob = entity => entity.getTags().contains(EVENT_TAG)

  // --- players around a heart ---
  const near = (server, center, radius) => hall.playersOf(server).filter(player =>
    lb.levelId(player.serverLevel()) === 'minecraft:overworld' && player.distanceToSqr(center.x, center.y, center.z) <= radius * radius)
  // Conscripts who are still locked in the hall don't fight.
  const defenders = (server, fight) => near(server, fight.center, CONFIG[fight.kind].radius).filter(player =>
    player.isAlive() && !player.isSpectator() && !hall.isLocked(server, player))

  const say = (server, center, key, color) => near(server, center, CONFIG.hearRadius).forEach(player => player.sendSystemMessage(text(key)[color]()))
  const play = (server, center, id) => near(server, center, CONFIG.hearRadius).forEach(player => hall.sound(player, id))
  // Reads lastbastion.<speech>.1 to .<count>, one after the other, while "goesOn" is true.
  const speak = (server, center, speech, count, goesOn, then) => {
    const line = i => {
      if (!goesOn()) return
      if (i > count) return then && then()
      say(server, center, `lastbastion.${speech}.${i}`, 'gold')
      server.scheduleInTicks(CONFIG.speechTicks, () => line(i + 1))
    }
    line(1)
  }

  // --- start and end ---
  const removeTagged = server => {
    const found = []
    server.overworld().getAllEntities().forEach(entity => { if (entity && isEventMob(entity)) found.push(entity) })
    return found
  }
  // Takes away the gate and the monsters of one fight.
  const clean = (server, fight) => removeTagged(server).forEach(entity => {
    if (entity.getTags().contains(`${EVENT_TAG}_${fight.kind}`)) entity.discard()
  })

  const openGate = (server, fight, gateway, player) => {
    const level = server.overworld()
    const gate = $GatewayRegistry.INSTANCE.holder($ResourceLocation.parse(gateway)).get()['createEntity(net.minecraft.world.level.Level,net.minecraft.world.entity.player.Player)'](level, player)
    gate.addTag(EVENT_TAG)
    gate.addTag(`${EVENT_TAG}_${fight.kind}`)
    gate.setPos(fight.center.x, fight.center.y, fight.center.z)
    fight.gate = gate
    level.addFreshEntity(gate)
    gate.onGateCreated()
  }
  const begin = (kind, place) => {
    const fight = { kind: kind, center: { x: place.x + 0.5, y: place.y, z: place.z + 0.5 }, gate: null, emptySince: 0 }
    fights[kind] = fight
    return fight
  }

  // result: 'won', 'lost' or 'stopped'
  const end = (server, fight, result) => {
    if (fights[fight.kind] !== fight) return
    delete fights[fight.kind]
    const winners = result === 'won' ? defenders(server, fight) : []
    clean(server, fight)
    if (fight.kind === 'heart') hall.state(server).putLong('heart_pause', Date.now() + CONFIG.heart.pauseSeconds * 1000)
    console.info(`${fight.kind} defense: ${result}, ${winners.length} defenders`)
    if (result === 'stopped') return say(server, fight.center, 'lastbastion.defense.stopped', 'yellow')
    play(server, fight.center, CONFIG.sounds[result])
    if (result === 'lost') return say(server, fight.center, `lastbastion.${fight.kind}.lost`, 'red')
    if (fight.kind === 'city') speak(server, fight.center, 'city.won', 4, () => true)
    else say(server, fight.center, 'lastbastion.heart.won', 'green')
    winners.forEach(player => {
      hall.firstDefense(player)
      if (fight.kind === 'heart') reward(server, player)
    })
  }

  const reward = (server, player) => {
    if (hall.peek(server, player).contains('heart_reward')) return player.sendSystemMessage(text('lastbastion.heart.reward.again').gray())
    hall.record(server, player).putLong('heart_reward', Date.now())
    hall.giveItems(player, CONFIG.heart.reward.items)
    player.giveExperienceLevels(CONFIG.heart.reward.levels)
    player.sendSystemMessage(text('lastbastion.heart.reward').green())
  }

  // The button. Returns the text why it didn't start, or null.
  const startHeart = (server, player) => {
    const place = hall.posOf(server, 'heart')
    if (!place) return text('lastbastion.heart.no_center')
    if (hall.isLocked(server, player)) return text('lastbastion.heart.locked')
    if (fights.heart) return text('lastbastion.heart.running')
    const left = Math.ceil((Number(hall.state(server).getLong('heart_pause')) - Date.now()) / 1000)
    if (left > 0) return text('lastbastion.heart.pause', [String(left)])
    const fight = begin('heart', place)
    if (defenders(server, fight).length === 0) {
      delete fights.heart
      return text('lastbastion.heart.too_far')
    }
    openGate(server, fight, CONFIG.heart.gateway, player)
    play(server, fight.center, CONFIG.sounds.start)
    say(server, fight.center, 'lastbastion.heart.start', 'gold')
    return null
  }
  hall.buttons.heart_button = player => {
    const reason = startHeart(player.server, player)
    if (reason) player.displayClientMessage(reason.yellow(), true)
  }

  const sizeFor = count => (count <= CONFIG.city.smallUpTo ? 'small' : count <= CONFIG.city.mediumUpTo ? 'medium' : 'large')
  // For /lb defense start. Returns { error } or { size, count }.
  const startCity = (server, wanted) => {
    const place = hall.posOf(server, 'plaza')
    if (!place) return { error: text('lastbastion.city.no_center') }
    if (fights.city) return { error: text('lastbastion.city.running') }
    const fight = begin('city', place)
    const count = defenders(server, fight).length
    if (count === 0) {
      delete fights.city
      return { error: text('lastbastion.city.nobody') }
    }
    const size = wanted || sizeFor(count)
    play(server, fight.center, CONFIG.sounds.start)
    speak(server, fight.center, 'city.speech', 6, () => fights.city === fight, () => {
      const players = defenders(server, fight)
      if (players.length === 0) end(server, fight, 'lost')
      else openGate(server, fight, CONFIG.city.gateways[size], players[0])
    })
    return { size: size, count: count }
  }
  const stopCity = server => {
    if (!fights.city) return false
    end(server, fights.city, 'stopped')
    return true
  }

  // --- gateway events ---
  const fightOf = gate => ['heart', 'city'].map(kind => fights[kind]).find(fight => fight && fight.gate && fight.gate.getUuid().equals(gate.getUuid()))

  NativeEvents.onEvent($WaveStarted, lb.safe('wave', event => {
    const gate = event.getEntity()
    const fight = fightOf(gate)
    if (!fight) return
    const server = gate.getServer()
    const wave = gate.getWave() + 1
    near(server, fight.center, CONFIG.hearRadius).forEach(player => hall.title(player, text('lastbastion.defense.wave', [String(wave)]).gold()))
    say(server, fight.center, `lastbastion.${fight.kind}.wave.${wave}`, 'yellow')
    play(server, fight.center, CONFIG.sounds.wave)
  }))
  NativeEvents.onEvent($WaveSpawned, lb.safe('wave monster', event => {
    const fight = fightOf(event.getEntity())
    if (!fight) return
    event.getWaveEntity().addTag(EVENT_TAG)
    event.getWaveEntity().addTag(`${EVENT_TAG}_${fight.kind}`)
  }))
  NativeEvents.onEvent($GateCompleted, lb.safe('victory', event => {
    const fight = fightOf(event.getEntity())
    if (fight) end(event.getEntity().getServer(), fight, 'won')
  }))
  NativeEvents.onEvent($GateFailed, lb.safe('defeat', event => {
    const fight = fightOf(event.getEntity())
    if (fight) end(event.getEntity().getServer(), fight, 'lost')
  }))

  const checkFight = (server, fight) => {
    if (!fight.gate) return
    if (fight.gate.isRemoved()) return end(server, fight, 'lost')
    if (defenders(server, fight).length > 0) fight.emptySince = 0
    else if (!fight.emptySince) fight.emptySince = server.getTickCount()
    else if (server.getTickCount() - fight.emptySince >= CONFIG[fight.kind].emptySeconds * 20) end(server, fight, 'lost')
  }

  // --- fair fights ---
  NativeEvents.onEvent($LivingDrops, lb.safe('event drops', event => {
    if (isEventMob(event.getEntity())) event.setCanceled(true)
  }))
  NativeEvents.onEvent($EventPriority.LOWEST, $ExperienceDrop, lb.safe('event experience', event => {
    if (isEventMob(event.getEntity())) event.setCanceled(true)
  }))
  NativeEvents.onEvent($MobGriefing, lb.safe('event griefing', event => {
    const entity = event.getEntity()
    if (entity && isEventMob(entity)) event.setCanGrief(false)
  }))
  // A zombie that drowns becomes a new mob.
  NativeEvents.onEvent($Converted, lb.safe('event conversion', event => {
    if (isEventMob(event.getEntity())) event.getEntity().getTags().forEach(tag => event.getOutcome().addTag(tag))
  }))
  // Saved with the world by a stop in the middle of a fight.
  NativeEvents.onEvent($EntityJoin, lb.safe('event leftovers', event => {
    if (event.loadedFromDisk() && isEventMob(event.getEntity())) event.setCanceled(true)
  }))

  let fresh = true // after a restart or /reload nobody remembers the fight
  ServerEvents.tick(event => {
    const server = event.server
    if (fresh) {
      fresh = false
      removeTagged(server).forEach(entity => entity.discard())
    }
    if (server.getTickCount() % 20 !== 0) return
    Object.keys(fights).forEach(kind => checkFight(server, fights[kind]))
  })

  lb.defense = { startHeart: startHeart, startCity: startCity, stopCity: stopCity }
})()
