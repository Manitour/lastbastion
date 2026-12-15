# Weapon designer: decisions (user, 2026-12-16)
- Designer concept 2 (kitbash parts) for now; pixel touch-up (concept 1) later.
- Parts are real 3D models (Blockbench cuboids), look like Cataclysm's Incinerator, not flat sprites. Each part has weight, length and balance that drive damage, speed and reach (`stats.md`).
- Names: head/blade x grip/shaft gives the base name (`names.csv`); guard and pommel never change it. Format "+N Rarity Quality Material BaseName".
- 1. Lance: add a lance shaft as part 41 (to do in `parts.csv`, `names.csv`).
- 2. Longsword: own Better Combat preset `lastbastion:longsword`.
- 3. Apotheosis affix names only in the tooltip; drop "Common", "Standard" and "+0" from names.
- 4. Own item renderer (like Cataclysm), so no 48 px box and no 22.5° steps; long shafts at full length.
- Size (user, 2026-12-16): weapons must show their real size difference in hand, in first and third person (a dagger clearly small, a greatsword or halberd clearly big), and all of them a bit larger than real life ("heroic" scale). Scale comes from the part lengths, not one fixed size per item.
- Art: no 300-500 € for parts. Plan: a few bought style-reference parts (curved blade, bearded axe head with socket, hilt set; about 30 €) plus an AI part generator that copies their style. Generator prototype v1 (2026-12-16, `tools/partgen/` on `claude/weapon-designer-5bab30`): the user likes it ("they actually look decent"); but he wants the best look the generator can reach (Incinerator level), not just "slightly better". Quality pass running (Fable only for the look rules in `style.json`).
