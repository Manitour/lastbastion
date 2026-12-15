// S09 story bosses: every number and list in one place (after a change: restart the server or reopen the world)
// priority: 100

// The places are no numbers of the running game: /lb boss place stores them in the war ledger, /lb boss arena and /lb boss altar correct them.
// The orc waves are in pack/kubejs/data/lastbastion/gateways/orc_war_camp.json.
const LB_BOSSES = {
  // health    factor on the boss's own maximum, before the bonus for extra players
  // perExtraPlayer  0.6: +60 % health for every player in the arena beyond the first. Who comes later is added, nobody is taken away
  // damage    factor on the boss's own attack damage
  // maxHeal   the boss heals at most this much at once (the Orc Lord heals himself every second). 0: no limit
  // site      spot: x and z where the site is placed. load: radius in chunks that must be ready first
  //           structure: placed with /place structure. Without it the orc camp below is built
  // sleeper   the boss as it waits in its site, and how the altar calls it back
  // arena     box around the place where the boss waits, in blocks: front is where it looks, side is left and right
  // altar     distance in front of the boss. The orc altar is the middle of the camp
  bosses: {
    orc_lord: {
      ring: 1, entity: 'tensura:orc_lord', health: 2.5, perExtraPlayer: 0.6, damage: 0.4, maxHeal: 1, bar: true,
      gateway: 'lastbastion:orc_war_camp',
      minions: ['tensura:orc'],
      site: { x: 4044, z: 108, load: 4 },
      arena: { front: 28, back: 28, side: 28, down: 8, up: 24 }
    },
    dead_king: {
      ring: 2, entity: 'irons_spellbooks:dead_king', health: 1, perExtraPlayer: 0.6, damage: 1, maxHeal: 0, bar: false,
      sleeper: 'irons_spellbooks:dead_king_corpse',
      minions: ['irons_spellbooks:summoned_zombie', 'irons_spellbooks:summoned_skeleton', 'irons_spellbooks:catacombs_zombie'],
      site: { x: -5912, y: 0, z: 1384, load: 8, structure: 'irons_spellbooks:catacombs' },
      arena: { front: 31, back: 3, side: 14, down: 5, up: 15 }, // the throne hall
      altar: 8
    },
    frostmaw: {
      ring: 3, entity: 'mowziesmobs:frostmaw', health: 3, perExtraPlayer: 0.5, damage: 1, maxHeal: 0, bar: false,
      sleeper: 'mowziesmobs:frostmaw',
      minions: [],
      site: { x: 12440, y: 65, z: -6856, load: 4, structure: 'mowziesmobs:frostmaw_spawn' },
      arena: { front: 32, back: 32, side: 32, down: 10, up: 30 },
      altar: 14
    }
  },

  maxPlayerFactor: 6,     // never more than 6 times the health, however many players fight
  // The most one hit of a boss does to a player, before his armour. 22 leaves a healthy player in iron armour 1.5 of 20 health.
  // direct: for damage that ignores armour.
  maxHit: { armor: 22, direct: 16 },

  pauseMinutes: 20,       // after a kill, per altar
  lostPauseMinutes: 3,    // after a lost fight
  emptySeconds: 30,       // the fight is lost when no living player is in the arena for this long
  riseSeconds: 40,        // a boss that has not appeared by then is not coming
  outsideSeconds: 3,      // a boss outside the arena for this long comes back to its place
  signSeconds: 5,         // how often the relic signs are checked

  // Other scripts and mods change the health of these bosses with these modifiers; the story fight removes them.
  foreignModifiers: ['lastbastion:distance_health', 'lastbastion:distance_damage', 'irons_spellbooks:player_scale'],

  sounds: { summon: 'minecraft:entity.wither.spawn', half: 'minecraft:event.raid.horn', won: 'minecraft:ui.toast.challenge_complete', lost: 'minecraft:block.beacon.deactivate' },

  // The two ways into the Labyrinth. /lb labyrinth protect claims the chunk of each place and this many chunks around it.
  labyrinth: { name: 'Labyrinth Entrance', subConfig: 'labyrinth', radius: 1, places: [[-1800, -1848], [-1671, -1511]] },

  // Arenas are server claims like the castle, with their own settings. E = everyone. Nothing is broken or placed there, the rest is as outside.
  // The Labyrinth entrances have the same settings under another name.
  claim: {
    subConfig: 'arena',
    options: {
      'claims.name': 'Boss Arena',
      'claims.protection.exceptions.playersByPlayers': true, // PvP like outside
      'claims.protection.exceptions.playersByMobs': true,
      'claims.protection.exceptions.playersByOther': true,
      'claims.protection.exceptions.playersRedirect': true,
      'claims.protection.exceptions.entitiesByPlayers': 'E',
      'claims.protection.exceptions.entitiesByMobs': 'E',
      'claims.protection.exceptions.entitiesByOther': 'E',
      'claims.protection.exceptions.entitiesRedirect': true,
      'claims.protection.exceptions.entitiesByExplosions': true,
      'claims.protection.exceptions.itemUse': 'E',           // weapons with abilities, scrolls, potions. Buckets and blocks stay forbidden
      'claims.protection.exceptions.platesByPlayers': 'E',
      'claims.protection.exceptions.chorusFruitTeleport': 'E',
      'claims.protection.exceptions.groups.block.anyItemInteract.Castle': 'E', // doors, levers, chests
      'claims.protection.exceptions.groups.block.anyItemInteract.Arena': 'E'   // the vaults in the Catacombs
    }
  },

  // How the orcs of the three waves look and what they carry.
  orcs: {
    weapons: ['minecraft:iron_sword', 'minecraft:stone_sword'], // no axes: orcs with axes go and cut wood
    armor: ['minecraft:leather_chestplate', 'minecraft:chainmail_chestplate'],
    armorChance: 0.4,
    colors: [-14540254, -11184811, -2239048, -11850209, -7640241]
  },

  // The orc war camp: Tensura's own orc tents around free ground, with a palisade. x and z count from the middle.
  camp: {
    half: 26,               // the palisade runs at this distance ...
    corner: 40,             // ... and cuts the corners where |x| + |z| is more than this
    clear: 5,               // trees go up to this far outside: orcs with axes fell every log that touches leaves
    gate: 3,                // half the width of the two gates, east and west
    wall: ['minecraft:spruce_log', 'minecraft:stripped_spruce_log', 'minecraft:dark_oak_log'],
    // door: the side the entrance looks at. Size and the door side of the template file: templates below
    tents: [
      { x: -9, z: -21, door: 'south', template: 'orc_village_big_tent_1' },
      { x: 9, z: -21, door: 'south', template: 'orc_village_small_tent_1' },
      { x: -9, z: 21, door: 'north', template: 'orc_village_small_tent_2' },
      { x: 9, z: 21, door: 'north', template: 'orc_village_big_tent_3' },
      { x: -21, z: -10, door: 'east', template: 'orc_village_small_tent_3' },
      { x: 21, z: 10, door: 'west', template: 'orc_village_small_tent_4' }
    ],
    templates: { big: { size: [9, 7], door: 'north' }, small: { size: [8, 7], door: 'west' } },
    fires: [[0, -20], [0, 20], [-20, 9], [20, -9]]
  }
}
