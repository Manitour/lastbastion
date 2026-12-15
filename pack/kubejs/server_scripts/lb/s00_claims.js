// S00 claims: server claims of Open Parties and Claims, one named group of settings per use: castle (s07_castle.js), boss arenas and the
// Labyrinth entrances (s09_sites.js)
// priority: 85
(() => {
  const $OpenPac = Java.loadClass('xaero.pac.common.server.api.OpenPACServerAPI')
  const $Owners = Java.loadClass('xaero.pac.common.claims.api.SpecialClaimOwners')
  const OVERWORLD = Java.loadClass('net.minecraft.resources.ResourceLocation').parse('minecraft:overworld')

  const settingsOf = (server, name) => {
    const main = $OpenPac.get(server).getPlayerConfigManager().getServerClaimConfig()
    return main.subConfigExists(name) ? main.getSubConfig(name) : main.createSubConfig(name)
  }

  // boxes: [{ x1, z1, x2, z2 }] in blocks. After this the group owns exactly the chunks of these boxes, except those of another server claim.
  // takeOver: also the chunks of other server claims (the castle wins against the admins' own server claims; arenas leave the castle alone).
  const apply = (server, name, options, boxes, takeOver) => {
    if (LB.isFrozen(server)) return
    const api = $OpenPac.get(server)
    const claims = api.getServerClaimsManager()
    const settings = settingsOf(server, name)
    const index = settings.getSubIndex()
    Object.keys(options).forEach(id => {
      const option = api.getPlayerConfigManager().getOptionForId(id)
      const result = option ? String(settings.tryToSet(option, options[id])) : 'unknown option'
      if (result !== 'SUCCESS') console.error(`Claim ${name}: ${id} was not set (${result})`)
    })
    const wanted = {}
    boxes.forEach(box => {
      for (let x = box.x1 >> 4; x <= box.x2 >> 4; x++) for (let z = box.z1 >> 4; z <= box.z2 >> 4; z++) wanted[`${x} ${z}`] = [x, z]
    })
    const stale = []
    const dimension = claims.hasPlayerInfo($Owners.SERVER) ? claims.getPlayerInfo($Owners.SERVER).getDimension(OVERWORLD) : null
    if (dimension) {
      dimension.getStream().forEach(list => {
        if (list.getClaimState().getSubConfigIndex() !== index) return
        list.getStream().forEach(pos => { if (!wanted[`${pos.x} ${pos.z}`]) stale.push(pos) })
      })
    }
    stale.forEach(pos => claims.unclaim(OVERWORLD, pos.x, pos.z))
    let added = 0
    Object.keys(wanted).forEach(key => {
      const x = wanted[key][0]
      const z = wanted[key][1]
      const claim = claims.get(OVERWORLD, x, z)
      if (claim && claim.getPlayerId().equals($Owners.SERVER) && (!takeOver || claim.getSubConfigIndex() === index)) return
      claims.claim(OVERWORLD, $Owners.SERVER, index, x, z, false)
      added++
    })
    if (added || stale.length) console.info(`Claim ${name}: ${added} chunks added, ${stale.length} removed`)
  }

  // Whether the player may build in the chunks of this group (members, admins in server claim mode).
  const ACCESS = 'hasChunkAccess(xaero.pac.common.server.player.config.api.v2.IPlayerConfigAPI,net.minecraft.world.entity.Entity)'
  const hasAccess = (server, name, player) => $OpenPac.get(server).getChunkProtection()[ACCESS](settingsOf(server, name), player)

  LB.claims = { apply: apply, hasAccess: hasAccess }
})()
