// S05 no item, trade or animal points to a structure (explorer maps, quills, Iron's maps and compass, Cataclysm eyes, soul star)
// Exceptions: ender eyes (minecraft:eye_of_ender_located stays) and Twilight Forest's magic map.
// The loot without maps is in kubejs/data/*/loot_table, the Quark and Supplementaries switches are in config/.

// 1. Every locator searches a structure tag. An empty tag finds nothing, so villagers and Tensura dwarves
//    don't offer the map at all and thrown eyes, soul stars, soul beads and void lilies do nothing.
const LOCATOR_TAGS = [
  'minecraft:on_treasure_maps', 'minecraft:on_ocean_explorer_maps', 'minecraft:on_woodland_explorer_maps',
  'minecraft:on_trial_chambers_maps', 'minecraft:on_jungle_explorer_maps', 'minecraft:on_swamp_explorer_maps',
  'minecraft:on_desert_village_maps', 'minecraft:on_plains_village_maps', 'minecraft:on_savanna_village_maps',
  'minecraft:on_snowy_village_maps', 'minecraft:on_taiga_village_maps',
  'minecraft:dolphin_located',
  'tensura:on_charybdis_explorer_maps', 'tensura:on_dwarf_village_maps', 'tensura:on_hell_gate_explorer_maps',
  'tensura:on_labyrinth_explorer_maps', 'tensura:on_lizardman_village_maps', 'tensura:on_pyramid_explorer_maps',
  'cataclysm:eye_of_abyss_located', 'cataclysm:eye_of_curse_located', 'cataclysm:eye_of_desert_located',
  'cataclysm:eye_of_flame_located', 'cataclysm:eye_of_mech_located', 'cataclysm:eye_of_monstrous_located',
  'cataclysm:eye_of_ruined_located', 'cataclysm:eye_of_storm_located',
  'bosses_of_mass_destruction:soul_star_target', 'bosses_of_mass_destruction:void_lily_target',
  'irons_spellbooks:wayward_compass_locator',
  'quark:soul_bead_target',
  'supplementaries:adventure_map_destinations', 'supplementaries:road_sign_destinations',
  'dungeons_arise:explorer_maps/bandit_towers', 'dungeons_arise:explorer_maps/foundry',
  'dungeons_arise:explorer_maps/illager_campsite', 'dungeons_arise:explorer_maps/illager_corsair',
  'dungeons_arise:explorer_maps/illager_fort', 'dungeons_arise:explorer_maps/keep_kayra',
  'dungeons_arise:explorer_maps/mining_complex', 'dungeons_arise:explorer_maps/monastery',
  'dungeons_arise:explorer_maps/mushroom_mines', 'dungeons_arise:explorer_maps/plague_asylum',
  'dungeons_arise:explorer_maps/shiraz_palace', 'dungeons_arise:explorer_maps/thornborn_towers'
]
ServerEvents.tags('worldgen/structure', event => LOCATOR_TAGS.forEach(tag => event.removeAll(tag)))

// 2. No recipes for items that are useless now.
ServerEvents.recipes(event => {
  event.remove({ id: /^cataclysm:.*_eye$/ })
  event.remove({ id: 'irons_spellbooks:wayward_compass' })
  event.remove({ id: 'irons_spellbooks:citadel_map' })
  event.remove({ id: 'irons_spellbooks:spider_den_map' })
})

// 3. Iron's furled maps name their structure directly, without a tag. Wizards sell them, so the offer goes
//    before the trade screen opens, and a map from any other source doesn't open.
const FURLED_MAPS = [
  'irons_spellbooks:furled_map', 'irons_spellbooks:furled_map_ancient',
  'irons_spellbooks:furled_map_citadel', 'irons_spellbooks:furled_map_ice_spider_den'
]
ItemEvents.entityInteracted(event => {
  const target = event.target
  if (!target || !String(target.type).startsWith('irons_spellbooks:') || !target.getOffers) return
  target.getOffers().removeIf(offer => FURLED_MAPS.indexOf(String(offer.getResult().id)) >= 0)
})

FURLED_MAPS.forEach(id => ItemEvents.rightClicked(id, event => {
  event.player.displayClientMessage(Text.red('The ink has faded. This map shows nothing.'), true)
  event.cancel()
}))
