// S08 tutorial: conscription hall, rules panel, accepting the rules, starter kit, death in the castle. Numbers: s08_tutorial_config.js
// priority: 50
//
// State: server.persistentData.lb
//   hall    = { spawn, area, board, accept, heart_button, heart, plaza, displays: { board: [uuid], accept: [uuid] } }
//   players = { <uuid>: { name, accepted, heart_reward, kept } }
// Without hall.spawn the whole flow is off. All places are in the Overworld.
(() => {
  const $Reincarnation = Java.loadClass('io.github.manasmods.tensura.menu.ReincarnationMenu')
  const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
  const $Vec3 = Java.loadClass('net.minecraft.world.phys.Vec3')
  const $Compound = Java.loadClass('net.minecraft.nbt.CompoundTag')
  const $ListTag = Java.loadClass('net.minecraft.nbt.ListTag')
  const $StringTag = Java.loadClass('net.minecraft.nbt.StringTag')
  const $TagParser = Java.loadClass('net.minecraft.nbt.TagParser')
  const $EntityType = Java.loadClass('net.minecraft.world.entity.EntityType')
  const $ServerPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')
  const $Serializer = Java.loadClass('net.minecraft.network.chat.Component$Serializer')
  const $GameRules = Java.loadClass('net.minecraft.world.level.GameRules')
  const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $DimensionTransition = Java.loadClass('net.minecraft.world.level.portal.DimensionTransition')
  const $InteractionHand = Java.loadClass('net.minecraft.world.InteractionHand')
  const $TitleTimes = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket')
  const $TitleText = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket')
  const $SubtitleText = Java.loadClass('net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket')
  const $EventPriority = Java.loadClass('net.neoforged.bus.api.EventPriority')
  const $RightClickBlock = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$RightClickBlock')
  const $RespawnPosition = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent')
  const $Clone = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerEvent$Clone')
  const $EntityJoin = Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')
  const $LivingDeath = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDeathEvent')
  const $LivingDrops = Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDropsEvent')

  const CONFIG = LB_TUTORIAL
  const BOARD = CONFIG.board
  const DISPLAY_TAG = 'lb_hall_display'
  const CONSCRIPTED = $ResourceLocation.parse('lastbastion:conscripted')
  const FIRST_DEFENSE = $ResourceLocation.parse('lastbastion:first_defense')
  const lb = LB
  const text = lb.text

  // --- state ---
  const hall = server => lb.child(lb.ledger(server), 'hall')
  const record = (server, player) => {
    const entry = lb.child(lb.child(lb.ledger(server), 'players'), String(player.getUuid()))
    entry.putString('name', String(player.getGameProfile().getName()))
    return entry
  }
  const peek = (server, player) => lb.child(lb.ledger(server), 'players').getCompound(String(player.getUuid()))

  const setPos = (server, key, pos) => {
    const tag = new $Compound()
    tag.putInt('x', pos.getX())
    tag.putInt('y', pos.getY())
    tag.putInt('z', pos.getZ())
    hall(server).put(key, tag)
  }
  const posOf = (server, key) => {
    const places = hall(server)
    if (!places.contains(key, 10)) return null
    const tag = places.getCompound(key)
    return { x: tag.getInt('x'), y: tag.getInt('y'), z: tag.getInt('z') }
  }

  const spawnOf = server => {
    const places = hall(server)
    if (!places.contains('spawn', 10)) return null
    const tag = places.getCompound('spawn')
    return { x: tag.getDouble('x'), y: tag.getDouble('y'), z: tag.getDouble('z'), yaw: tag.getFloat('yaw'), pitch: tag.getFloat('pitch') }
  }
  const areaOf = server => {
    const places = hall(server)
    if (!places.contains('area', 10)) return null
    const tag = places.getCompound('area')
    const area = {}
    ;['x1', 'y1', 'z1', 'x2', 'y2', 'z2'].forEach(key => { area[key] = tag.getInt(key) })
    return area
  }
  const contains = (area, x, y, z) => x >= area.x1 && x < area.x2 + 1 && y >= area.y1 && y < area.y2 + 1 && z >= area.z1 && z < area.z2 + 1
  // An area without the spawn inside would send players back forever, so it doesn't count.
  const workingArea = server => {
    const area = areaOf(server)
    const spawn = spawnOf(server)
    return area && spawn && contains(area, spawn.x, spawn.y, spawn.z) ? area : null
  }

  const setSpawn = (server, player) => {
    const tag = new $Compound()
    tag.putDouble('x', player.getX())
    tag.putDouble('y', player.getY())
    tag.putDouble('z', player.getZ())
    tag.putFloat('yaw', player.getYaw())
    tag.putFloat('pitch', player.getPitch())
    hall(server).put('spawn', tag)
    const level = server.overworld()
    level.setDefaultSpawnPos(player.blockPosition(), player.getYaw())
    level.getGameRules().getRule($GameRules.RULE_SPAWN_RADIUS).set(0, server)
  }
  const setArea = (server, a, b) => {
    const tag = new $Compound()
    ;[['x', a.getX(), b.getX()], ['y', a.getY(), b.getY()], ['z', a.getZ(), b.getZ()]].forEach(axis => {
      tag.putInt(`${axis[0]}1`, Math.min(axis[1], axis[2]))
      tag.putInt(`${axis[0]}2`, Math.max(axis[1], axis[2]))
    })
    hall(server).put('area', tag)
  }

  const hasAccepted = (server, player) => peek(server, player).contains('accepted')
  const isLocked = (server, player) => spawnOf(server) !== null && !hasAccepted(server, player)
  const isBuilder = player => player.isCreative() || player.isSpectator()

  // --- small helpers, also for s08_defense.js ---
  const playersOf = server => {
    const list = []
    server.playerList.players.forEach(player => { list.push(player) })
    return list
  }
  const sound = (player, id) => player.server.runCommandSilent(`execute as ${player.getUuid()} at @s run playsound ${id} master @s ~ ~ ~ 1 1 1`)
  const title = (player, top, bottom) => {
    player.connection.send(new $TitleTimes(10, 60, 20))
    player.connection.send(new $SubtitleText(bottom || Text.empty()))
    player.connection.send(new $TitleText(top))
  }
  // What doesn't fit into the inventory falls at his feet, and only he can pick it up.
  const giveItems = (player, items) => items.forEach(entry => {
    const stack = Item.of(entry.item, entry.count)
    player.getInventory().add(stack)
    if (stack.isEmpty()) return
    const dropped = player.drop(stack, false)
    if (!dropped) return
    dropped.setNoPickUpDelay()
    dropped.setTarget(player.getUuid())
  })
  const advancement = (player, id, grant) => {
    const holder = player.server.getAdvancements().get(id)
    if (!holder) return console.error(`Advancement ${id} is missing`)
    if (grant) player.getAdvancements().award(holder, 'done')
    else player.getAdvancements().revoke(holder, 'done')
  }

  // --- hall ---
  const sendToHall = (server, player) => {
    const spawn = spawnOf(server)
    player.stopRiding()
    player.teleportToLevel(server.overworld(), spawn.x, spawn.y, spawn.z, spawn.yaw, spawn.pitch)
  }

  const checkHall = server => {
    const area = workingArea(server)
    if (!area) return
    playersOf(server).forEach(player => {
      if (!player.isAlive() || isBuilder(player) || hasAccepted(server, player)) return
      if (lb.levelId(player.serverLevel()) === 'minecraft:overworld' && contains(area, player.getX(), player.getY(), player.getZ())) return
      sendToHall(server, player)
      player.sendSystemMessage(text('lastbastion.hall.sent_back').yellow())
    })
  }

  // --- rules and acceptance ---
  const ruleNumbers = () => {
    const list = []
    for (let i = 1; i <= BOARD.rules; i++) list.push(i)
    return list
  }
  const showRules = player => {
    ruleNumbers().forEach(i => {
      player.sendSystemMessage(text(`lastbastion.rules.${i}.title`).gold().bold())
      player.sendSystemMessage(text(`lastbastion.rules.${i}.text`))
    })
    if (isLocked(player.server, player)) player.sendSystemMessage(text('lastbastion.rules.accept').green().bold().clickRunCommand('/rules accept'))
  }

  // Returns the key of the reason why not, or null when it worked.
  const accept = player => {
    const server = player.server
    if (!spawnOf(server)) return 'lastbastion.rules.off'
    if (hasAccepted(server, player)) return 'lastbastion.rules.already'
    if (player.isSpectator()) return 'lastbastion.rules.spectator'
    // Tensura's own check: opens the race screen and returns true as long as no race was chosen.
    if ($Reincarnation.checkForFirstLogin(player)) return 'lastbastion.rules.no_race'
    record(server, player).putLong('accepted', Date.now()) // before the kit, so no error can give it twice
    giveItems(player, CONFIG.kit)
    advancement(player, CONSCRIPTED, true)
    title(player, text('lastbastion.accepted.title').gold(), text('lastbastion.accepted.subtitle').yellow())
    sound(player, CONFIG.acceptSound)
    console.info(`${player.getGameProfile().getName()} accepted the rules`)
    return null
  }
  const tryAccept = player => {
    const reason = accept(player)
    if (reason) player.sendSystemMessage(text(reason).yellow())
    return reason === null
  }

  const reset = (server, player) => {
    lb.child(lb.ledger(server), 'players').remove(String(player.getUuid()))
    advancement(player, CONSCRIPTED, false)
    advancement(player, FIRST_DEFENSE, false)
    if (spawnOf(server) && !isBuilder(player)) sendToHall(server, player)
  }

  // --- text displays ---
  // A list of UUIDs per kind is the truth: an old panel in an unloaded chunk removes itself when it loads.
  const displaysOf = (server, kind) => {
    const all = lb.child(hall(server), 'displays')
    if (!all.contains(kind, 9)) return []
    const list = all.getList(kind, 8)
    const out = []
    for (let i = 0; i < list.size(); i++) out.push(String(list.getString(i)))
    return out
  }
  const replaceDisplays = (server, kind, displays) => {
    const level = server.overworld()
    const old = displaysOf(server, kind)
    const list = new $ListTag()
    displays.forEach(display => list.add($StringTag.valueOf(String(display.getUuid()))))
    lb.child(hall(server), 'displays').put(kind, list)
    const gone = []
    level.getAllEntities().forEach(entity => { if (entity && old.indexOf(String(entity.getUuid())) >= 0) gone.push(entity) })
    gone.forEach(entity => entity.discard())
    displays.forEach(display => level.addFreshEntity(display))
  }
  const createDisplay = (server, at, yaw, scale, billboard, lines) => {
    const level = server.overworld()
    const tag = $TagParser.parseTag(`{id:"minecraft:text_display",Pos:[${at.x.toFixed(4)}d,${at.y.toFixed(4)}d,${at.z.toFixed(4)}d],Rotation:[${yaw}.0f,0.0f],` +
      `Tags:["${DISPLAY_TAG}"],Invulnerable:1b,billboard:"${billboard}",alignment:"left",line_width:${BOARD.lineWidth},background:${BOARD.background | 0},` +
      `brightness:{sky:15,block:15},transformation:{translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[${scale}f,${scale}f,${scale}f]}}`)
    tag.putString('text', $Serializer.toJson(lines, server.registryAccess()))
    return $EntityType['create(net.minecraft.nbt.CompoundTag,net.minecraft.world.level.Level)'](tag, level).get()
  }

  // Both halves hang from their lower edge, so the shorter one gets empty lines. This counts lines like the client wraps them.
  const WIDTHS = { i: 2, l: 3, t: 4, I: 4, f: 5, k: 5, ' ': 4, '.': 2, ',': 2, ':': 2, '!': 2, "'": 2 }
  const widthOf = word => {
    let width = 0
    for (let i = 0; i < word.length; i++) width += WIDTHS[word.charAt(i)] || 6
    return width
  }
  const linesOf = sentence => {
    let lines = 1
    let used = 0
    String(sentence).split(' ').forEach(word => {
      let width = widthOf(word)
      if (used > 0 && used + 4 + width > BOARD.lineWidth) {
        lines++
        used = width
      } else used += (used > 0 ? 4 : 0) + width
    })
    return lines
  }
  const half = numbers => {
    const out = { text: Text.empty(), lines: 0 }
    numbers.forEach((i, index) => {
      let line = text(`lastbastion.rules.${i}.text`)
      if (index > 0) out.text.append('\n\n')
      out.text.append(text(`lastbastion.rules.${i}.title`).gold().bold()).append('\n').append(line)
      out.lines += 1 + linesOf(line.getString()) + (index > 0 ? 1 : 0)
    })
    return out
  }

  // "look" is what the admin looks at: { pos, x, y, z, face } with the exact point and the side of the block.
  const setBoard = (server, look) => {
    const normal = { x: look.face.getX(), z: look.face.getZ() }
    const halfway = Math.ceil(BOARD.rules / 2)
    const numbers = ruleNumbers()
    const halves = [half(numbers.slice(0, halfway)), half(numbers.slice(halfway))]
    const lines = Math.max(halves[0].lines, halves[1].lines)
    const blocksPerPixel = 0.025 * BOARD.scale
    const aside = (BOARD.lineWidth * blocksPerPixel + BOARD.gap) / 2
    const right = { x: normal.z, z: -normal.x } // of somebody who reads the panel
    const round = value => Math.round(value * 2) / 2
    const y = round(look.y) - lines * 10 * blocksPerPixel / 2
    const displays = halves.map((part, index) => {
      for (let i = part.lines; i < lines; i++) part.text.append('\n ')
      let side = index === 0 ? -aside : aside
      let at = {
        x: (normal.x ? look.x : round(look.x)) + normal.x * 0.03 + right.x * side,
        y: y,
        z: (normal.z ? look.z : round(look.z)) + normal.z * 0.03 + right.z * side
      }
      return createDisplay(server, at, Math.round(look.face.getYaw()), BOARD.scale, 'fixed', part.text)
    })
    setPos(server, 'board', look.pos)
    replaceDisplays(server, 'board', displays)
  }

  // The label over the button. On a wall it lies flat, on a floor or ceiling it turns to the reader.
  const setAcceptButton = (server, pos) => {
    setPos(server, 'accept', pos)
    const state = server.overworld().getBlockState(pos)
    const properties = {}
    state.getValues().forEach((property, value) => { properties[String(property.getName())] = value })
    const facing = properties.facing
    const onWall = facing && String(properties.face) === 'wall'
    const at = { x: pos.getX() + 0.5, y: pos.getY() + (onWall ? 0.75 : 0.6), z: pos.getZ() + 0.5 }
    if (onWall) {
      at.x -= facing.getX() * 0.47
      at.z -= facing.getZ() * 0.47
    }
    const label = text('lastbastion.rules.button').green().bold()
    replaceDisplays(server, 'accept', [createDisplay(server, at, onWall ? Math.round(facing.getYaw()) : 0, 0.8, onWall ? 'fixed' : 'center', label)])
  }

  // --- death in the castle: keep items and levels, no gravestone ---
  // Switches keepInventory on for the few lines of vanilla that drop the loot, so Curios and GraveStone follow it as well.
  let forcedRule = null
  const releaseRule = server => {
    if (!forcedRule) return
    forcedRule.set(false, server)
    forcedRule = null
  }
  NativeEvents.onEvent($EventPriority.LOWEST, $LivingDeath, lb.safe('castle death', event => {
    const player = event.getEntity()
    if (!(player instanceof $ServerPlayer) || player.isSpectator()) return
    const level = player.serverLevel()
    if (!lb.castle.isInside(level, player.blockPosition())) return
    const rule = level.getGameRules().getRule($GameRules.RULE_KEEPINVENTORY)
    if (rule.get()) return
    forcedRule = rule
    rule.set(true, player.server)
    record(player.server, player).putBoolean('kept', true)
  }))
  NativeEvents.onEvent($EventPriority.LOWEST, $LivingDrops, lb.safe('castle drops', event => {
    const entity = event.getEntity()
    if (entity instanceof $ServerPlayer) releaseRule(entity.server)
  }))
  NativeEvents.onEvent($EventPriority.HIGHEST, $Clone, lb.safe('castle respawn', event => {
    const player = event.getEntity()
    if (!event.isWasDeath() || !(player instanceof $ServerPlayer) || !peek(player.server, player).getBoolean('kept')) return
    const old = event.getOriginal()
    record(player.server, player).remove('kept')
    player.getInventory().replaceWith(old.getInventory())
    player.experienceLevel = old.experienceLevel
    player.totalExperience = old.totalExperience
    player.experienceProgress = old.experienceProgress
  }))

  // --- events ---
  // Vanilla puts everybody without a bed on top of the roof over the world spawn.
  NativeEvents.onEvent($RespawnPosition, lb.safe('respawn place', event => {
    const player = event.getEntity()
    const transition = event.getDimensionTransition()
    if (player.getRespawnPosition() !== null && !transition.missingRespawnBlock()) return
    const spawn = spawnOf(player.server)
    if (!spawn || lb.levelId(transition.newLevel()) !== 'minecraft:overworld') return
    event.setDimensionTransition(new $DimensionTransition(player.server.overworld(), new $Vec3(spawn.x, spawn.y, spawn.z), $Vec3.ZERO,
      spawn.yaw, spawn.pitch, transition.missingRespawnBlock(), transition.postDimensionTransition()))
  }))

  NativeEvents.onEvent($EntityJoin, lb.safe('hall display', event => {
    if (!event.loadedFromDisk()) return
    const entity = event.getEntity()
    if (!entity.getTags().contains(DISPLAY_TAG)) return
    const server = event.getLevel().getServer()
    const uuid = String(entity.getUuid())
    if (displaysOf(server, 'board').indexOf(uuid) < 0 && displaysOf(server, 'accept').indexOf(uuid) < 0) event.setCanceled(true)
  }))

  // s08_defense.js adds the Memory Heart button here.
  const buttons = { accept: tryAccept }
  // Runs after the castle protection and only sees what it allowed.
  NativeEvents.onEvent($EventPriority.HIGHEST, $RightClickBlock, lb.safe('tutorial buttons', event => {
    const level = event.getLevel()
    if (level.isClientSide() || event.getHand() !== $InteractionHand.MAIN_HAND) return
    const pos = event.getPos()
    const server = level.getServer()
    Object.keys(buttons).forEach(key => {
      let place = posOf(server, key)
      if (!place || place.x !== pos.getX() || place.y !== pos.getY() || place.z !== pos.getZ()) return
      if (lb.levelId(level) === 'minecraft:overworld') buttons[key](event.getEntity())
    })
  }))

  PlayerEvents.loggedIn(event => {
    const player = event.player
    if (isLocked(event.server, player) && !isBuilder(player)) sendToHall(event.server, player)
  })

  ServerEvents.tick(event => {
    const server = event.server
    releaseRule(server) // only if somebody stopped the drops
    if (server.getTickCount() % CONFIG.hallCheckTicks === 0) checkHall(server)
  })

  lb.hall = {
    spawnOf: spawnOf, areaOf: areaOf, workingArea: workingArea, posOf: posOf, setPos: setPos, setSpawn: setSpawn, setArea: setArea,
    setBoard: setBoard, setAcceptButton: setAcceptButton, buttons: buttons, hasAccepted: hasAccepted, isLocked: isLocked,
    showRules: showRules, tryAccept: tryAccept, reset: reset, record: record, peek: peek, state: hall,
    playersOf: playersOf, sound: sound, title: title, giveItems: giveItems,
    firstDefense: player => advancement(player, FIRST_DEFENSE, true)
  }
})()
