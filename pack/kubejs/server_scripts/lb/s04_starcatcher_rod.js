// S04 a vanilla fishing rod turns into a Starcatcher rod on use, so fishing is always the minigame
const $SCItems = Java.loadClass('com.wdiscute.starcatcher.registry.SCItems')
const $SCDataComponents = Java.loadClass('com.wdiscute.starcatcher.registry.SCDataComponents')
const $MaybeStack = Java.loadClass('com.wdiscute.utils.MaybeStack')
const $DataComponents = Java.loadClass('net.minecraft.core.component.DataComponents')

ItemEvents.rightClicked('minecraft:fishing_rod', event => {
  const player = event.player
  // The same rod that Starcatcher gives as its starter rod: with a wooden hook.
  const rod = $SCItems.ROD.toStack()
  $SCDataComponents.set(rod, $SCDataComponents.HOOK, $MaybeStack.of($SCItems.WOOD_HOOK.getId()))
  const old = event.item
  if (old.has($DataComponents.ENCHANTMENTS)) rod.set($DataComponents.ENCHANTMENTS, old.get($DataComponents.ENCHANTMENTS))
  if (old.has($DataComponents.CUSTOM_NAME)) rod.set($DataComponents.CUSTOM_NAME, old.get($DataComponents.CUSTOM_NAME))
  player.setItemInHand(event.hand, rod)
  player.displayClientMessage(Text.yellow('Your fishing rod is now a Starcatcher rod. Use it again to cast.'), true)
  event.cancel()
})
