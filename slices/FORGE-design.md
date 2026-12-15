# FORGE design: architecture and fixed interfaces
All forging code lives in Last Bastion Core (`mod/`, modid `lastbastion_core`). Weapons only. Rarity stays Apotheosis, rolled once at forging or drop; grinding only adds +N. Ids and signatures below are fixed: change them only through the manager.

## 1. Packages (one builder each, no builder edits another package)
| package | owns | may call |
|---|---|---|
| `lastbastion.core.gear` | shared component, `GearApi`, data loader, attribute hook, tooltip, tags, `/lbgear`, `gear.compat.ApothCompat` | NeoForge, Apotheosis (only inside `ApothCompat`) |
| `lastbastion.core.grind` (+ `.client`) | grindstone block, menu, roll, payloads, screen | `GearApi` only |
| `lastbastion.core.smith` (+ `.client`) | forge, anvil, quench chain | `GearApi` only |
| `lastbastion.core.design` (+ `.client`) | weapon designer (not designed yet) | `GearApi` only |
- Each package has one `XxxInit.register(IEventBus modBus)`; `LastBastionCore` gets one line per package (added with the stubs, section 7). Client code only under `.client`, wired in `LastBastionCoreClient`.
- Lang keys `lastbastion_core.<package>.*`, each builder adds its own block to `en_us.json`.
- Apotheosis, Apothic Attributes and Placebo are `compileOnly` (maven `https://maven.shadowsoffire.dev/releases`, else `compileOnly files(...)` from `C:/lastbastion-ai/server/mods`). Every call sits in `ApothCompat` behind `ModList.isLoaded("apotheosis")`, so one class breaks when Apotheosis updates.

## 2. Shared weapon component (gear)
Id `lastbastion_core:weapon` (never rename). Persistent codec and stream codec, every field `optionalFieldOf` with a default so later fields load old items.
```java
record WeaponData(int level, int fails, Optional<ResourceLocation> quality,
                  Optional<String> smith, Optional<UUID> smithId, Optional<ResourceLocation> design) { WeaponData EMPTY; }
```
- `level` 0..10 (the +N) · `fails` failstacks, per item · `quality` id from `quality.json`, set once by smith · `smith`/`smithId` set once by smith · `design` slot for the designer, gear only stores and copies it.
- No modifier is ever baked into `minecraft:attribute_modifiers` or `custom_name`. Stats and the "+N" name are computed from the component plus data at read time, so a balance change re-tunes every existing weapon.
```java
final class GearApi {
  static WeaponData get(ItemStack s);                 // EMPTY when absent
  static void set(ItemStack s, WeaponData d);         // removes the component when d equals EMPTY
  static boolean isWeapon(ItemStack s);               // section 4
  static GearData data();                             // immutable snapshot, swapped on reload
  static void markForged(ItemStack s, ResourceLocation quality, ServerPlayer smith);
  static void rollRarity(ItemStack s, ServerPlayer p, Map<ResourceLocation,Integer> weights); // once; no-op if the item has a rarity
  static List<ItemStack> popGems(ItemStack s, RandomSource r, float chance); // clears all sockets' gems, returns the survivors
  static void announce(MinecraftServer srv, Component line);                 // server-wide chat
  static void recordMax(ServerPlayer p, ItemStack s);                        // +10: glint override, title for all, leaderboard
}
```
- Leaderboard: `SavedData` `lastbastion_forge` on the overworld. Commands (op): `/lbgear set <level> [fails]`, `/lbgear info`, `/lbgear top`, `/lbgear sim <target> <fails> <n>` (prints a roll distribution; the server-side test hook).

## 3. Stats: what +N and quality do (gear)
- Hook: NeoForge `ItemAttributeModifierEvent`; modifier ids `lastbastion_core:grind_<n>` and `lastbastion_core:quality_<n>`, mainhand only.
- `stats.json` holds weapon classes; first match by `priority` wins. Defaults:
  - `melee` (Apotheosis category `melee_weapon`, `trident`): `minecraft:generic.attack_damage`, `add_multiplied_total`, cumulative per level `[3,6,9,12,15,20,26,33,41,50]` %.
  - `ranged` (category `bow`): `apothic_attributes:arrow_damage`, same curve (builder checks the attribute id).
- Quality multiplies the same attribute: Crude -10, Rough -5, Standard 0, Fine +5, Superior +10, Masterwork +15 %.
- Tooltip (client, `ItemTooltipEvent`): first line gets "+N", then quality, "Forged by <smith>", failstacks.

## 4. Tags (namespace `lastbastion`, files in `pack/kubejs/data/lastbastion/tags/item/`)
- `lastbastion:weapons` forced in · `lastbastion:not_weapons` forced out · `lastbastion:protection_runes`.
- `lastbastion:grind_material/ring_1`, `/ring_2`, `/ring_3`. Defaults (Apotheosis salvage materials, so salvaging feeds grinding): ring 1 `apotheosis:mysterious_scrap_metal`, `timeworn_fabric` · ring 2 `luminous_crystal_shard` · ring 3 `arcane_sands`, `godforged_pearl`.
- `isWeapon` = max stack size 1, not in `not_weapons`, and (in `weapons` or Apotheosis `LootCategory.forItem` is one of `stats.json` `weapon_categories`, default melee_weapon, bow, trident). This catches modded weapons without lists.

## 5. Data files (all balancing; `/reload` applies them, no rebuild)
- Folder `data/lastbastion/forging/`: defaults ship in the mod jar, the pack overrides them in `pack/kubejs/data/lastbastion/forging/`. Loader: one `SimpleJsonResourceReloadListener` in gear (`AddReloadListenerEvent`), codec-parsed into `GearData`. A broken file keeps the last good snapshot and logs one error line.
- Client copy: `GearDataSyncPayload` on `OnDatapackSyncEvent` (tooltips and stats need it). Odds are never computed on the client.
- `grind.json` (owner grind): `levels[10]` of `{success, down, break, cost:[{tag,count}]}` (rest = same), `failstack{per_fail,max}`, `ring{period,gold,green,gold_bonus,green_bonus,lead,timeout,max_lag,grace}` in ticks, `rune{consume}`, `break{gem_pop,refund}`, `double{success_mult,break_mult,min_break,chain_add,max_chain,offer_ticks}`, `announce_from`.
- `stats.json`, `quality.json` (owner gear) · `smith.json` (owner smith: heat, strike odds, quality bands, rarity weights per ring, material grade, catalysts) · `designs/<id>.json` (owner design, later).

## 6. Smith and designer (interfaces only)
- Smith: forge block reads the blaze burner below by blockstate property name `blaze` (no Create compile dependency) -> hot workpiece -> anvil strikes on their own screen (Great/Success/Maintain/Loss/Crack, stop any time) -> quench. The workpiece is its own item with a private component `lastbastion_core:workpiece`. The chain ends with exactly two calls: `GearApi.markForged` then `GearApi.rollRarity`. Timing is judged like the grind ring (FORGE-grind, server clock only).
- Designer: writes only `WeaponData.design`. Movesets can later use Better Combat's stack component `BetterCombatDataComponents.WEAPON_PRESET_ID`; looks need `custom_model_data` (1.21.1 has no `item_model` component).
- Grinding, smithing-table upgrades and Apotheosis reforging keep the component (same stack or component copy). A crafting recipe that eats the weapon loses it: intended.

## 7. Build order
1. Gear builder first commits stubs: `WeaponData`, `GearApi` (bodies may throw), `GearData` records, the `XxxInit` lines, empty tags and default JSON. It must compile.
2. Then gear, grind server, grind client (and later smith) run in parallel, each in its own package.
3. One `mod_version` bump and jar release per merged batch, done by the last builder (CONVENTIONS, Release).

## 8. API risks (checked against the jars in the AI server)
- Sockets (Apotheosis 8.9.0): `SocketHelper.getGems(stack)` returns `SocketedGems` (immutable list of `GemInstance`, `gemStack()` is the gem item); clear with `SocketHelper.setGems(stack, SocketedGems.EMPTY)`. This is what Apotheosis' own `WithdrawalRecipe` does. Not a declared API: pin 8.9.0.
- Attributes: Apotheosis adds affix and gem modifiers through Apothic Attributes' own `StackAttributeModifiersEvent`, not NeoForge's event. Not verified which event reaches the tooltip and the held-item stats when both mods run: the gear builder tests `ItemAttributeModifierEvent` first and switches to `StackAttributeModifiersEvent` (inside `ApothCompat`) if the bonus is missing.
- `add_multiplied_total` also scales affix and gem flat damage: intended, check numbers at +10 with a mythic weapon.
- Rarity: `LootController.createLootItem(stack, rarity, GenContext)` needs a `GenContext` built from a player; rarities are datapack JSON (`apotheosis:rarities`, five exist, no legendary or godlike). Only smith needs this.
- Components: a custom data component must exist on client and server; a client without the mod can't join. Fine, the pack ships it.
- Timing games: the server ticks at 20 Hz, so arcs can't be narrower than 2 ticks; lag is taken from the server's own ping value, never from the client.
- Not checked: `apothic_attributes:arrow_damage` id, and whether Tensura or Iron's weapons get the Apotheosis melee category.
