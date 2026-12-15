// S09 commands: /lb boss for admins (added to /lb of s06_commands.js)
// priority: 39
(() => {
  const $PosArgument = Java.loadClass('net.minecraft.commands.arguments.coordinates.BlockPosArgument')

  const lb = LB
  const sites = lb.sites
  const bosses = lb.bosses
  const text = lb.text
  const run = lb.command.run
  const reply = lb.command.reply
  const fail = lb.command.fail

  const REACH = 12
  const lookedAt = player => {
    const hit = player.pick(REACH, 1, false)
    return String(hit.getType()) === 'BLOCK' ? hit.getBlockPos() : null
  }
  const withPlayer = command => run(context => {
    const player = context.getSource().getPlayer()
    return player ? command(context, player, context.getSource().getServer()) : fail(context, text('lastbastion.place.player'))
  })
  const boxText = box => `${box.x1} ${box.y1} ${box.z1} / ${box.x2} ${box.y2} ${box.z2}`

  const show = run(context => {
    const source = context.getSource()
    const server = source.getServer()
    const none = text('lastbastion.place.none')
    const line = (key, args, color) => source.sendSystemMessage(text(`lastbastion.boss.show.${key}`, args)[color]())
    sites.IDS.forEach(id => {
      let box = sites.arenaOf(server, id)
      let altar = sites.altarOf(server, id)
      let first = sites.firstOf(server, id)
      let left = Math.ceil((Number(sites.site(server, id).getLong('pause')) - Date.now()) / 60000)
      source.sendSystemMessage(sites.nameOf(id).gold())
      line('arena', [box ? boxText(box) : none], box ? 'green' : 'gray')
      line('altar', [altar ? `${altar.x} ${altar.y} ${altar.z}` : none], altar ? 'green' : 'gray')
      if (bosses.fights[id]) line('fight', [String(bosses.fights[id].players)], 'yellow')
      else if (left > 0) line('pause', [String(left)], 'yellow')
      if (first) line('first', [first.names.join(', '), sites.dateOf(first.time)], 'green')
      else line('alive', [], 'gray')
    })
    return 1
  })

  const place = id => run(context => {
    const source = context.getSource()
    const reason = sites.place(source.getServer(), id, message => source.sendSystemMessage(message))
    return reason ? fail(context, reason) : reply(context, text('lastbastion.boss.place.start', [sites.nameOf(id)]).yellow())
  })
  const setArena = id => run(context => {
    const server = context.getSource().getServer()
    const a = $PosArgument.getBlockPos(context, 'from')
    const b = $PosArgument.getBlockPos(context, 'to')
    sites.setArena(server, id, [a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()])
    return reply(context, text('lastbastion.boss.show.arena', [boxText(sites.arenaOf(server, id))]).yellow())
  })
  const setAltar = id => withPlayer((context, player, server) => {
    const pos = lookedAt(player)
    if (!pos || lb.levelId(player.serverLevel()) !== 'minecraft:overworld') return fail(context, text('lastbastion.boss.look.altar'))
    sites.setAltar(server, id, pos)
    return reply(context, text('lastbastion.boss.show.altar', [`${pos.getX()} ${pos.getY()} ${pos.getZ()}`]).yellow())
  })
  const setSign = id => withPlayer((context, player, server) => {
    const result = sites.toggleSign(server, id, player.serverLevel(), lookedAt(player))
    const message = text(`lastbastion.boss.sign.${result}`, [sites.nameOf(id)])
    return result === 'none' ? fail(context, message) : reply(context, message.yellow())
  })
  const reset = id => run(context => {
    const running = bosses.reset(context.getSource().getServer(), id)
    return reply(context, text(running ? 'lastbastion.boss.reset' : 'lastbastion.boss.reset.pause', [sites.nameOf(id)]).yellow())
  })

  const labyrinth = on => run(context => {
    const server = context.getSource().getServer()
    if (on !== null) sites.protectLabyrinth(server, on)
    return reply(context, text(sites.isProtected(server) ? 'lastbastion.labyrinth.protected' : 'lastbastion.labyrinth.open').yellow())
  })

  ServerEvents.commandRegistry(event => {
    const Commands = event.commands
    event.register(Commands.literal('lb').then(Commands.literal('labyrinth').requires(source => source.hasPermission(2)).executes(labyrinth(null))
      .then(Commands.literal('protect').executes(labyrinth(true)))
      .then(Commands.literal('free').executes(labyrinth(false)))))
    const each = (name, build) => {
      const node = Commands.literal(name)
      sites.IDS.forEach(id => node.then(build(Commands.literal(id), id)))
      return node
    }
    const from = id => Commands.argument('from', $PosArgument.blockPos())
      .then(Commands.argument('to', $PosArgument.blockPos()).executes(setArena(id)))
    event.register(Commands.literal('lb').then(Commands.literal('boss').requires(source => source.hasPermission(2)).executes(show)
      .then(each('place', (node, id) => node.executes(place(id))))
      .then(each('arena', (node, id) => node.then(from(id))))
      .then(each('altar', (node, id) => node.executes(setAltar(id))))
      .then(each('sign', (node, id) => node.executes(setSign(id))))
      .then(each('reset', (node, id) => node.executes(reset(id))))))
  })
})()
