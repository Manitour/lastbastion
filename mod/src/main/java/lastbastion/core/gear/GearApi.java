package lastbastion.core.gear;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import lastbastion.core.LastBastionCore;
import lastbastion.core.gear.compat.ApothCompat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The only entry point of the gear package for grind, smith and design (slices/FORGE-design.md section 2). */
public final class GearApi {
    public static final TagKey<Item> WEAPONS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("lastbastion", "weapons"));
    public static final TagKey<Item> NOT_WEAPONS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("lastbastion", "not_weapons"));
    public static final TagKey<Item> PROTECTION_RUNES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("lastbastion", "protection_runes"));

    private static volatile GearData data = GearData.EMPTY;
    private static volatile SimHandler simHandler;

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
        if (s.isEmpty() || s.getMaxStackSize() != 1 || s.is(NOT_WEAPONS)) return false;
        if (s.is(WEAPONS)) return true;
        Optional<ResourceLocation> cat = ApothCompat.category(s);
        return cat.isPresent() && data.stats().weaponCategories().contains(cat.get());
    }

    /** The stats class of the item (highest priority match), or null. */
    public static GearData.WeaponClass weaponClass(ItemStack s) {
        List<GearData.WeaponClass> classes = data.stats().classes();
        if (classes.isEmpty() || s.isEmpty()) return null;
        Optional<ResourceLocation> cat = ApothCompat.category(s);
        for (GearData.WeaponClass c : classes) {
            if (cat.isPresent() && c.categories().contains(cat.get())) return c;
            for (TagKey<Item> t : c.tags()) if (s.is(t)) return c;
        }
        return null;
    }

    /** Immutable snapshot of the forging data, swapped on /reload (client: the synced copy). */
    public static GearData data() {
        return data;
    }

    static void setData(GearData d) {
        data = d;
    }

    /** Sets quality and smith once (later calls keep the first values). */
    public static void markForged(ItemStack s, ResourceLocation quality, ServerPlayer smith) {
        WeaponData d = get(s);
        if (d.quality().isEmpty() && quality != null) d = d.withQuality(quality);
        if (d.smith().isEmpty() && smith != null) d = d.withSmith(smith.getGameProfile().getName(), smith.getUUID());
        set(s, d);
    }

    /** Rolls an Apotheosis rarity once by weight (rarity id to weight); no-op if the item already has one. */
    public static void rollRarity(ItemStack s, ServerPlayer p, Map<ResourceLocation, Integer> weights) {
        if (s.isEmpty() || weights == null || weights.isEmpty() || ApothCompat.hasRarity(s)) return;
        int total = 0;
        for (int w : weights.values()) total += Math.max(0, w);
        if (total <= 0) return;
        int roll = p.getRandom().nextInt(total);
        for (Map.Entry<ResourceLocation, Integer> e : weights.entrySet()) {
            roll -= Math.max(0, e.getValue());
            if (roll < 0) {
                ApothCompat.applyRarity(s, p, e.getKey());
                return;
            }
        }
    }

    /** Clears all sockets' gems; each gem survives with {@code chance} (0..1). Returns the survivors. */
    public static List<ItemStack> popGems(ItemStack s, RandomSource r, float chance) {
        return ApothCompat.popGems(s, r, chance);
    }

    /** Number of socketed gems (for the odds card and the result). */
    public static int gemCount(ItemStack s) {
        return ApothCompat.gemCount(s);
    }

    /** Server-wide chat line. */
    public static void announce(MinecraftServer srv, Component line) {
        srv.getPlayerList().broadcastSystemMessage(line, false);
    }

    /** Reaching +10: glint override, title for everyone, leaderboard entry. */
    public static void recordMax(ServerPlayer p, ItemStack s) {
        s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        Component title = Component.translatable("lastbastion_core.gear.max.title");
        Component sub = Component.translatable("lastbastion_core.gear.max.subtitle", p.getDisplayName(), s.getHoverName());
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            o.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
            o.connection.send(new ClientboundSetTitleTextPacket(title));
            o.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        }
        ForgeRecords.get(p.server).add(p, s);
    }

    /** Handler for "/lbgear sim target fails n"; the grind package sets it. Returns the command result. */
    @FunctionalInterface
    public interface SimHandler {
        int run(CommandSourceStack src, int target, int fails, int n);
    }

    public static void setSimHandler(SimHandler h) {
        simHandler = h;
    }

    static SimHandler simHandler() {
        return simHandler;
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LastBastionCore.MODID, path);
    }
}
