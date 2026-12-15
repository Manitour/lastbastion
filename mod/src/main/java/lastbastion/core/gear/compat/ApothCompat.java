package lastbastion.core.gear.compat;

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
 * Public entry for every Apotheosis call of the mod (pinned to Apotheosis 8.9.0, Apothic Attributes 2.11.0). Without
 * Apotheosis the methods fall back to vanilla item classes or do nothing. This class must not reference any
 * Apotheosis/Placebo type (the JVM would fail to load it without Apotheosis); those live in {@link ApothImpl}, which is
 * only touched after {@link #loaded()} is true. When Apotheosis updates, only ApothImpl breaks.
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
        if (loaded()) return ApothImpl.category(s);
        Item i = s.getItem();
        String path = i instanceof SwordItem || i instanceof AxeItem || i instanceof MaceItem ? "melee_weapon"
                : i instanceof BowItem ? "bow" : i instanceof CrossbowItem ? "crossbow" : i instanceof TridentItem ? "trident" : null;
        return path == null ? Optional.empty() : Optional.of(ResourceLocation.fromNamespaceAndPath("apotheosis", path));
    }

    /** True when the item already carries an Apotheosis rarity. */
    public static boolean hasRarity(ItemStack s) {
        return loaded() && ApothImpl.hasRarity(s);
    }

    /** The rarity id of the item, if any. */
    public static Optional<ResourceLocation> rarity(ItemStack s) {
        return loaded() ? ApothImpl.rarity(s) : Optional.empty();
    }

    /** All rarity ids, lowest first. */
    public static List<ResourceLocation> rarities() {
        return loaded() ? ApothImpl.rarities() : List.of();
    }

    /** Gives the item this rarity with fresh affixes (in place). False if the rarity id is unknown or Apotheosis is missing. */
    public static boolean applyRarity(ItemStack s, ServerPlayer p, ResourceLocation rarityId) {
        return loaded() && ApothImpl.applyRarity(s, p, rarityId);
    }

    /** Number of gems in the sockets. */
    public static int gemCount(ItemStack s) {
        return loaded() ? ApothImpl.gemCount(s) : 0;
    }

    /** Clears all sockets' gems (sockets stay), each gem survives with {@code chance}; returns the survivors. */
    public static List<ItemStack> popGems(ItemStack s, RandomSource r, float chance) {
        return loaded() ? ApothImpl.popGems(s, r, chance) : new ArrayList<>();
    }
}
