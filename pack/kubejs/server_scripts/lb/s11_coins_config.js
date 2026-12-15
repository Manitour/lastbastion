// S11 coins: every number in one place (after a change: /reload)
// priority: 100

// Anchor: ordinary work earns about 1 silver crown (10 copper) in 10 minutes.
const LB_COINS = {
  // From the smallest to the largest. The wallet (mod/src/main/java/lastbastion/core/Coins.java) lists the same ids: change both.
  // changeRate of one kind are worth 1 of the next (also written in the tooltips in the lang file).
  coins: ['lastbastion:copper_crown', 'lastbastion:silver_crown', 'lastbastion:gold_crown'],
  changeRate: 10,

  // A player who puts goods into a depot chest gets copperPerBatch copper crowns for every full batch. What is left over counts for his next batch.
  // Names of the goods: s06_rings_config.js. With its amounts ring 1 pays 155 copper in total and ring 2 pays 160.
  depot: {
    copperPerBatch: 5,
    batch: { food: 64, andesite_alloy: 16, brass_ingot: 16, train_track: 32 }
  },

  // Hostile mobs that a player kills himself. Rings by distance, as in s07_danger.js. A ring that is not listed gives nothing. Looting changes nothing.
  mobs: {
    rings: {
      2: { chance: 0.04, min: 1, max: 2 },
      3: { chance: 0.06, min: 1, max: 3 }
    },
    // How the mob came into the world. Not listed, so they give nothing: SPAWNER (also Gateways), TRIAL_SPAWNER, MOB_SUMMONED, BREEDING and others.
    // COMMAND (/summon) and SPAWN_EGG are only for admins and their tests.
    spawnTypes: ['NATURAL', 'CHUNK_GENERATION', 'STRUCTURE', 'PATROL', 'EVENT', 'REINFORCEMENT', 'JOCKEY', 'COMMAND', 'SPAWN_EGG'],
    notTagged: 'lb_boss_fight', // everything in a fight against a story boss (S09)
    // Most copper crowns one player gets from mobs per day (server time). Mobs of a raid give none.
    dailyCap: 20
  }
}
