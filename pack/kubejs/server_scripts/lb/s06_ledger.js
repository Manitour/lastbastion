// S06 war ledger: open ring, keys, borders, stages and world tier. State: server.persistentData.lb. Numbers: s06_rings_config.js
// priority: 90
//
// Server scripts share their top-level names, so other scripts (S09 boss, S11 statistics) call:
//   LB.turnKey(server, ring, 'warriors', 'Player name')   turns a key once; returns false when it was already turned
//   LB.state(server)                                      plain copy: { ring, mode, ready, rings: { '1': { warriors, civilians, depot, goals, percent } } }
//   LB.onDepotBatch(batch => ...)                         after every delivery: { server, ring, delivered, counters, goals, percent, full }
const LB = (() => {
  const $StageApi = Java.loadClass('com.enviouse.progressivestages.common.api.ProgressiveStagesAPI')
  const $StageId = Java.loadClass('com.enviouse.progressivestages.common.api.StageId')
  const $StageCause = Java.loadClass('com.enviouse.progressivestages.common.api.StageCause')
  const $StageOperation = Java.loadClass('com.enviouse.progressivestages.common.stage.StageOperation')
  const $WorldTier = Java.loadClass('dev.shadowsoffire.apotheosis.tiers.WorldTier')
  const $InitBorder = Java.loadClass('net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket')
  const $TitleTimes = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket')
  const $TitleText = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket')
  const $SubtitleText = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket')
  const $ChangedDimension = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerEvent$PlayerChangedDimensionEvent')
  const $Compound = Java.loadClass('net.minecraft.nbt.CompoundTag')
  const $Uuid = Java.loadClass('java.util.UUID')

  const CONFIG = LB_CONFIG
  const LAST_RING = CONFIG.rings.length
  const KEYS = ['warriors', 'civilians']
  const NO_BORDER = 59999968 // vanilla's largest border
  const SERVER_ACTOR = $Uuid.fromString('1a57ba57-0000-4000-8000-000000000006') // stands in for a player when nobody is online
  const LANG = JsonIO.read('kubejs/assets/lastbastion/lang/en_us.json')

  // Console and log have no resource pack, so every text carries its English line as fallback.
  const text = (key, args) => Text.translatableWithFallback(key, String(LANG.get(key) || key), args || [])
  const num = value => String(Math.floor(value)).replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  const ringConfig = ring => CONFIG.rings[ring - 1]

  // --- state ---
  const child = (parent, key) => {
    if (!parent.contains(key, 10)) parent.put(key, new $Compound())
    return parent.getCompound(key)
  }
  const ledger = server => {
    const lb = child(server.persistentData, 'lb')
    if (!lb.contains('ring')) lb.putInt('ring', 1)
    return lb
  }
  const ringData = (server, ring) => child(child(ledger(server), 'rings'), String(ring))
  const openRingOf = server => Math.max(1, Math.min(LAST_RING, Number(ledger(server).getInt('ring'))))
  const mode = server => String(ledger(server).getString('mode') || CONFIG.openMode)
  const isTurned = (server, ring, key) => ringData(server, ring).contains(key)
  const bothTurned = (server, ring) => KEYS.every(key => isTurned(server, ring, key))
  const isReady = server => openRingOf(server) < LAST_RING && bothTurned(server, openRingOf(server))

  const goals = ring => ringConfig(ring).depot
  const counters = (server, ring) => {
    const stored = child(ringData(server, ring), 'depot')
    const out = {}
    Object.keys(goals(ring)).forEach(good => { out[good] = Number(stored.getInt(good)) })
    return out
  }
  // Every good weighs the same, so 1,000 food don't hide 256 alloy.
  const percent = (server, ring) => {
    const names = Object.keys(goals(ring))
    if (names.length === 0) return 0
    const have = counters(server, ring)
    let sum = 0
    names.forEach(good => { sum += Math.min(1, have[good] / goals(ring)[good]) })
    return Math.floor(sum * 100 / names.length + 0.0001)
  }

  // --- players ---
  const players = server => {
    const list = []
    server.playerList.players.forEach(player => { list.push(player) })
    return list
  }
  const tellAll = (server, message) => server.playerList.broadcastSystemMessage(message, false)
  const soundForAll = (server, id) => server.runCommandSilent(`execute as @a at @s run playsound ${id} master @s ~ ~ ~ 1 1 1`)
  const titleForAll = (server, title, subtitle) => players(server).forEach(player => {
    player.connection.send(new $TitleTimes(10, 100, 30))
    player.connection.send(new $SubtitleText(subtitle))
    player.connection.send(new $TitleText(title))
  })

  // --- borders ---
  const levelId = level => String(level.dimension)
  const scaleOf = level => Number(level.dimensionType().coordinateScale())
  const sendBorder = player => player.connection.send(new $InitBorder(player.serverLevel().getWorldBorder()))

  // Vanilla copies every change of the Overworld border to all dimensions. This puts their own size back.
  const syncBorders = server => {
    const main = server.overworld().getWorldBorder()
    const left = Number(main.getLerpRemainingTime())
    let changed = false
    server.getAllLevels().forEach(level => {
      let id = levelId(level)
      if (id === 'minecraft:overworld') return
      let border = level.getWorldBorder()
      let free = CONFIG.noBorder.indexOf(id) >= 0
      let scale = scaleOf(level)
      let target = free ? NO_BORDER : Math.min(NO_BORDER, main.getLerpTarget() / scale)
      if (Math.abs(border.getLerpTarget() - target) < 0.01) return
      // Not setSize: Iron's pocket dimension ignores it.
      if (free || left <= 0) border.lerpSizeBetween(target, target, 0)
      else border.lerpSizeBetween(Math.min(NO_BORDER, main.getSize() / scale), target, left)
      changed = true
    })
    // Vanilla also sends the Overworld border to players in other dimensions: correct that at once.
    if (changed) players(server).forEach(sendBorder)
  }

  const setBorder = (server, ring, seconds) => {
    const main = server.overworld().getWorldBorder()
    const target = ringConfig(ring).border * 2
    main.setCenter(0, 0)
    if (seconds > 0) main.lerpSizeBetween(main.getSize(), target, seconds * 1000)
    else main.setSize(target)
    syncBorders(server)
  }

  // --- stages and world tier ---
  const stageWanted = (server, index) => index + 1 <= openRingOf(server)

  const syncStages = server => CONFIG.rings.forEach((config, index) => {
    if (!config.stage) return
    const id = $StageId.parse(config.stage)
    const operation = stageWanted(server, index) ? $StageOperation.GRANT : $StageOperation.REVOKE
    $StageApi.mutateStage($StageApi.resolveActorOwner(SERVER_ACTOR, id), id, operation, $StageCause.SCRIPT)
  })

  const syncPlayer = (server, player) => {
    const tier = $WorldTier.valueOf(ringConfig(openRingOf(server)).tier)
    if (String($WorldTier.getTier(player)) !== String(tier)) $WorldTier.setTier(player, tier)
    CONFIG.rings.forEach((config, index) => {
      if (!config.stage) return
      let id = $StageId.parse(config.stage)
      let wanted = stageWanted(server, index)
      if ($StageApi.hasStage(player, id) === wanted) return
      if (wanted) $StageApi.grantStage(player, id, $StageCause.SCRIPT)
      else $StageApi.revokeStage(player, id, $StageCause.SCRIPT)
    })
  }

  const isSealed = (server, id) => CONFIG.rings.some((config, index) => index + 1 > openRingOf(server) && config.dimensions.indexOf(id) >= 0)

  const sendHomeIfOutside = (server, player) => {
    const level = player.serverLevel()
    if (!isSealed(server, levelId(level)) && level.getWorldBorder().isWithinBounds(player.getX(), player.getZ())) return false
    const home = server.overworld()
    const spawn = home.getSharedSpawnPos()
    player.stopRiding()
    player.teleportToLevel(home, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, home.getSharedSpawnAngle(), 0)
    player.sendSystemMessage(text('lastbastion.ring.sent_home').yellow())
    return true
  }

  // --- opening and closing ---
  // Opens every ring up to this one. Doesn't ask for keys: that is the job of the caller.
  const openRing = (server, ring) => {
    if (ring > LAST_RING || ring <= openRingOf(server)) return false
    const first = openRingOf(server) + 1
    ledger(server).putInt('ring', ring)
    ringData(server, ring).putLong('opened', Date.now())
    setBorder(server, ring, CONFIG.growSeconds)
    syncStages(server)
    players(server).forEach(player => syncPlayer(server, player))

    const distance = num(ringConfig(ring).border)
    titleForAll(server, text('lastbastion.ring.title', [String(ring)]).gold(), text('lastbastion.ring.subtitle', [distance]).yellow())
    soundForAll(server, CONFIG.openSound)
    tellAll(server, text(bothTurned(server, ring - 1) ? 'lastbastion.ring.chat' : 'lastbastion.ring.chat.admin', [String(ring), distance]).gold())
    for (let opened = first; opened <= ring; opened++) tellAll(server, text(`lastbastion.ring.chat.${opened}`).yellow())
    if (api.refreshSigns) api.refreshSigns(server)
    return true
  }

  // Closes this ring and every ring after it. Keys and counters stay, so /lb open brings the ring back.
  const closeRing = (server, ring) => {
    if (ring < 2 || ring > openRingOf(server)) return false
    ledger(server).putInt('ring', ring - 1)
    setBorder(server, ring - 1, 0)
    players(server).forEach(player => sendHomeIfOutside(server, player))
    syncStages(server)
    players(server).forEach(player => syncPlayer(server, player))
    tellAll(server, text('lastbastion.ring.closed', [String(ring), num(ringConfig(ring - 1).border)]).red())
    if (api.refreshSigns) api.refreshSigns(server)
    return true
  }

  // --- keys ---
  const keyName = key => text(`lastbastion.key.${key}`)

  const turnKey = (server, ring, key, name) => {
    ring = Number(ring)
    if (KEYS.indexOf(String(key)) < 0 || !ringConfig(ring)) throw new Error(`Unknown key: ring ${ring}, ${key}`)
    if (isTurned(server, ring, key)) return false
    const entry = new $Compound()
    entry.putLong('time', Date.now())
    entry.putString('name', String(name || ''))
    ringData(server, ring).put(key, entry)

    const who = name ? String(name) : text('lastbastion.key.by_depot')
    tellAll(server, text('lastbastion.key.turned', [keyName(key), String(ring), who]).gold())
    if (ring === LAST_RING) {
      titleForAll(server, text('lastbastion.ring.chapter_2').gold(), text('lastbastion.ring.chapter_2.subtitle', [String(ring)]).yellow())
      tellAll(server, text('lastbastion.ring.chapter_2').yellow())
      soundForAll(server, CONFIG.keySound)
    } else if (ring === openRingOf(server) && bothTurned(server, ring)) {
      if (mode(server) === 'auto') openRing(server, ring + 1)
      else {
        tellAll(server, text('lastbastion.ring.ready', [String(ring), String(ring + 1)]).gold())
        soundForAll(server, CONFIG.keySound)
      }
    } else soundForAll(server, CONFIG.keySound)
    return true
  }

  const turnKeyBack = (server, ring, key) => {
    if (!isTurned(server, ring, key)) return false
    ringData(server, ring).remove(key)
    return true
  }

  // --- for other scripts ---
  const batchListeners = []
  const state = server => {
    const out = { ring: openRingOf(server), mode: mode(server), ready: isReady(server), rings: {} }
    CONFIG.rings.forEach((config, index) => {
      let ring = index + 1
      let entry = { depot: counters(server, ring), goals: config.depot, percent: percent(server, ring) }
      KEYS.forEach(key => {
        let stored = ringData(server, ring).getCompound(key)
        entry[key] = isTurned(server, ring, key) ? { time: Number(stored.getLong('time')), name: String(stored.getString('name')) } : null
      })
      out.rings[String(ring)] = entry
    })
    return out
  }

  const api = {
    turnKey: turnKey,
    state: state,
    onDepotBatch: listener => { batchListeners.push(listener) },
    // used by s06_depot.js and s06_commands.js
    LAST_RING: LAST_RING, KEYS: KEYS, text: text, num: num, tellAll: tellAll, keyName: keyName, ledger: ledger, ringData: ringData, child: child,
    openRingOf: openRingOf, isTurned: isTurned, isReady: isReady, mode: mode, goals: goals, counters: counters, percent: percent,
    turnKeyBack: turnKeyBack, openRing: openRing, closeRing: closeRing, levelId: levelId,
    fireDepotBatch: batch => batchListeners.forEach(listener => {
      try { listener(batch) } catch (error) { console.error(`Depot listener failed: ${error}`) }
    })
  }

  // --- events ---
  // The ledger is the truth: a stop during the growth ends in the final size, and stages follow the open ring.
  ServerEvents.loaded(event => {
    setBorder(event.server, openRingOf(event.server), 0)
    syncStages(event.server)
  })

  // Also catches a border changed with /worldborder.
  ServerEvents.tick(event => {
    if (event.server.getTickCount() % 20 === 0) syncBorders(event.server)
  })

  PlayerEvents.loggedIn(event => {
    const player = event.player
    syncPlayer(event.server, player)
    // Logged out in a ring that was closed meanwhile. Builders in creative mode stay where they are.
    if (!player.isCreative() && !player.isSpectator()) sendHomeIfOutside(event.server, player)
    sendBorder(player)
  })
  PlayerEvents.respawned(event => sendBorder(event.player))
  NativeEvents.onEvent($ChangedDimension, event => sendBorder(event.getEntity()))

  return api
})()
