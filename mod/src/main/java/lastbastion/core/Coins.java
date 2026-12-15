package lastbastion.core;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The coin types of the wallet, smallest first. Same ids as LB_COINS.coins in pack/kubejs/server_scripts/lb/s11_coins_config.js. */
public final class Coins {
    public static final List<String> IDS = List.of("lastbastion:copper_crown", "lastbastion:silver_crown", "lastbastion:gold_crown");

    private Coins() {}

    public static boolean isCoin(String id) {
        return IDS.contains(id);
    }

    /** Items.AIR when the item is missing (the KubeJS startup script did not run). */
    public static Item item(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? Items.AIR : BuiltInRegistries.ITEM.get(key);
    }

    public static String idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
