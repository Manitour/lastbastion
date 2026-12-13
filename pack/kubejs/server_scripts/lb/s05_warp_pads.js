// S05 Tensura warp pads are out of the game: no recipes here. The pad ruins are switched off in tools/structure-rings.txt,
// and data/tensura/structure/dwarf_village/building/dwarf_royal_tower.nbt is the mod's tower with stone slabs instead of the pad.
ServerEvents.recipes(event => {
  event.remove({ output: '#tensura:warp_pads' })
})
