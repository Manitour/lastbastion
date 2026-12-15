// S09 boss sites: places the three sites by command, keeps their arenas, protects them and fills the relic signs. Numbers: s09_bosses_config.js
// priority: 44
//
// State: server.persistentData.lb.labyrinth = true when the Labyrinth entrances are protected
//        server.persistentData.lb.bosses.<id> = { placed, arena: { x1, y1, z1, x2, y2, z2 }, altar, home (with yaw), pause, first: { time, names }, signs }
// Never load a missing chunk from a script: the chunk workers may be waiting for this script, and the server hangs for good.
(() => {
  const $Compound = Java.loadClass('net.minecraft.nbt.CompoundTag')
  const $ListTag = Java.loadClass('net.minecraft.nbt.ListTag')
  const $StringTag = Java.loadClass('net.minecraft.nbt.StringTag')
  const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
  const $ChunkPos = Java.loadClass('net.minecraft.world.level.ChunkPos')
  const $TicketType = Java.loadClass('net.minecraft.server.level.TicketType')
  const $Heightmap = Java.loadClass('net.minecraft.world.level.levelgen.Heightmap$Types')
  const $BlockTags = Java.loadClass('net.minecraft.tags.BlockTags')
  const $SignBlockEntity = Java.loadClass('net.minecraft.world.level.block.entity.SignBlockEntity')
  const $BlockStateParser = Java.loadClass('net.minecraft.commands.arguments.blocks.BlockStateParser')
  const $BuiltIn = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
  const $MobGriefing = Java.loadClass('net.neoforged.neoforge.event.entity.EntityMobGriefingEvent')

  const CONFIG = LB_BOSSES
  const CAMP = CONFIG.camp
  const IDS = Object.keys(CONFIG.bosses)
  const CORNERS = ['x1', 'y1', 'z1', 'x2', 'y2', 'z2']
  const lb = LB
  const text = lb.text
  const nameOf = id => text(`lastbastion.boss.${id}.name`)

  // --- state ---
  const site = (server, id) => lb.child(lb.child(lb.ledger(server), 'bosses'), id)
  const pack = (keys, values) => {
    const tag = new $Compound()
    keys.forEach((key, i) => tag.putInt(key, Math.floor(values[i])))
    return tag
  }
  const unpack = (tag, keys) => {
    const out = {}
    keys.forEach(key => { out[key] = Number(tag.getInt(key)) })
    return out
  }
  const arenas = {} // cache: id => box or null
  const arenaOf = (server, id) => {
    if (arenas[id] === undefined) arenas[id] = site(server, id).contains('arena', 10) ? unpack(site(server, id).getCompound('arena'), CORNERS) : null
    return arenas[id]
  }
  const altarOf = (server, id) => (site(server, id).contains('altar', 10) ? unpack(site(server, id).getCompound('altar'), ['x', 'y', 'z']) : null)
  const homeOf = (server, id) => (site(server, id).contains('home', 10) ? unpack(site(server, id).getCompound('home'), ['x', 'y', 'z', 'yaw']) : null)
  const contains = (box, x, y, z) => x >= box.x1 && x < box.x2 + 1 && y >= box.y1 && y < box.y2 + 1 && z >= box.z1 && z < box.z2 + 1
  const isIn = (server, id, entity) => {
    const box = arenaOf(server, id)
    return box !== null && lb.levelId(entity.level) === 'minecraft:overworld' && contains(box, entity.getX(), entity.getY(), entity.getZ())
  }

  // --- protection: one claim for all arenas, with its own settings. It leaves chunks of other server claims (the castle) alone ---
  const applyClaims = server => lb.claims.apply(server, CONFIG.claim.subConfig, CONFIG.claim.options, IDS.map(id => arenaOf(server, id)).filter(box => box !== null), false)
  // The ways into the Labyrinth: nobody walls them in or claims them.
  const isProtected = server => lb.ledger(server).getBoolean('labyrinth')
  const claimLabyrinth = server => {
    const config = CONFIG.labyrinth
    const r = config.radius * 16
    lb.claims.apply(server, config.subConfig, Object.assign({}, CONFIG.claim.options, { 'claims.name': config.name }),
      isProtected(server) ? config.places.map(place => ({ x1: place[0] - r, z1: place[1] - r, x2: place[0] + r, z2: place[1] + r })) : [])
  }
  const protectLabyrinth = (server, on) => {
    lb.ledger(server).putBoolean('labyrinth', on)
    claimLabyrinth(server)
  }
  // The claim stops players and explosions, this stops monsters that break blocks by themselves.
  // It runs in every tick for every mob that picks up items: plain numbers first, the level only for a mob inside a box.
  let boxes = null // the placed arenas, rebuilt after a change
  NativeEvents.onEvent($MobGriefing, lb.safe('arena griefing', event => {
    const entity = event.getEntity()
    if (!entity) return
    if (boxes === null) {
      if (entity.level.isClientSide()) return
      let server = entity.level.getServer()
      boxes = IDS.map(id => arenaOf(server, id)).filter(box => box !== null)
    }
    const x = entity.getX()
    for (let i = 0; i < boxes.length; i++) {
      let box = boxes[i]
      if (x < box.x1 || x >= box.x2 + 1) continue
      if (!contains(box, x, entity.getY(), entity.getZ()) || entity.level.isClientSide()) continue
      if (lb.levelId(entity.level) === 'minecraft:overworld') event.setCanGrief(false)
      return
    }
  }))

  const setArena = (server, id, values) => {
    const box = pack(CORNERS, [0, 1, 2, 3, 4, 5].map(i => Math[i < 3 ? 'min' : 'max'](values[i % 3], values[i % 3 + 3])))
    site(server, id).put('arena', box)
    delete arenas[id]
    boxes = null
    applyClaims(server)
  }
  const setAltar = (server, id, pos) => site(server, id).put('altar', pack(['x', 'y', 'z'], [pos.getX(), pos.getY(), pos.getZ()]))

  // --- land ---
  const blockPos = (x, y, z) => new $BlockPos(x, y, z)
  const put = (level, x, y, z, state) => level.setBlock(blockPos(x, y, z), state, 2)
  const stateOf = (id, properties) => $BlockStateParser.parseForBlock($BuiltIn.BLOCK.asLookup(), properties ? `${id}[${properties}]` : id, false).blockState()
  const is = (state, tag) => state['is(net.minecraft.tags.TagKey)'](tag)
  const isGround = state => !state.isAir() && !state.canBeReplaced() && !is(state, $BlockTags.LOGS) && !is(state, $BlockTags.LEAVES) && state.isSolid()
  // The y of the highest block that belongs to the land, not to a tree.
  const groundAt = (level, x, z) => {
    let y = level.getHeight($Heightmap.MOTION_BLOCKING, x, z)
    while (y > level.getMinBuildHeight() && !isGround(level.getBlockState(blockPos(x, y, z)))) y--
    return y
  }

  // --- the orc war camp ---
  // Steps from the middle to the palisade: 0 on the line, more outside.
  const beyond = (dx, dz) => Math.max(Math.max(Math.abs(dx), Math.abs(dz)) - CAMP.half, Math.abs(dx) + Math.abs(dz) - CAMP.corner)
  const TURNS = ['none', 'clockwise_90', '180', 'counterclockwise_90']
  const SIDES = ['north', 'east', 'south', 'west']
  const turn = (x, z, turns) => [[x, z], [-z, x], [-x, -z], [z, -x]][turns]

  const buildTent = (server, level, middle, tent) => {
    const shape = CAMP.templates[tent.template.indexOf('big') >= 0 ? 'big' : 'small']
    const turns = (SIDES.indexOf(tent.door) - SIDES.indexOf(shape.door) + 4) % 4
    const far = turn(shape.size[0] - 1, shape.size[1] - 1, turns)
    const x0 = middle.x + tent.x - Math.round(far[0] / 2)
    const z0 = middle.z + tent.z - Math.round(far[1] / 2)
    const xs = [Math.min(x0, x0 + far[0]), Math.max(x0, x0 + far[0])]
    const zs = [Math.min(z0, z0 + far[1]), Math.max(z0, z0 + far[1])]
    const floor = groundAt(level, middle.x + tent.x, middle.z + tent.z)
    const dirt = stateOf('minecraft:coarse_dirt')
    for (let x = xs[0]; x <= xs[1]; x++) {
      for (let z = zs[0]; z <= zs[1]; z++) for (let y = groundAt(level, x, z) + 1; y < floor; y++) put(level, x, y, z, dirt)
    }
    server.runCommandSilent(`place template tensura:orc_village/${tent.template} ${x0} ${floor} ${z0} ${TURNS[turns]}`)
    for (let x = xs[0]; x <= xs[1]; x++) {
      for (let z = zs[0]; z <= zs[1]; z++) {
        for (let y = floor; y <= floor + 2; y++) {
          let id = String(level.getBlockState(blockPos(x, y, z)).getBlock().getIdLocation())
          if (id === 'minecraft:jigsaw') put(level, x, y, z, stateOf('minecraft:air'))
          // Orcs go to bed at night, also in the middle of a fight.
          if (id === 'tensura:thatch_bed') put(level, x, y, z, stateOf('minecraft:brown_carpet'))
        }
      }
    }
  }

  const buildCamp = (server, level, middle) => {
    const reach = CAMP.half + CAMP.clear
    const air = stateOf('minecraft:air')
    const flat = groundAt(level, middle.x, middle.z)
    for (let dx = -reach; dx <= reach; dx++) {
      for (let dz = -reach; dz <= reach; dz++) {
        let out = beyond(dx, dz)
        if (out > CAMP.clear) continue
        let x = middle.x + dx
        let z = middle.z + dz
        let ground = groundAt(level, x, z)
        let top = level.getHeight($Heightmap.WORLD_SURFACE, x, z) + 1
        for (let y = top; y > ground; y--) if (!level.getBlockState(blockPos(x, y, z)).isAir()) put(level, x, y, z, air)
        // No holes in the ground to fight on.
        if (out < 0 && ground < flat) {
          for (let y = ground + 1; y < flat; y++) put(level, x, y, z, stateOf('minecraft:dirt'))
          ground = flat
          put(level, x, ground, z, stateOf('minecraft:grass_block'))
        }
        // Trodden ground inside, the same spots on every placement.
        let noise = Math.sin(x * 12.9898 + z * 78.233) * 43758.5453
        let spot = Math.floor((noise - Math.floor(noise)) * 10)
        if (out < 0 && spot < 4) put(level, x, ground, z, stateOf(spot < 2 ? 'minecraft:coarse_dirt' : spot < 3 ? 'minecraft:podzol' : 'minecraft:dirt_path'))
        if (out !== 0 || (Math.abs(dz) <= CAMP.gate && Math.abs(dx) >= CAMP.half)) continue
        let height = 3 + Math.abs((x * 31 + z * 17) % 3)
        let wood = stateOf(CAMP.wall[Math.abs(x * 13 + z * 7) % CAMP.wall.length])
        for (let y = ground + 1; y <= ground + height; y++) put(level, x, y, z, wood)
        if (Math.abs(x * 5 + z * 3) % 11 === 0) put(level, x, ground + height + 1, z, stateOf('minecraft:skeleton_skull'))
      }
    }
    // Lanterns on posts beside the gates.
    ;[-1, 1].forEach(side => [-1, 1].forEach(end => {
      let x = middle.x + side * (CAMP.half - 1)
      let z = middle.z + end * CAMP.gate
      let ground = groundAt(level, x, z)
      for (let y = ground + 1; y <= ground + 3; y++) put(level, x, y, z, stateOf('minecraft:spruce_fence'))
      put(level, x, ground + 4, z, stateOf('minecraft:soul_lantern'))
    }))
    CAMP.tents.forEach(tent => buildTent(server, level, middle, tent))
    CAMP.fires.forEach(spot => {
      let x = middle.x + spot[0]
      let z = middle.z + spot[1]
      let ground = groundAt(level, x, z)
      put(level, x, ground, z, stateOf('minecraft:hay_block'))
      put(level, x, ground + 1, z, stateOf('minecraft:campfire', 'lit=true,signal_fire=true'))
    })
    // The altar.
    const ground = groundAt(level, middle.x, middle.z)
    for (let dx = -1; dx <= 1; dx++) {
      for (let dz = -1; dz <= 1; dz++) {
        put(level, middle.x + dx, ground, middle.z + dz, stateOf('minecraft:polished_blackstone_bricks'))
        if (dx !== 0 && dz !== 0) put(level, middle.x + dx, ground + 1, middle.z + dz, stateOf('minecraft:red_candle', 'candles=3,lit=true'))
      }
    }
    return ground + 1
  }
  const putAltar = (level, x, y, z) => {
    put(level, x, y, z, stateOf('minecraft:chiseled_polished_blackstone'))
    put(level, x, y + 1, z, stateOf('minecraft:soul_lantern'))
    return blockPos(x, y, z)
  }

  // --- placing ---
  // The land is loaded in the background with a ticket. The site is placed when every chunk is there, so nothing waits for the chunk workers.
  const jobs = {}
  const readyChunks = (level, middle, radius) => {
    let ready = 0
    for (let x = -radius; x <= radius; x++) for (let z = -radius; z <= radius; z++) if (level.getChunkSource().getChunkNow(middle.x + x, middle.z + z)) ready++
    return ready
  }
  const sleeperNear = (level, id, spot) => {
    let found = null
    level.getAllEntities().forEach(entity => {
      if (!entity || String(entity.type) !== CONFIG.bosses[id].sleeper || entity.isRemoved()) return
      if (Math.abs(entity.getX() - spot.x) < 128 && Math.abs(entity.getZ() - spot.z) < 128) found = entity
    })
    return found
  }

  const build = (server, id) => {
    const boss = CONFIG.bosses[id]
    const level = server.overworld()
    const spot = boss.site
    const home = { x: spot.x, y: 0, z: spot.z, yaw: 0 }
    let altar = null
    if (spot.structure) {
      // A site that stands already (placed, but the ledger was lost) is taken over instead of placed again.
      let sleeper = sleeperNear(level, id, spot)
      if (!sleeper) {
        server.runCommandSilent(`execute in minecraft:overworld run place structure ${spot.structure} ${spot.x} ${spot.y} ${spot.z}`)
        sleeper = sleeperNear(level, id, spot)
      }
      if (!sleeper) return false
      sleeper.addTag(`lb_story_${id}`)
      sleeper.setPersistenceRequired()
      lb.bosses.waiting[id] = sleeper
      home.x = Math.floor(sleeper.getX())
      home.y = Math.floor(sleeper.getY())
      home.z = Math.floor(sleeper.getZ())
      home.yaw = ((Math.round(sleeper.getYaw() / 90) * 90) % 360 + 360) % 360
    } else {
      let marker = String(level.getBlockState(blockPos(spot.x, groundAt(level, spot.x, spot.z), spot.z)).getBlock().getIdLocation())
      home.y = marker === 'minecraft:chiseled_polished_blackstone' ? groundAt(level, spot.x, spot.z) : buildCamp(server, level, spot)
      altar = putAltar(level, spot.x, home.y, spot.z)
    }
    // yaw 0 looks to the south (+z), 90 to the west (-x).
    const ahead = { 0: [0, 1], 90: [-1, 0], 180: [0, -1], 270: [1, 0] }[home.yaw]
    const size = boss.arena
    if (!altar) {
      let x = home.x + ahead[0] * boss.altar
      let z = home.z + ahead[1] * boss.altar
      let y = home.y + 2
      while (y > home.y - 12 && !isGround(level.getBlockState(blockPos(x, y, z)))) y--
      altar = putAltar(level, x, y + 1, z)
    }
    const corner = (along, aside) => [home.x + ahead[0] * along + ahead[1] * aside, home.z + ahead[1] * along + ahead[0] * aside]
    const a = corner(size.front, size.side)
    const b = corner(-size.back, -size.side)
    site(server, id).put('home', pack(['x', 'y', 'z', 'yaw'], [home.x, home.y, home.z, home.yaw]))
    site(server, id).putLong('placed', Date.now())
    setAltar(server, id, altar)
    setArena(server, id, [a[0], home.y - size.down, a[1], b[0], home.y + size.up, b[1]])
    return true
  }

  // Returns the reason why not, or null. "tell" gets the messages that come later.
  const place = (server, id, tell) => {
    const spot = CONFIG.bosses[id].site
    if (site(server, id).contains('placed')) return text('lastbastion.boss.place.already', [nameOf(id), `${spot.x} ${spot.z}`])
    if (jobs[id]) return text('lastbastion.boss.place.busy', [nameOf(id)])
    const level = server.overworld()
    const middle = new $ChunkPos(spot.x >> 4, spot.z >> 4)
    const total = (spot.load * 2 + 1) * (spot.load * 2 + 1)
    const distance = spot.load + 2 // entities are only there in the inner chunks of a ticket
    jobs[id] = { tries: 0 }
    level.getChunkSource().addRegionTicket($TicketType.FORCED, middle, distance, middle)
    const end = message => {
      delete jobs[id]
      level.getChunkSource().removeRegionTicket($TicketType.FORCED, middle, distance, middle)
      tell(message)
    }
    const wait = () => {
      const ready = readyChunks(level, middle, spot.load)
      if (ready < total) {
        if (jobs[id].tries++ > 300) return end(text('lastbastion.boss.place.failed', [nameOf(id)]).red())
        if (jobs[id].tries % 10 === 0) tell(text('lastbastion.boss.place.loading', [nameOf(id), String(ready), String(total)]).gray())
        return server.scheduleInTicks(20, wait)
      }
      try {
        let start = Date.now()
        let done = build(server, id)
        let box = arenaOf(server, id)
        console.info(`Boss site ${id}: ${done ? 'placed' : 'failed'} in ${Date.now() - start} ms`)
        if (!done) return end(text('lastbastion.boss.place.failed', [nameOf(id)]).red())
        end(text('lastbastion.boss.place.done', [nameOf(id), `${box.x1} ${box.y1} ${box.z1} / ${box.x2} ${box.y2} ${box.z2}`]).green())
      } catch (error) {
        console.error(`Boss site ${id} failed: ${error}`)
        end(text('lastbastion.boss.place.failed', [nameOf(id)]).red())
      }
    }
    server.scheduleInTicks(40, wait) // saved entities arrive a little after their chunk
    return null
  }

  // --- relic signs (the pattern of the depot signs) ---
  const signsOf = (server, id) => {
    if (!site(server, id).contains('signs', 9)) site(server, id).put('signs', new $ListTag())
    return site(server, id).getList('signs', 10)
  }
  const firstOf = (server, id) => {
    if (!site(server, id).contains('first', 10)) return null
    const tag = site(server, id).getCompound('first')
    const list = tag.getList('names', 8)
    const names = []
    for (let i = 0; i < list.size(); i++) names.push(String(list.getString(i)))
    return { time: Number(tag.getLong('time')), names: names }
  }
  const pad = value => (value < 10 ? '0' : '') + value
  const dateOf = millis => {
    const date = new Date(millis)
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
  }
  // Two lines of about 15 letters. Who doesn't fit is counted.
  const nameLines = names => {
    const lines = ['', '']
    let line = 0
    let shown = 0
    for (let i = 0; i < names.length; i++) {
      let left = names.length - i - 1
      let room = 16 - (line === 1 && left > 0 ? 4 : 0)
      let next = lines[line] ? `${lines[line]}, ${names[i]}` : names[i]
      if (next.length > room && lines[line]) {
        if (line === 1) break
        line = 1
        i--
        continue
      }
      lines[line] = next
      shown++
    }
    if (shown < names.length) lines[1] += ` +${names.length - shown}`
    return lines
  }
  const signLines = (server, id) => {
    const first = firstOf(server, id)
    const title = text(`lastbastion.boss.${id}.short`).bold()
    if (!first) return [title, Text.of(''), text('lastbastion.boss.sign.alive'), Text.of('')]
    return [title].concat(nameLines(first.names).map(line => Text.of(line))).concat([Text.of(dateOf(first.time))])
  }
  const refreshSigns = server => IDS.forEach(id => {
    const list = signsOf(server, id)
    if (list.size() === 0) return
    const lines = signLines(server, id)
    for (let i = list.size() - 1; i >= 0; i--) {
      let entry = list.getCompound(i)
      let level = lb.levelOf(server, String(entry.getString('dim')))
      let pos = blockPos(entry.getInt('x'), entry.getInt('y'), entry.getInt('z'))
      if (!level || !lb.isLoaded(level, pos)) continue
      let sign = level.getBlockEntity(pos)
      if (!(sign instanceof $SignBlockEntity)) {
        list.remove(i)
        continue
      }
      lb.writeSign(sign, lines)
    }
  })
  // Adds the sign, or takes it back when it is registered already. Returns 'added', 'removed' or 'none'.
  const toggleSign = (server, id, level, pos) => {
    const sign = pos && level.getBlockEntity(pos)
    if (!(sign instanceof $SignBlockEntity)) return 'none'
    const result = { value: 'added' }
    IDS.forEach(other => {
      let list = signsOf(server, other)
      for (let i = list.size() - 1; i >= 0; i--) {
        let entry = list.getCompound(i)
        if (String(entry.getString('dim')) !== lb.levelId(level) || entry.getInt('x') !== pos.getX() || entry.getInt('y') !== pos.getY() || entry.getInt('z') !== pos.getZ()) continue
        list.remove(i)
        if (other === id) result.value = 'removed'
      }
    })
    if (result.value === 'removed') {
      sign.setWaxed(false)
      return 'removed'
    }
    const entry = pack(['x', 'y', 'z'], [pos.getX(), pos.getY(), pos.getZ()])
    entry.putString('dim', lb.levelId(level))
    signsOf(server, id).add(entry)
    refreshSigns(server)
    return 'added'
  }
  const storeFirst = (server, id, names) => {
    const tag = new $Compound()
    const list = new $ListTag()
    names.forEach(name => list.add($StringTag.valueOf(String(name))))
    tag.putLong('time', Date.now())
    tag.put('names', list)
    site(server, id).put('first', tag)
    // The key is turned after this: a broken sign must not stop it.
    try { refreshSigns(server) } catch (error) { console.error(`Relic signs failed: ${error}`) }
  }

  ServerEvents.loaded(event => {
    applyClaims(event.server)
    claimLabyrinth(event.server)
  })
  ServerEvents.tick(event => {
    if (event.server.getTickCount() % (CONFIG.signSeconds * 20) === 0) refreshSigns(event.server)
  })

  lb.sites = {
    IDS: IDS, nameOf: nameOf, site: site, arenaOf: arenaOf, altarOf: altarOf, homeOf: homeOf, isIn: isIn, setArena: setArena, setAltar: setAltar,
    isProtected: isProtected, protectLabyrinth: protectLabyrinth, place: place, toggleSign: toggleSign, firstOf: firstOf, storeFirst: storeFirst, dateOf: dateOf
  }
  lb.bosses = { waiting: {} } // filled by s09_bosses.js. waiting: id => the sleeping boss of the site, if it is loaded
})()
