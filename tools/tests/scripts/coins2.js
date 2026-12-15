// S11 depot, castle and shop tests (from S11 part 1)
// priority: -6
;(() => {
  const $Hand = Java.loadClass('net.minecraft.world.InteractionHand')
  const $Pos = Java.loadClass('net.minecraft.core.BlockPos')
  const $AABB = Java.loadClass('net.minecraft.world.phys.AABB')
  const $Type = Java.loadClass('net.minecraft.world.entity.EntityType')
  const $Spawn = Java.loadClass('net.minecraft.world.entity.MobSpawnType')
  const $Click = Java.loadClass('net.minecraft.world.inventory.ClickType')
  const $Drops = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDropsEvent')
  const $Prio = Java.loadClass('net.neoforged.bus.api.EventPriority')
  const $Hooks = Java.loadClass('net.neoforged.neoforge.common.CommonHooks')
  const $Vec3 = Java.loadClass('net.minecraft.world.phys.Vec3')
  const log = T.log
  const wrap = found => Object.keys(found).forEach(name => { T.tests[name] = s => [[1, () => found[name](s)]] })
  const P = () => T.players['LBCoin']
  const item = (id, n) => Item.of(id, n || 1)
  let coins = 0, dropped = 0, notes = {}
  NativeEvents.onEvent($Prio.LOWEST, $Drops, e => { e.getDrops().forEach(d => { if (String(d.getItem().getId()).indexOf('lastbastion:') === 0) { coins += d.getItem().getCount(); dropped++; let c = d.getItem().getCount(); notes[c] = (notes[c] || 0) + 1 } }) })
  const kills = (s, label, x, z, type, n, mob) => {
    coins = 0; dropped = 0; notes = {}; let spawned = 0
    const l = s.overworld(); const src = P().damageSources().playerAttack(P())
    for (let i = 0; i < n; i++) { let m = $Type[mob || 'ZOMBIE']['spawn(net.minecraft.server.level.ServerLevel,net.minecraft.core.BlockPos,net.minecraft.world.entity.MobSpawnType)'](l, new $Pos(x, 250, z), $Spawn[type]); if (!m) continue; spawned++; m.hurt(src, 100000) }
    log(`${label} ${type}: killed ${spawned}, drops ${dropped} (${(dropped * 100 / Math.max(1, spawned)).toFixed(1)} %), coins ${coins} ${JSON.stringify(notes)}`)
    s.runCommandSilent('kill @e[type=item]'); s.runCommandSilent('kill @e[type=experience_orb]')
  }
  const X = 8, Y = 200, Z = -8
  const box = s => s.overworld().getBlockEntity(new $Pos(X, Y, Z))
  const open = (s, p) => { T.click(p, X, Y, Z, 'UP'); return String(p.containerMenu).indexOf('ChestMenu') >= 0 }
  const move = (p, slot) => p.containerMenu.clicked(slot, 0, $Click.QUICK_MOVE, p)
  const clear = p => p.getInventory().clearContent()
  const put = (p, i, st) => p.getInventory().setItem(i, st)
  const state = (s, p) => `${T.inv(p)} | unpaid ${LB.income.unpaidOf(s, p.getUuid())} | depot ${JSON.stringify(LB.counters(s, LB.openRingOf(s)))} | chest ${box(s) ? Array.from({ length: 27 }, (_, i) => box(s).getItem(i)).filter(a => !a.isEmpty()).map(a => a.getCount() + 'x' + a.getId()).join(',') : '-'}`
  wrap({
    force: s => { s.runCommandSilent('forceload add 6000 6000'); s.runCommandSilent('forceload add 12000 0'); s.runCommandSilent('forceload add 2000 2000') },
    mobs: s => { kills(s, 'ring1', 2000, 2000, 'NATURAL', 300); kills(s, 'ring2', 6000, 6000, 'NATURAL', 500); kills(s, 'ring3', 12000, 0, 'NATURAL', 500) },
    mobs2: s => { kills(s, 'ring3', 12000, 0, 'SPAWNER', 300); kills(s, 'ring3', 12000, 0, 'MOB_SUMMONED', 300); kills(s, 'ring3', 12000, 0, 'SPAWN_EGG', 500); kills(s, 'ring3 cow', 12000, 0, 'NATURAL', 200, 'COW') },
    depotsetup: s => { const p = P(); p.teleportTo(X + 0.5, Y, Z + 2.5); s.runCommandSilent(`fill ${X - 4} ${Y - 1} ${Z - 4} ${X + 12} ${Y - 1} ${Z + 6} stone`); s.runCommandSilent(`setblock ${X} ${Y} ${Z} chest`); log(LB.depot.toggle(s, 'containers', s.overworld(), new $Pos(X, Y, Z)) + ' ' + LB.castle.isInside(s.overworld(), new $Pos(X, Y, Z))) },
    depot: s => { const p = P(); clear(p); T.run(s, 'depot', [
      [1, () => { put(p, 0, item('minecraft:bread', 64)); put(p, 1, item('minecraft:bread', 10)); log('open ' + open(s, p)); move(p, 54); move(p, 55); p.doCloseContainer(); log('put 74: ' + state(s, p)) }],
      [110, () => log('after batch: ' + state(s, p))],
      [110, () => log('once only: ' + state(s, p))],
      [1, () => { clear(p); box(s).setItem(0, item('minecraft:bread', 64)); log('funnel 64') }],
      [110, () => log('funnel, nothing: ' + state(s, p))],
      [1, () => { clear(p); put(p, 0, item('create:andesite_alloy', 40)); box(s).setItem(5, item('minecraft:bread', 30)); open(s, p); move(p, 54); log('alloy 40 + 30 bread from a train, chest stays open') }],
      [110, () => { log('open while batch: ' + state(s, p)); p.doCloseContainer() }],
      [110, () => { clear(p); put(p, 0, item('minecraft:bread', 64)); open(s, p); p.containerMenu.clicked(54, 1, $Click.THROW, p); box(s).setItem(5, item('minecraft:bread', 64)); p.doCloseContainer(); log('threw 64 on the ground, train brings 64: ' + T.inv(p)) }],
      [110, () => { log('nothing for thrown: ' + state(s, p)); s.runCommandSilent('kill @e[type=item]') }],
      [1, () => { clear(p); box(s).setItem(5, item('minecraft:bread', 64)); open(s, p); move(p, 5); p.doCloseContainer(); log('took: ' + T.inv(p)); open(s, p); move(p, 54); p.doCloseContainer() }],
      [110, () => log('taken and put back, nothing: ' + state(s, p))]
    ]) },
    castle: s => { const p = P(); clear(p); p.setItemInHand($Hand.MAIN_HAND, item('lastbastion:copper_crown', 10)); const r = String(p.gameMode.useItem(p, p.serverLevel(), p.getMainHandItem(), $Hand.MAIN_HAND)); log(`coin in castle ${T.where(p)} inside=${LB.castle.isInside(p.serverLevel(), p.blockPosition())}: ${r} ${T.inv(p)}`)
      const id = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries').ITEM.keySet(); const names = []; id.forEach(k => { if (/create:.*package/.test(String(k))) names.push(String(k)) }); log('packages ' + names.join(',')) }
  })
  // --- shop ---
  const $BE = Java.loadClass('com.simibubi.create.content.logistics.redstoneRequester.AutoRequestData')
  const $Order = Java.loadClass('com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts')
  const $Big = Java.loadClass('com.simibubi.create.content.logistics.BigItemStack')
  const $Seat = Java.loadClass('com.simibubi.create.content.contraptions.actors.seat.SeatBlock')
  const $List = Java.loadClass('java.util.ArrayList')
  const $UUID = Java.loadClass('java.util.UUID')
  const F = '[I;1,2,3,4]', OWNER = $UUID.fromString('00000000-0000-4000-8000-0000000000aa')
  const at = (dx, dy, dz) => new $Pos(X + 5 + dx, Y + dy, Z + dz)
  const be = (s, pos) => s.overworld().getBlockEntity(pos)
  const pay = s => { const inv = be(s, at(2, 0, 2)).getReceivedPaymentsHandler ? be(s, at(2, 0, 2)).getReceivedPaymentsHandler() : null; return inv ? Array.from({ length: inv.getSlots() }, (_, i) => inv.getStackInSlot(i)).filter(a => !a.isEmpty()).map(a => a.getCount() + 'x' + a.getId()).join(',') : 'no handler' }
  let keeper = null
  const interact = (p, e, hand) => { const h = $Hand[hand || 'MAIN_HAND']; const r = $Hooks.onInteractEntityAt(p, e, new $Vec3(0, 1, 0), h); return r ? 'specific:' + r : String(p.interactOn(e, h)) }
  wrap({
    shopsetup: s => { const c = (d, b) => s.runCommandSilent(`setblock ${X + 5 + d[0]} ${Y + d[1]} ${Z + d[2]} ${b}`)
      c([0, 0, 0], 'barrel'); be(s, at(0, 0, 0)).setItem(0, item('minecraft:bread', 64))
      c([0, 1, 0], 'create:packager[facing=up]'); c([0, 1, 1], 'air')
      c([1, 1, 0], `create:stock_link[face=wall,facing=east]{Freq:${F}}`)
      c([2, 0, 2], `create:stock_ticker{Freq:${F}}`); c([3, 0, 2], 'create:red_seat'); c([0, 0, 2], 'create:red_table_cloth[entity=true]')
      log(['0,0,0', '0,1,0', '1,1,0', '2,0,2', '3,0,2', '0,0,2'].map(k => { const a = k.split(',').map(Number); return String(s.overworld().getBlockState(at(a[0], a[1], a[2]))) }).join(' ; '))
      keeper = $Type.VILLAGER['spawn(net.minecraft.server.level.ServerLevel,net.minecraft.core.BlockPos,net.minecraft.world.entity.MobSpawnType)'](s.overworld(), at(3, 1, 2), $Spawn.COMMAND); $Seat.sitDown(s.overworld(), at(3, 0, 2), keeper); log('seated ' + keeper.isPassenger() + ' keeper ' + be(s, at(2, 0, 2)).isKeeperPresent())
      const cloth = be(s, at(0, 0, 2)); if (!cloth) return log('no cloth entity')
      const list = new $List(); list.add(new $Big(item('minecraft:bread', 1), 8))
      cloth.requestData = new $BE($Order.simple(list), 'shop', new $Pos(2, 0, 0), 'minecraft:overworld', true); cloth.owner = OWNER
      cloth.priceTag.setFilter(item('lastbastion:copper_crown', 1)); cloth.priceTag.count = 5; cloth.notifyUpdate(); log(`shop=${cloth.isShop()} price=${cloth.getPaymentItem()} x ${cloth.getPaymentAmount()}`) },
    buy: s => { const p = P(); clear(p); p.teleportTo(X + 6.5, Y, Z + 3.5); put(p, 4, item('lastbastion:copper_crown', 12)); const t = at(0, 0, 2), k = at(2, 0, 2)
      log('cloth: ' + T.click(p, t.getX(), t.getY(), t.getZ(), 'UP') + ' ' + T.inv(p))
      log('ticker: ' + T.click(p, k.getX(), k.getY(), k.getZ(), 'UP') + ' ' + T.inv(p) + ' | till ' + pay(s)) },
    buy2: s => { const p = P(); clear(p); put(p, 4, item('lastbastion:copper_crown', 12)); const t = at(0, 0, 2)
      log('cloth: ' + T.click(p, t.getX(), t.getY(), t.getZ(), 'UP') + ' ' + T.inv(p)); log('keeper: ' + interact(p, keeper) + ' ' + T.inv(p) + ' | till ' + pay(s)) },
    shopstate: s => { const pk = be(s, at(0, 1, 0)); log(`box ${pk.heldBox} queued ${pk.queuedExitingPackages} | barrel ${be(s, at(0, 0, 0)).getItem(0)}`) },
    till: s => { const p = P(); clear(p); const k = at(2, 0, 2); log('ticker, empty hand: ' + T.click(p, k.getX(), k.getY(), k.getZ(), 'UP') + ' ' + T.inv(p) + ' | till ' + pay(s)) },
    price: s => { const p = P(); clear(p); p.setItemInHand($Hand.MAIN_HAND, item('minecraft:dirt', 1)); const t = at(0, 0, 2); log('click price tag side: ' + T.click(p, t.getX(), t.getY(), t.getZ(), 'SOUTH') + ` price=${be(s, t).getPaymentItem()} menu ${p.containerMenu}`); log('break: ' + p.gameMode.destroyBlock(t) + ' ' + s.overworld().getBlockState(t)) },
    pack: s => { const p = P(); clear(p); const l = s.overworld(); const st = Java.loadClass('com.simibubi.create.content.logistics.box.PackageItem').containing([item('minecraft:bread', 8)])
      const e = Java.loadClass('com.simibubi.create.content.logistics.box.PackageEntity').fromItemStack(l, new $Vec3(X + 6.5, Y + 0.1, Z + 4.5), st); l.addFreshEntity(e)
      log('package entity: ' + interact(p, e) + ' ' + T.inv(p) + ' removed=' + e.isRemoved()); e.discard()
      clear(p); p.setItemInHand($Hand.MAIN_HAND, st.copy()); log('open package: ' + String(p.gameMode.useItem(p, l, p.getMainHandItem(), $Hand.MAIN_HAND)) + ' ' + T.inv(p)) },
    chestvisitor: s => { const p = P(); s.runCommandSilent(`setblock ${X + 2} ${Y} ${Z} chest`); log('other chest in castle: ' + T.click(p, X + 2, Y, Z, 'UP') + ' ' + p.containerMenu) ; p.doCloseContainer(); ['create:depot', 'create:belt', 'create:item_vault', 'minecraft:hopper', 'create:chute'].forEach(b => { s.runCommandSilent(`setblock ${X + 2} ${Y} ${Z + 2} ${b}`); log(b + ' ' + T.click(p, X + 2, Y, Z + 2, 'UP')) }); s.runCommandSilent(`setblock ${X + 2} ${Y} ${Z + 2} air`) }
  })
})()
