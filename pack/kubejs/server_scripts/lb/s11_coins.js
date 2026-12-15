// S11 coins: change money by right-click, /lb coins. Earning them: s11_income.js. Numbers: s11_coins_config.js
// priority: 38
(() => {
  const $RightClickItem = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$RightClickItem')
  const $InteractionResult = Java.loadClass('net.minecraft.world.InteractionResult')
  const $ItemHandlerHelper = Java.loadClass('net.neoforged.neoforge.items.ItemHandlerHelper')
  const $MainInventory = Java.loadClass('net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper')
  const $EntityArgument = Java.loadClass('net.minecraft.commands.arguments.EntityArgument')
  const $Integer = Java.loadClass('com.mojang.brigadier.arguments.IntegerArgumentType')

  const CONFIG = LB_COINS
  const COINS = CONFIG.coins
  const RATE = CONFIG.changeRate
  const lb = LB
  const text = lb.text
  const coinName = index => text(`item.${COINS[index].replace(':', '.')}`)

  // Not Inventory.add: with a full inventory it destroys the items of a creative player. This drops the rest at his feet, and only he
  // can pick it up (a busy depot or shop).
  const give = (player, index, count) => {
    while (count > 0) {
      let part = Math.min(64, count)
      let rest = $ItemHandlerHelper.insertItemStacked(new $MainInventory(player.getInventory()), Item.of(COINS[index], part), false)
      count -= part
      if (rest.isEmpty()) continue
      let dropped = player.drop(rest, false)
      if (!dropped) continue
      dropped.setNoPickUpDelay()
      dropped.setTarget(player.getUuid())
    }
  }
  // Holding sneak and right-click would change the new coins again, down to copper: a held click changes only one kind.
  const made = {} // uuid => { index, tick } of the coins the last change gave

  // Takes from the hand first, then gives. Both happen in one go on the server, so no click can get between them.
  NativeEvents.onEvent($RightClickItem, lb.safe('coin change', event => {
    if (event.getLevel().isClientSide()) return
    const player = event.getEntity()
    const stack = event.getItemStack()
    const index = COINS.indexOf(String(stack.getId()))
    if (index < 0) return
    // The other hand only counts while the main hand is empty.
    if (String(event.getHand()) === 'OFF_HAND' && !player.getMainHandItem().isEmpty()) return
    event.setCancellationResult($InteractionResult.SUCCESS)
    event.setCanceled(true)
    const uuid = String(player.getUuid())
    const tick = player.server.getTickCount()
    if (made[uuid] && made[uuid].index === index && tick - made[uuid].tick <= 6) {
      made[uuid].tick = tick
      return
    }

    const down = player.isShiftKeyDown()
    const cost = down ? 1 : RATE
    const target = index + (down ? -1 : 1)
    const refuse = (key, args) => player.displayClientMessage(text(key, args).yellow(), true)
    if (!COINS[target]) return refuse(`lastbastion.coins.${down ? 'smallest' : 'largest'}`)
    if (stack.getCount() < cost) return refuse('lastbastion.coins.more', [String(cost), coinName(index), coinName(target)])
    stack.shrink(cost)
    give(player, target, down ? RATE : 1)
    made[uuid] = { index: target, tick: tick }
  }))

  // --- /lb coins ---
  const run = lb.command.run
  const show = run(context => {
    const source = context.getSource()
    const line = (key, args) => source.sendSystemMessage(text(`lastbastion.coins.show.${key}`, args.map(value => (typeof value === 'number' ? String(value) : value))))
    source.sendSystemMessage(text('lastbastion.coins.show.title').gold())
    for (let i = 1; i < COINS.length; i++) line('rate', [RATE, coinName(i - 1), coinName(i)])
    Object.keys(CONFIG.depot.batch).forEach(good => line('depot', [CONFIG.depot.batch[good], text(`lastbastion.good.${good}`), CONFIG.depot.copperPerBatch]))
    Object.keys(CONFIG.mobs.rings).forEach(ring => {
      let drop = CONFIG.mobs.rings[ring]
      line('mobs', [ring, String(Math.round(drop.chance * 1000) / 10), drop.min, drop.max])
    })
    return 1
  })
  const giveCommand = index => run(context => {
    const found = $EntityArgument.getOptionalPlayers(context, 'player')
    if (found.isEmpty()) return lb.command.fail(context, Text.translate('argument.entity.notfound.player'))
    const player = found.iterator().next()
    const count = $Integer.getInteger(context, 'count')
    give(player, index, count)
    return lb.command.reply(context, text('lastbastion.coins.given', [String(count), coinName(index), player.getDisplayName()]).yellow())
  })

  ServerEvents.commandRegistry(event => {
    const Commands = event.commands
    const player = Commands.argument('player', $EntityArgument.player())
    COINS.forEach((id, index) => player.then(Commands.literal(id.replace(/^.*:|_crown$/g, ''))
      .then(Commands.argument('count', $Integer.integer(1, 6400)).executes(giveCommand(index)))))
    event.register(Commands.literal('lb').then(Commands.literal('coins').executes(show)
      .then(Commands.literal('give').requires(source => source.hasPermission(2)).then(player))))
  })

  lb.coins = { give: give, nameOf: coinName } // index 0 = copper
})()
