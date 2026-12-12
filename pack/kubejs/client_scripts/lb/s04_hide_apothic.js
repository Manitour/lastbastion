// S04 hide switched-off Apothic items in EMI
RecipeViewerEvents.removeEntries('item', event => {
  event.remove(/^apothic_enchanting:/)
  event.remove(/^apotheosis:.*spawner_(upgrade_)?rune$/)
})
