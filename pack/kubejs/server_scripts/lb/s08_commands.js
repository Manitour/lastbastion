// S08 commands: /rules for everyone; /lb hall, /lb heart, /lb plaza and /lb defense for admins (added to /lb of s06_commands.js)
// priority: 40
(() => {
  const $PosArgument = Java.loadClass('net.minecraft.commands.arguments.coordinates.BlockPosArgument')
  const $EntityArgument = Java.loadClass('net.minecraft.commands.arguments.EntityArgument')
  const $BlockTags = Java.loadClass('net.minecraft.tags.BlockTags')

  const lb = LB
  const hall = lb.hall
  const text = lb.text
  const yellow = (key, args) => text(key, args).yellow()
  const run = lb.command.run
  const reply = lb.command.reply
  const fail = lb.command.fail

  const REACH = 12
  const at = pos => `${Math.floor(pos.x)} ${Math.floor(pos.y)} ${Math.floor(pos.z)}`

  // Everything about places needs an admin in the Overworld: this hands him over, or says why not.
  const asAdmin = command => run(context => {
    const player = context.getSource().getPlayer()
    if (!player) return fail(context, text('lastbastion.place.player'))
    if (lb.levelId(player.serverLevel()) !== 'minecraft:overworld') return fail(context, text('lastbastion.place.overworld'))
    return command(context, player, context.getSource().getServer())
  })
  const lookAt = player => {
    const hit = player.pick(REACH, 1, false)
    if (String(hit.getType()) !== 'BLOCK') return null
    const point = hit.getLocation()
    return { pos: hit.getBlockPos(), face: hit.getDirection(), x: point.x(), y: point.y(), z: point.z() }
  }

  const show = context => {
    const source = context.getSource()
    const server = source.getServer()
    const line = (key, value) => source.sendSystemMessage(text(`lastbastion.place.${key}`, [value || text('lastbastion.place.none')])[value ? 'green' : 'gray']())
    const spawn = hall.spawnOf(server)
    const area = hall.areaOf(server)
    source.sendSystemMessage(text(spawn ? 'lastbastion.place.title' : 'lastbastion.place.title.off').gold())
    line('spawn', spawn && at(spawn))
    line('area', area && `${area.x1} ${area.y1} ${area.z1} / ${area.x2} ${area.y2} ${area.z2}`)
    ;['board', 'accept', 'heart_button', 'heart', 'plaza'].forEach(key => {
      let pos = hall.posOf(server, key)
      line(key, pos && at(pos))
    })
    if (spawn && !hall.workingArea(server)) source.sendSystemMessage(text('lastbastion.place.area.useless').red())
    // Vanilla stops every click near the world spawn, and the hall spawn is the world spawn.
    if (!server.isSingleplayer() && server.getSpawnProtectionRadius() > 0) source.sendSystemMessage(text('lastbastion.place.spawn_protection', [String(server.getSpawnProtectionRadius())]).red())
    return 1
  }

  const setSpawn = asAdmin((context, player, server) => {
    hall.setSpawn(server, player)
    reply(context, yellow('lastbastion.place.set', [text('lastbastion.place.spawn', [at(hall.spawnOf(server))])]))
    if (!hall.workingArea(server)) context.getSource().sendSystemMessage(text('lastbastion.place.area.useless').red())
    return 1
  })
  const setArea = run(context => {
    const server = context.getSource().getServer()
    hall.setArea(server, $PosArgument.getBlockPos(context, 'from'), $PosArgument.getBlockPos(context, 'to'))
    const area = hall.areaOf(server)
    reply(context, yellow('lastbastion.place.set', [text('lastbastion.place.area', [`${area.x1} ${area.y1} ${area.z1} / ${area.x2} ${area.y2} ${area.z2}`])]))
    if (!hall.workingArea(server)) context.getSource().sendSystemMessage(text('lastbastion.place.area.useless').red())
    return 1
  })
  const setBoard = asAdmin((context, player, server) => {
    const look = lookAt(player)
    if (!look || look.face.getY() !== 0) return fail(context, text('lastbastion.place.look.wall'))
    hall.setBoard(server, look)
    return reply(context, yellow('lastbastion.place.set', [text('lastbastion.place.board', [at(hall.posOf(server, 'board'))])]))
  })
  const setButton = key => asAdmin((context, player, server) => {
    const look = lookAt(player)
    const state = look ? player.serverLevel().getBlockState(look.pos) : null
    if (!state || !state['is(net.minecraft.tags.TagKey)']($BlockTags.BUTTONS)) return fail(context, text('lastbastion.place.look.button'))
    if (key === 'accept') hall.setAcceptButton(server, look.pos)
    else hall.setPos(server, key, look.pos)
    return reply(context, yellow('lastbastion.place.set', [text(`lastbastion.place.${key}`, [at(hall.posOf(server, key))])]))
  })
  // The block the admin stands in: a gate opens there.
  const setCenter = key => asAdmin((context, player, server) => {
    hall.setPos(server, key, player.blockPosition())
    return reply(context, yellow('lastbastion.place.set', [text(`lastbastion.place.${key}`, [at(hall.posOf(server, key))])]))
  })

  const reset = run(context => {
    const player = $EntityArgument.getPlayer(context, 'player')
    hall.reset(context.getSource().getServer(), player)
    return reply(context, yellow('lastbastion.hall.reset', [String(player.getGameProfile().getName())]))
  })

  const startDefense = size => run(context => {
    const result = lb.defense.startCity(context.getSource().getServer(), size)
    if (result.error) return fail(context, result.error)
    return reply(context, yellow('lastbastion.city.started', [result.size, String(result.count)]))
  })
  const stopDefense = run(context => (lb.defense.stopCity(context.getSource().getServer())
    ? reply(context, yellow('lastbastion.defense.stopped')) : fail(context, text('lastbastion.city.not_running'))))

  const rules = command => run(context => {
    const player = context.getSource().getPlayer()
    return player ? command(player) : fail(context, text('lastbastion.place.player'))
  })

  ServerEvents.commandRegistry(event => {
    const Commands = event.commands
    const admin = name => Commands.literal(name).requires(source => source.hasPermission(2))
    const size = name => Commands.literal(name).executes(startDefense(name))

    event.register(Commands.literal('rules')
      .executes(rules(player => { hall.showRules(player); return 1 }))
      .then(Commands.literal('accept').executes(rules(player => (hall.tryAccept(player) ? 1 : 0)))))

    event.register(Commands.literal('lb')
      .then(admin('hall').executes(run(show))
        .then(Commands.literal('spawn').executes(setSpawn))
        .then(Commands.literal('area').then(Commands.argument('from', $PosArgument.blockPos())
          .then(Commands.argument('to', $PosArgument.blockPos()).executes(setArea))))
        .then(Commands.literal('board').executes(setBoard))
        .then(Commands.literal('button').executes(setButton('accept')))
        .then(Commands.literal('reset').then(Commands.argument('player', $EntityArgument.player()).executes(reset))))
      .then(admin('heart')
        .then(Commands.literal('button').executes(setButton('heart_button')))
        .then(Commands.literal('center').executes(setCenter('heart'))))
      .then(admin('plaza').then(Commands.literal('center').executes(setCenter('plaza'))))
      .then(admin('defense')
        .then(Commands.literal('start').executes(startDefense(null)).then(size('small')).then(size('medium')).then(size('large')))
        .then(Commands.literal('stop').executes(stopDefense))))
  })
})()
