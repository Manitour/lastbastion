package lastbastion.core.gear.compat;

import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.socket.SocketHelper;
import dev.shadowsoffire.apotheosis.socket.SocketedGems;
import dev.shadowsoffire.apotheosis.socket.gem.GemInstance;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.neoforged.fml.ModList;

/**
 * Every Apotheosis call of the mod (pinned to Apotheosis 8.9.0, Apothic Attributes 2.11.0). Without Apotheosis the
 * methods fall back to vanilla item classes or do nothing. When Apotheosis updates, only this class breaks.
 */
public final class ApothCompat {
    private static Boolean loaded;

    private ApothCompat() {}

    public static boolean loaded() {
        if (loaded == null) loaded = ModList.get() != null && ModList.get().isLoaded("apotheosis");
        return loaded;
    }

    /** The Apotheosis loot category key (e.g. apotheosis:melee_weapon); without Apotheosis a guess from the item class. */
    public static Optional<ResourceLocation> category(ItemStack s) {
        if (s.isEmpty()) return Optional.empty();
        if (loaded()) {
            try {
                LootCategory c = LootCategory.forItem(s);
                return c == null || c.isNone() ? Optional.empty() : Optional.ofNullable(c.getKey());
            } catch (RuntimeException e) {
                return Optional.empty(); // categories not registered yet
            }
        }
        Item i = s.getItem();
        String path = i instanceof SwordItem || i instanceof AxeItem || i instanceof MaceItem ? "melee_weapon"
                : i instanceof BowItem ? "bow" : i instanceof CrossbowItem ? "crossbow" : i instanceof TridentItem ? "trident" : null;
        return path == null ? Optional.empty() : Optional.of(ResourceLocation.fromNamespaceAndPath("apotheosis", path));
    }

    /** True when the item already carries an Apotheosis rarity. */
    public static boolean hasRarity(ItemStack s) {
        return loaded() && AffixHelper.getRarity(s).isBound();
    }

    /** The rarity id of the item, if any. */
    public static Optional<ResourceLocation> rarity(ItemStack s) {
        if (!loaded()) return Optional.empty();
        var h = AffixHelper.getRarity(s);
        return h.isBound() ? Optional.of(h.getId()) : Optional.empty();
    }

    /** All rarity ids, lowest first. */
    public static List<ResourceLocation> rarities() {
        if (!loaded()) return List.of();
        return RarityRegistry.getSortedRarities().stream().map(r -> RarityRegistry.INSTANCE.getKey(r)).toList();
    }

    /** Gives the item this rarity with fresh affixes (in place). False if the rarity id is unknown or Apotheosis is missing. */
    public static boolean applyRarity(ItemStack s, ServerPlayer p, ResourceLocation rarityId) {
        if (!loaded()) return false;
        LootRarity rarity = RarityRegistry.INSTANCE.getValue(rarityId);
        if (rarity == null) return false;
        LootController.createLootItem(s, rarity, GenContext.forPlayer(p));
        return true;
    }

    /** Number of gems in the sockets. */
    public static int gemCount(ItemStack s) {
        if (!loaded()) return 0;
        int n = 0;
        for (GemInstance g : SocketHelper.getGems(s)) if (g.isValid()) n++;
        return n;
    }

    /** Clears all sockets' gems (sockets stay), each gem survives with {@code chance}; returns the survivors. */
    public static List<ItemStack> popGems(ItemStack s, RandomSource r, float chance) {
        List<ItemStack> out = new ArrayList<>();
        if (!loaded()) return out;
        SocketedGems gems = SocketHelper.getGems(s);
        if (gems.isEmpty()) return out;
        for (GemInstance g : gems) {
            if (g.isValid() && !g.gemStack().isEmpty() && r.nextFloat() < chance) out.add(g.gemStack().copy());
        }
        SocketHelper.setGems(s, SocketedGems.EMPTY);
        return out;
    }
}
