# S11 part 1 progress (builder)
Done (2026-12-14, 23:10): items, textures, tag, lang; `s11_coins_config.js`, `s11_coins.js` (change money, /lb coins), `s11_income.js` (depot pay, mob drops); `tools/sync-client.ps1`; `lastbastion:*_crown` added to the Castle item group in `pack/config/openpartiesandclaims-server.toml`. Index refreshed, AI server synced, final check clean, test files removed from the AI server.
Tested with a mock player:
- Changing: 9, 10, 64, spam, full inventory, creative, both hands, in the castle: value before = after. 10,259 recipes and salvaging: none takes crowns.
- Depot: pays once per batch, the rest counts for the next one. Nothing for funnels, thrown goods or goods taken out.
- Mobs: ring 1 0 of 300, ring 2 22 of 500, ring 3 24 and 37 of 500; spawner, summoned, boss fight and cows 0.
- Shop in the castle: a visitor buys with crowns at a villager on a seat. /lb coins for everyone, give only for ops.
- sync-client on a temporary folder: copy, second run, wrong folder, open log. Not tested: a really running instance.
Open, needs a decision: buyers can't pick up or open the package in the castle. Two entries fix it (tried on the AI server only, then taken out): `create:package` in the entity group, `#create:packages` in the item group. Side effect: anyone can take packages that lie in the castle.
Open: a shop owner must lock his Create network, or any visitor empties the till and orders stock for free.
Open: numbers look low (depot pays 155 and 160 copper in total for the whole server; ring 2 needs about 170 kills per silver).
Not tested: real clients, funnels and trains as real blocks (goods were put into the chest directly), two players at the depot at once.
Harness rule: no `forceload` from a script (deadlock), use console commands. After /reload the mock player exists twice.
