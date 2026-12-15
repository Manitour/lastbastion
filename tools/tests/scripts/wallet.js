// S11c wallet tests (Last Bastion Core mod): walletA in a first run, walletB after a restart on the same world copy
// priority: -7
;(() => {
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const $WS = Java.loadClass('lastbastion.core.WalletServer')
  const $Act = Java.loadClass('lastbastion.core.WalletActionPayload')
  const $Level = Java.loadClass('net.minecraft.world.level.Level')
  const log = T.log
  const C = 'lastbastion:copper_crown', S = 'lastbastion:silver_crown', G = 'lastbastion:gold_crown'
  const NAME = 'LBWallet'
  const bot = s => { const p = T.players[NAME] || T.join(s, NAME, '61'); if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() } p.setGameMode($GT.SURVIVAL); return p }
  const P = () => T.players[NAME]
  const wallet = p => `wallet c=${$WS.count(p, C)} s=${$WS.count(p, S)} g=${$WS.count(p, G)}`
  const ground = s => { let n = 0; s.getAllLevels().forEach(l => l.getAllEntities().forEach(e => { if (e && String(e.type) === 'minecraft:item' && String(e.getItem().getId()).indexOf('lastbastion:') === 0) n += e.getItem().getCount() })); return n }
  const state = (s, p) => `${wallet(p)} | inv ${T.inv(p)} | coins on ground ${ground(s)}`
  const act = (p, deposit, coin, n) => $WS.handle(p, new $Act(deposit, coin, n))
  const fill = (p, id) => { for (let i = 0; i < 36; i++) p.getInventory().setItem(i, Item.of(id, 64)) }

  T.tests.walletA = s => [
    [1, () => { s.runCommandSilent('kill @e[type=item]'); const p = bot(s); p.getInventory().clearContent(); log(`start ${state(s, p)}`)
      p.getInventory().setItem(0, Item.of(C, 37)); p.getInventory().setItem(5, Item.of(C, 64)); p.getInventory().setItem(40, Item.of(S, 12)); p.getInventory().setItem(20, Item.of(G, 3)); p.getInventory().setItem(3, Item.of('minecraft:bread', 5))
      log(`given ${state(s, p)}`); act(p, true, '', 0); log(`deposit (expect c101 s12 g3, only bread left) ${state(s, p)}`) }],
    [1, () => { const p = P(); act(p, false, C, 1); log(`withdraw 1 copper ${state(s, p)}`); act(p, false, C, 10); log(`withdraw 10 copper (expect 11 in inv, 90 in wallet) ${state(s, p)}`) }],
    [1, () => { const p = P(); act(p, false, C, 0); act(p, false, C, 65); act(p, false, C, -5); act(p, false, 'minecraft:diamond', 1); act(p, false, G, 10); log(`bad requests, gold 10 of 3 (expect g0, 3 gold in inv) ${state(s, p)}`) }],
    [1, () => { const p = P(); act(p, true, '', 0); fill(p, 'minecraft:stone'); act(p, false, C, 10); act(p, false, S, 1); log(`full inventory (expect wallet c101 s12 g3, nothing on ground) ${state(s, p)}`) }],
    [1, () => { const p = P(); p.getInventory().setItem(7, Item.of(C, 60)); act(p, false, C, 10); log(`room for 4 only (expect 64 in slot, wallet c=37+... ) ${state(s, p)}`) }],
    [1, () => { const p = P(); p.getInventory().clearContent(); act(p, false, S, 10); act(p, false, S, 10); log(`silver 10 + 10 of 12 (expect s0, 12 in inv) ${state(s, p)}`); act(p, true, '', 0); log(`back in ${state(s, p)}`) }],
    [1, () => { const p = P(); s.runCommandSilent(`lb wallet ${NAME} copper_crown 1234`); s.runCommand(`lb wallet ${NAME}`); log(`after set 1234 ${state(s, p)}`) }],
    [1, () => { const p = P(); p.getInventory().clearContent(); p.teleportTo(190.5, 73, -44.5); T.track(p); p.getInventory().setItem(0, Item.of(C, 5)); p.kill(); log(`died alive=${p.isAlive()} at ${T.where(p)}`) }],
    [10, () => { const p = T.respawn(s, NAME); log(`respawned (expect c1234 s12 g3) ${state(s, p)}`) }],
    [5, () => { const p = P(); s.runCommand(`stage grant ${NAME} lastbastion:ring_2`); s.runCommand(`stage grant ${NAME} lastbastion:ring_2`); p['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'](s['getLevel(net.minecraft.resources.ResourceKey)']($Level.NETHER), 0.5, 100, 0.5, 0, 0); log(`nether ${String(p.serverLevel())} ${state(s, p)}`) }],
    [5, () => { const p = P(); p['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'](s.overworld(), 0.5, 200, 0.5, 0, 0); log(`back ${String(p.serverLevel())} ${state(s, p)}`); s.runCommandSilent('kill @e[type=item]'); T.leave(s, NAME) }]
  ]
  T.tests.walletB = s => [
    [1, () => { const p = bot(s); log(`after restart (expect c1234 s12 g3) ${state(s, p)}`); s.runCommand(`lb wallet ${NAME}`); s.runCommand('lb status'); T.leave(s, NAME) }]
  ]
})()
