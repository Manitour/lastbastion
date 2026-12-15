// S06 commands: /lb status for everyone, the rest for admins (permission level 2)
// priority: 70
(() => {
  const $Integer = Java.loadClass('com.mojang.brigadier.arguments.IntegerArgumentType')
  const $IdArgument = Java.loadClass('net.minecraft.commands.arguments.ResourceLocationArgument')
  const $PosArgument = Java.loadClass('net.minecraft.commands.arguments.coordinates.BlockPosArgument')

  const lb = LB
  const text = lb.text
  const yellow = (key, args) => text(key, args).yellow()

  const reply = lb.command.reply
  const fail = lb.command.fail
  // In a frozen world (s00_core.js) only "always" commands work.
  const run = lb.command.run
  const nameOf = context => String(context.getSource().getTextName())

  const pad = value => (value < 10 ? '0' : '') + value
  const timeOf = millis => {
    const date = new Date(millis)
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
  }

  const status = context => {
    const source = context.getSource()
    const server = source.getServer()
    if (lb.isFrozen(server)) source.sendSystemMessage(text('lastbastion.ledger.lost').red())
    const state = lb.state(server)
    const ring = state.ring
    const border = server.overworld().getWorldBorder()
    const lines = [
      text('lastbastion.status.title').gold(),
      text('lastbastion.status.ring', [String(ring), lb.num(border.getLerpTarget() / 2)])
    ]
    const left = Number(border.getLerpRemainingTime())
    if (left > 0) lines.push(text('lastbastion.status.growing', [lb.num(border.getSize() / 2), String(Math.ceil(left / 1000))]).gray())
    for (let i = 1; i <= ring; i++) {
      let entry = state.rings[String(i)]
      lb.KEYS.forEach(key => {
        let turned = entry[key]
        if (turned) lines.push(text('lastbastion.status.key.on', [String(i), lb.keyName(key), turned.name || text('lastbastion.key.by_depot'), timeOf(turned.time)]).green())
        else if (key === 'civilians' && Object.keys(entry.goals).length === 0) lines.push(text('lastbastion.status.key.later', [String(i), lb.keyName(key)]).gray())
        else lines.push(text('lastbastion.status.key.off', [String(i), lb.keyName(key)]).yellow())
      })
    }
    const depot = state.rings[String(ring)]
    if (Object.keys(depot.goals).length > 0) {
      lines.push(text('lastbastion.status.depot', [String(ring), String(depot.percent)]))
      Object.keys(depot.goals).forEach(good => {
        lines.push(text('lastbastion.status.depot.good', [text(`lastbastion.good.${good}`), lb.num(depot.depot[good]), lb.num(depot.goals[good])]))
      })
    }
    if (state.ready) lines.push(text('lastbastion.status.ready', [String(ring + 1)]).gold())
    if (source.hasPermission(2)) {
      let nether = server.getLevel('minecraft:the_nether') // null with allow-nether=false
      lines.push(text('lastbastion.status.admin', [state.mode, String(lb.depot.count(server, 'containers')), String(lb.depot.count(server, 'signs')), nether ? lb.num(nether.getWorldBorder().getLerpTarget() / 2) : '-']).gray())
    }
    lines.forEach(line => source.sendSystemMessage(line))
    return 1
  }

  const setKey = (key, on) => context => {
    const server = context.getSource().getServer()
    const ring = $Integer.getInteger(context, 'ring')
    const changed = on ? lb.turnKey(server, ring, key, nameOf(context)) : lb.turnKeyBack(server, ring, key)
    if (!changed) return fail(context, text('lastbastion.key.already', [lb.keyName(key), String(ring)]))
    if (on) return 1 // turnKey told everybody
    if (lb.refreshSigns) lb.refreshSigns(server)
    return reply(context, yellow('lastbastion.key.turned_back', [lb.keyName(key), String(ring)]))
  }

  const open = context => {
    const ring = $Integer.getInteger(context, 'ring')
    if (ring > lb.LAST_RING) return fail(context, text('lastbastion.ring.chapter_2'))
    return lb.openRing(context.getSource().getServer(), ring) ? 1 : fail(context, text('lastbastion.ring.already_open', [String(ring)]))
  }
  const close = context => {
    const ring = $Integer.getInteger(context, 'ring')
    return lb.closeRing(context.getSource().getServer(), ring) ? 1 : fail(context, text('lastbastion.ring.not_open', [String(ring)]))
  }

  const setMode = mode => context => {
    const server = context.getSource().getServer()
    lb.ledger(server).putString('mode', mode)
    reply(context, yellow('lastbastion.mode.set', [mode]))
    const next = String(lb.openRingOf(server) + 1)
    return lb.isReady(server) ? reply(context, yellow('lastbastion.mode.ready', [next, next])) : 1
  }

  const lookedAt = source => {
    const player = source.getPlayer()
    if (!player) return null
    const hit = player.pick(6, 1, false)
    return String(hit.getType()) === 'BLOCK' ? hit.getBlockPos() : null
  }
  const register = (kind, withPosition) => context => {
    const source = context.getSource()
    const pos = withPosition ? $PosArgument.getBlockPos(context, 'pos') : lookedAt(source)
    if (pos && !lb.isLoaded(source.getLevel(), pos)) return fail(context, Text.translate('argument.pos.unloaded'))
    const result = lb.depot.toggle(source.getServer(), kind, source.getLevel(), pos)
    const key = `lastbastion.depot.${kind === 'signs' ? 'sign' : 'container'}.${result}`
    if (result === 'none') return fail(context, text(key))
    return reply(context, yellow(key, result === 'added' ? [String(lb.depot.count(source.getServer(), kind))] : []))
  }

  // Takes the name of a good (food) or an item (create:andesite_alloy, minecraft:bread).
  const depotAdd = context => {
    const server = context.getSource().getServer()
    const id = $IdArgument.getId(context, 'item')
    const goals = lb.goals(lb.openRingOf(server))
    const good = Object.keys(goals).indexOf(String(id.getPath())) >= 0 ? String(id.getPath()) : lb.depot.goodOf(Item.of(String(id)))
    const order = {}
    if (good) order[good] = $Integer.getInteger(context, 'amount')
    const booked = good ? lb.depot.deliver(server, order)[good] : 0
    if (!booked) return fail(context, text('lastbastion.depot.not_needed', [String(id)]))
    return reply(context, yellow('lastbastion.depot.booked', [lb.num(booked), text(`lastbastion.good.${good}`)]))
  }
  const suggestGoods = (context, builder) => {
    const goals = lb.goals(lb.openRingOf(context.getSource().getServer()))
    Object.keys(goals).forEach(good => {
      if (good.indexOf(String(builder.getRemainingLowerCase())) === 0) builder.suggest(good)
    })
    return builder.buildFuture()
  }
  const depotReset = context => reply(context, yellow('lastbastion.depot.reset', [String(lb.depot.reset(context.getSource().getServer()))]))

  const showCastle = context => {
    const area = lb.castle.areaOf(context.getSource().getServer())
    if (!area) return fail(context, text('lastbastion.castle.none'))
    const chunks = lb.castle.chunksOf(area)
    const corners = [chunks.x1 * 16, chunks.z1 * 16, chunks.x2 * 16 + 15, chunks.z2 * 16 + 15, lb.castle.countOf(area)]
    context.getSource().sendSystemMessage(yellow('lastbastion.castle.show', corners.map(value => String(value))))
    return 1
  }
  const setCastle = context => {
    const corners = ['x1', 'z1', 'x2', 'z2'].map(name => $Integer.getInteger(context, name))
    if (!lb.castle.set(context.getSource().getServer(), corners[0], corners[1], corners[2], corners[3])) return fail(context, text('lastbastion.castle.too_big'))
    return showCastle(context)
  }
  const clearCastle = context => {
    if (!lb.castle.clear(context.getSource().getServer())) return fail(context, text('lastbastion.castle.none'))
    return reply(context, yellow('lastbastion.castle.cleared'))
  }

  const newLedger = context => {
    if (!lb.newLedger(context.getSource().getServer())) return fail(context, text('lastbastion.ledger.fine'))
    return reply(context, yellow('lastbastion.ledger.new'))
  }

  ServerEvents.commandRegistry(event => {
    const Commands = event.commands
    const admin = name => Commands.literal(name).requires(source => source.hasPermission(2))

    const keyRing = Commands.argument('ring', $Integer.integer(1, lb.LAST_RING))
    lb.KEYS.forEach(key => keyRing.then(Commands.literal(key)
      .then(Commands.literal('on').executes(run(setKey(key, true))))
      .then(Commands.literal('off').executes(run(setKey(key, false))))))

    const place = (name, kind) => Commands.literal(name).executes(run(register(kind, false)))
      .then(Commands.argument('pos', $PosArgument.blockPos()).executes(run(register(kind, true))))

    const corner = name => Commands.argument(name, $Integer.integer())

    event.register(Commands.literal('lb')
      .then(Commands.literal('status').executes(run(status, true)))
      .then(admin('ledger').then(Commands.literal('new').executes(run(newLedger, true))))
      .then(admin('key').then(keyRing))
      .then(admin('open').then(Commands.argument('ring', $Integer.integer(2, lb.LAST_RING + 1)).executes(run(open))))
      .then(admin('close').then(Commands.argument('ring', $Integer.integer(2, lb.LAST_RING)).executes(run(close))))
      .then(admin('mode')
        .then(Commands.literal('admin').executes(run(setMode('admin'))))
        .then(Commands.literal('auto').executes(run(setMode('auto')))))
      .then(admin('castle').executes(run(showCastle))
        .then(Commands.literal('clear').executes(run(clearCastle)))
        .then(Commands.literal('set').then(corner('x1').then(corner('z1').then(corner('x2').then(corner('z2').executes(run(setCastle))))))))
      .then(admin('depot')
        .then(place('set', 'containers'))
        .then(place('sign', 'signs'))
        .then(Commands.literal('reset').executes(run(depotReset)))
        .then(Commands.literal('add').then(Commands.argument('item', $IdArgument.id()).suggests(suggestGoods)
          .then(Commands.argument('amount', $Integer.integer(1)).executes(run(depotAdd)))))))
  })
})()
