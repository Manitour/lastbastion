// FORGE-grind A: weapon component, +N stats, quality, rarity, gems, /lbgear (Last Bastion Core mod). Test: gear
// priority: -7
;(() => {
  const $GT = Java.loadClass('net.minecraft.world.level.GameType')
  const $Api = Java.loadClass('lastbastion.core.gear.GearApi')
  const $Compat = Java.loadClass('lastbastion.core.gear.compat.ApothCompat')
  const $Attr = Java.loadClass('net.minecraft.world.entity.ai.attributes.Attributes')
  const $Reg = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
  const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const $Map = Java.loadClass('java.util.HashMap')
  const $Rand = Java.loadClass('net.minecraft.util.RandomSource')
  const $Sock = Java.loadClass('dev.shadowsoffire.apotheosis.socket.SocketHelper')
  const $Gems = Java.loadClass('dev.shadowsoffire.apotheosis.socket.gem.GemRegistry')
  const $Purity = Java.loadClass('dev.shadowsoffire.apotheosis.socket.gem.Purity')
  const log = T.log
  const NAME = 'LBGear'
  const bot = s => { const p = T.players[NAME] || T.join(s, NAME, '62'); if (String(p.containerMenu).indexOf('Reinc') >= 0) { p.containerMenu.clickMenuButton(p, 0); p.containerMenu.clickMenuButton(p, -1); p.closeMenu() } p.setGameMode($GT.SURVIVAL); return p }
  const P = () => T.players[NAME]
  const rl = id => $RL.parse(id)
  const held = p => p.getMainHandItem()
  const dmg = p => Number(p.getAttributeValue($Attr.ATTACK_DAMAGE)).toFixed(3)
  const arrow = p => { const h = $Reg.ATTRIBUTE.getHolder(rl('apothic_attributes:arrow_damage')); return h.isPresent() ? Number(p.getAttributeValue(h.get())).toFixed(3) : 'no attribute' }
  const mods = s => { const out = []; s.getAttributeModifiers().modifiers().forEach(e => { out.push(`${e.attribute().getRegisteredName()}:${e.modifier().id()}=${Number(e.modifier().amount()).toFixed(3)}/${e.modifier().operation()}`) }); return out.join(', ') }
  const hold = (p, id) => { p.getInventory().clearContent(); p.getInventory().selected = 0; p.getInventory().setItem(0, Item.of(id)) }
  const state = p => `${held(p).getId()} level=${$Api.get(held(p)).level()} fails=${$Api.get(held(p)).fails()} dmg=${dmg(p)} | mods ${mods(held(p))}`

  T.tests.gear = s => [
    [1, () => { const p = bot(s); s.runCommandSilent('kill @e[type=item]')
      const d = $Api.data(); log(`data classes=${d.stats().classes().size()} qualities=${d.qualities().list().size()} grind levels=${d.grind().levels().size()} level8=${d.grind().level(8)}`)
      const ids = ['minecraft:iron_sword', 'minecraft:diamond_axe', 'minecraft:bow', 'minecraft:crossbow', 'minecraft:trident', 'minecraft:mace', 'minecraft:shield', 'minecraft:diamond_pickaxe', 'minecraft:stick',
        'tensura:adamantite_katana', 'tensura:adamantite_spear', 'irons_spellbooks:claymore', 'irons_spellbooks:amethyst_rapier', 'irons_spellbooks:blood_staff']
      ids.forEach(id => { const st = Item.of(id); const c = $Api.weaponClass(st); log(`isWeapon ${id} = ${$Api.isWeapon(st)} category=${$Compat.category(st).map(x => String(x)).orElse('-')} class=${c == null ? '-' : c.id()}`) })
      hold(p, 'minecraft:iron_sword') }],
    [3, () => { const p = P(); log(`plain sword (expect dmg 6.000) ${state(p)}`); T.cmd(p, 'lbgear set 7') }],
    [3, () => { const p = P(); log(`after /lbgear set 7 (expect dmg 7.560, grind_7=0.26) ${state(p)}`); T.cmd(p, 'lbgear info') }],
    [2, () => { const p = P(); $Api.markForged(held(p), rl('lastbastion:fine'), p); $Api.markForged(held(p), rl('lastbastion:crude'), null)
      const d = $Api.get(held(p)); log(`marked fine, then crude ignored: quality=${d.quality().orElse(null)} smith=${d.smith().orElse(null)}`) }],
    [3, () => { const p = P(); log(`+7 fine (expect dmg 7.938) ${state(p)}`); T.cmd(p, 'lbgear set 0 3') }],
    [3, () => { const p = P(); log(`+0 fine fails 3 (expect dmg 6.300) ${state(p)}`)
      hold(p, 'minecraft:diamond_sword'); const w = new $Map(); w.put(rl('apotheosis:mythic'), 1); $Api.rollRarity(held(p), p, w)
      log(`mythic rolled: rarity=${$Compat.rarity(held(p)).map(x => String(x)).orElse('-')}`)
      const w2 = new $Map(); w2.put(rl('apotheosis:common'), 1); $Api.rollRarity(held(p), p, w2); log(`second roll ignored: rarity=${$Compat.rarity(held(p)).map(x => String(x)).orElse('-')}`) }],
    [3, () => { const p = P(); log(`mythic +0 ${state(p)}`); T.cmd(p, 'lbgear set 10') }],
    [3, () => { const p = P(); log(`mythic +10 (expect dmg = +0 dmg x 1.5) ${state(p)}`)
      $Sock.setSockets(held(p), 3); let st = held(p)
      const gem = $Gems.INSTANCE.getValue(rl('apotheosis:core/brawlers'))
      for (let i = 0; i < 3; i++) { if (gem) st = $Sock.socketGemInItem(st, $Gems.createGemStack(gem, $Purity.PERFECT)) }
      p.getInventory().setItem(0, st); log(`socketed: gems=${$Api.gemCount(held(p))} level kept=${$Api.get(held(p)).level()}`) }],
    [3, () => { const p = P(); log(`mythic +10 with gems ${state(p)}`)
      const out = $Api.popGems(held(p), $Rand.create(7), 0.5); log(`popGems 50%: survivors=${out.size()} ${out.map(x => String(x)).join(',')} left in item=${$Api.gemCount(held(p))}`)
      $Api.recordMax(p, held(p)); $Api.announce(s, Text.of('LBT-ANNOUNCE line'))
      log(`glint override=${held(p).get('minecraft:enchantment_glint_override')}`); T.cmd(p, 'lbgear top') }],
    [3, () => { const p = P(); hold(p, 'minecraft:bow'); T.cmd(p, 'lbgear set 5') }],
    [3, () => { const p = P(); log(`bow +5 (expect arrow_damage x1.15) arrow=${arrow(p)} ${state(p)}`); hold(p, 'minecraft:bow'); }],
    [3, () => { const p = P(); log(`bow +0 arrow=${arrow(p)}`); hold(p, 'minecraft:stick'); T.cmd(p, 'lbgear set 3') }],
    [3, () => { const p = P(); log(`stick (expect refusal) ${state(p)}`); T.cmd(p, 'lbgear sim 8 0 1000')
      const st = Item.of('minecraft:iron_sword'); $Api.set(st, $Api.get(st).withLevel(4)); $Api.set(st, $Api.get(st).withLevel(0)); log(`set EMPTY removes the component: has=${st.has('lastbastion_core:weapon')}`) }],
  ]

  // Commands with the bot as source, so the replies reach its chat (T.cmd replies go to the console).
  const pc = (p, line) => p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), line)
  const dataLine = () => { const d = $Api.data(); return `classes=${d.stats().classes().size()} qualities=${d.qualities().list().size()} grind levels=${d.grind().levels().size()} level0 great=${d.grind().level(0) == null ? '-' : d.grind().level(0).great()}` }
  const F = 'kubejs/data/lastbastion/forging/'

  // gear2: replies of /lbgear, every gem pops at 100 %, then /reload with a changed grind.json and a broken stats.json.
  T.tests.gear2 = s => [
    [1, () => { const p = bot(s); s.runCommandSilent('op LBGear'); hold(p, 'minecraft:iron_sword'); pc(p, 'lbgear set 4 2'); $Api.markForged(held(p), rl('lastbastion:masterwork'), p); pc(p, 'lbgear info'); pc(p, 'lbgear top'); pc(p, 'lbgear sim 8 0 1000') }],
    [2, () => { const p = P(); hold(p, 'minecraft:stick'); pc(p, 'lbgear set 3'); hold(p, 'minecraft:diamond_sword'); $Sock.setSockets(held(p), 2); let st = held(p)
      const gem = $Gems.INSTANCE.getValue(rl('apotheosis:core/brawlers'))
      for (let i = 0; i < 2; i++) st = $Sock.socketGemInItem(st, $Gems.createGemStack(gem, $Purity.PERFECT))
      p.getInventory().setItem(0, st); const out = $Api.popGems(held(p), $Rand.create(1), 1.0)
      log(`popGems 100%: survivors=${out.size()} ${out.map(x => String(x.getId())).join(',')} left=${$Api.gemCount(held(p))} sockets=${$Sock.getSockets(held(p))}`) }],
    [2, () => { log(`before reload ${dataLine()}`)
      const row = { look: 0, great: 0.24, up: 0.58, hold: 0.13, down: 0.045, crack: 0.005 }; const rows = []; for (let i = 0; i < 10; i++) rows.push(row)
      rows[0] = { look: 0, great: 0.99, up: 0.01, hold: 0, down: 0, crack: 0, fee: [{ tag: 'lastbastion:grind_material/ring_1', count: 4 }] }
      const hm = []; for (let i = 0; i < 6; i++) hm.push({ stability: 0, great: 0, quench: 0, mastery: 60 })
      JsonIO.write(F + 'grind.json', { levels: rows, hammers: hm })
      JsonIO.write(F + 'stats.json', { classes: [{ id: 'melee', attribute: 'minecraft:generic.attack_damage', per_level: [1, 2, 3] }] })
      s.runCommandSilent('reload') }],
    [100, () => { log(`after reload, grind changed and stats broken (expect classes=2, level0 great=0.99) ${dataLine()}`)
      JsonIO.write(F + 'grind.json', { levels: [] }); s.runCommandSilent('reload') }],
    [100, () => { log(`after reload with broken grind (expect level0 great=0.99 kept) ${dataLine()}`) }],
  ]
})()
