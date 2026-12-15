package lastbastion.core.gear;

import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** The only entry point of the gear package for grind, smith and design (slices/FORGE-design.md section 2). */
public final class GearApi {
    private GearApi() {}

    /** The weapon component, or {@link WeaponData#EMPTY} when absent. */
    public static WeaponData get(ItemStack s) {
        WeaponData d = s.get(GearInit.WEAPON.get());
        return d == null ? WeaponData.EMPTY : d;
    }

    /** Stores the component; removes it when {@code d} equals EMPTY. */
    public static void set(ItemStack s, WeaponData d) {
        if (d == null || d.equals(WeaponData.EMPTY)) s.remove(GearInit.WEAPON.get());
        else s.set(GearInit.WEAPON.get(), d);
    }

    /** Max stack size 1, not in lastbastion:not_weapons, and in lastbastion:weapons or a weapon category of stats.json. */
    public static boolean isWeapon(ItemStack s) {
        throw new UnsupportedOperationException("stub");
    }

    /** Immutable snapshot of the forging data, swapped on /reload (client: the synced copy). */
    public static GearData data() {
        return GearData.EMPTY;
    }

    /** Sets quality and smith once (later calls keep the first values). */
    public static void markForged(ItemStack s, ResourceLocation quality, ServerPlayer smith) {
        throw new UnsupportedOperationException("stub");
    }

    /** Rolls an Apotheosis rarity once by weight (rarity id to weight); no-op if the item already has one. */
    public static void rollRarity(ItemStack s, ServerPlayer p, Map<ResourceLocation, Integer> weights) {
        throw new UnsupportedOperationException("stub");
    }

    /** Clears all sockets' gems; each gem survives with {@code chance} (0..1). Returns the survivors. */
    public static List<ItemStack> popGems(ItemStack s, RandomSource r, float chance) {
        throw new UnsupportedOperationException("stub");
    }

    /** Server-wide chat line. */
    public static void announce(MinecraftServer srv, Component line) {
        throw new UnsupportedOperationException("stub");
    }

    /** Reaching +10: glint override, title for everyone, leaderboard entry. */
    public static void recordMax(ServerPlayer p, ItemStack s) {
        throw new UnsupportedOperationException("stub");
    }

    /** Handler for "/lbgear sim target fails n"; the grind package sets it. Returns the command result. */
    @FunctionalInterface
    public interface SimHandler {
        int run(CommandSourceStack src, int target, int fails, int n);
    }

    private static volatile SimHandler simHandler;

    public static void setSimHandler(SimHandler h) {
        simHandler = h;
    }

    static SimHandler simHandler() {
        return simHandler;
    }
}
