# S11e Spiffy HUD starter layouts
Goal: real in-game HUD prototypes instead of sketches. The user flips between them in the Spiffy HUD editor, picks one and polishes it himself. User, 2026-12-15: "figure something out".
Facts: FancyMenu AI export `%APPDATA%/PrismLauncher/instances/Last Bastion/minecraft/fancymenu_data/ai_exports/catalog_2026-12-15_13-16-56.md` (206 KB, read in parts or grep), `slices/spiffyhud-check.md`, `slices/HUD-lookup.md`.

## Taste (from the user's reactions)
- Wants a World of Warcraft feel, but harmonious and calm. Hated: stacked bars, many bars, clutter, a target frame, nameplates, objective tracker. Likes the vanilla boss bar. Coins: small, no frames, sit on what's there.
- Fewer elements, aligned on one grid, consistent spacing, vanilla pixel style.

## Layouts (3, each a separate Spiffy layout, only A enabled by default)
- A "Clean": vanilla elements rearranged and spaced better (hotbar centred, hearts and food tidy, XP thin), nothing new.
- B "Frame": a compact player frame bottom left using the Player Mirror element as portrait, hearts and food next to it, hotbar alone in the centre.
- C "Calm": like A, but health, food, armour and XP only show when they change or are low (visibility conditions), fade back after a few seconds.
- Magicules, aura, mana: if the Player NBT Data placeholder (or another existing placeholder) can read them, show them as one small text line in B and C; else leave them to Tensura's own HUD and report.
- Must not fight Tensura's HUD: check what Tensura still draws on top and say how it looks.

## Files
Layouts in `pack/config/fancymenu/` (find the exact Spiffy path from the catalog or the jar), `pack/index.toml`, copies in `C:/lastbastion-ai/client-update/config/`, `slices/S11e-progress.md`. Don't touch `mod/`.

## User test
Copy command, start the game, open the Spiffy HUD editor, switch between A, B and C, pick one.

## Limits
2.5 hours. Report in max 10 lines with the copy command and how to switch layouts.
