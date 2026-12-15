// S00 core: what every script shares. Creates the global LB; every other file adds its own part (LB.rings, LB.depot, LB.castle, ...)
// priority: 200
//
// Only classes of vanilla, NeoForge and KubeJS here: a mod update may break one feature file, but never this one (and so never all of them).
// State: server.persistentData.lb (the war ledger). Each feature keeps its own key in it; see the code map in docs/CONVENTIONS.md.
const LB = (() => {
  const $Compound = Java.loadClass('net.minecraft.nbt.CompoundTag')
  const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $TitleTimes = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket')
  const $TitleText = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket')
  const $SubtitleText = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket')
  const LANG = JsonIO.read('kubejs/assets/lastbastion/lang/en_us.json')

  // --- texts ---
  // Console and log have no resource pack, so every text carries its English line as fallback.
  const text = (key, args) => Text.translatableWithFallback(key, String(LANG.get(key) || key), args || [])
  const num = value => String(Math.floor(value)).replace(/\B(?=(\d{3})+(?!\d))/g, ',')

  // --- guard ---
  // An error in a native event stops the whole server, so every native handler runs through this. It does not catch a value that KubeJS
  // can't convert to a Java type (a wrong id for example): build those once at the top of a file, not inside a handler.
  // Each handler logs its first 20 errors, so a noisy one never hides the others.
  const errors = {}
  const safe = (name, handler) => event => {
    try {
      handler(event)
    } catch (error) {
      errors[name] = (errors[name] || 0) + 1
      if (errors[name] <= 20) console.error(`${name} failed: ${error}`)
    }
  }

  // --- players ---
  const players = server => {
    const list = []
    server.playerList.players.forEach(player => { list.push(player) })
    return list
  }
  const tellAll = (server, message) => server.playerList.broadcastSystemMessage(message, false)
  const sound = (player, id) => player.server.runCommandSilent(`execute as ${player.getUuid()} at @s run playsound ${id} master @s ~ ~ ~ 1 1 1`)
  // times: [fade in, stay, fade out] in ticks
  const title = (player, top, bottom, times) => {
    const t = times || [10, 60, 20]
    player.connection.send(new $TitleTimes(t[0], t[1], t[2]))
    player.connection.send(new $SubtitleText(bottom || Text.empty()))
    player.connection.send(new $TitleText(top))
  }
  // What doesn't fit into the inventory falls at his feet, and only he can pick it up.
  const giveItems = (player, items) => items.forEach(entry => {
    const stack = Item.of(entry.item, entry.count)
    player.getInventory().add(stack)
    if (stack.isEmpty()) return
    const dropped = player.drop(stack, false)
    if (!dropped) return
    dropped.setNoPickUpDelay()
    dropped.setTarget(player.getUuid())
  })
  // id: a ResourceLocation
  const advancement = (player, id, grant) => {
    const holder = player.server.getAdvancements().get(id)
    if (!holder) return console.error(`Advancement ${id} is missing`)
    if (grant) player.getAdvancements().award(holder, 'done')
    else player.getAdvancements().revoke(holder, 'done')
  }

  // --- alarm: what an admin must know at once ---
  // A red line in the log, and for every admin online now or joining later (until the next start).
  const alarms = []
  const alarm = message => {
    if (alarms.some(old => String(old.getString()) === String(message.getString()))) return
    alarms.push(message)
    console.error(`ALARM ${message.getString()}`)
  }
  // Every feature file sets its part of LB as its last step, so a missing part means that file stopped while loading.
  const FEATURES = { rings: 's06_ledger', depot: 's06_depot', castle: 's07_castle', danger: 's07_danger', hall: 's08_tutorial',
    defense: 's08_defense', sites: 's09_sites', bosses: 's09_bosses', coins: 's11_coins', income: 's11_income', claims: 's00_claims' }
  const checkFeatures = server => {
    const missing = Object.keys(FEATURES).filter(part => !api[part] || (part === 'bosses' && !api.bosses.reset))
    if (missing.length === 0) return
    const message = Text.of(`Last Bastion: these scripts did not load: ${missing.map(part => FEATURES[part]).join(', ')}. See logs/kubejs/server.log`).red()
    alarm(message)
    players(server).forEach(player => { if (player.hasPermissions(2)) player.sendSystemMessage(message) })
  }

  // --- the war ledger: server.persistentData.lb ---
  const child = (parent, key) => {
    if (!parent.contains(key, 10)) parent.put(key, new $Compound())
    return parent.getCompound(key)
  }
  // KubeJS writes world/kubejs_persistent_data.nbt in place: a kill in the middle of it leaves a broken file, and KubeJS starts without data.
  // So a copy lives in the command storage (world/data/command_storage_lastbastion.dat), which is written to a temporary file first.
  // Without ledger and copy, a world that is not new is frozen: borders, stages, claims and spawn stay, and nothing is saved, until an
  // admin puts a backup back or types /lb ledger new.
  const COPY = $ResourceLocation.parse('lastbastion:ledger')
  let standIn = null // the empty ledger of a frozen world
  let restored = false
  const findLedger = server => {
    const data = server.persistentData
    if (standIn || data.contains('lb', 10) || Number(server.getWorldData().overworldData().getGameTime()) === 0) return
    const copy = server.getCommandStorage().get(COPY)
    if (copy.isEmpty()) {
      standIn = new $Compound()
      console.error('THE WAR LEDGER IS LOST (world/kubejs_persistent_data.nbt) and there is no copy. The world is frozen. Stop the server and put a backup of that file back, or start a new ledger with /lb ledger new')
      return
    }
    data.put('lb', copy.copy())
    restored = true
    console.error('The war ledger was lost (world/kubejs_persistent_data.nbt) and is restored from its copy. Check /lb status')
  }
  const isFrozen = server => {
    findLedger(server)
    return standIn !== null
  }
  const saveCopy = server => {
    const data = server.persistentData
    if (isFrozen(server) || !data.contains('lb', 10)) return
    const storage = server.getCommandStorage()
    if (!storage.get(COPY).equals(data.getCompound('lb'))) storage.set(COPY, data.getCompound('lb').copy())
  }
  const newLedger = server => {
    if (!isFrozen(server)) return false
    server.persistentData.put('lb', standIn)
    standIn = null
    return true
  }
  // The shape of the ledger has a version. A ledger without one is version 1 (everything before 2026-12-15).
  // MIGRATIONS[n] turns version n - 1 into version n, once per start. Only add new ones at the end; never change one that has shipped.
  const VERSION = 2
  const MIGRATIONS = {
    // S11: unpaid depot goods move from lb.coins.<uuid>.<good> to lb.players.<uuid>.unpaid.<good>
    2: lb => {
      if (!lb.contains('coins', 10)) return
      const coins = lb.getCompound('coins')
      coins.getAllKeys().forEach(uuid => {
        let old = coins.getCompound(uuid)
        let unpaid = child(child(child(lb, 'players'), uuid), 'unpaid')
        old.getAllKeys().forEach(good => unpaid.putInt(good, unpaid.getInt(good) + old.getInt(good)))
      })
      lb.remove('coins')
    }
  }
  let migrated = false
  const migrate = lb => {
    const from = lb.contains('version') ? Number(lb.getInt('version')) : 1
    if (from > VERSION) console.error(`The war ledger has version ${from}, these scripts know only ${VERSION}: an older pack on a newer world`)
    for (let version = from + 1; version <= VERSION; version++) {
      MIGRATIONS[version](lb)
      lb.putInt('version', version)
      console.info(`War ledger: version ${version}`)
    }
  }
  const ledger = server => {
    const frozen = isFrozen(server)
    const lb = frozen ? standIn : child(server.persistentData, 'lb')
    if (!frozen && !migrated) {
      migrated = true
      try {
        migrate(lb)
      } catch (error) {
        alarm(Text.of(`Last Bastion: the war ledger could not be updated (${error}). Stop the server and keep a copy of world/kubejs_persistent_data.nbt`).red())
      }
    }
    if (!lb.contains('ring')) lb.putInt('ring', 1)
    return lb
  }
  // Everything the scripts keep about one player: lb.players.<uuid> (hall: name accepted heart_reward kept, income: unpaid)
  const record = (server, uuid) => child(child(ledger(server), 'players'), String(uuid))

  // --- places ---
  const levelId = level => String(level.dimension)
  // Level.isLoaded is already true while a chunk is still loading, and the next look at a block then waits for it. Never wait in a script:
  // everything here holds the lock of the scripts. A double chest or a Create vault reaches up to 9 blocks into the next chunk.
  const isLoaded = (level, pos) => [-9, 0, 9].every(dx => [-9, 0, 9].every(dz =>
    level.getChunkSource().getChunkNow((pos.getX() + dx) >> 4, (pos.getZ() + dz) >> 4) !== null))
  // The level with this id ('minecraft:overworld'), or null
  const levelOf = (server, id) => {
    let found = null
    server.getAllLevels().forEach(level => { if (levelId(level) === id) found = level })
    return found
  }
  // Writes the front of a sign the scripts keep up to date (depot, relics), keeps its dye, and waxes it so nobody edits it by hand.
  // A waxed sign that already shows these lines is left alone.
  const writeSign = (sign, lines) => {
    const old = sign.getText(true)
    if (sign.isWaxed() && lines.every((line, i) => String(old.getMessage(i, false).getString()) === String(line.getString()))) return
    let front = old
    lines.forEach((line, i) => { front = front.setMessage(i, line) })
    sign.setText(front, true)
    sign.setWaxed(true)
  }

  // --- commands ---
  const reply = (context, message) => {
    context.getSource().sendSuccess(message, true) // also tells the other admins
    return 1
  }
  const fail = (context, message) => {
    context.getSource().sendFailure(message)
    return 0
  }
  // Vanilla hides the reason of a failed command, so it goes into the KubeJS log. In a frozen world only "always" commands work.
  const run = (command, always) => context => {
    try {
      if (!always && isFrozen(context.getSource().getServer())) return fail(context, text('lastbastion.ledger.lost'))
      return command(context)
    } catch (error) {
      console.error(`/lb failed: ${error}`)
      return fail(context, Text.of('This /lb command failed, see logs/kubejs/server.log'))
    }
  }

  // --- events ---
  let fresh = true // after a start or /reload: are all feature files there?
  ServerEvents.tick(event => {
    if (fresh) {
      fresh = false
      checkFeatures(event.server)
    }
    if (event.server.getTickCount() % 600 === 0) saveCopy(event.server)
  })
  ServerEvents.unloaded(event => saveCopy(event.server))
  PlayerEvents.loggedIn(event => {
    const player = event.player
    const frozen = isFrozen(event.server)
    if (frozen || restored) {
      console.error(`The war ledger is ${frozen ? 'LOST, the world is frozen' : 'restored from its copy'}, see above`)
      if (player.hasPermissions(2)) player.sendSystemMessage(text(frozen ? 'lastbastion.ledger.lost' : 'lastbastion.ledger.restored').red())
    }
    if (player.hasPermissions(2)) alarms.forEach(message => player.sendSystemMessage(message))
  })

  const api = {
    text: text, num: num, safe: safe, alarm: alarm,
    child: child, ledger: ledger, record: record, isFrozen: isFrozen, newLedger: newLedger,
    players: players, tellAll: tellAll, sound: sound, title: title, giveItems: giveItems, advancement: advancement,
    levelId: levelId, levelOf: levelOf, isLoaded: isLoaded, writeSign: writeSign,
    command: { run: run, reply: reply, fail: fail }
  }
  return api
})()
