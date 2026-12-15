// Test harness: mock players (tools/tests/mock) and a step runner. Not part of the pack: tools/tests/run.ps1 copies it in and out.
// priority: 1
const T = (() => {
  const $Profile = Java.loadClass('com.mojang.authlib.GameProfile')
  const $Uuid = Java.loadClass('java.util.UUID')
  const $Cookie = Java.loadClass('net.minecraft.server.network.CommonListenerCookie')
  const $SP = Java.loadClass('net.minecraft.server.level.ServerPlayer')
  const $Conn = Java.loadClass('net.minecraft.network.Connection')
  const $Flow = Java.loadClass('net.minecraft.network.protocol.PacketFlow')
  const $Reason = Java.loadClass('net.minecraft.world.entity.Entity$RemovalReason')
  const $Hit = Java.loadClass('net.minecraft.world.phys.BlockHitResult')
  const $Vec3 = Java.loadClass('net.minecraft.world.phys.Vec3')
  const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
  const $Dir = Java.loadClass('net.minecraft.core.Direction')
  const $Hand = Java.loadClass('net.minecraft.world.InteractionHand')
  const log = m => console.info(`LBT ${m}`)
  const $Mock = Java.loadClass('lbmock.Mock')
  const players = {}
  const join = (server, name, n) => { const p = $Mock.join(server, name, `00000000-0000-4000-8000-0000000000${n}`); players[name] = p; return p }
  const leave = (server, name) => { if (!players[name]) return; $Mock.leave(server, name); delete players[name] }
  const respawn = (server, name) => { const p = $Mock.respawn(server, name); players[name] = p; return p }
  const click = (p, x, y, z, dir) => {
    const hit = new $Hit(new $Vec3(x + 0.5, y + 0.5, z + 0.5), $Dir[dir], new $BlockPos(x, y, z), false)
    return String(p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), $Hand.MAIN_HAND, hit))
  }
  const cmd = (p, line) => p.server.runCommand(`execute as ${p.getUuid()} at @s run ${line}`)
  // A fake player sends no movement packets, so the chunk map has to be told where it is after a teleport in the same level.
  const track = p => p.serverLevel().getChunkSource().move(p)
  const where = p => `${p.getX().toFixed(1)} ${p.getY().toFixed(1)} ${p.getZ().toFixed(1)}`
  const inv = p => {
    const out = []
    for (let i = 0; i < p.getInventory().getContainerSize(); i++) { let s = p.getInventory().getItem(i); if (!s.isEmpty()) out.push(`${s.getCount()}x${s.getId()}`) }
    return out.join(',') + ` L${p.experienceLevel}`
  }
  const run = (server, name, steps) => {
    const next = i => {
      if (i >= steps.length) return
      let wait = steps[i][0]
      server.scheduleInTicks(wait, () => {
        let again = false // a step that returns "again" runs again a second later
        try { again = steps[i][1]() === 'again' } catch (e) { log(`STEP ${i} ERROR ${e}`) }
        let sent = String($Mock.drain()).split(' | ').filter(x => !/openpartiesandclaims|Codex entry|ProgressiveStages|progressivestages|enforcement|Soul Energy/.test(x)).join(' | '); if (sent) log(`   >> ${sent}`)
        if (again) {
          steps[i][0] = 20
          next(i)
        } else next(i + 1)
      })
    }
    next(0)
  }
  // Runs the named tests one after the other, then says LBTEST-ALL-DONE (run.ps1 waits for it).
  const tests = {}
  const queue = (server, names) => {
    if (names.length === 0) return server.runCommandSilent('say LBTEST-ALL-DONE')
    const name = names[0]
    if (!tests[name]) { log(`NO TEST ${name}`); return queue(server, names.slice(1)) }
    log(`===== ${name}`)
    let steps
    try { steps = tests[name](server) } catch (e) { log(`TEST ${name} ERROR ${e}`); return queue(server, names.slice(1)) }
    steps.push([1, () => queue(server, names.slice(1))])
    run(server, name, steps)
  }
  ServerEvents.commandRegistry(event => {
    const C = event.commands
    const $Str = Java.loadClass('com.mojang.brigadier.arguments.StringArgumentType')
    event.register(C.literal('lbtest').requires(s => s.hasPermission(2)).then(C.argument('names', $Str.greedyString()).executes(c => {
      queue(c.source.server, String($Str.getString(c, 'names')).split(' ').filter(n => n))
      return 1
    })))
  })
  return { tests: tests, track: track, join: join, leave: leave, respawn: respawn, click: click, cmd: cmd, where: where, inv: inv, run: run, log: log, players: players }
})()
