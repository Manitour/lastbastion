// Structure step 5 (part): depot and relic signs written by LB.writeSign. "signs": a dyed sign as depot sign, then as relic sign of the
// Orc Lord; logs its lines, waxed and colour each time. Then both are taken back (not waxed any more).
// priority: -15
;(() => {
  const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
  const $Blocks = Java.loadClass('net.minecraft.world.level.block.Blocks')
  const $DyeColor = Java.loadClass('net.minecraft.world.item.DyeColor')
  const log = T.log
  const X = 4, Y = 201, Z = -4
  const show = (s, label) => {
    const sign = s.overworld().getBlockEntity(new $BlockPos(X, Y, Z))
    const text = sign.getText(true)
    const lines = [0, 1, 2, 3].map(i => String(text.getMessage(i, false).getString())).join(' / ')
    log(`${label}: "${lines}" waxed=${sign.isWaxed()} colour=${text.getColor()}`)
  }
  T.tests.signs = s => [[1, () => {
    const level = s.overworld()
    const pos = new $BlockPos(X, Y, Z)
    s.runCommandSilent(`forceload add ${X} ${Z}`)
    s.runCommandSilent(`fill ${X - 1} ${Y - 1} ${Z - 1} ${X + 1} ${Y - 1} ${Z + 1} stone`)
    level.setBlockAndUpdate(pos, $Blocks.OAK_SIGN.defaultBlockState())
    const sign = level.getBlockEntity(pos)
    sign.setText(sign.getText(true).setColor($DyeColor.RED), true)
    log(`depot sign: ${LB.depot.toggle(s, 'signs', level, pos)}`)
    show(s, 'as depot sign')
    log(`depot sign again: ${LB.depot.toggle(s, 'signs', level, pos)}`)
    show(s, 'taken back')
    log(`relic sign: ${LB.sites.toggleSign(s, 'orc_lord', level, pos)}`)
    show(s, 'as relic sign')
    log(`relic sign again: ${LB.sites.toggleSign(s, 'orc_lord', level, pos)}`)
    show(s, 'taken back')
    s.runCommandSilent(`forceload remove ${X} ${Z}`)
  }]]
})()
