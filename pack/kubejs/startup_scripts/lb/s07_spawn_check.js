// S07 spawns: hands every mob that is about to spawn to s07_danger.js
// Structures spawn their mobs on the chunk workers. All server scripts share one lock, so a listener there would make the worker wait for
// the running script; if that script waits for a chunk, the server hangs for good. This listener only takes the lock of the startup scripts
// and leaves the worker at once. It can't be removed, and startup scripts run only once, so /reload never adds a second one.
global.lbSpawn = { check: null } // s07_danger.js puts its function here at every load
;(() => {
  const $ServerLevel = Java.loadClass('net.minecraft.server.level.ServerLevel')
  Java.loadClass('net.neoforged.neoforge.common.NeoForge').EVENT_BUS['addListener(net.neoforged.bus.api.EventPriority,boolean,java.lang.Class,java.util.function.Consumer)'](
    Java.loadClass('net.neoforged.bus.api.EventPriority').NORMAL, false,
    Java.loadClass('net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent'),
    event => { if (event.getLevel() instanceof $ServerLevel && global.lbSpawn.check) global.lbSpawn.check(event) })
})()
