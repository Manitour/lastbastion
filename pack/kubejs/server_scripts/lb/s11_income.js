// S11 income: copper crowns for deliveries to the depot and from hostile mobs in the outer rings. Numbers: s11_coins_config.js
// priority: 37
// State: server.persistentData.lb.players.<player uuid>.unpaid.<good> = delivered goods that are not paid yet (before version 2: lb.coins.<uuid>),
// lb.players.<player uuid>.drops = { day, copper }: coins from mobs on that day (days since 1970, server time zone).
// Quest hooks: the advancements lastbastion:depot_food and lastbastion:depot_alloy come with the first paid batch of that good.
(() => {
  const $Open = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerContainerEvent$Open')
  const $Close = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerContainerEvent$Close')
  const $ItemToss = Java.loadClass('net.neoforged.neoforge.event.entity.item.ItemTossEvent')
  const $LivingDrops = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDropsEvent')
  const $CompoundContainer = Java.loadClass('net.minecraft.world.CompoundContainer')
  const $Inventory = Java.loadClass('net.minecraft.world.entity.player.Inventory')
  const $ItemEntity = Java.loadClass('net.minecraft.world.entity.item.ItemEntity')
  const $ServerPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')
  const $FakePlayer = Java.loadClass('net.neoforged.neoforge.common.util.FakePlayer')
  const $Mob = Java.loadClass('net.minecraft.world.entity.Mob')
  const $Pos = Java.loadClass('net.minecraft.core.BlockPos')
  const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')

  const CONFIG = LB_COINS
  const DEPOT = CONFIG.depot
  const MOBS = CONFIG.mobs
  const lb = LB
  const GOODS = Object.keys(DEPOT.batch)
  const FIRST_PAY = { food: $ResourceLocation.parse('lastbastion:depot_food'), andesite_alloy: $ResourceLocation.parse('lastbastion:depot_alloy') }

  // --- depot ---
  // The depot only knows what came out of its chests, not who put it in (funnels and trains fill them too). So while players have a
  // depot chest open, this compares what left their inventories with what the chest gained (plus what the depot took out of it meanwhile).
  // Goods that went elsewhere (a lunch basket, a shulker box, lava) earn nothing. The next batch pays the credits, never more than it took.
  const open = {}   // uuid => { player, menu, place: 'dim x y z', had: { good: count } } (inventory)
  const chests = {} // place => { good: count } in that chest when its visitors were last settled
  const given = {}  // uuid => { good: count } since the last batch. Below zero: he took goods out of a chest

  const uuidOf = player => String(player.getUuid())
  const countGoods = (stacks, out) => stacks.forEach(stack => {
    const good = lb.depot.goodOf(stack)
    if (good) out[good] = (out[good] || 0) + stack.getCount()
  })
  const inventoryOf = (player, menu) => {
    const stacks = [menu.getCarried()]
    const inventory = player.getInventory()
    for (let i = 0; i < inventory.getContainerSize(); i++) stacks.push(inventory.getItem(i))
    const out = {}
    countGoods(stacks, out)
    return out
  }
  const chestOf = menu => {
    const stacks = []
    for (let i = 0; i < menu.slots.size(); i++) {
      let slot = menu.slots.get(i)
      if (!(slot.container instanceof $Inventory)) stacks.push(slot.getItem())
    }
    const out = {}
    countGoods(stacks, out)
    return out
  }

  // The registered depot container this menu shows ('dim x y z'), or null
  const placeOf = (player, menu) => {
    if (menu.slots.size() === 0) return null
    const box = menu.slots.get(0).container
    const level = player.serverLevel()
    const places = lb.depot.containers(player.server)
    for (let i = 0; i < places.size(); i++) {
      let place = places.getCompound(i)
      let pos = new $Pos(place.getInt('x'), place.getInt('y'), place.getInt('z'))
      if (String(place.getString('dim')) !== lb.levelId(level) || !lb.isLoaded(level, pos)) continue
      let entity = level.getBlockEntity(pos)
      if (entity && (box === entity || (box instanceof $CompoundContainer && box.contains(entity)))) return lb.depot.keyOf(place)
    }
    return null
  }

  // Settles everybody who has this chest open. taken: what the depot took out of it since then.
  const settle = (place, taken) => {
    const visitors = Object.keys(open).filter(uuid => open[uuid].place === place)
    if (visitors.length === 0) {
      delete chests[place]
      return
    }
    const chest = chestOf(open[visitors[0]].menu)
    const before = chests[place] || {}
    const now = {}
    visitors.forEach(uuid => { now[uuid] = inventoryOf(open[uuid].player, open[uuid].menu) })
    GOODS.forEach(good => {
      let gained = (chest[good] || 0) - (before[good] || 0) + ((taken && taken[good]) || 0)
      let put = 0
      visitors.forEach(uuid => { put += Math.max(0, (open[uuid].had[good] || 0) - (now[uuid][good] || 0)) })
      // Who put goods in shares what the chest really gained; who took goods out owes them.
      let part = put > 0 ? Math.max(0, Math.min(1, gained / put)) : 0
      visitors.forEach(uuid => {
        let lost = (open[uuid].had[good] || 0) - (now[uuid][good] || 0)
        let credit = lost > 0 ? Math.floor(lost * part) : lost
        if (credit === 0) return
        if (!given[uuid]) given[uuid] = {}
        given[uuid][good] = (given[uuid][good] || 0) + credit
      })
    })
    visitors.forEach(uuid => { open[uuid].had = now[uuid] })
    chests[place] = chest
  }
  // dead: the dead lose their things, they don't deliver them
  const leave = (uuid, dead) => {
    const visit = open[uuid]
    if (!visit) return
    if (dead) delete open[uuid]
    settle(visit.place)
    delete open[uuid]
    if (!Object.keys(open).some(other => open[other].place === visit.place)) delete chests[visit.place]
  }

  NativeEvents.onEvent($Open, lb.safe('depot visit', event => {
    const player = event.getEntity()
    if (!(player instanceof $ServerPlayer)) return
    const menu = event.getContainer()
    const uuid = uuidOf(player)
    if (open[uuid]) leave(uuid, !player.isAlive())
    const place = placeOf(player, menu)
    if (!place) return
    if (chests[place]) settle(place) // the others first, so the new visitor starts from what is in the chest now
    else chests[place] = chestOf(menu)
    open[uuid] = { player: player, menu: menu, place: place, had: inventoryOf(player, menu) }
  }))
  NativeEvents.onEvent($Close, lb.safe('depot visit', event => leave(uuidOf(event.getEntity()), !event.getEntity().isAlive())))
  // Leaving the game closes the chest only after the player is removed.
  PlayerEvents.loggedOut(event => lb.safe('depot visit', player => leave(uuidOf(player), !player.isAlive()))(event.player))
  // Goods thrown on the ground are not delivered.
  NativeEvents.onEvent($ItemToss, lb.safe('depot visit', event => {
    const visit = open[uuidOf(event.getPlayer())]
    if (!visit) return
    const stack = event.getEntity().getItem()
    const good = lb.depot.goodOf(stack)
    if (good) visit.had[good] = (visit.had[good] || 0) - stack.getCount()
  }))

  // Delivered goods of one player that are not paid yet: good => count
  const unpaidOf = (server, uuid) => lb.child(lb.record(server, uuid), 'unpaid')
  const pay = (server, uuid, unpaid) => {
    const player = server.playerList.getPlayer(uuid)
    if (!player || !player.isAlive()) return // gets it with his next delivery
    let copper = 0
    GOODS.forEach(good => {
      let batches = Math.floor(unpaid.getInt(good) / DEPOT.batch[good])
      if (batches <= 0) return
      copper += batches * DEPOT.copperPerBatch
      unpaid.putInt(good, unpaid.getInt(good) - batches * DEPOT.batch[good])
      if (FIRST_PAY[good]) lb.advancement(player, FIRST_PAY[good], true) // quest hooks (FTB Quests)
    })
    if (copper > 0) {
      lb.coins.give(player, 0, copper)
      player.sendSystemMessage(lb.text('lastbastion.coins.paid', [String(copper), lb.coins.nameOf(0)]).gold())
      return
    }
    const next = GOODS.filter(good => unpaid.getInt(good) > 0)
      .map(good => lb.text('lastbastion.coins.next', [String(unpaid.getInt(good)), String(DEPOT.batch[good]), lb.text(`lastbastion.good.${good}`)]))
    if (next.length > 0) player.displayClientMessage(next[0].yellow(), true)
  }

  lb.onDepotBatch(batch => {
    const places = {}
    Object.keys(open).forEach(uuid => { places[open[uuid].place] = true })
    Object.keys(places).forEach(place => settle(place, batch.taken[place]))
    Object.keys(open).forEach(uuid => {
      let player = open[uuid].player
      if (!player.isAlive() || player.hasDisconnected()) leave(uuid, true)
    })
    // More credit than goods (two players at one chest): everybody gets his part.
    const paid = {}
    Object.keys(batch.delivered).forEach(good => {
      if (!DEPOT.batch[good]) return
      let owed = Object.keys(given).filter(uuid => (given[uuid][good] || 0) > 0)
      let total = 0
      owed.forEach(uuid => { total += given[uuid][good] })
      let part = Math.min(1, batch.delivered[good] / Math.max(1, total))
      owed.forEach(uuid => {
        let share = Math.floor(given[uuid][good] * part)
        given[uuid][good] = 0
        if (share <= 0) return
        let unpaid = unpaidOf(batch.server, uuid)
        unpaid.putInt(good, unpaid.getInt(good) + share)
        paid[uuid] = unpaid
      })
    })
    Object.keys(paid).forEach(uuid => pay(batch.server, uuid, paid[uuid]))
  })

  // --- mobs ---
  const ringOf = mob => {
    const distance = Math.max(Math.abs(mob.getX()), Math.abs(mob.getZ())) * mob.level.dimensionType().coordinateScale()
    const index = LB_CONFIG.rings.findIndex(ring => distance <= ring.border)
    return index + 1 // 0 = outside every ring
  }
  const today = () => {
    const now = new Date()
    return Math.floor((now.getTime() - now.getTimezoneOffset() * 60000) / 86400000)
  }
  // How many of these coins the player may still find today (a mob farm earns no more than a day of hunting).
  const allowed = (player, count) => {
    const drops = lb.child(lb.record(player.server, player.getUuid()), 'drops')
    const day = today()
    if (Number(drops.getInt('day')) !== day) {
      drops.putInt('day', day)
      drops.putInt('copper', 0)
    }
    const found = Math.min(count, MOBS.dailyCap - Number(drops.getInt('copper')))
    if (found > 0) drops.putInt('copper', Number(drops.getInt('copper')) + found)
    return found
  }

  NativeEvents.onEvent($LivingDrops, lb.safe('coin drop', event => {
    const mob = event.getEntity()
    if (!(mob instanceof $Mob)) return
    const killer = event.getSource().getActual()
    if (!(killer instanceof $ServerPlayer) || killer instanceof $FakePlayer) return
    const drop = MOBS.rings[ringOf(mob)]
    if (!drop || Math.random() >= drop.chance) return
    if (lb.danger.kindOf(mob) !== lb.danger.HOSTILE || MOBS.spawnTypes.indexOf(String(mob.getSpawnType())) < 0 || mob.getTags().contains(MOBS.notTagged)) return
    if (mob.getCurrentRaid && mob.getCurrentRaid()) return // raids can be farmed
    const count = allowed(killer, drop.min + Math.floor(Math.random() * (drop.max - drop.min + 1)))
    if (count > 0) event.getDrops().add(new $ItemEntity(mob.level, mob.getX(), mob.getY(), mob.getZ(), Item.of(CONFIG.coins[0], count)))
  }))

  lb.income = {
    unpaidOf: unpaidOf,
    // for tests and admins: what the depot visits know right now
    debug: () => JSON.stringify({ open: Object.keys(open).map(uuid => `${open[uuid].place} ${JSON.stringify(open[uuid].had)}`), chests: chests, given: given })
  }
})()
