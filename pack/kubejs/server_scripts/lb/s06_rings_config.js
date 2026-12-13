// S06 rings: every number of the war ledger in one place (after a change: restart, or /reload and then /lb status)
// priority: 100

const LB_CONFIG = {
  // One entry per ring, the first is ring 1.
  //   border      distance from 0,0 to the border in blocks (the side of the square is twice this)
  //   tier        Apotheosis world tier of every player while this is the open ring
  //   stage       ProgressiveStages stage that opens with this ring (its dimensions: config/progressivestages/stages)
  //   dimensions  the dimensions of that stage. /lb close sends players home from them
  //   depot       the civilians' key: goods and amounts. Empty = no delivery in this ring
  rings: [
    { border: 5000, tier: 'HAVEN', stage: '', dimensions: [],
      depot: { food: 1000, andesite_alloy: 256 } },
    { border: 10000, tier: 'FRONTIER', stage: 'lastbastion:ring_2',
      dimensions: ['minecraft:the_nether', 'twilightforest:twilight_forest', 'undergarden:undergarden'],
      depot: { brass_ingot: 256, train_track: 512 } },
    { border: 15000, tier: 'ASCENT', stage: 'lastbastion:ring_3',
      dimensions: ['aether:the_aether'],
      depot: {} }
  ],

  // What counts as which good. Names: lang keys lastbastion.good.<good> and lastbastion.good.<good>.sign.
  // "food" has no item list: every item with minFood hunger points (2 = one drumstick) or more and no harmful effect.
  goods: {
    andesite_alloy: ['create:andesite_alloy'],
    brass_ingot: ['create:brass_ingot'],
    train_track: ['create:track']
  },
  minFood: 4,

  growSeconds: 60,               // time the border needs to grow when a ring opens
  openMode: 'auto',              // auto: both keys open the next ring at once. admin: an admin starts it with /lb open. /lb mode overrides this
  depotSeconds: 5,               // how often the depot takes goods and the signs are refreshed
  announceAt: [25, 50, 75, 100], // chat line for everyone at these percentages of the depot

  // The border of every other dimension is the Overworld border divided by its coordinate scale, so a portal at the edge
  // always has a place on the other side: Nether (8) and Undergarden (4) are smaller, Aether (1) and Labyrinth (1) are equal,
  // the Twilight Forest (0.125) is 8 times larger. These dimensions get no border: Iron's puts one room per player every 256 blocks.
  noBorder: ['irons_spellbooks:pocket_dimension'],

  openSound: 'minecraft:ui.toast.challenge_complete',
  keySound: 'minecraft:block.bell.use'
}
