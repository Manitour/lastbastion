// S08 tutorial and first defense: every number and list in one place (after a change: restart the server or reopen the world)
// priority: 100

// The places (hall, buttons, hearts) are no numbers here: admins set them in game with /lb hall, /lb heart and /lb plaza.
// The waves are in pack/kubejs/data/lastbastion/gateways/ (memory_heart.json, city_heart_small/medium/large.json).
const LB_TUTORIAL = {
  // A player who has not accepted the rules stays inside /lb hall area. Creative and spectator mode are never sent back.
  hallCheckTicks: 20,

  // Once per player, when he accepts the rules.
  kit: [
    { item: 'minecraft:wooden_sword', count: 1 },
    { item: 'minecraft:shield', count: 1 },
    { item: 'minecraft:bread', count: 8 },
    { item: 'ftbquests:book', count: 1 }
  ],
  acceptSound: 'minecraft:ui.toast.challenge_complete',

  // The rules panel: two text displays side by side, rules 1 to 4 and 5 to 8. The texts are lastbastion.rules.* in the lang file.
  board: {
    rules: 8,
    scale: 0.8,             // letter size: 0.8 is twice a sign. The panel is about 8 x 3 blocks, both grow with this number
    lineWidth: 200,         // in pixels of the font: 200 is 5 blocks at scale 1
    gap: 0.3,               // blocks between the two halves
    background: 0xC0000000  // black, 75 % opaque
  },

  // Players this close to the heart (in blocks) read the wave, victory and defeat lines.
  hearRadius: 100,
  speechTicks: 80,          // time between two lines of a speech

  // radius: who counts as a defender. He gets the reward, and the fight is lost when no living defender is left for emptySeconds.
  heart: {
    gateway: 'lastbastion:memory_heart',
    radius: 24,
    emptySeconds: 3,
    pauseSeconds: 60,
    reward: { items: [{ item: 'minecraft:iron_ingot', count: 8 }], levels: 5 } // once per player
  },
  city: {
    gateways: { small: 'lastbastion:city_heart_small', medium: 'lastbastion:city_heart_medium', large: 'lastbastion:city_heart_large' },
    smallUpTo: 7,           // players within hearRadius, when /lb defense start gets no size
    mediumUpTo: 12,
    radius: 100,
    emptySeconds: 30        // the dead come back from the hall
  },
  sounds: { start: 'minecraft:block.bell.use', wave: 'minecraft:event.raid.horn', won: 'minecraft:ui.toast.challenge_complete', lost: 'minecraft:block.beacon.deactivate' }
}
