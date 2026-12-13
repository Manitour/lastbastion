// S07 castle: the server claim around the castle and what Open Parties and Claims can't decide by itself. Numbers: s07_danger_config.js
// priority: 75
// State: server.persistentData.lb.castle = { x1, z1, x2, z2 } in blocks, or { off: true } after /lb castle clear.
(() => {
  const $OpenPac = Java.loadClass('xaero.pac.common.server.api.OpenPACServerAPI')
  const $Owners = Java.loadClass('xaero.pac.common.claims.api.SpecialClaimOwners')
  const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $Compound = Java.loadClass('net.minecraft.nbt.CompoundTag')
  const $RightClickBlock = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$RightClickBlock')
  const $EventPriority = Java.loadClass('net.neoforged.bus.api.EventPriority')
  const $ChestBlock = Java.loadClass('net.minecraft.world.level.block.ChestBlock')
  const $ChestType = Java.loadClass('net.minecraft.world.level.block.state.properties.ChestType')
  const $LecternBlock = Java.loadClass('net.minecraft.world.level.block.LecternBlock')
  const $LecternMenu = Java.loadClass('net.minecraft.world.inventory.LecternMenu')
  const $SimpleMenuProvider = Java.loadClass('net.minecraft.world.SimpleMenuProvider')
  const $SimpleContainer = Java.loadClass('net.minecraft.world.SimpleContainer')
  const $SimpleContainerData = Java.loadClass('net.minecraft.world.inventory.SimpleContainerData')
  const $TableClothBlock = Java.loadClass('com.simibubi.create.content.logistics.tableCloth.TableClothBlock')
  const $InteractionResult = Java.loadClass('net.minecraft.world.InteractionResult')

  const $TagKey = Java.loadClass('net.minecraft.tags.TagKey')
  const $Registries = Java.loadClass('net.minecraft.core.registries.Registries')

  const CONFIG = LB_DANGER.castle
  const CONTAINERS = CONFIG.containers.map(tag => $TagKey.create($Registries.BLOCK, $ResourceLocation.parse(tag)))
  const lb = LB
  const OVERWORLD = $ResourceLocation.parse('minecraft:overworld')

  // An error in a native event stops the whole server, so every handler of S07 runs through this. It does not catch a value that
  // KubeJS can't convert to a Java type (a wrong id for example): build those once at the top, not inside a handler.
  let errors = 0
  const safe = (name, handler) => event => {
    try {
      handler(event)
    } catch (error) {
      if (errors++ < 20) console.error(`S07 ${name} failed: ${error}`)
    }
  }

  // --- area ---
  const toArea = (x1, z1, x2, z2) => ({ x1: Math.min(x1, x2), z1: Math.min(z1, z2), x2: Math.max(x1, x2), z2: Math.max(z1, z2) })
  // The area in whole chunks: { x1, z1, x2, z2 }
  const chunksOf = area => ({ x1: area.x1 >> 4, z1: area.z1 >> 4, x2: area.x2 >> 4, z2: area.z2 >> 4 })
  const countOf = area => {
    const chunks = chunksOf(area)
    return (chunks.x2 - chunks.x1 + 1) * (chunks.z2 - chunks.z1 + 1)
  }

  const readArea = server => {
    const ledger = lb.ledger(server)
    if (ledger.contains('castle', 10)) {
      const stored = ledger.getCompound('castle')
      if (stored.getBoolean('off')) return null
      return toArea(stored.getInt('x1'), stored.getInt('z1'), stored.getInt('x2'), stored.getInt('z2'))
    }
    if (server.isSingleplayer() && !CONFIG.defaultInSingleplayer) return null
    return toArea.apply(null, CONFIG.defaultArea)
  }
  let cached // undefined until the first look after a (re)load of the scripts
  const areaOf = server => {
    if (cached === undefined) cached = readArea(server)
    return cached
  }
  const isInside = (level, pos) => {
    const area = areaOf(level.getServer())
    if (!area || lb.levelId(level) !== 'minecraft:overworld') return false
    const x = pos.getX() >> 4
    const z = pos.getZ() >> 4
    return x >= area.x1 >> 4 && x <= area.x2 >> 4 && z >= area.z1 >> 4 && z <= area.z2 >> 4
  }

  // --- claim ---
  // The castle has its own settings (a sub-config of the server claims), so other server claims of the admins keep theirs.
  const settingsOf = server => {
    const main = $OpenPac.get(server).getPlayerConfigManager().getServerClaimConfig()
    return main.subConfigExists(CONFIG.subConfig) ? main.getSubConfig(CONFIG.subConfig) : main.createSubConfig(CONFIG.subConfig)
  }

  const applyClaim = server => {
    const area = areaOf(server)
    const api = $OpenPac.get(server)
    const claims = api.getServerClaimsManager()
    const settings = settingsOf(server)
    const index = settings.getSubIndex()
    Object.keys(CONFIG.options).forEach(id => {
      let option = api.getPlayerConfigManager().getOptionForId(id)
      let result = option ? String(settings.tryToSet(option, CONFIG.options[id])) : 'unknown option'
      if (result !== 'SUCCESS') console.error(`Castle claim: ${id} was not set (${result})`)
    })

    // Every chunk with the castle's settings belongs to the castle: the ones outside the area are left over from before.
    const chunks = area ? chunksOf(area) : null
    const stale = []
    const dimension = claims.hasPlayerInfo($Owners.SERVER) ? claims.getPlayerInfo($Owners.SERVER).getDimension(OVERWORLD) : null
    if (dimension) {
      dimension.getStream().forEach(list => {
        if (list.getClaimState().getSubConfigIndex() !== index) return
        list.getStream().forEach(pos => {
          if (!chunks || pos.x < chunks.x1 || pos.x > chunks.x2 || pos.z < chunks.z1 || pos.z > chunks.z2) stale.push(pos)
        })
      })
    }
    stale.forEach(pos => claims.unclaim(OVERWORLD, pos.x, pos.z))
    let added = 0
    if (chunks) {
      for (let x = chunks.x1; x <= chunks.x2; x++) {
        for (let z = chunks.z1; z <= chunks.z2; z++) {
          let claim = claims.get(OVERWORLD, x, z)
          if (claim && claim.getPlayerId().equals($Owners.SERVER) && claim.getSubConfigIndex() === index) continue
          claims.claim(OVERWORLD, $Owners.SERVER, index, x, z, false)
          added++
        }
      }
    }
    if (added || stale.length) console.info(`Castle claim: ${added} chunks added, ${stale.length} removed`)
  }

  const store = (server, tag) => {
    lb.ledger(server).put('castle', tag)
    cached = undefined
    applyClaim(server)
  }
  const set = (server, x1, z1, x2, z2) => {
    const area = toArea(x1, z1, x2, z2)
    if (countOf(area) > CONFIG.maxChunks) return false
    const tag = new $Compound()
    Object.keys(area).forEach(key => tag.putInt(key, area[key]))
    store(server, tag)
    return true
  }
  const clear = server => {
    if (!areaOf(server)) return false
    const tag = new $Compound()
    tag.putBoolean('off', true)
    store(server, tag)
    return true
  }

  // --- blocks that need a closer look than the claim can give ---
  const isDepot = (level, pos) => {
    const state = level.getBlockState(pos)
    const halves = [pos]
    if (state.getBlock() instanceof $ChestBlock && state.getValue($ChestBlock.TYPE) !== $ChestType.SINGLE) halves.push(pos.relative($ChestBlock.getConnectedDirection(state)))
    const places = lb.ledger(level.getServer()).getCompound('depot').getList('containers', 10)
    for (let i = 0; i < places.size(); i++) {
      let place = places.getCompound(i)
      if (String(place.getString('dim')) !== lb.levelId(level)) continue
      if (halves.some(half => half.getX() === place.getInt('x') && half.getY() === place.getInt('y') && half.getZ() === place.getInt('z'))) return true
    }
    return false
  }

  const ACCESS = 'hasChunkAccess(xaero.pac.common.server.player.config.api.v2.IPlayerConfigAPI,net.minecraft.world.entity.Entity)'
  // The admin mode of Open Parties and Claims gives full access, also here.
  const hasAccess = (server, player) => $OpenPac.get(server).getChunkProtection()[ACCESS](settingsOf(server), player)

  const deny = (event, player, key) => {
    event.setCancellationResult($InteractionResult.FAIL)
    event.setCanceled(true)
    player.displayClientMessage(lb.text(key).red(), true)
  }

  // Readers get a copy of the book, so nobody can take the real one.
  const readLectern = (event, player, lectern) => {
    event.setCancellationResult($InteractionResult.SUCCESS)
    event.setCanceled(true)
    player.openMenu(new $SimpleMenuProvider((id, inventory, reader) => new $LecternMenu(id, new $SimpleContainer(lectern.getBook().copy()), new $SimpleContainerData(1)), lectern.getDisplayName()))
  }

  // Runs after Open Parties and Claims and only sees what it allowed.
  NativeEvents.onEvent($EventPriority.HIGHEST, $RightClickBlock, safe('castle blocks', event => {
    const level = event.getLevel()
    if (level.isClientSide()) return
    const pos = event.getPos()
    if (!isInside(level, pos)) return
    const player = event.getEntity()
    const state = level.getBlockState(pos)
    const container = CONTAINERS.some(tag => state['is(net.minecraft.tags.TagKey)'](tag))
    const lectern = state.getBlock() instanceof $LecternBlock
    const cloth = state.getBlock() instanceof $TableClothBlock
    const banned = CONFIG.bannedItems.indexOf(String(event.getItemStack().getId())) >= 0
    if (!container && !lectern && !banned && !cloth) return
    if (hasAccess(level.getServer(), player)) return
    const entity = level.getBlockEntity(pos)
    if (banned) deny(event, player, 'lastbastion.castle.denied')
    else if (container) {
      if (!isDepot(level, pos)) deny(event, player, 'lastbastion.castle.closed')
    } else if (lectern) {
      if (state.getValue($LecternBlock.HAS_BOOK)) readLectern(event, player, entity)
      else deny(event, player, 'lastbastion.castle.denied')
    } else if (!entity || !entity.isShop()) deny(event, player, 'lastbastion.castle.closed')
  }))

  ServerEvents.loaded(event => {
    cached = undefined
    applyClaim(event.server)
  })

  lb.castle = { areaOf: areaOf, countOf: countOf, chunksOf: chunksOf, isInside: isInside, set: set, clear: clear }
  lb.safe = safe
})()
