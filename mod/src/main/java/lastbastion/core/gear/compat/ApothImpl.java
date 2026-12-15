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
import net.minecraft.world.item.ItemStack;

/**
 * The only class that references Apotheosis/Placebo types. Loaded by the JVM only when {@link ApothCompat#loaded()} is
 * true, so the mod runs without Apotheosis. Call it only through {@link ApothCompat}.
 */
final class ApothImpl {
    private ApothImpl() {}

    static Optional<ResourceLocation> category(ItemStack s) {
        try {
            LootCategory c = LootCategory.forItem(s);
            return c == null || c.isNone() ? Optional.empty() : Optional.ofNullable(c.getKey());
        } catch (RuntimeException e) {
            return Optional.empty(); // categories not registered yet
        }
    }

    static boolean hasRarity(ItemStack s) {
        return AffixHelper.getRarity(s).isBound();
    }

    static Optional<ResourceLocation> rarity(ItemStack s) {
        var h = AffixHelper.getRarity(s);
        return h.isBound() ? Optional.of(h.getId()) : Optional.empty();
    }

    static List<ResourceLocation> rarities() {
        return RarityRegistry.getSortedRarities().stream().map(r -> RarityRegistry.INSTANCE.getKey(r)).toList();
    }

    static boolean applyRarity(ItemStack s, ServerPlayer p, ResourceLocation rarityId) {
        LootRarity rarity = RarityRegistry.INSTANCE.getValue(rarityId);
        if (rarity == null) return false;
        LootController.createLootItem(s, rarity, GenContext.forPlayer(p));
        return true;
    }

    static int gemCount(ItemStack s) {
        int n = 0;
        for (GemInstance g : SocketHelper.getGems(s)) if (g.isValid()) n++;
        return n;
    }

    static List<ItemStack> popGems(ItemStack s, RandomSource r, float chance) {
        List<ItemStack> out = new ArrayList<>();
        SocketedGems gems = SocketHelper.getGems(s);
        if (gems.isEmpty()) return out;
        for (GemInstance g : gems) {
            if (g.isValid() && !g.gemStack().isEmpty() && r.nextFloat() < chance) out.add(g.gemStack().copy());
        }
        SocketHelper.setGems(s, SocketedGems.EMPTY);
        return out;
    }
}
