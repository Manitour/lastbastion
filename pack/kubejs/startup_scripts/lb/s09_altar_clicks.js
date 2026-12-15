// S09 altars: hands clicks on blocks to s09_bosses.js, also the ones a claim has cancelled
// Open Parties and Claims cancels clicks in a boss arena first, and NativeEvents never sees cancelled events. So this listens on the event
// bus itself. Such a listener can't be removed, and startup scripts run only once, so /reload never adds a second one.
global.lbAltar = { click: null } // s09_bosses.js puts its function here at every load

Java.loadClass('net.neoforged.neoforge.common.NeoForge').EVENT_BUS['addListener(net.neoforged.bus.api.EventPriority,boolean,java.lang.Class,java.util.function.Consumer)'](
  Java.loadClass('net.neoforged.bus.api.EventPriority').HIGHEST, true,
  Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$RightClickBlock'),
  event => { if (global.lbAltar.click && !event.getLevel().isClientSide()) global.lbAltar.click(event) })
