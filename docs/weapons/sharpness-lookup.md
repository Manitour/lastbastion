# Weapon sharpness lookup (measured from jars on disk)
Tags: [M] measured by script from jar textures/model code, [E] estimate/inference, [G] guide claim. Punchy jar skipped. Scratch: scratchpad/jars (an.js = PNG stats, boxes.js = javap addBox dump).
Jars: Cataclysm 3.33, Iron's Spellbooks 3.16.4, Mowzie's 1.8.2. Not on disk (so no data): Simply Swords, Spartan, Epic Fight, Tinkers, Ice and Fire.
Method: "depth" = 4-neighbour distance from the transparent background; d0 = outermost pixel ring. L = luma 0-255 (Rec.709). Edge-ring mean L: d0 / d1 / d2.

## Measured per weapon
| Weapon | Tex | Colours (>=1%) | Edge ring L d0/d1/d2 | Notes [M] |
|---|---|---|---|---|
| Black Steel Sword (Cata) | 16 | 11 (9) | 32 / 74 / 72 | outline L17-35 blue-black (#171a1e, #1f232c), body L49-104, one glint #969cad L156 (4%). Steel hue 214-225 deg, S 13-30%. Dark outline + mid body, very low contrast |
| Athame (Cata) | 16 | 16 | 86 / 163 / 135 | outline = dark brown/blue #194d68 L68; inner ring bright #78b8be L171, #d9fcff L245 (5%). Cyan hue 185-201 |
| Claymore (Iron's) | 32 | 13 (12) | 82 / 179 / 235 | grey outline #3e3e3e L62 (18%), pure #ffffff 17% and #dcdcdc 10% in blade centre: brightest at the core, darkest at the rim. Hue-neutral grey with cool tint (#a3b4b6 H186, #737e82 H196) |
| Dreadsword (Iron's) | 16 | 29 | 44 / 104 / 74 | near-black blade (L30-60) with 1 px lighter ring at d1 (L104), max L206. Dark weapon still shows d0->d1 doubling |
| Firebrand (Iron's) | 32 | 14 (11) | 44 / 136 / 157 | dark red outline #552222 / #3a0c0c, orange #ff9927 L166 and #ffd7a0 L220 (9%) towards centre, hue 0-35 |
| Keeper Flamberge | 32 | 17 (11) | 36 / 84 / 53 | muted dark steel: L max only 136; sharp from outline L20-46 vs body L67-110 |
| Amethyst Rapier | 32 | 9 (9) | 84 / 165 / 176 | 9 colours only: dark #15122e/#241f43, mids #7a5bb5/#8c69ca, lights #d1a0f1, #fbc9e5 L214 (13%) |
| Mowzie Wrought Axe | 16 | 10 (10) | 68 / 142 / 111 | grey ramp L30,45,70,94,108,131,163,193,232; blade edge L163-193, glint L232 |
| Cataclysm Incinerator / Void Forge | 128 | 10 / 26 | 139/132/119 / 96/71/66 | big 128 px textures; Incinerator = 4 hot tones (#9b3e00 L77, #cd7e00 L134, #ffd73f L213, #ffea90 L232) + 5 cool dark purple-red tones (L23-72). Void Forge: violet ramp L15-130 plus #8219ff / #4d00a9 saturated accents (S90-100) |
| Ceraunus | 128 | 5 | 103 / 96 / 87 | only 5 tones: blue-grey #455a6e L87, #40415c, #36324a L53, teal #5e918d L134, #88bbbe L176. Cyan-teal edge vs indigo body: hue shift ~60 deg. Flat luma (range 53-176) but reads sharp through hue |

## Cataclysm Incinerator geometry [M] (Incinerator_Model.class, 128x128 tex)
Blade = two boxes along 40 px length: (a) 0-thick plane 13 px wide, (b) 1 px thick x 7 px wide core. Cross-section 13 wide at 0 thick with a 7 wide 1 px spine = a flat double-plane "wedge". Guard/hilt: 5x5x5 cubes with +0.5/+0.7 inflate shells (inflate gives a bevel). Teeth: 1 px thick, 1 px wide staggered steps (1x4, 1x6, 1x7, 1x6, 1x2, 2x9) = stepped serrations. Ceraunus blade: 4x32x6 box inflated -0.01 (prevents z-fight, 1 px smaller than neighbours); Void Forge head is 6x7x6 with 0-thick 2x6 plates on faces (3.25 px offset) = fins. Every blade element is 0-2 px thick, never a 3+ px slab.

## Ranked techniques
1. Dark rim + bright interior ring: d0 L 32-86, d1 L 74-179 (x2-3 jump). Claymore/Athame/Firebrand/Rapier all show d1 >= 2 x d0 [M]. Outline 0.2-0.35 of body luma, tinted blue/red not black.
2. Brightest value in blade centre-line (L220-255) with 1 px width, 10-17% of pixels (Claymore #fff/#dcdcdc) [M]. Edge ring itself is mid-light, the glint is the strongest.
3. Thin geometry: blade planes 0-1 px thick, core 1 px, 40:7 length-to-width ~ 6:1 (Incinerator) [M]. Use zero-thickness plane + 1 px spine rather than a slab.
4. Cool hue for steel, 185-225 deg, S 10-30 (Black Steel H214-225, Claymore H186-196, Dreadsword H210) [M]; body warm/neutral for hilt (H0-40).
5. Hue shift across ramp 40-60 deg (Ceraunus teal H175-183 vs indigo H238-250; Athame cyan H185 vs navy H201) [M]; use for magical blades.
6. Small palette: 5 tones (Ceraunus), 9-12 on 16-32 px (Rapier 9, Axe 10, Sword 11) [M]. Blade: outline, shadow, base, light, glint. 29 tones (Dreadsword) is noise, only reads as near-black.
7. Stepped saw/serration or fins as 1 px thick, 1 px wide staggered boxes (Incinerator teeth) [M]; step lengths 2,4,6,7,6,2.
8. Inflate shells 0.5-0.7 around 5x5 hub/guard cubes for chunky bevel; -0.01 on coplanar parts to stop z-fight [M].
9. Fire/emissive edge: hot ramp L77 -> 134 -> 213 -> 232, hues 24 -> 37 -> 48 -> 49, S 100 -> 44 at highlight (Incinerator, Firebrand) [M]; body stays dark L23-72, hue 349 [M]. Emissive layer itself is [E] (not measured; render-type code not decoded).
10. Pointed tip: 1 px at last 2-3 rows, bright glint adjacent; stop edge highlight 1 px short of tip [G/E]. Not measured.
Pixel-art guides back 1, 2, 4, 9-dither [G]: itch.io/post/14985267, gamedevacademy.org/metallic-pixel-art-tutorial, itch.io/t/2755899.

## Generator rules derived (E)
d0 outline L ~0.25-0.4 x body; d1 L ~1.8-2.5 x body; centre glint ~1.0 L, 1-2 px; steel hue 200-225; 5-6 tones; cuboid blade thickness 1 px, edge plate 0.5-1 px; step width -1 px every 3-4 px in last 30%.
Sources: jars L_Ender's Cataclysm 1.21.1-3.33, irons_spellbooks 3.16.4, mowziesmobs 1.8.2 (local); guides URLs above.
