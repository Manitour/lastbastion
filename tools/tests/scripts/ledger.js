// Structure step 3: the version of the war ledger and its migration (2026-12-15). Two runs on the same world copy:
//   1. "oldledger": writes the S11 shape of before (lb.coins.<uuid>.<good>, no version), then the server stops and saves it.
//   2. "newledger": the start has migrated it: lb.coins is gone, lb.players.<uuid>.unpaid has the goods, hall data unchanged, version 2;
//      /lb hall reset forgets only the hall keys, the unpaid goods stay.
// priority: -13
;(() => {
  const log = T.log
  const COIN_UUID = '00000000-0000-4000-8000-0000000000c1' // the mock player LBCoin
  const OTHER = '11111111-2222-4333-8444-555555555555' // never joins
  const show = (s, uuid) => String(LB.ledger(s).getCompound('players').getCompound(uuid))
  T.tests.oldledger = s => [[1, () => {
    const lb = LB.ledger(s)
    log(`before: version=${lb.contains('version') ? lb.getInt('version') : 'none'} keys=${lb.getAllKeys()}`)
    lb.remove('version')
    const coins = LB.child(lb, 'coins')
    LB.child(coins, COIN_UUID).putInt('food', 100)
    LB.child(coins, COIN_UUID).putInt('andesite_alloy', 7)
    LB.child(coins, OTHER).putInt('brass_ingot', 3)
    // A player who already has unpaid goods in the new place: they add up.
    LB.child(LB.child(LB.child(lb, 'players'), OTHER), 'unpaid').putInt('brass_ingot', 2)
    log(`written: coins=${lb.getCompound('coins')} players.${OTHER}=${show(s, OTHER)}`)
  }]]
  T.tests.newledger = s => [
    [1, () => {
      const lb = LB.ledger(s)
      log(`after start: version=${lb.contains('version') ? lb.getInt('version') : 'none'} coins left=${lb.contains('coins')}`)
      log(`LBCoin: ${show(s, COIN_UUID)} | other: ${show(s, OTHER)}`)
      lb.getCompound('players').getAllKeys().forEach(uuid => log(`player ${uuid}: ${show(s, uuid)}`))
      T.r1.bot(s, 'LBCoin', 'c1')
    }],
    [20, () => {
      log(`LBCoin after accepting: ${show(s, COIN_UUID)}`)
      s.runCommand('lb hall reset LBCoin')
    }],
    [5, () => {
      log(`LBCoin after /lb hall reset: ${show(s, COIN_UUID)}`)
      T.leave(s, 'LBCoin')
    }]
  ]
})()
