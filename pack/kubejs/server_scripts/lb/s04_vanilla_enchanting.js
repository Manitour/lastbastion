// S04 the enchanting table opens the vanilla menu instead of Apothic Enchanting's
const $EnchantmentMenu = Java.loadClass('net.minecraft.world.inventory.EnchantmentMenu')
const $SimpleMenuProvider = Java.loadClass('net.minecraft.world.SimpleMenuProvider')
const $ContainerLevelAccess = Java.loadClass('net.minecraft.world.inventory.ContainerLevelAccess')

BlockEvents.rightClicked('minecraft:enchanting_table', event => {
  const player = event.player
  // Sneaking with an item in hand uses the item, as in vanilla.
  if (player.isShiftKeyDown() && !(player.mainHandItem.isEmpty() && player.offHandItem.isEmpty())) return
  const access = $ContainerLevelAccess.create(event.level, event.block.pos)
  player.openMenu(new $SimpleMenuProvider((id, inventory, p) => new $EnchantmentMenu(id, inventory, access), Text.translate('container.enchant')))
  event.cancel()
})
