// S06 depot: registered containers give the goods the open ring still needs to the war ledger, registered signs show the counters
// priority: 80
// Hoppers, funnels and trains only have to fill the container. Only containers in loaded chunks are emptied.
(() => {
  const $ItemHandlers = Java.loadClass('net.neoforged.neoforge.capabilities.Capabilities$ItemHandler')
  const $SignBlockEntity = Java.loadClass('net.minecraft.world.level.block.entity.SignBlockEntity')
  const $ChestBlock = Java.loadClass('net.minecraft.world.level.block.ChestBlock')
  const $ChestType = Java.loadClass('net.minecraft.world.level.block.state.properties.ChestType')
  const $ListTag = Java.loadClass('net.minecraft.nbt.ListTag')
  const $Compound = Java.loadClass('net.minecraft.nbt.CompoundTag')
  const $Pos = Java.loadClass('net.minecraft.core.BlockPos')

  const CONFIG = LB_CONFIG
  const lb = LB

  // --- goods ---
  const harmful = instance => String(instance.getEffect().value().getCategory()) === 'HARMFUL'

  const isFood = stack => {
    if (!stack.has('minecraft:food')) return false // a lunch basket shows the food inside it
    const food = stack.getFoodProperties(null)
    if (!food || food.nutrition() < CONFIG.minFood) return false
    let good = true
    food.effects().forEach(entry => { if (harmful(entry.effect())) good = false })
    // A suspicious stew hides its effects in its own component.
    const stew = stack.get('minecraft:suspicious_stew_effects')
    if (stew) stew.effects().forEach(entry => { if (harmful(entry.createEffectInstance())) good = false })
    return good
  }

  // Name of the good this item counts as, or null.
  const goodOf = stack => {
    if (stack.isEmpty()) return null
    const id = String(stack.getId())
    const found = Object.keys(CONFIG.goods).find(good => CONFIG.goods[good].indexOf(id) >= 0)
    return found || (isFood(stack) ? 'food' : null)
  }

  const needed = server => {
    const ring = lb.openRingOf(server)
    if (lb.isTurned(server, ring, 'civilians')) return {}
    const have = lb.counters(server, ring)
    const out = {}
    Object.keys(lb.goals(ring)).forEach(good => {
      let missing = lb.goals(ring)[good] - have[good]
      if (missing > 0) out[good] = missing
    })
    return out
  }

  // Books goods for the open ring. The last delivery turns the civilians' key.
  // taken: what came out of which container, { 'dim x y z': { good: count } } (s11_income.js pays the players who put it there)
  const deliver = (server, goods, taken) => {
    const ring = lb.openRingOf(server)
    const data = lb.ringData(server, ring)
    const stored = lb.child(data, 'depot')
    const missing = needed(server)
    const delivered = {}
    Object.keys(goods).forEach(good => {
      let amount = Math.min(goods[good], missing[good] || 0)
      if (!(amount > 0)) return
      stored.putInt(good, stored.getInt(good) + amount)
      delivered[good] = amount
    })
    if (Object.keys(delivered).length === 0) return delivered

    const percent = lb.percent(server, ring)
    const full = Object.keys(needed(server)).length === 0
    const steps = CONFIG.announceAt.filter(step => percent >= step && step > data.getInt('announced'))
    if (steps.length > 0) {
      let step = Math.max.apply(null, steps)
      data.putInt('announced', step)
      lb.tellAll(server, (full ? lb.text('lastbastion.depot.full', [String(ring)]) : lb.text('lastbastion.depot.progress', [String(ring), String(step)])).green())
    }
    lb.fireDepotBatch({
      server: server, ring: ring, delivered: delivered, taken: taken || {}, counters: lb.counters(server, ring), goals: lb.goals(ring), percent: percent, full: full
    })
    if (full) lb.turnKey(server, ring, 'civilians', '')
    refreshSigns(server)
    return delivered
  }

  const reset = server => {
    const ring = lb.openRingOf(server)
    lb.ringData(server, ring).remove('depot')
    lb.ringData(server, ring).remove('announced')
    lb.turnKeyBack(server, ring, 'civilians')
    refreshSigns(server)
    return ring
  }

  // --- registered places: 'containers' and 'signs' ---
  const places = (server, kind) => {
    const depot = lb.child(lb.ledger(server), 'depot')
    if (!depot.contains(kind, 9)) depot.put(kind, new $ListTag())
    return depot.getList(kind, 10)
  }
  const levelOf = (server, place) => lb.levelOf(server, String(place.getString('dim')))
  const posOf = place => new $Pos(place.getInt('x'), place.getInt('y'), place.getInt('z'))
  const keyOf = place => `${place.getString('dim')} ${place.getInt('x')} ${place.getInt('y')} ${place.getInt('z')}`
  const handlerAt = (level, pos) => level.getCapability($ItemHandlers.BLOCK, pos, null)
  const signAt = (level, pos) => {
    const entity = level.getBlockEntity(pos)
    return entity instanceof $SignBlockEntity ? entity : null
  }

  // The other half of a double chest is the same container.
  const halves = (level, pos) => {
    const state = level.getBlockState(pos)
    if (!(state.getBlock() instanceof $ChestBlock) || state.getValue($ChestBlock.TYPE) === $ChestType.SINGLE) return [pos]
    return [pos, pos.relative($ChestBlock.getConnectedDirection(state))]
  }

  // Adds the place, or removes it when it is registered already. Returns 'added', 'removed' or 'none'.
  const toggle = (server, kind, level, pos) => {
    if (!pos || !(kind === 'signs' ? signAt(level, pos) : handlerAt(level, pos))) return 'none'
    const list = places(server, kind)
    const same = kind === 'signs' ? [pos] : halves(level, pos)
    for (let i = list.size() - 1; i >= 0; i--) {
      let place = list.getCompound(i)
      if (String(place.getString('dim')) !== lb.levelId(level)) continue
      let registered = posOf(place)
      if (!same.some(half => half.equals(registered))) continue
      list.remove(i)
      if (kind === 'signs') signAt(level, pos).setWaxed(false)
      return 'removed'
    }
    const place = new $Compound()
    place.putString('dim', lb.levelId(level))
    place.putInt('x', pos.getX())
    place.putInt('y', pos.getY())
    place.putInt('z', pos.getZ())
    list.add(place)
    refreshSigns(server)
    return 'added'
  }

  // Calls back for every loaded place. A place whose block is gone leaves the ledger.
  const eachLoaded = (server, kind, callback) => {
    const list = places(server, kind)
    for (let i = list.size() - 1; i >= 0; i--) {
      let place = list.getCompound(i)
      let level = levelOf(server, place)
      let pos = posOf(place)
      if (!level || !lb.isLoaded(level, pos)) continue
      let target = kind === 'signs' ? signAt(level, pos) : handlerAt(level, pos)
      if (target) {
        callback(target, keyOf(place))
        continue
      }
      list.remove(i)
      let message = lb.text(kind === 'signs' ? 'lastbastion.depot.sign.gone' : 'lastbastion.depot.container.gone', [`${pos.getX()} ${pos.getY()} ${pos.getZ()}`]).red()
      server.sendSystemMessage(message)
      server.playerList.players.forEach(player => { if (player.hasPermissions(2)) player.sendSystemMessage(message) })
    }
  }

  // --- signs ---
  const signLines = server => {
    const ring = lb.openRingOf(server)
    const lines = [lb.text('lastbastion.depot.sign.title', [String(ring)])]
    const names = Object.keys(lb.goals(ring))
    const have = lb.counters(server, ring)
    names.slice(0, 2).forEach(good => {
      lines.push(Text.of('').append(lb.text(`lastbastion.good.${good}.sign`)).append(` ${have[good]}/${lb.goals(ring)[good]}`))
    })
    if (names.length === 0) lines.push(lb.text('lastbastion.depot.sign.nothing'), lb.text('lastbastion.depot.sign.chapter_2.a'), lb.text('lastbastion.depot.sign.chapter_2.b'))
    else if (lb.isTurned(server, ring, 'civilians')) lines.push(lb.text('lastbastion.depot.sign.full'))
    else lines.push(lb.text('lastbastion.depot.sign.percent', [String(lb.percent(server, ring))]))
    while (lines.length < 4) lines.push(Text.of(''))
    return lines
  }

  const refreshSigns = server => {
    const lines = signLines(server)
    eachLoaded(server, 'signs', sign => lb.writeSign(sign, lines))
  }

  // --- collecting ---
  const collect = server => {
    const missing = needed(server)
    if (Object.keys(missing).length === 0) return
    const taken = {}
    const takenAt = {}
    const empty = (handler, slot, here) => {
      const good = goodOf(handler.getStackInSlot(slot))
      while (good && missing[good] > 0) {
        let got = Number(handler.extractItem(slot, missing[good], false).getCount())
        if (got <= 0) return
        missing[good] -= got
        taken[good] = (taken[good] || 0) + got
        here[good] = (here[good] || 0) + got
      }
    }
    // What is taken must be booked, whatever a modded item or container does.
    try {
      eachLoaded(server, 'containers', (handler, key) => {
        if (!takenAt[key]) takenAt[key] = {}
        for (let slot = 0; slot < handler.getSlots(); slot++) {
          try { empty(handler, slot, takenAt[key]) } catch (error) { console.error(`Depot: slot ${slot} failed: ${error}`) }
        }
      })
    } finally {
      deliver(server, taken, takenAt)
    }
  }

  ServerEvents.tick(event => {
    if (event.server.getTickCount() % (CONFIG.depotSeconds * 20) !== 0) return
    collect(event.server)
    refreshSigns(event.server)
  })

  lb.refreshSigns = refreshSigns
  lb.depot = {
    deliver: deliver, reset: reset, toggle: toggle, goodOf: goodOf, keyOf: keyOf, count: (server, kind) => places(server, kind).size(),
    // The registered containers, read only ({ dim, x, y, z }): the castle and the income script ask here, they never read lb.depot themselves.
    containers: server => lb.ledger(server).getCompound('depot').getList('containers', 10)
  }
})()
