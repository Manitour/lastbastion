// S07 castle: the server claim around the castle and what Open Parties and Claims can't decide by itself. Numbers: s07_danger_config.js
// priority: 75
// State: server.persistentData.lb.castle = { x1, z1, x2, z2 } in blocks, or { off: true } after /lb castle clear.
(() => {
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
  const $ContainerClose = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerContainerEvent$Close')
  const $ItemToss = Java.loadClass('net.neoforged.neoforge.event.entity.item.ItemTossEvent')
  const $AnvilRepair = Java.loadClass('net.neoforged.neoforge.event.entity.player.AnvilRepairEvent')
  const $DataComponents = Java.loadClass('net.minecraft.core.component.DataComponents')
  const $CustomData = Java.loadClass('net.minecraft.world.item.component.CustomData')

  const $TagKey = Java.loadClass('net.minecraft.tags.TagKey')
  const $Registries = Java.loadClass('net.minecraft.core.registries.Registries')

  const CONFIG = LB_DANGER.castle
  const tagsOf = (registry, names) => names.map(name => $TagKey.create(registry, $ResourceLocation.parse(name)))
  const CONTAINERS = tagsOf($Registries.BLOCK, CONFIG.containers)
  const OPEN_CONTAINERS = tagsOf($Registries.BLOCK, CONFIG.openContainers)
  const BANNED = tagsOf($Registries.ITEM, CONFIG.bannedItems)
  const lb = LB

  const safe = lb.safe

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
      let stored = ledger.getCompound('castle')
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
  // It takes over chunks of other server claims, and every chunk with its settings outside the area is left over from before.
  const applyClaim = server => {
    const area = areaOf(server)
    lb.claims.apply(server, CONFIG.subConfig, CONFIG.options, area ? [area] : [], true)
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
    const places = lb.depot.containers(level.getServer())
    for (let i = 0; i < places.size(); i++) {
      let place = places.getCompound(i)
      if (String(place.getString('dim')) !== lb.levelId(level)) continue
      if (halves.some(half => half.getX() === place.getInt('x') && half.getY() === place.getInt('y') && half.getZ() === place.getInt('z'))) return true
    }
    return false
  }

  // The admin mode of Open Parties and Claims gives full access, also here.
  const hasAccess = (server, player) => lb.claims.hasAccess(server, CONFIG.subConfig, player)

  const deny = (event, player, key) => {
    event.setCancellationResult($InteractionResult.FAIL)
    event.setCanceled(true)
    player.displayClientMessage(lb.text(key).red(), true)
  }

  // Readers get a marked copy of the book, so nobody can take the real one. "Take Book" gives them the copy: it goes when they close the lectern.
  // Only for plain books: spell books and albums can lie on a lectern too.
  const COPY = 'lb_lectern_copy'
  const READABLE = ['minecraft:written_book', 'minecraft:writable_book']
  const readLectern = (event, player, lectern) => {
    const book = lectern.getBook().copy()
    if (READABLE.indexOf(String(book.getId())) < 0) return deny(event, player, 'lastbastion.castle.denied')
    const mark = new $Compound()
    mark.putBoolean(COPY, true)
    $CustomData.set($DataComponents.CUSTOM_DATA, book, mark)
    event.setCancellationResult($InteractionResult.SUCCESS)
    event.setCanceled(true)
    player.openMenu(new $SimpleMenuProvider((id, inventory, reader) => new $LecternMenu(id, new $SimpleContainer(book), new $SimpleContainerData(1)), lectern.getDisplayName()))
  }
  const isCopy = stack => {
    const data = stack.get($DataComponents.CUSTOM_DATA)
    return !!data && data.contains(COPY)
  }
  const dropCopies = player => {
    const inventory = player.getInventory()
    for (let i = 0; i < inventory.getContainerSize(); i++) {
      if (isCopy(inventory.getItem(i))) inventory.removeItemNoUpdate(i)
    }
  }
  NativeEvents.onEvent($ContainerClose, safe('lectern copy', event => {
    if (event.getContainer() instanceof $LecternMenu) dropCopies(event.getEntity())
  }))
  // Leaving the game with the lectern open saves the copy before the menu closes; a full inventory throws it on the ground.
  PlayerEvents.loggedIn(event => dropCopies(event.player))
  NativeEvents.onEvent($ItemToss, safe('lectern copy', event => {
    if (isCopy(event.getEntity().getItem())) event.setCanceled(true)
  }))

  // Everybody uses the anvils of the castle, and only an admin could replace a broken one.
  NativeEvents.onEvent($AnvilRepair, safe('castle anvil', event => {
    const player = event.getEntity()
    if (!player.level.isClientSide() && isInside(player.level, player.blockPosition())) event.setBreakChance(0)
  }))

  // Runs after Open Parties and Claims and only sees what it allowed.
  NativeEvents.onEvent($EventPriority.HIGHEST, $RightClickBlock, safe('castle blocks', event => {
    const level = event.getLevel()
    if (level.isClientSide()) return
    const pos = event.getPos()
    if (!isInside(level, pos)) return
    const player = event.getEntity()
    const state = level.getBlockState(pos)
    const hasTag = tag => state['is(net.minecraft.tags.TagKey)'](tag)
    const container = CONTAINERS.some(hasTag) && !OPEN_CONTAINERS.some(hasTag)
    const lectern = state.getBlock() instanceof $LecternBlock
    const cloth = state.getBlock() instanceof $TableClothBlock
    const banned = BANNED.some(tag => event.getItemStack()['is(net.minecraft.tags.TagKey)'](tag))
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
})()
