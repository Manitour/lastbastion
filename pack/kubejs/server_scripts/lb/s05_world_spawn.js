// S05 world spawn at 0,0 with spawn radius 0, set once per world (/lb hall spawn of S08 moves it for good)
const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
const $GameRules = Java.loadClass('net.minecraft.world.level.GameRules')
// The surface at 0,0 in the world of the pack (seed 3931107). Not looked up: a script must never load a chunk.
const SPAWN_Y = 112 // measured 2026-12-15 (top of the leaves at 0,0); vanilla still puts a new player on the surface there

ServerEvents.loaded(event => {
  const server = event.server
  if (LB.isFrozen(server) || LB.ledger(server).getBoolean('spawn_set')) return
  const level = server.overworld()
  level.setDefaultSpawnPos(new $BlockPos(0, SPAWN_Y, 0), 0)
  level.getGameRules().getRule($GameRules.RULE_SPAWN_RADIUS).set(0, server)
  LB.ledger(server).putBoolean('spawn_set', true)
  console.info(`World spawn set to 0 ${SPAWN_Y} 0`)
})
