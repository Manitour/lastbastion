// S11 coins: the three crowns. Changing them: server_scripts/lb/s11_coins.js. Numbers: server_scripts/lb/s11_coins_config.js
(() => {
  const $RightClickItem = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$RightClickItem')
  const $InteractionResult = Java.loadClass('net.minecraft.world.InteractionResult')

  const METALS = ['copper', 'silver', 'gold']
  const IDS = METALS.map(metal => `lastbastion:${metal}_crown`)

  // The tag lastbastion:coins is in data/lastbastion/tags/item/coins.json.
  StartupEvents.registry('item', event => METALS.forEach((metal, i) => {
    event.create(IDS[i]).maxStackSize(64).tooltip(Text.translate(`item.lastbastion.${metal}_crown.tooltip`).gray())
  }))

  // The client's half of the click: it swings the arm and doesn't try the other hand as well, which could change a second coin with one click.
  NativeEvents.onEvent($RightClickItem, event => {
    if (!event.getLevel().isClientSide() || IDS.indexOf(String(event.getItemStack().getId())) < 0) return
    if (String(event.getHand()) === 'OFF_HAND' && !event.getEntity().getMainHandItem().isEmpty()) return
    event.setCancellationResult($InteractionResult.SUCCESS)
    event.setCanceled(true)
  })
})()
