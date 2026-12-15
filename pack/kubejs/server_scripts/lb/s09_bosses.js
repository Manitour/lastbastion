// S09 story bosses: altars, fights, the warriors' keys. Sites and protection: s09_sites.js. Numbers: s09_bosses_config.js
// priority: 43
//
// A fight lives only in memory: a restart or /reload ends it, and everything with FIGHT_TAG disappears. The boss that sleeps in its site
// stays; it carries only lb_story_<id>.
(() => {
  const $GatewayRegistry = Java.loadClass('dev.shadowsoffire.gateways.gate.GatewayRegistry')
  const $WaveStarted = Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$WaveStarted')
  const $WaveSpawned = Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$WaveEntitySpawned')
  const $GateCompleted = Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$Completed')
  const $GateFailed = Java.loadClass('dev.shadowsoffire.gateways.event.GateEvent$Failed')
  const $EntityJoin = Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')
  const $LivingDeath = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDeathEvent')
  const $LivingDrops = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDropsEvent')
  const $ExperienceDrop = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent')
  const $IncomingDamage = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent')
  const $Heal = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingHealEvent')
  const $DamageTypeTags = Java.loadClass('net.minecraft.tags.DamageTypeTags')
  const $TensuraStorages = Java.loadClass('io.github.manasmods.tensura.storage.TensuraStorages')
  const $AnimalTame = Java.loadClass('net.neoforged.neoforge.event.entity.living.AnimalTameEvent')
  const $EventPriority = Java.loadClass('net.neoforged.bus.api.EventPriority')
  const $InteractionHand = Java.loadClass('net.minecraft.world.InteractionHand')
  const $InteractionResult = Java.loadClass('net.minecraft.world.InteractionResult')
  const $EntityType = Java.loadClass('net.minecraft.world.entity.EntityType')
  const $MobSpawnType = Java.loadClass('net.minecraft.world.entity.MobSpawnType')
  const $TagParser = Java.loadClass('net.minecraft.nbt.TagParser')
  const $Attributes = Java.loadClass('net.minecraft.world.entity.ai.attributes.Attributes')
  const $Modifier = Java.loadClass('net.minecraft.world.entity.ai.attributes.AttributeModifier')
  const $Operation = Java.loadClass('net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation')
  const $ServerBossEvent = Java.loadClass('net.minecraft.server.level.ServerBossEvent')
  const $BarColor = Java.loadClass('net.minecraft.world.BossEvent$BossBarColor')
  const $BarOverlay = Java.loadClass('net.minecraft.world.BossEvent$BossBarOverlay')
  const $ServerPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')
  const $BrainUtils = Java.loadClass('net.tslat.smartbrainlib.util.BrainUtils')
  const $OrcVariant = Java.loadClass('io.github.manasmods.tensura.entity.variant.OrcVariant')
  const $EquipmentSlot = Java.loadClass('net.minecraft.world.entity.EquipmentSlot')
  const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')

  const CONFIG = LB_BOSSES
  const FIGHT_TAG = 'lb_boss_fight'
  const WORTHLESS_TAG = 'lb_no_loot' // a boss that died outside its arena
  const HEALTH_ID = $ResourceLocation.parse('lastbastion:story_boss_health')
  const DAMAGE_ID = $ResourceLocation.parse('lastbastion:story_boss_damage')
  const FOREIGN = CONFIG.foreignModifiers.map(id => $ResourceLocation.parse(id))
  const ADVANCEMENTS = {}
  const lb = LB
  const hall = lb.hall
  const sites = lb.sites
  const text = lb.text
  const IDS = sites.IDS
  IDS.forEach(id => { ADVANCEMENTS[id] = $ResourceLocation.parse(`lastbastion:${id}`) })
  const waiting = lb.bosses.waiting

  // id => { id, stage: 'waves' | 'rising' | 'boss', players, gate, body, boss, bar, half, since, emptySince, outside, seen }
  // players: the most fighters at once, never less. seen: uuid => { player, tick } when he was last in the arena. body: what the Dead King rises from
  const fights = {}
  // After /reload nobody remembers the bars of the old fights, but the players still see them.
  global.lbFights.bars.forEach(bar => bar.removeAllPlayers())
  const bars = []
  global.lbFights.bars = bars
  const typeOf = entity => String(entity.type)
  const storyTag = id => `lb_story_${id}`

  // --- players ---
  const inArena = (server, id) => lb.players(server).filter(player => !player.isSpectator() && sites.isIn(server, id, player))
  const living = (server, id) => inArena(server, id).filter(player => player.isAlive())
  // Builders in creative mode may watch, but they don't count.
  const fighters = (server, id) => inArena(server, id).filter(player => !player.isCreative())
  const countFighters = (server, id) => fighters(server, id).filter(player => player.isAlive()).length
  const say = (server, id, message) => inArena(server, id).forEach(player => player.sendSystemMessage(message))
  const play = (server, id, sound) => inArena(server, id).forEach(player => lb.sound(player, sound))
  const line = (id, what) => text(`lastbastion.boss.${id}.${what}`)

  // --- entities ---
  const spawn = (server, type, at, yaw) => {
    const level = server.overworld()
    const tag = $TagParser.parseTag(`{id:"${type}",Pos:[${at.x + 0.5}d,${at.y}.0d,${at.z + 0.5}d],Rotation:[${yaw}.0f,0.0f]}`)
    return $EntityType['create(net.minecraft.nbt.CompoundTag,net.minecraft.world.level.Level)'](tag, level).get()
  }
  const tagged = server => {
    const found = []
    server.overworld().getAllEntities().forEach(entity => { if (entity && entity.getTags().contains(FIGHT_TAG)) found.push(entity) })
    return found
  }
  // Everything mark() tagged since this script loaded, for the orcs that are provoked every second (a walk over every entity of the
  // Overworld costs milliseconds). Entities that left the level drop out on the next walk.
  let marked = []
  const mark = (entity, id) => {
    entity.addTag(FIGHT_TAG)
    entity.addTag(`${FIGHT_TAG}_${id}`)
    marked.push(entity)
  }
  const markedNow = () => {
    marked = marked.filter(entity => !entity.isRemoved())
    return marked
  }

  // Tensura's orcs ignore setTarget: they keep their enemy in a memory of their own, and at night they rather look for a bed.
  const nearest = (mob, players) => {
    let best = null
    players.forEach(player => { if (!player.isCreative() && (!best || mob.distanceToSqr(player) < mob.distanceToSqr(best))) best = player })
    return best
  }
  const provoke = (mob, players) => {
    if (mob.isWandering && mob.isWandering()) mob.setWandering(false) // wandering orcs cut wood, also the palisade
    const old = $BrainUtils.getTargetOfEntity(mob)
    if (old && old.isAlive() && old instanceof $ServerPlayer) return
    const target = nearest(mob, players)
    if (!target) return
    if (mob.isSleeping()) mob.stopSleeping()
    $BrainUtils.setTargetOfEntity(mob, target)
  }

  // The gateway makes the orcs plain, because Tensura's own spawn roll turns one in 900 into an Orc Lord and breaks the wave.
  const any = list => list[Math.floor(Math.random() * list.length)]
  const dress = mob => {
    const look = CONFIG.orcs
    mob.setVariant($OrcVariant.byId(Math.floor(Math.random() * 4)))
    mob.setTop(Math.floor(Math.random() * 3))
    ;['setTopColor', 'setBottomColor', 'setBootsColor', 'setBeltColor', 'setNeckColor'].forEach(set => mob[set](any(look.colors)))
    mob.setItemSlot($EquipmentSlot.MAINHAND, Item.of(any(look.weapons)))
    if (Math.random() < look.armorChance) mob.setItemSlot($EquipmentSlot.CHEST, Item.of(any(look.armor)))
  }

  const setFactor = (attribute, id, factor) => {
    if (!attribute) return
    attribute['removeModifier(net.minecraft.resources.ResourceLocation)'](id)
    attribute.addPermanentModifier(new $Modifier(id, factor - 1, $Operation.ADD_MULTIPLIED_TOTAL))
  }
  // Health and damage for the number of fighters. The share of health the boss still has stays the same, and a new boss has all of it.
  // What the distance and other mods did to the boss is taken away first.
  const strengthen = (fight, boss) => {
    const config = CONFIG.bosses[fight.id]
    const share = boss.getHealth() / boss.getMaxHealth()
    const health = boss.getAttribute($Attributes.MAX_HEALTH)
    const damage = boss.getAttribute($Attributes.ATTACK_DAMAGE)
    ;[health, damage].forEach(attribute => {
      if (attribute) FOREIGN.forEach(id => attribute['removeModifier(net.minecraft.resources.ResourceLocation)'](id))
    })
    setFactor(health, HEALTH_ID, config.health * Math.min(CONFIG.maxPlayerFactor, 1 + config.perExtraPlayer * Math.max(0, fight.players - 1)))
    setFactor(damage, DAMAGE_ID, config.damage)
    boss.setHealth(boss.getMaxHealth() * share)
    console.info(`Story boss ${fight.id}: ${fight.players} players, ${Math.round(boss.getMaxHealth())} health`)
  }

  // --- start ---
  const begin = (server, id, stage) => {
    const fight = {
      id: id, stage: stage, players: Math.max(1, countFighters(server, id)), gate: null, body: null, boss: null, bar: null, half: false,
      since: server.getTickCount(), emptySince: 0, outside: 0, seen: {}
    }
    fights[id] = fight
    console.info(`Story fight ${id} begins with ${fight.players} players`)
    return fight
  }

  // The story boss is there: from now on it counts.
  const enter = (server, fight, boss) => {
    const id = fight.id
    delete waiting[id]
    fight.boss = boss
    fight.stage = 'boss'
    fight.since = server.getTickCount()
    boss.removeTag(storyTag(id))
    mark(boss, id)
    boss.setPersistenceRequired()
    boss.setCustomName(sites.nameOf(id))
    boss.setHealth(boss.getMaxHealth())
    fight.players = Math.max(fight.players, countFighters(server, id)) // some came while the altar was working
    strengthen(fight, boss)
    if (CONFIG.bosses[id].bar) {
      fight.bar = new $ServerBossEvent(sites.nameOf(id), $BarColor.RED, $BarOverlay.PROGRESS)
      bars.push(fight.bar)
      living(server, id).forEach(player => fight.bar.addPlayer(player))
    }
    say(server, id, line(id, 'summon').gold())
    play(server, id, CONFIG.sounds.summon)
  }

  const summonAfterWaves = (server, fight) => {
    const home = sites.homeOf(server, fight.id)
    const level = server.overworld()
    // The altar stands in the middle of the camp, so the boss arrives beside it.
    const boss = spawn(server, CONFIG.bosses[fight.id].entity, { x: home.x, y: home.y, z: home.z + 4 }, home.yaw)
    // Not MOB_SUMMONED: Tensura gives no EP for those.
    boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), $MobSpawnType.EVENT, null)
    enter(server, fight, boss)
    level.addFreshEntity(boss)
    provoke(boss, living(server, fight.id))
  }

  const openGate = (server, fight, player) => {
    const level = server.overworld()
    const home = sites.homeOf(server, fight.id)
    const gateway = $GatewayRegistry.INSTANCE.holder($ResourceLocation.parse(CONFIG.bosses[fight.id].gateway)).get()
    const gate = gateway['createEntity(net.minecraft.world.level.Level,net.minecraft.world.entity.player.Player)'](level, player)
    mark(gate, fight.id)
    gate.setPos(home.x + 0.5, home.y + 1, home.z + 4.5)
    fight.gate = gate
    level.addFreshEntity(gate)
    gate.onGateCreated()
  }

  // The Dead King's body needs 15 seconds to get up, then it becomes the boss.
  const rise = (server, id, body) => {
    begin(server, id, 'rising').body = body
    delete waiting[id]
    body.removeTag(storyTag(id))
    mark(body, id)
    say(server, id, line(id, 'altar').yellow())
  }

  // The altar. Returns the text why it didn't start, or null.
  const start = (server, id, player) => {
    const config = CONFIG.bosses[id]
    const home = sites.homeOf(server, id)
    if (player.isSpectator()) return null
    if (!home || !sites.arenaOf(server, id)) return text('lastbastion.boss.not_placed', [sites.nameOf(id)])
    if (fights[id]) return text('lastbastion.boss.running')
    const left = Number(sites.site(server, id).getLong('pause')) - Date.now()
    if (left > 0) return text('lastbastion.boss.pause', [String(Math.ceil(left / 60000))])
    if (!sites.isIn(server, id, player)) return text('lastbastion.boss.too_far')
    if (config.gateway) {
      openGate(server, begin(server, id, 'waves'), player)
      say(server, id, line(id, 'altar').yellow())
      return null
    }
    let sleeper = waiting[id]
    if (!sleeper || sleeper.isRemoved() || !sleeper.isAlive()) {
      sleeper = spawn(server, config.sleeper, home, home.yaw)
      sleeper.addTag(storyTag(id))
      sleeper.setPersistenceRequired()
      server.overworld().addFreshEntity(sleeper)
    }
    if (id === 'dead_king') {
      sleeper.trigger()
      rise(server, id, sleeper)
      return null
    }
    enter(server, begin(server, id, 'boss'), sleeper)
    if (!player.isCreative()) sleeper.setTarget(player)
    sleeper.setActive(true)
    return null
  }

  // --- end ---
  const clean = (server, fight) => {
    if (fight.bar) {
      fight.bar.removeAllPlayers()
      bars.splice(bars.indexOf(fight.bar), 1)
    }
    tagged(server).forEach(entity => {
      if (entity === fight.boss && !entity.isAlive()) return // it is still falling
      if (entity.getTags().contains(`${FIGHT_TAG}_${fight.id}`)) entity.discard()
    })
    markedNow()
  }
  const pause = (server, id, minutes) => sites.site(server, id).putLong('pause', Date.now() + minutes * 60000)
  // result: 'lost', 'outside' (died where it doesn't count) or 'stopped'
  const lose = (server, fight, result) => {
    if (fights[fight.id] !== fight) return
    delete fights[fight.id]
    clean(server, fight)
    if (result !== 'stopped') pause(server, fight.id, result === 'lost' ? CONFIG.lostPauseMinutes : CONFIG.pauseMinutes)
    console.info(`Story fight ${fight.id}: ${result}`)
    const message = text(`lastbastion.boss.${result}`, [sites.nameOf(fight.id), String(CONFIG.lostPauseMinutes)]).yellow()
    const home = sites.homeOf(server, fight.id)
    lb.players(server).forEach(player => {
      if (lb.levelId(player.serverLevel()) === 'minecraft:overworld' && player.distanceToSqr(home.x, home.y, home.z) < 10000) player.sendSystemMessage(message)
    })
    if (result === 'lost') play(server, fight.id, CONFIG.sounds.lost)
  }

  const win = (server, fight, killer) => {
    const id = fight.id
    if (fights[id] !== fight) return
    look(server, fight)
    // Who fought until a moment ago counts too: he died, or the last hit came from his poison or his pet.
    const heroes = Object.keys(fight.seen).map(uuid => fight.seen[uuid]).filter(seen => server.getTickCount() - seen.tick < CONFIG.emptySeconds * 20)
      .map(seen => server.playerList.getPlayer(seen.player.getUuid())).filter(player => player)
    delete fights[id]
    clean(server, fight)
    // An admin who tests the fight doesn't turn the key.
    if (heroes.length === 0 || (killer instanceof $ServerPlayer && killer.isCreative())) {
      console.info(`Story fight ${id}: creative kill, doesn't count`)
      return say(server, id, text('lastbastion.boss.creative').yellow())
    }
    pause(server, id, CONFIG.pauseMinutes)
    const names = heroes.map(player => String(player.getGameProfile().getName()))
    const first = sites.firstOf(server, id) === null
    console.info(`Story fight ${id}: won by ${names.join(', ')}${first ? ' (first kill)' : ''}`)
    heroes.forEach(player => {
      player.sendSystemMessage(line(id, 'death').green())
      lb.sound(player, CONFIG.sounds.won)
      lb.advancement(player, ADVANCEMENTS[id], true)
      if (!first) player.sendSystemMessage(text('lastbastion.boss.again').gray())
    })
    if (!first) return
    const last = killer instanceof $ServerPlayer ? String(killer.getGameProfile().getName()) : ''
    const who = names.indexOf(last) >= 0 ? last : names[0]
    sites.storeFirst(server, id, names)
    lb.tellAll(server, text(`lastbastion.boss.${id}.chat`, [who]).gold())
    lb.turnKey(server, CONFIG.bosses[id].ring, 'warriors', who)
  }

  // --- gateway events ---
  const fightOf = gate => IDS.map(id => fights[id]).find(fight => fight && fight.gate && fight.gate.getUuid().equals(gate.getUuid()))

  NativeEvents.onEvent($WaveStarted, lb.safe('orc wave', event => {
    const gate = event.getEntity()
    const fight = fightOf(gate)
    if (!fight) return
    const title = text('lastbastion.defense.wave', [String(gate.getWave() + 1)]).gold()
    living(gate.getServer(), fight.id).forEach(player => lb.title(player, title))
    play(gate.getServer(), fight.id, CONFIG.sounds.half)
  }))
  NativeEvents.onEvent($WaveSpawned, lb.safe('orc', event => {
    const gate = event.getEntity()
    const fight = fightOf(gate)
    if (!fight) return
    const mob = event.getWaveEntity()
    mark(mob, fight.id)
    dress(mob)
    // The waves can be called again and again: they give as little EP as monsters from a spawner.
    const energy = $TensuraStorages.getExistenceFrom(mob)
    energy.setSpawnType($MobSpawnType.SPAWNER)
    energy.markDirty()
    provoke(mob, living(gate.getServer(), fight.id))
  }))
  NativeEvents.onEvent($GateCompleted, lb.safe('orc waves', event => {
    const gate = event.getEntity()
    const fight = fightOf(gate)
    if (!fight) return
    fight.gate = null
    summonAfterWaves(gate.getServer(), fight)
  }))
  NativeEvents.onEvent($GateFailed, lb.safe('orc defeat', event => {
    const gate = event.getEntity()
    const fight = fightOf(gate)
    if (!fight) return
    lb.defense.calmBolt(gate)
    lose(gate.getServer(), fight, 'lost')
  }))

  // --- entity events ---
  const fightWith = entity => (entity ? IDS.map(id => fights[id]).find(fight => fight && fight.boss === entity) : undefined)

  // Everything that joins a level comes here (items, arrows, spells): the common case leaves after the type and one look at the fights.
  const isFighting = () => {
    for (let i = 0; i < IDS.length; i++) if (fights[IDS[i]]) return true
    return false
  }
  NativeEvents.onEvent($EntityJoin, lb.safe('story boss', event => {
    const entity = event.getEntity()
    const type = typeOf(entity)
    // The soul a Dead King leaves would call another one, outside of every rule here.
    if (type === 'irons_spellbooks:dead_king_soul') {
      if (!event.getLevel().isClientSide() && sites.isIn(event.getLevel().getServer(), 'dead_king', entity)) event.setCanceled(true)
      return
    }
    if (event.loadedFromDisk()) {
      if (event.getLevel().isClientSide()) return
      let tags = entity.getTags()
      if (tags.isEmpty()) return
      if (tags.contains(FIGHT_TAG)) event.setCanceled(true) // left over from a stop in mid-fight
      else IDS.forEach(id => { if (tags.contains(storyTag(id))) waiting[id] = entity })
      return
    }
    if (!isFighting()) return
    const level = event.getLevel()
    if (level.isClientSide()) return
    IDS.forEach(id => {
      let fight = fights[id]
      if (!fight) return
      let summoner = entity.getSummoner ? entity.getSummoner() : null
      let minion = CONFIG.bosses[id].minions.indexOf(type) >= 0 && !(summoner instanceof $ServerPlayer)
      let boss = type === CONFIG.bosses[id].entity && fight.stage === 'rising' && entity.distanceToSqr(fight.body) < 9
      if ((!minion && !boss) || !sites.isIn(level.getServer(), id, entity)) return
      if (boss) enter(level.getServer(), fight, entity)
      else mark(entity, id)
    })
  }))

  NativeEvents.onEvent($EventPriority.LOWEST, $LivingDeath, lb.safe('story kill', event => {
    const entity = event.getEntity()
    if (!entity.getTags().contains(FIGHT_TAG)) return
    const fight = fightWith(entity)
    if (!fight) return
    const server = entity.getServer()
    if (sites.isIn(server, fight.id, entity)) return win(server, fight, event.getSource().getActual())
    entity.addTag(WORTHLESS_TAG)
    lose(server, fight, 'outside')
  }))
  // The waves can be called again and again: only the boss leaves loot and experience.
  const isWorthless = entity => {
    const tags = entity.getTags()
    return tags.contains(FIGHT_TAG) && (tags.contains(WORTHLESS_TAG) || !IDS.some(id => CONFIG.bosses[id].entity === typeOf(entity)))
  }
  NativeEvents.onEvent($LivingDrops, lb.safe('story drops', event => {
    if (isWorthless(event.getEntity())) event.setCanceled(true)
  }))
  NativeEvents.onEvent($EventPriority.LOWEST, $ExperienceDrop, lb.safe('story experience', event => {
    if (isWorthless(event.getEntity())) event.setCanceled(true)
  }))

  // Both events run for every living thing, so without a fight they leave in the first line.
  const isRunning = () => IDS.some(id => fights[id] && fights[id].boss)
  NativeEvents.onEvent($IncomingDamage, lb.safe('story damage', event => {
    if (!isRunning()) return
    const entity = event.getEntity()
    const source = event.getSource()
    // Outside of its arena a boss can't be hurt, so nobody pulls it out to kill it there. It comes back after a moment.
    const own = fightWith(entity)
    // Players hurt it only from inside the arena: there they count for its health and it can reach them. Their pets and poisons count.
    if (own) {
      if (source['is(net.minecraft.tags.TagKey)']($DamageTypeTags.BYPASSES_INVULNERABILITY)) return
      let attacker = source.getActual()
      if (attacker instanceof $ServerPlayer && !attacker.isCreative() && !sites.isIn(entity.getServer(), own.id, attacker)) {
        attacker.displayClientMessage(text('lastbastion.boss.from_outside').yellow(), true)
        event.setCanceled(true)
      } else if (!sites.isIn(entity.getServer(), own.id, entity)) event.setCanceled(true)
      return
    }
    // No hit of a boss kills a healthy player in iron armour, whatever the difficulty, the weapon or the spell.
    if (!(entity instanceof $ServerPlayer) || !fightWith(source.getActual())) return
    const most = source['is(net.minecraft.tags.TagKey)']($DamageTypeTags.BYPASSES_ARMOR) ? CONFIG.maxHit.direct : CONFIG.maxHit.armor
    if (event.getAmount() > most) event.setAmount(most)
  }))
  NativeEvents.onEvent($Heal, lb.safe('story healing', event => {
    if (!isRunning()) return
    const fight = fightWith(event.getEntity())
    const most = fight ? CONFIG.bosses[fight.id].maxHeal : 0
    if (most && event.getAmount() > most) event.setAmount(most)
  }))
  NativeEvents.onEvent($AnimalTame, lb.safe('story taming', event => {
    if (event.getAnimal().getTags().contains(FIGHT_TAG)) event.setCanceled(true)
  }))

  // --- altars ---
  // The arena claim cancels clicks before KubeJS sees them: startup_scripts/lb/s09_altar_clicks.js hands them over.
  global.lbAltar.click = lb.safe('altar', event => {
    const level = event.getLevel()
    if (level.isClientSide() || event.getHand() !== $InteractionHand.MAIN_HAND || lb.levelId(level) !== 'minecraft:overworld') return
    const pos = event.getPos()
    const server = level.getServer()
    const player = event.getEntity()
    IDS.forEach(id => {
      let altar = sites.altarOf(server, id)
      // Also what stands on the altar.
      if (!altar || altar.x !== pos.getX() || altar.z !== pos.getZ() || (altar.y !== pos.getY() && altar.y + 1 !== pos.getY())) return
      event.setCancellationResult($InteractionResult.SUCCESS)
      event.setCanceled(true)
      let reason = start(server, id, player)
      if (reason) player.displayClientMessage(reason.yellow(), true)
    })
  })

  // --- every half second ---
  const look = (server, fight) => fighters(server, fight.id).forEach(player => {
    fight.seen[String(player.getUuid())] = { player: player, tick: server.getTickCount() }
  })
  const check = (server, fight) => {
    const now = server.getTickCount()
    const id = fight.id
    const boss = fight.boss
    const players = living(server, id)
    look(server, fight)
    if (players.length > 0) fight.emptySince = 0
    else if (!fight.emptySince) fight.emptySince = now
    else if (now - fight.emptySince >= CONFIG.emptySeconds * 20) return lose(server, fight, 'lost')

    if (id === 'orc_lord' && now % 20 === 0) markedNow().forEach(mob => { if (typeOf(mob).indexOf('tensura:orc') === 0 && mob.isAlive()) provoke(mob, players) })
    if (fight.stage === 'waves') {
      if (!fight.gate || fight.gate.isRemoved()) lose(server, fight, 'lost')
      return
    }
    if (fight.stage === 'rising') {
      if (now - fight.since > CONFIG.riseSeconds * 20) lose(server, fight, 'lost')
      return
    }
    if (boss.isRemoved()) return lose(server, fight, 'lost') // its chunk is gone, or another mod took it
    if (!boss.isAlive()) return

    const count = countFighters(server, id)
    if (count > fight.players) {
      fight.players = count
      strengthen(fight, boss)
    }
    if (fight.bar) {
      fight.bar.setProgress(Math.max(0, Math.min(1, boss.getHealth() / boss.getMaxHealth())))
      lb.players(server).forEach(player => {
        if (sites.isIn(server, id, player)) fight.bar.addPlayer(player)
        else fight.bar.removePlayer(player)
      })
    }
    if (!fight.half && boss.getHealth() <= boss.getMaxHealth() / 2) {
      fight.half = true
      say(server, id, line(id, 'half').red())
      play(server, id, CONFIG.sounds.half)
    }
    // Tensura lets an Orc Lord who kills become an Orc Disaster, a different monster.
    // It also makes him invulnerable until then.
    if (id === 'orc_lord' && boss.getEvolving() > 0) {
      boss.setEvolving(0)
      boss.setInvulnerable(false)
    }

    if (sites.isIn(server, id, boss)) fight.outside = 0
    else if (++fight.outside >= CONFIG.outsideSeconds * 2) {
      fight.outside = 0
      let home = sites.homeOf(server, id)
      boss.teleportTo(home.x + 0.5, home.y + 1, home.z + (CONFIG.bosses[id].gateway ? 4.5 : 0.5))
    }
  }
  // Somebody woke the boss without the altar.
  const checkWaiting = server => IDS.forEach(id => {
    const boss = waiting[id]
    if (!boss || fights[id]) return
    if (boss.isRemoved() || !boss.isAlive()) delete waiting[id]
    else if (id === 'dead_king') {
      if (boss.triggered()) rise(server, id, boss)
    } else if (boss.getActive()) enter(server, begin(server, id, 'boss'), boss)
  })

  let fresh = true // after a restart or /reload nobody remembers the fight
  ServerEvents.tick(event => {
    const server = event.server
    if (fresh) {
      fresh = false
      tagged(server).forEach(entity => entity.discard())
      server.overworld().getAllEntities().forEach(entity => {
        if (entity) IDS.forEach(id => { if (entity.getTags().contains(storyTag(id))) waiting[id] = entity })
      })
    }
    if (server.getTickCount() % 10 !== 0) return
    IDS.forEach(id => { if (fights[id]) check(server, fights[id]) })
    checkWaiting(server)
  })

  // Ends a running fight and takes the pause away. Returns true when a fight was running.
  const reset = (server, id) => {
    const running = fights[id] !== undefined
    if (running) lose(server, fights[id], 'stopped')
    sites.site(server, id).remove('pause')
    return running
  }

  lb.bosses.start = start
  lb.bosses.reset = reset
  lb.bosses.fights = fights
})()
