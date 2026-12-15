# FancyMenu + Spiffy HUD check (2026-12-15, MC 1.21.1 NeoForge 21.1.268)
Sources: Modrinth API (projects fancymenu, spiffyhud, konkrete, melody); docs.fancymenu.net; github Keksuccino/FancyMenu (branch 1.21.1) and Keksuccino/SpiffyHUD (branch 1.21.1) source; FancyMenu-Dev-Docs wiki.

## 1. Versions
| mod | latest 1.21.1 neoforge | date | type | licence | downloads | deps (Modrinth) | side |
|---|---|---|---|---|---|---|---|
| FancyMenu | 3.11.2-1.21.1-neoforge | 2026-12-10 | release | DSMSLv3.1 (custom, not OSI) | 72.4M | Konkrete, Melody (required) | client required, server optional |
| Spiffy HUD | 3.2.0-1.21.1-neoforge | 2026-12-05 | release | DSMSLv3 (custom, not OSI) | 1.02M | FancyMenu, Konkrete, Melody (required); neoforge.mods.toml: konkrete >=1.9.0 | client required, server optional |
Modrinth slugs: fancymenu, spiffyhud, konkrete (J81TRJWm), melody (CVT4pFB2). Check DSMSLv3 text before redistributing in pack (UNVERIFIED terms).

## 2. Spiffy HUD capabilities
- Hide/move/resize vanilla elements: yes. Vanilla-like dummies in VanillaHudElements: hotbar, jump meter, XP bar, selected item name, scoreboard, food, armor, air, mount health, player health, overlay message, crosshair, attack indicator, title, subtitle, boss bars, effects. Extra elements: vanilla-like bars with own art, text (single line), image, slot, player model, compass, minimap, chat customizer, eraser, overlay remover.
- Custom bars/images/text via FancyMenu placeholders; visibility via FancyMenu loading requirements (element visibility, e.g. health_percent < x, with `calc`). Spiffy extra requirements: is player using item, is in structure.
- Editor: in-game, pause screen, big button top-left under FancyMenu menu bar (Spiffy wiki).
- Shipping: layouts are normal FancyMenu layouts of a dummy overlay screen (Spiffy wiki: "works exactly like FancyMenu"). Ship under config/fancymenu/ (customization/*.txt, assets/). Docs recommend export as .fmp profile or ship config/fancymenu (docs.fancymenu.net/docs/en-US/modpacks, data-storage-locations). Exact Spiffy file location UNVERIFIED, create one in game and see which file appears. Set options.txt `modpack_mode` as needed.

## 3. Custom placeholders from Last Bastion Core
- Yes. Subclass `de.keksuccino.fancymenu.customization.placeholder.Placeholder` (abstract: getReplacementFor(DeserializedPlaceholderString), getValueNames, getDisplayName, getDescription, getCategory, getDefaultPlaceholderString; super("id")) and call `PlaceholderRegistry.register(p)` on mod init (client side). No entrypoint/annotation. Spiffy itself does this in Placeholders.registerAll(). Same for `LoadingRequirement` + `LoadingRequirementRegistry` (custom "show when hurt/low mana"). Replacement string is called per render, keep it cheap; thread safe registry.
- Make FancyMenu a compileOnly dependency, mark as optional in neoforge.mods.toml and isolate the class so Core still loads without it (or require it, it is in the pack anyway).
- Built-in (no code): current/max_player_health, _percent, absorption, hunger (+saturation), armor, toughness, oxygen, level, exp, exp_progress, attack_strength, mount health/jump, `calc`, `json`, `getvariable`, `switch_case`. NBT: `nbt_data_get` (client, only what the client knows) and `nbt_data_get_server` (needs FancyMenu on server); Spiffy `player_nbt_data` (client player NBT path). No generic attribute placeholder. Tensura magicule/aura and Iron's mana are not plain NBT, so custom placeholders (reading TensuraStorages / ClientMagicData per HUD-lookup.md) are the reliable route.

## 4. Known problems
- Mechanism (SpiffyHUD neoforge MixinGui): Spiffy hides vanilla elements by cancelling Gui.renderHotbar/Health/Food/Armor/Air/Effects/etc at HEAD, and draws its overlay at HEAD of renderChat. It does NOT use RenderGuiLayerEvent, so other mods' registered layers (Iron's mana, spell bar, TF, Create) still draw; hide those via their own config/layer cancel. Gui.render injects at HEAD order -1000 and TAIL 20000: Tensura's Gui.render mixin conflict UNVERIFIED, test in game (set Tensura hud_config as in HUD-lookup.md).
- Whether `hotbar` layer Post still fires (Voice Chat icon) with Spiffy hotbar hidden: Spiffy issue #67 "Voice Chat HUD icons invisible with SpiffyHUD" and #68 "hotbar stack counts disappear" were closed 2026-12-05 (fix in 3.2.0 assumed, UNVERIFIED). Issue #71 multi layout problems with vanilla elements also closed.
- Iron's Spells, Combat Roll, Tensura: no issue found in tracker (not tested). Combat Roll draws on RenderGuiEvent, so stays on top of the Spiffy layout.
- Performance: no issue reported; placeholders evaluate each frame, avoid heavy ones; many elements with requirements cost a little (UNVERIFIED, measure).
- Server: client-only is enough (server optional). Server-side parts (marker command, structure requirement, nbt_data_get_server) need the mods on server; on a server without them they are just unavailable.
