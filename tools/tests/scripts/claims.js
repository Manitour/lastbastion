// Structure step 4: castle and arenas through LB.claims.apply. "claims": counts the server claim chunks of each group, clears and sets the
// castle and the orc arena again (counts must come back the same), and a mock player (no admin) tries to break a block in both.
// priority: -14
;(() => {
  const $OpenPac = Java.loadClass('xaero.pac.common.server.api.OpenPACServerAPI')
  const $Owners = Java.loadClass('xaero.pac.common.claims.api.SpecialClaimOwners')
  const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
  const log = T.log
  const OVERWORLD = $RL.parse('minecraft:overworld')
  const counts = s => {
    const api = $OpenPac.get(s)
    const main = api.getPlayerConfigManager().getServerClaimConfig()
    const names = {}
    ;['castle', 'arena', 'labyrinth'].forEach(n => { if (main.subConfigExists(n)) names[main.getSubConfig(n).getSubIndex()] = n })
    const out = {}
    const claims = api.getServerClaimsManager()
    const dim = claims.hasPlayerInfo($Owners.SERVER) ? claims.getPlayerInfo($Owners.SERVER).getDimension(OVERWORLD) : null
    if (dim) dim.getStream().forEach(list => {
      let name = names[list.getClaimState().getSubConfigIndex()] || `index ${list.getClaimState().getSubConfigIndex()}`
      list.getStream().forEach(pos => { out[name] = (out[name] || 0) + 1 })
    })
    return JSON.stringify(out)
  }
  const tryBreak = (s, p, x, y, z) => {
    const pos = new $BlockPos(x, y, z)
    s.overworld().setBlockAndUpdate(pos, Java.loadClass('net.minecraft.world.level.block.Blocks').STONE.defaultBlockState())
    const done = p.gameMode.destroyBlock(pos)
    return `${done ? 'BROKEN' : 'kept'} (${s.overworld().getBlockState(pos)})`
  }
  T.tests.claims = s => {
    let castle = null
    let arena = null
    return [
      [1, () => {
        castle = LB.castle.areaOf(s)
        arena = LB.sites.arenaOf(s, 'orc_lord')
        log(`claims at start: ${counts(s)} castle area ${JSON.stringify(castle)} (${LB.castle.countOf(castle)} chunks)`)
        LB.castle.clear(s)
        log(`castle cleared: ${counts(s)}`)
        LB.castle.set(s, castle.x1, castle.z1, castle.x2, castle.z2)
        log(`castle set again: ${counts(s)}`)
        LB.sites.setArena(s, 'orc_lord', [arena.x1, arena.y1, arena.z1, arena.x2, arena.y2, arena.z2])
        log(`orc arena set again: ${counts(s)}`)
        const p = T.r1.bot(s, 'LBClaim', 'd1')
        p.setGameMode(Java.loadClass('net.minecraft.world.level.GameType').SURVIVAL)
        p.teleportTo(150.5, 121, -40.5); T.track(p)
      }],
      [20, () => {
        const p = T.players.LBClaim
        log(`break in the castle: ${tryBreak(s, p, 150, 120, -38)}`)
        p['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'](s.overworld(), arena.x1 + 3.5, arena.y2 - 3, arena.z1 + 3.5, 0, 0); T.track(p)
      }],
      [20, () => {
        const p = T.players.LBClaim
        log(`break in the orc arena: ${tryBreak(s, p, arena.x1 + 3, arena.y2 - 4, arena.z1 + 5)}`)
        log(`claims at the end: ${counts(s)}`)
        T.leave(s, 'LBClaim')
      }]
    ]
  }
})()
