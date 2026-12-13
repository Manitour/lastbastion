// S05 world spawn on the surface at 0,0 with spawn radius 0, set once per world (/lb hall spawn of S08 moves it for good)
const $Heightmap = Java.loadClass('net.minecraft.world.level.levelgen.Heightmap$Types')
const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
const $GameRules = Java.loadClass('net.minecraft.world.level.GameRules')

ServerEvents.loaded(event => {
  const server = event.server
  const data = server.persistentData
  const ledger = data.getCompound('lb')
  if (ledger.getBoolean('spawn_set')) return

  const level = server.overworld()
  level.getChunk(0, 0)
  const y = level.getHeight($Heightmap.MOTION_BLOCKING_NO_LEAVES, 0, 0)
  level.setDefaultSpawnPos(new $BlockPos(0, y, 0), 0)
  level.getGameRules().getRule($GameRules.RULE_SPAWN_RADIUS).set(0, server)

  ledger.putBoolean('spawn_set', true)
  data.put('lb', ledger)
  console.info(`World spawn set to 0 ${y} 0`)
})
