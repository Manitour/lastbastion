// S07 danger and castle rules: every number and list in one place (after a change: restart the server or reopen the world)
// priority: 100

// "Distance" is always the larger of |x| and |z| (a square, like the border), times the coordinate scale of the dimension:
// a Nether mob at 1,000 counts as 8,000, a Twilight Forest mob at 8,000 counts as 1,000.
const LB_DANGER = {
  // Hostile mobs get stronger with distance. Set once per mob, kept over restarts.
  scaling: {
    startsAt: 300,          // no bonus up to here
    healthPer1000: 0.05,    // +5 % max health per 1,000 blocks beyond startsAt
    damagePer1000: 0.03,    // +3 % attack damage per 1,000 blocks beyond startsAt (melee: arrows and spells have their own damage)
    // Never scaled: everything in the tag bossTag plus these. S09 tunes bosses.
    bossTag: 'c:bosses',
    bosses: [],
    // No bonus in these dimensions: their coordinates have nothing to do with the rings.
    notIn: ['tensura:labyrinth', 'tensura:boss_area', 'mysticism:kamui_dimension'],
    // Summons and copies of players, and the training dummy. Tamed mobs and Tensura subordinates are found by their owner.
    never: ['irons_spellbooks:summoned_zombie', 'irons_spellbooks:summoned_skeleton', 'irons_spellbooks:summoned_vex',
      'twilightforest:loyal_zombie', 'mowziesmobs:umvuthana_follower_player', 'mowziesmobs:umvuthana_crane_player',
      'tensura:clone', 'tensura:training_dummy']
  },

  // Mobs of these mods are never blocked or scaled.
  ignoredMods: ['easy_npc'],

  // No hostile mobs that come by themselves this close to 0,0 in the Overworld, nor anywhere in the protected castle below
  // (it follows /lb castle set). Not listed, so they still work:
  // SPAWNER (also Gateways), TRIAL_SPAWNER, COMMAND (/summon), SPAWN_EGG, DISPENSER, BUCKET, MOB_SUMMONED, TRIGGERED, STRUCTURE.
  castleZone: {
    radius: 300,
    spawnTypes: ['NATURAL', 'CHUNK_GENERATION', 'PATROL', 'EVENT', 'REINFORCEMENT', 'JOCKEY'] // EVENT: sieges and raids, bosses excepted
  },

  // A ring of the Overworld is liberated once the next ring is open (/lb close takes it back). Other dimensions never are. Structures with their own mobs (Nether fortress,
  // pillager outpost, ocean monument, witch hut) keep them.
  liberatedRings: {
    chance: 0.3,            // this share of the natural hostile spawns stays
    maxNearby: 21,          // ... and only while fewer hostile mobs than this are around (vanilla fills up to 70 per player; groups go a bit over it)
    nearbyRadius: 192,      // blocks around the new mob, so that the whole area around a player counts
    spawnTypes: ['NATURAL', 'CHUNK_GENERATION', 'PATROL']
  },

  // The protected castle: a server claim of Open Parties and Claims, in whole chunks.
  castle: {
    defaultArea: [-112, -416, 175, 79],   // x1, z1, x2, z2. /lb castle set overrides it
    defaultInSingleplayer: false,          // false: a singleplayer world stays free to build until /lb castle set
    maxChunks: 1600,                       // /lb castle set refuses more than this
    subConfig: 'castle',                   // name of the claim's settings in Open Parties and Claims

    // Settings of the claim. Everything else keeps the strict default of the mod. E = everyone.
    // The lists behind the "Castle" groups are in config/openpartiesandclaims-server.toml.
    options: {
      'claims.name': 'The Last Bastion',
      'claims.protection.exceptions.playersByPlayers': false, // no PvP
      'claims.protection.exceptions.playersByMobs': true,
      'claims.protection.exceptions.playersByOther': true,    // arrows and spells of monsters. Those of players count as the player
      'claims.protection.exceptions.playersRedirect': true,
      'claims.protection.exceptions.platesByPlayers': 'E',
      'claims.protection.exceptions.groups.block.anyItemInteract.Castle': 'E',
      'claims.protection.exceptions.groups.item.interact.Castle': 'E',
      'claims.protection.exceptions.groups.entity.anyItemInteract.Castle': 'E'
    },

    // Blocks with these tags open only where /lb depot set registered them, except the second list: an ender chest holds only its user's things.
    containers: ['c:chests', 'c:barrels'],
    openContainers: ['c:chests/ender'],
    // Items with these tags are never used on a castle block, whatever the block allows. Create takes every wrench for its own.
    bannedItems: ['c:tools/wrench']
  }
}
