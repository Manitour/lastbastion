// R1 part 3 coin tests: depot credit by chest gain with two players, logout, quest hooks, daily drop cap, held click, locked overflow
// priority: -7
;(() => {
  const $Hand = Java.loadClass('net.minecraft.world.InteractionHand')
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const $Pos = Java.loadClass('net.minecraft.core.BlockPos')
  const $Type = Java.loadClass('net.minecraft.world.entity.EntityType')
  const $Spawn = Java.loadClass('net.minecraft.world.entity.MobSpawnType')
  const $Click = Java.loadClass('net.minecraft.world.inventory.ClickType')
  const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const log = T.log
  const X = 8, Y = 200, Z = -8 // the depot chest of coins2.js depotsetup
  const bot = (s, name, n) => { const p = T.players[name] || T.join(s, name, n); if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() } p.setGameMode($GT.SURVIVAL); p.setInvulnerable(true); p.teleportTo(X + 0.5, Y, Z + 2.5); return p }
  const A = s => bot(s, 'LBCoin', '51')
  const B = s => bot(s, 'LBCoin2', '52')
  const box = s => s.overworld().getBlockEntity(new $Pos(X, Y, Z))
  const open = p => { T.click(p, X, Y, Z, 'UP'); return String(p.containerMenu).indexOf('ChestMenu') >= 0 }
  const move = (p, slot) => p.containerMenu.clicked(slot, 0, $Click.QUICK_MOVE, p)
  const put = (p, i, id, n) => p.getInventory().setItem(i, Item.of(id, n))
  const adv = (s, p, id) => p.getAdvancements().getOrStartProgress(s.getAdvancements().get($RL.parse(id))).isDone()
  const copper = p => { let n = 0; for (let i = 0; i < p.getInventory().getContainerSize(); i++) { let st = p.getInventory().getItem(i); if (String(st.getId()) === 'lastbastion:copper_crown') n += st.getCount() } return n }
  const state = (s, p) => `[chest ${chest(s)} depot ${JSON.stringify(LB.counters(s, 1))} income ${LB.income.debug()}] ${p.getGameProfile().getName()}: copper ${copper(p)} unpaid ${LB.income.unpaidOf(s, p.getUuid())} food=${adv(s, p, 'lastbastion:depot_food')} alloy=${adv(s, p, 'lastbastion:depot_alloy')}`
  const chest = s => { const b = box(s); const out = []; for (let i = 0; i < 27; i++) { let st = b.getItem(i); if (!st.isEmpty()) out.push(`${st.getCount()}x${st.getId()}`) } return out.join(',') }
  const fresh = (s, p) => { p.getInventory().clearContent(); LB.record(s, p.getUuid()).remove('unpaid'); LB.record(s, p.getUuid()).remove('drops'); ['depot_food', 'depot_alloy'].forEach(id => LB.advancement(p, $RL.parse(`lastbastion:${id}`), false)) }

  T.tests.depot2p = s => [
    [1, () => { s.runCommandSilent(`forceload add ${X - 32} ${Z - 32} ${X + 32} ${Z + 32}`); log('depot reset, ring ' + LB.depot.reset(s)) }],
    [60, () => { const a = A(s), b = B(s); fresh(s, a); fresh(s, b); put(a, 0, 'minecraft:bread', 64); put(b, 0, 'minecraft:bread', 64); log(`open ${open(a)} ${open(b)} ${LB.income.debug()}`); move(a, 54); move(b, 54); log(`both put 64: chest ${chest(s)} ${a.containerMenu}`); a.doCloseContainer(); b.doCloseContainer() }],
    [110, () => { log('honest 2p (expect 5 each, food=true): ' + state(s, A(s)) + ' | ' + state(s, B(s))) }],
    [1, () => { const a = A(s), b = B(s); a.getInventory().clearContent(); b.getInventory().clearContent(); box(s).clearContent(); put(a, 0, 'minecraft:bread', 64); open(a); open(b); move(a, 54); let slot = -1; for (let i = 0; i < 27; i++) if (!box(s).getItem(i).isEmpty()) slot = i; move(b, slot); log(`partner: A put 64, B took it: chest '${chest(s)}' B ${T.inv(b)}`); a.doCloseContainer(); b.doCloseContainer(); b.getInventory().clearContent() }],
    [110, () => { log('partner (expect copper 5 each, no new unpaid): ' + state(s, A(s)) + ' | ' + state(s, B(s))) }],
    [1, () => { const a = A(s); a.getInventory().clearContent(); put(a, 0, 'minecraft:bread', 64); open(a); a.getInventory().setItem(0, Item.of('minecraft:air')); a.doCloseContainer(); box(s).setItem(3, Item.of('minecraft:bread', 64)); log('basket: A hid 64 bread elsewhere, a train brings 64') }],
    [110, () => { log('basket (expect copper 5, nothing new): ' + state(s, A(s))) }],
    [1, () => { const a = A(s); a.getInventory().clearContent(); put(a, 0, 'minecraft:bread', 64); open(a); move(a, 54); T.leave(s, 'LBCoin'); A(s); log('A put 64 and left with the chest open, back at once') }],
    [110, () => { log('logout (expect copper 5 + 5 = 10 in the new inventory? inventory was saved: see unpaid): ' + state(s, A(s))) }],
    [1, () => { const a = A(s); put(a, 1, 'create:andesite_alloy', 16); open(a); move(a, 55); a.doCloseContainer() }],
    [110, () => { log('alloy 16 (expect alloy=true, +5 copper): ' + state(s, A(s))) }],
    [1, () => { const a = A(s), b = B(s); a.getInventory().clearContent(); b.getInventory().clearContent(); put(a, 0, 'minecraft:bread', 64); put(b, 0, 'minecraft:bread', 32); open(a); open(b); move(a, 54); move(b, 54); b.doCloseContainer(); a.doCloseContainer() }],
    [110, () => { log('64 + 32 (expect A +5; B owes the 64 he took, so nothing): ' + state(s, A(s)) + ' | ' + state(s, B(s))) }],
    [1, () => { T.leave(s, 'LBCoin2'); A(s).getInventory().clearContent(); s.runCommandSilent(`forceload remove ${X - 32} ${Z - 32} ${X + 32} ${Z + 32}`) }]
  ]

  // Daily cap on mob coins, raids, held sneak click, locked overflow
  T.tests.coins3 = s => [
    [1, () => { s.runCommandSilent('forceload add 12000 0') }],
    [40, () => {
      const a = A(s); fresh(s, a); s.runCommandSilent('kill @e[type=item]')
      const l = s.overworld(); const src = a.damageSources().playerAttack(a)
      log(`src ${src}`)
      let coins = 0
      const count = () => { let n = copper(a); l.getAllEntities().forEach(e => { if (e && String(e.type) === 'minecraft:item' && String(e.getItem().getId()) === 'lastbastion:copper_crown') n += e.getItem().getCount() }); return n }
      for (let i = 0; i < 800; i++) { let m = $Type.ZOMBIE['spawn(net.minecraft.server.level.ServerLevel,net.minecraft.core.BlockPos,net.minecraft.world.entity.MobSpawnType)'](l, new $Pos(12000, 250, 0), $Spawn.NATURAL); if (m) { m.setHealth(0.01); a['attack(net.minecraft.world.entity.Entity)'](m); a['resetAttackStrengthTicker()']() } }
      coins = count()
      log(`cap: 800 ring-3 kills -> ${coins} copper on the ground or in the inventory (cap ${LB_COINS.mobs.dailyCap}), drops record ${LB.record(s, a.getUuid()).get('drops')}`)
      s.runCommandSilent('kill @e[type=item]'); s.runCommandSilent('kill @e[type=experience_orb]')
      LB.record(s, a.getUuid()).getCompound('drops').putInt('day', 5)
      for (let i = 0; i < 300; i++) { let m = $Type.ZOMBIE['spawn(net.minecraft.server.level.ServerLevel,net.minecraft.core.BlockPos,net.minecraft.world.entity.MobSpawnType)'](l, new $Pos(12000, 250, 0), $Spawn.NATURAL); if (m) { m.setHealth(0.01); a['attack(net.minecraft.world.entity.Entity)'](m); a['resetAttackStrengthTicker()']() } }
      log(`next day: 300 kills -> ${count()} copper, record ${LB.record(s, a.getUuid()).get('drops')}`)
      s.runCommandSilent('kill @e[type=item]'); s.runCommandSilent('kill @e[type=experience_orb]')
      s.runCommandSilent('forceload remove 12000 0')
    }],
    [1, () => {
      const a = A(s); a.getInventory().clearContent(); a.getInventory().selected = 0
      a.setItemInHand($Hand.MAIN_HAND, Item.of('lastbastion:gold_crown', 1))
      const use = () => { a.setShiftKeyDown(true); a.gameMode.useItem(a, a.serverLevel(), a.getMainHandItem(), $Hand.MAIN_HAND); a.setShiftKeyDown(false) }
      use(); use(); use()
      log(`held sneak click on 1 gold, 3 clicks (expect 10 silver): ${T.inv(a)}`)
    }],
    [10, () => {
      const a = A(s); a.setShiftKeyDown(true); a.gameMode.useItem(a, a.serverLevel(), a.getMainHandItem(), $Hand.MAIN_HAND); a.setShiftKeyDown(false)
      log(`a new click later (expect 9 silver + 10 copper): ${T.inv(a)}`)
    }],
    [1, () => {
      const a = A(s); a.getInventory().clearContent(); s.runCommandSilent('kill @e[type=item]')
      for (let i = 0; i < 36; i++) a.getInventory().setItem(i, Item.of('minecraft:stone', 64))
      LB.coins.give(a, 0, 7)
      const found = []; a.serverLevel().getAllEntities().forEach(e => { if (e && String(e.type) === 'minecraft:item' && String(e.getItem().getId()) === 'lastbastion:copper_crown') found.push(`${e.getItem().getCount()} owner=${e.saveWithoutId(new (Java.loadClass('net.minecraft.nbt.CompoundTag'))()).get('Owner')} pickup delay ${e.saveWithoutId(new (Java.loadClass('net.minecraft.nbt.CompoundTag'))()).get('PickupDelay')}`) })
      log(`full inventory, 7 copper: ${found.join(', ') || 'nothing dropped'}`)
      s.runCommandSilent('kill @e[type=item]'); a.getInventory().clearContent()
    }]
  ]
  // Ledger copy and freeze (fresh B2): run on a world copy without kubejs_persistent_data.nbt (restored) or without both files (frozen)
  T.tests.r3ledger = s => [[40, () => {
    let displays = 0
    s.overworld().getAllEntities().forEach(e => { if (e && e.getTags().contains('lb_hall_display')) displays++ })
    log(`frozen=${LB.isFrozen(s)} ring=${LB.openRingOf(s)} keys=${LB.ledger(s).getAllKeys()} hall displays loaded=${displays} stored=${LB.isFrozen(s) ? '-' : LB.ledger(s).getCompound('hall').get('displays')}`)
    s.runCommand('lb status')
  }]]
  // Where do mob coins go? Follows the copper crowns from the drop list to the ground.
  let probe = null
  NativeEvents.onEvent(Java.loadClass('net.neoforged.bus.api.EventPriority').LOWEST, Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDropsEvent'), e => {
    if (!probe) return
    e.getDrops().forEach(d => { if (String(d.getItem().getId()) === 'lastbastion:copper_crown') probe.inDrops += d.getItem().getCount() })
  })
  NativeEvents.onEvent(Java.loadClass('net.neoforged.bus.api.EventPriority').LOWEST, Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent'), e => {
    if (!probe) return
    const it = e.getEntity()
    if (String(it.type) === 'minecraft:item' && String(it.getItem().getId()) === 'lastbastion:copper_crown') { probe.joined += it.getItem().getCount(); if (e.isCanceled()) probe.cancelled++ }
  })
  NativeEvents.onEvent(Java.loadClass('net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent'), e => {
    if (!probe) return
    const it = e.getEntity()
    if (String(it.type) === 'minecraft:item' && String(it.getItem().getId()) === 'lastbastion:copper_crown') { probe.left++; probe.why = String(it.getRemovalReason()) }
  })
  T.tests.r3drops = s => [
    [1, () => { s.runCommandSilent('forceload add 12000 0') }],
    [40, () => {
      const a = A(s); fresh(s, a); probe = { inDrops: 0, joined: 0, cancelled: 0, left: 0, why: '' }
      const l = s.overworld()
      for (let i = 0; i < 300; i++) { let m = $Type.ZOMBIE['spawn(net.minecraft.server.level.ServerLevel,net.minecraft.core.BlockPos,net.minecraft.world.entity.MobSpawnType)'](l, new $Pos(12000, 250, 0), $Spawn.NATURAL); if (m) { m.setHealth(0.01); a['attack(net.minecraft.world.entity.Entity)'](m); a['resetAttackStrengthTicker()']() } }
      log(`probe after 300 kills: ${JSON.stringify(probe)} record ${LB.record(s, a.getUuid()).get('drops')}`)
    }],
    [20, () => { let n = 0; s.overworld().getAllEntities().forEach(e => { if (e && String(e.type) === 'minecraft:item' && String(e.getItem().getId()) === 'lastbastion:copper_crown') n += e.getItem().getCount() }); log(`one second later: ${JSON.stringify(probe)}, on the ground ${n}`); probe = null; s.runCommandSilent('kill @e[type=item]'); s.runCommandSilent('forceload remove 12000 0') }]
  ]
})()
