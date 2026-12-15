# Weapon stats from parts (first draft, every number tunable)
A weapon = head/blade + grip/shaft + guard + pommel/butt (`parts.csv`), one material for the whole weapon. Base name and Better Combat (BC) preset come from head x grip (`names.csv`).

## 1. Inputs
- Part values: weight `w` (0-10), length `l` (0-10), balance `b` (-5 hilt-heavy .. +5 head-heavy). Guard and pommel have length 0.
- Material: density `d` and flat damage `a`. Iron d 1.0, a +0 · Diamond d 0.9, a +1 (lighter, so a bit faster) · Netherite d 1.1, a +1.5 (heavier, slower, hits hardest).

## 2. Base stats (one formula for all weapons)
- `H = head.w * d` (striking mass) · `R = (grip.w + guard.w + pommel.w) * d` · `L = head.l + grip.l` · `B = clamp(sum of b, -5, 5)`
- `damage = (1.5 + H + 0.25*R + 0.15*L) * (1 + 0.05*B)`: head mass hits, the rest adds a little, length adds leverage.
- `speed = (2.4 - 0.1*(H+R) - 0.03*L) * (1 - 0.07*B)` in attacks per second: total mass and length slow it down.
- Balance trades speed for damage: B +5 = +25 % damage, -35 % speed; B -4 (rapier with basket and ball) = -20 % damage, +28 % speed.
- `reach = 3.0 + preset range_bonus + clamp(0.1*(L - Lref), -0.5, +0.5)` blocks; Lref is the class's typical length (table), so the preset bonus is not counted twice.
- Then, in this order: clamp damage and speed to the class limits; DPS cap `damage*speed <= 10.5` (one-hand) or `11.5` (two-hand), enforced by lowering speed (not below the class min); add the material's flat `a`.
- Item modifiers (mainhand): `attack_damage` add_value = damage - 1 (player base 1), `attack_speed` add_value = speed - 4, reach as `entity_interaction_range` add_value = part bonus. Not checked: that BC 2.4 adds `range_bonus` on top of `entity_interaction_range`.

## 3. Class limits (base, before material, quality and +N)
| BC preset | hands | range_bonus | Lref | damage min-max | speed min-max | used by |
|---|---|---|---|---|---|---|
| dagger | 1 | -0.5 | 3 | 2.5-5.0 | 1.6-2.4 | Dagger, Katar, Stiletto, Emeici, Broad Katar |
| claw | 1 | -0.5 | 1 | 2.5-4.5 | 1.6-2.3 | Tiger Claws, Karambit, Deer Horn Knife |
| sword | 1 | 0 | 6 | 4.5-7.5 | 1.3-1.9 | Arming Sword, Gladius, Sabre, Pata |
| cutlass | 1 | -0.25 | 5 | 6.5-9.0 | 1.1-1.6 | Falchion |
| rapier | 1 | 0 | 7 | 4.0-5.5 | 1.6-2.2 | Rapier, Estoc |
| sickle | 1 | -0.25 | 4 | 3.5-7.5 | 1.2-2.0 | Khopesh, Shotel, Kama |
| axe | 1 | -0.25 | 4 | 7.0-9.0 | 1.0-1.45 | Battle Axe, Labrys, Sagaris |
| mace | 1 | -0.25 | 4 | 7.0-9.5 | 0.95-1.45 | Mace, War Hammer, Morning Star, Bian |
| trident | 1 | 0.25 | 5 | 4.5-7.5 | 1.2-1.95 | Assegai, Trishula, Fuscina, Trident |
| katana | 2 | 0 | 7 | 5.5-9.0 | 1.1-1.8 | Longsword, Katana, Odachi, Langes Messer |
| claymore | 2 | 0.25 | 10 | 5.5-10.5 | 0.95-1.8 | War Sword, Bastard Sword, Greatsword, Kampilan |
| heavy_axe | 2 | 0 | 6 | 7.0-10.0 | 0.9-1.4 | Dane Axe |
| double_axe | 2 | 0 | 6 | 9.0-11.0 | 0.85-1.2 | Double Axe |
| hammer | 2 | 0 | 6 | 7.0-10.5 | 0.9-1.4 | Maul, Great Mace, Gada, Kanabo |
| scythe | 2 | 0.5 | 9 | 3.5-10.0 | 0.9-1.9 | Falx, War Sickle, Rhomphaia, War Scythe |
| glaive | 2 | 0.5 | 10 | 7.0-9.5 | 0.95-1.45 | Nagamaki, Glaive |
| halberd | 2 | 0.75 | 9 | 4.5-11.0 | 0.8-1.75 | Halberd, Poleaxe, Bardiche, Guisarme, Lucerne Hammer, pole maces |
| spear | 2 | 1.0 | 10 | 4.5-9.0 | 0.9-2.1 | Spear, Short Spear, Pike, Military Fork, Panzerstecher |
BC 2.4 has no `longsword` preset (the catalogue's "longsword" type does not exist); Longsword uses `katana` until a custom `lastbastion:longsword` preset exists. Guard and pommel move a weapon by at most about 0.7 damage and 0.25 speed, so they are a light choice, not the min-max lever. The clamps mainly cut heavy heads on short hafts (Labrys, Sagaris, Twin Poleaxe).

## 4. What stacks on top (order)
1. Base from parts and material (sections 2-3).
2. Apotheosis rarity (Common, Uncommon, Rare, Epic, Mythic) adds no stat by itself; it decides how many and how strong the affixes and gem sockets are. Affix and gem modifiers add as Apotheosis rolls them.
3. Forge quality, `add_multiplied_total` on attack damage (FORGE-design section 3), shown as stars: Crude 0 stars -10 %, Rough 1 -5 %, Standard 2 0 %, Fine 3 +5 %, Superior 4 +10 %, Masterwork 5 +15 %.
4. +N grinding, `add_multiplied_total`: +1..+10 = 3, 6, 9, 12, 15, 20, 26, 33, 41, 50 %.
- Final damage = (base + material a + flat affixes) * (1 + quality) * (1 + grind): quality and +N multiply each other and also scale affix and gem flat damage (intended in FORGE-design). They never touch speed or reach; only affixes do.

## 5. Name: "+N Rarity Quality Material BaseName"
- Example "+7 Epic Masterwork Netherite Katana". Proposal: drop "+0", "Common" and "Standard" so a plain weapon reads "Iron Arming Sword"; name colour = rarity colour (Apotheosis); +10 keeps its glint (FORGE).
- BaseName = `names.csv` for head x grip; guard and pommel never change it. Computed at read time, never baked into `custom_name`.
- Apotheosis affix names (e.g. "Vicious ... of the Inferno"): proposal tooltip only, one line under the name in rarity colour ("Vicious, of the Inferno"). Keeping them would give 7-9 word names that break chat announces and the +N leaderboard. Alternative: keep only the suffix ("+7 Epic Masterwork Netherite Katana of Embers"). Not checked: how Apotheosis 8.9 builds its name (likely a hover-name hook); suppressing it belongs in `ApothCompat`.

## 6. Worked examples
| weapon (guard, pommel) | W / L / B | base dmg / speed / reach | + material, quality, +N | final dmg / speed |
|---|---|---|---|---|
| Iron Arming Sword (cross, disc), Common Standard +0 | 6 / 6 / 0 | 6.15 / 1.62 / 3.0 | +0, x1.00, x1.00 | 6.15 / 1.62 (vanilla iron sword 6 / 1.6) |
| +3 Rare Fine Diamond Katana (disc, none) | 4.5 / 7 / +2 | 6.27 / 1.50 / 3.0 | 7.27, x1.05, x1.09 | 8.32 / 1.50 |
| +10 Mythic Masterwork Netherite Greatsword (cross, ball) | 11 / 11 / -1 | 9.52 / 1.04 / 3.35 | 11.02, x1.15, x1.50 | 19.02 / 1.04 (+ affixes x1.725) |
| +1 Uncommon Rough Iron Battle Axe (none, spike butt) | 6 / 4 / +3 | 7.59 / 1.33 / 2.75 | 7.59, x0.95, x1.03 | 7.43 / 1.33 |
| +5 Epic Superior Diamond Halberd (none, butt cap) | 8.1 / 9 / +2 | 9.08 / 1.14 / 3.75 | 10.08, x1.10, x1.15 | 12.75 / 1.14 |
| Iron Labrys (none, none), min-max try | 7 / 4 / +5 | raw 10.44 / 1.03, clamped to 9.0 (axe max) / 1.03 / 2.75 | +0, x1.00, x1.00 | 9.00 / 1.03 |
