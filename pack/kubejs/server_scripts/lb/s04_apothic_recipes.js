// S04 no recipes for the Apotheosis stations, Apothic Enchanting and Apothic Spawners
ServerEvents.recipes(event => {
  // The stations stay available with /give, for the castle.
  const stations = ['simple_reforging_table', 'reforging_table', 'salvaging_table', 'gem_cutting_table', 'augmenting_table']
  stations.forEach(id => event.remove({ output: `apotheosis:${id}` }))

  event.remove({ id: /^apothic_enchanting:/ })
  event.remove({ output: /^apothic_enchanting:/ })
  event.remove({ id: /^apotheosis:(infusion\/.*|god_fused_pearl)$/ })

  event.remove({ type: 'apothic_spawners:spawner_modifier' })
  event.remove({ output: /^apotheosis:.*spawner_(upgrade_)?rune$/ })

  // Gates are no goods: their pearls give blazes, and with them brass, long before the Nether. Those of Apotheosis check the world tier.
  event.remove({ id: /^gateways:/ })
})
